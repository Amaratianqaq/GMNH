package gmnh.addon;

import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.multiblock.error.BlockMatchingError;
import com.gregtechceu.gtceu.api.multiblock.error.PartAbilityError;
import com.gregtechceu.gtceu.api.multiblock.error.PatternError;
import com.gregtechceu.gtceu.api.multiblock.pattern.PatternState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * gmnh:structure_detector 的右键检测逻辑（2027-01-03 从 KJS gmnh_structure_detector.js 迁入）。
 *
 * <p>右键目标：多方块控制器。未成型时在服务器线程调用 checkDefaultStructurePattern()，
 * 读 PatternState 的第一处错误坐标与候选方块，聊天栏提示；非全局错误同时登记 5 秒粒子高亮。
 * 原 KJS 依赖 BlockEvents.rightClicked 的 cancel/EventExit 语义；Java 用 NeoForge
 * PlayerInteractEvent.RightClickBlock，两端都取消以阻止打开机器 UI，检测只在服务端执行。</p>
 */
public final class GmnhStructureDetector {

    private static final ResourceLocation DETECTOR_ID =
            ResourceLocation.fromNamespaceAndPath("gmnh", "structure_detector");

    private GmnhStructureDetector() {}

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!DETECTOR_ID.equals(itemId)) return;

        // 客户端也取消这次右键，避免本地先打开机器 UI；真正的错误读取只在服务端做。
        if (event.getLevel().isClientSide()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        detect(player, level, event.getPos());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static void detect(ServerPlayer player, ServerLevel level, BlockPos clickedPos) {
        try {
            BlockEntity blockEntity = level.getBlockEntity(clickedPos);
            if (!(blockEntity instanceof MultiblockControllerMachine machine)) {
                tell(player, "§c[结构检测] 目标不是多方块控制器。请右键多方块主方块。");
                return;
            }
            PatternState state = machine.getDefaultPatternState();
            if (state == null) {
                tell(player, "§c[结构检测] 目标不是多方块控制器。请右键多方块主方块。");
                return;
            }
            if (machine.isFormed()) {
                tell(player, "§a[结构检测] 结构已成型。");
                return;
            }

            PatternState checked = machine.checkDefaultStructurePattern();
            if (checked.getState().isValid()) {
                tell(player, "§a[结构检测] 方块排列符合结构要求；等待控制器下一次自检就会成型。");
                return;
            }
            List<PatternError> errors = checked.getErrors();
            if (errors.isEmpty()) {
                tell(player, "§c[结构检测] 结构不完整（未返回具体错误）。");
                return;
            }

            PatternError error = errors.get(0);
            BlockPos errorPos = error.pos();
            boolean isGlobal = errorPos.equals(PatternError.CONTROLLER);
            if (!isGlobal) {
                String currentBlock = level.getBlockState(errorPos).getBlock().getName().getString();
                tell(player, "§c[结构检测] 结构不完整：第一处错误在 " + errorPos.getX() + ", "
                        + errorPos.getY() + ", " + errorPos.getZ() + "（当前方块：" + currentBlock + "）");
            } else {
                tell(player, "§c[结构检测] 结构不完整：问题属于全局数量约束（不对应单个方块位置）。");
            }

            String extra = "";
            if (error instanceof BlockMatchingError matchingError) {
                List<Block> blocks = matchingError.getBlocks();
                List<String> names = new ArrayList<>();
                for (int i = 0; i < blocks.size() && names.size() < 8; i++) {
                    names.add(blocks.get(i).getName().getString());
                }
                if (!names.isEmpty()) extra = "该位置需要：" + String.join("、", names);
            }
            if (error instanceof PartAbilityError abilityError) {
                extra = "该位置需要带 " + abilityError.getPartAbilityName() + " 能力的仓室";
            }
            if (!extra.isEmpty()) tell(player, "§7" + extra);

            tell(player, "§7共 " + errors.size()
                    + " 处问题。修正后再用本工具右键一次，可检查下一处；结构匹配后控制器会自检成型。");
            if (!isGlobal) {
                GmnhStructureHighlights.add(level, errorPos);
                tell(player, "§7已用亮红色粒子边框标出该位置（约 5 秒）。");
            }
        } catch (Throwable t) {
            tell(player, "§c[结构检测] 检测失败：" + t);
        }
    }

    private static void tell(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
