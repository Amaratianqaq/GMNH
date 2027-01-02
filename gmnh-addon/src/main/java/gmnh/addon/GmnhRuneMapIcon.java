package gmnh.addon;

import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** FTB Chunks marker shown at the center of an unlocked rune's 3x3 chunk cell. */
public class GmnhRuneMapIcon extends MapIcon.SimpleMapIcon {

    private final int templateId;
    private final int originChunkX;
    private final int originChunkZ;

    public GmnhRuneMapIcon(int originChunkX, int originChunkZ) {
        super(new Vec3(originChunkX * 16 + 8.5, 64.0, originChunkZ * 16 + 8.5),
                new ImageIcon(ResourceLocation.fromNamespaceAndPath("gmnh",
                        "textures/map/rune_" + RuneTemplates.templateId(originChunkX, originChunkZ) + ".png")));
        this.originChunkX = originChunkX;
        this.originChunkZ = originChunkZ;
        this.templateId = RuneTemplates.templateId(originChunkX, originChunkZ);
    }

    @Override
    public Vec3 getPos(float partialTick) {
        double dx = GmnhMapLayout.offsetX(GmnhMapLayout.RUNE, Level.OVERWORLD, originChunkX, originChunkZ);
        return new Vec3(originChunkX * 16 + 8.5 + dx, 64.0, originChunkZ * 16 + 8.5);
    }

    @Override
    public double getIconScale(MapType mapType) {
        return mapType.isLargeMap() ? 5.0D : 1.5D;
    }

    @Override
    public void addTooltip(TooltipList list) {
        list.add(Component.literal(RuneTemplates.name(this.templateId)));
        list.add(Component.translatable("gmnh.map.rune.unlocked_tip"));
    }
}
