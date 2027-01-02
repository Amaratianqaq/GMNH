package gmnh.addon;

import com.gregtechceu.gtceu.integration.map.ButtonState;
import com.gregtechceu.gtceu.integration.map.ftbchunks.FTBChunksOptions;
import com.gregtechceu.gtceu.integration.map.layer.Layers;
import dev.ftb.mods.ftbchunks.api.client.event.MapIconEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

/** Registers the custom FTB Chunks map icon listener (client only). */
public final class GmnhClientBootstrap {

    private static boolean initialized = false;
    private static boolean layerButtonsSynced = false;

    private GmnhClientBootstrap() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        MapIconEvent.LARGE_MAP.register(GmnhMapIcons::onMapIcon);
        MapIconEvent.MINIMAP.register(GmnhMapIcons::onMapIcon);
        NeoForge.EVENT_BUS.addListener(GmnhClientBootstrap::onClientTick);
        GmnhAddon.LOGGER.info("[GMNH Addon] client map hooks registered");
    }

    /**
     * 2027-01-03 从 KJS ClientEvents.tick 迁入：等 GTCEu Layers 注册完成（allKeys 非空）后，
     * 把 GTCEu 自带地图按钮的 enabled 状态与配置对齐一次。GTCEu 的 Button.enabled 初始恒为 false，
     * 不读配置；若第一次点击只会把它置 true 而没有视觉变化。只跑一次，之后无每 tick 开销。
     */
    private static void onClientTick(ClientTickEvent.Post event) {
        if (layerButtonsSynced) return;
        try {
            if (Layers.allKeys().isEmpty()) return;
            layerButtonsSynced = true;
            List<ButtonState.Button> buttons = ButtonState.getAllButtons();
            for (ButtonState.Button button : buttons) {
                try {
                    button.enabled = FTBChunksOptions.showLayer(button.name);
                } catch (RuntimeException ignored) {
                }
            }
            GmnhAddon.LOGGER.info("[GMNH Addon] layer buttons synced: {}", buttons.size());
        } catch (Throwable t) {
            layerButtonsSynced = true;
            GmnhAddon.LOGGER.error("[GMNH Addon] layer button sync error", t);
        }
    }
}
