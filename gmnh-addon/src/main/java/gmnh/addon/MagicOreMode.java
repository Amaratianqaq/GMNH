package gmnh.addon;

import brachy.modularui.api.drawable.IDrawable;
import brachy.modularui.drawable.ItemDrawable;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.item.component.prospector.ProspectorMode;
import com.gregtechceu.gtceu.common.mui.drawable.CycleDrawable;
import com.gregtechceu.gtceu.utils.TagUtil;
import com.mojang.datafixers.util.Either;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.apache.commons.lang3.ArrayUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Magic metal prospector mode: scans only gtceu:orichalcum / adamant / mithril ore blocks.
 * The ordinary ORE mode is filtered separately (GmnhOreFilter) so magic veins can only be found
 * with the arcane prospector.
 */
public class MagicOreMode extends ProspectorMode<Either<Material, BlockState>> {

    public static final String UNLOCALIZED_NAME = "item.prospector.mode.magic_ores";
    public static final MagicOreMode INSTANCE = new MagicOreMode();

    private static final Map<BlockState, Either<Material, BlockState>> BLOCK_CACHE = new HashMap<>();
    private static final Map<Either<Material, BlockState>, IDrawable> ICON_CACHE = new HashMap<>();

    private MagicOreMode() {
        super(UNLOCALIZED_NAME, 16);
    }

    @Override
    public void scan(Either<Material, BlockState>[][][] storage, LevelChunk chunk) {
        // 2027-01-02：只统计真正以这个 3×3 cell 为 originChunk 的魔法矿脉；否则相邻矿脉越界的
        // 零散矿会让每个碰到的 cell 都被当成新矿脉（一个矿脉激活多个伪符文）。ServerCache 是 GT
        // 自己持久化的已生成矿脉元数据；不在真实魔法矿脉 cell 内的溢出矿不进入探测结果/符文计数。
        if (chunk.getLevel() instanceof ServerLevel serverLevel) {
            int cellX = RuneTemplates.originOf(chunk.getPos().x);
            int cellZ = RuneTemplates.originOf(chunk.getPos().z);
            if (!GmnhMagicVeinIndex.hasMagicVein(serverLevel, cellX, cellZ)) return;
        }
        final TagKey<Block> oreTag = TagUtil.createBlockTag("ores");
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] counts = new int[3];
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = maxY - 1; y >= minY; y--) {
                    pos.set(x, y, z);
                    BlockState state = chunk.getBlockState(pos);
                    if (!state.is(oreTag)) continue;
                    Either<Material, BlockState> item = BLOCK_CACHE.computeIfAbsent(state, s -> {
                        MaterialEntry entry = ChemicalHelper.getMaterialEntry(s.getBlock());
                        if (entry != null) return Either.left(entry.material());
                        return Either.right(s);
                    });
                    Material material = item.left().orElse(null);
                    int idx = GmnhMaterials.magicIndex(material);
                    if (idx < 0) continue;
                    storage[x][z] = ArrayUtils.add(storage[x][z], item);
                    counts[idx]++;
                }
            }
        }
        if (chunk.getLevel() != null && !chunk.getLevel().isClientSide) {
            GmnhMagicTracker.onChunkScanned(chunk, counts);
        }
    }

    @Override
    public int getItemColor(Either<Material, BlockState> item) {
        Material material = item.left().orElse(null);
        return material != null ? material.getMaterialARGB() : 0xFF808080;
    }

    @Override
    public IDrawable getItemIcon(Either<Material, BlockState> item) {
        return ICON_CACHE.computeIfAbsent(item, either -> {
            List<ItemLike> items = either.map(material -> {
                List<ItemLike> oreItems = new ArrayList<>(ChemicalHelper.getItems(new MaterialEntry(TagPrefix.rawOre, material)));
                if (oreItems.isEmpty()) {
                    for (TagPrefix oreTag : TagPrefix.ORES.keySet()) {
                        oreItems.addAll(ChemicalHelper.getItems(new MaterialEntry(oreTag, material)));
                    }
                }
                return oreItems;
            }, state -> List.of(state.getBlock().asItem()));
            ItemDrawable[] drawables = items.stream()
                    .map(itemLike -> itemLike.asItem().getDefaultInstance())
                    .map(ItemDrawable::new)
                    .toArray(ItemDrawable[]::new);
            if (drawables.length == 0) {
                return new ItemDrawable(new ItemStack(Items.BARRIER));
            }
            return new CycleDrawable(drawables);
        });
    }

    @Override
    public Component getDescription(Either<Material, BlockState> item) {
        return item.map(Material::getLocalizedName, state -> state.getBlock().getName());
    }

    @Override
    public String getUniqueId(Either<Material, BlockState> item) {
        return item.map(material -> "material_" + material.getResourceLocation(),
                state -> state.getBlockHolder().unwrapKey().map(key -> key.location().toString()).orElse("unknown"));
    }

    @Override
    public void serialize(Either<Material, BlockState> item, FriendlyByteBuf buf) {
        item.ifLeft(material -> {
            buf.writeBoolean(true);
            buf.writeResourceLocation(material.getResourceLocation());
        }).ifRight(state -> {
            buf.writeBoolean(false);
            buf.writeNbt(NbtUtils.writeBlockState(state));
        });
    }

    @Override
    public Either<Material, BlockState> deserialize(FriendlyByteBuf buf) {
        if (buf.readBoolean()) {
            ResourceLocation id = buf.readResourceLocation();
            Material material = com.gregtechceu.gtceu.api.registry.GTRegistries.MATERIALS.get(id);
            return Either.left(material);
        }
        CompoundTag tag = buf.readNbt();
        BlockState state = tag == null ? BlocksAir.AIR.defaultBlockState()
                : NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
        return Either.right(state);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Class<Either<Material, BlockState>> getItemClass() {
        return (Class<Either<Material, BlockState>>) (Class<?>) Either.class;
    }

    @Override
    public void appendTooltips(List<Either<Material, BlockState>[]> items, List<Component> tooltips, String selected) {
        Object2IntOpenHashMap<Either<Material, BlockState>> counter = new Object2IntOpenHashMap<>();
        for (Either<Material, BlockState>[] array : items) {
            for (Either<Material, BlockState> item : array) {
                if (selected == null || selected.equals(this.getUniqueId(item))) {
                    counter.addTo(item, 1);
                }
            }
        }
        counter.forEach((item, count) -> tooltips.add(Component.empty()
                .append(getDescription(item)).append(" --- %s".formatted(count))));
    }

    /** Tiny holder so the deserialize fallback does not depend on Blocks (avoids a client-only class). */
    private static final class BlocksAir {
        static final Block AIR = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("air"));
    }
}
