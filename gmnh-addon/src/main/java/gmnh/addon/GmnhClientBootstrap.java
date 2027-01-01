package gmnh.addon;

import dev.ftb.mods.ftbchunks.api.client.event.MapIconEvent;

/** Registers the custom FTB Chunks map icon listener (client only). */
public final class GmnhClientBootstrap {

    private static boolean initialized = false;

    private GmnhClientBootstrap() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        MapIconEvent.LARGE_MAP.register(GmnhMapIcons::onMapIcon);
        MapIconEvent.MINIMAP.register(GmnhMapIcons::onMapIcon);
        GmnhAddon.LOGGER.info("[GMNH Addon] client map hooks registered");
    }
}
