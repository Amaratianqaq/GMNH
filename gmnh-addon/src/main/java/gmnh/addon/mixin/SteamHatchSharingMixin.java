package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.SteamHatchPartMachine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 蒸汽输入仓不可共享（GTCEu 的 canShared() 默认 true）。
 *
 * <p>目标：{@link MultiblockPartMachine#canShared(MultiblockControllerMachine, String)}。</p>
 * <p>注入：HEAD，若 this 是 {@link SteamHatchPartMachine}（含原版 gtceu:steam_input_hatch
 * 与黄铜输入仓）则返回 false。之前 KJS 用 Rhino JavaAdapter 只能覆盖黄铜仓，原版仓仍可被
 * 多个多方块“蹭”；这里统一在 Java 层处理，输入/输出总线不受影响。</p>
 */
@Mixin(value = MultiblockPartMachine.class, remap = false)
public abstract class SteamHatchSharingMixin {

    @Inject(method = "canShared(Lcom/gregtechceu/gtceu/api/machine/multiblock/MultiblockControllerMachine;Ljava/lang/String;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void gmnh$preventSteamHatchSharing(MultiblockControllerMachine controller, String substructureName,
                                               CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof SteamHatchPartMachine) {
            cir.setReturnValue(false);
        }
    }
}
