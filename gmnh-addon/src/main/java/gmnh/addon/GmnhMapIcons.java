package gmnh.addon;

import dev.ftb.mods.ftbchunks.api.client.event.MapIconEvent;
import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Adds GMNH magic-layer icons (discovered magic veins + unlocked runes) to FTB Chunks maps.
 * Icon instances are cached per sync snapshot because the minimap event fires frequently.
 */
public final class GmnhMapIcons {

    private static long cachedVersion = -1L;
    private static List<MapIcon> cachedIcons = Collections.emptyList();

    private GmnhMapIcons() {}

    public static void onMapIcon(MapIconEvent event) {
        try {
            ResourceKey<Level> dim = event.getDimension();
            if (!Level.OVERWORLD.equals(dim)) return;
            if (!GmnhConfig.showMagicVeins()) return;
            long version = GmnhClientState.version();
            if (cachedVersion != version) {
                List<MapIcon> list = new ArrayList<>();
                for (long key : GmnhClientState.unlockedRunes()) {
                    int ox = (int) (key >> 32);
                    int oz = (int) key;
                    list.add(new GmnhRuneMapIcon(ox, oz));
                }
                for (int[] v : GmnhClientState.magicVeins()) {
                    list.add(new GmnhMagicVeinIcon(v));
                }
                cachedIcons = Collections.unmodifiableList(list);
                cachedVersion = version;
            }
            for (MapIcon icon : cachedIcons) {
                event.add(icon);
            }
        } catch (Throwable t) {
            GmnhAddon.LOGGER.error("[GMNH Addon] map icon handler error", t);
        }
    }
}
