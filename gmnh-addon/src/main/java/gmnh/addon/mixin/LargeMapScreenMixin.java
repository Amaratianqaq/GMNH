package gmnh.addon.mixin;

import com.gregtechceu.gtceu.integration.map.ButtonState;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.ui.SimpleButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import gmnh.addon.GmnhConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds an independent magic-vein layer button below GTCEu's three map buttons (ore_veins,
 * bedrock_fluids, hide_depleted). It is NOT registered in GTCEu's ButtonState because that
 * toggles all other layer buttons off (radio behaviour); GMNH's layer is independently toggleable.
 */
@Mixin(value = LargeMapScreen.class, remap = false)
public abstract class LargeMapScreenMixin extends BaseScreen {

    @Unique
    private Button gmnhMagicButton;

    @Inject(method = "addWidgets", at = @At("TAIL"), remap = false)
    private void gmnh$addMagicLayerButton(CallbackInfo ci) {
        try {
            ImageIcon icon = new ImageIcon(ResourceLocation.fromNamespaceAndPath("gmnh", "textures/map/rune_0.png"));
            SimpleButton button = new SimpleButton(this, Component.translatable("gmnh.map.button.magic_veins"), icon,
                    (b, mouseButton) -> {
                        GmnhConfig.toggleMagicVeins();
                        refreshWidgets();
                    }) {
                @Override
                public void addMouseOverText(TooltipList list) {
                    list.add(Component.translatable("gmnh.map.button.magic_veins.tip",
                            Component.translatable(GmnhConfig.showMagicVeins() ? "gmnh.map.state.on" : "gmnh.map.state.off")));
                }
            };
            this.gmnhMagicButton = button;
            this.add(button);
        } catch (Throwable t) {
            gmnh.addon.GmnhAddon.LOGGER.error("[GMNH Addon] add magic layer button error", t);
        }
    }

    @Inject(method = "alignWidgets", at = @At("TAIL"), remap = false)
    private void gmnh$alignMagicLayerButton(CallbackInfo ci) {
        if (gmnhMagicButton == null) return;
        int n = ButtonState.getAllButtons().size() + 1; // GT layer buttons + hide_depleted
        int startHeight = (height - n * 18) / 2;
        gmnhMagicButton.setPosAndSize(1, startHeight + n * 18, 16, 16);
    }
}
