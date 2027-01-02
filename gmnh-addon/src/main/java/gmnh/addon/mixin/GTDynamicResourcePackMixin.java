package gmnh.addon.mixin;

import com.gregtechceu.gtceu.data.pack.GTDynamicResourcePack;
import gmnh.addon.GmnhMachineModels;
import net.minecraft.server.packs.PackLocationInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

/**
 * Java 注册机器的运行时模型生成钩子。
 *
 * <p>目标：{@code GTDynamicResourcePack(PackLocationInfo, Collection)} 构造 RETURN（一参构造委托到它）。
 * 此时 GT 已为 KJS builder 生成模型；本注入追加 {@link GmnhMachineModels#generate()}，让 Java builder
 * 复用同一 GTMachineModels / RuntimeBlockstateProvider 流程。注：仅在客户端资源打包阶段调用。</p>
 */
@Mixin(value = GTDynamicResourcePack.class, remap = false)
public abstract class GTDynamicResourcePackMixin {

    @Inject(method = "<init>(Lnet/minecraft/server/packs/PackLocationInfo;Ljava/util/Collection;)V",
            at = @At("RETURN"), remap = false)
    private void gmnh$generateJavaMachineModels(PackLocationInfo info, Collection<?> domains, CallbackInfo ci) {
        GmnhMachineModels.generate();
    }
}
