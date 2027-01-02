package gmnh.addon;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(GmnhAddon.MODID)
public class GmnhAddon {

    public static final String MODID = "gmnh_addon";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public GmnhAddon(IEventBus modBus, ModContainer container) {
        GmnhMachines.register();
        container.registerConfig(ModConfig.Type.CLIENT, GmnhConfig.SPEC);
        modBus.addListener(GmnhAddon::onRegisterPayloads);
        modBus.addListener(GmnhAddon::onClientSetup);
        NeoForge.EVENT_BUS.addListener(GmnhAddon::onLogin);
        NeoForge.EVENT_BUS.addListener(GmnhAddon::onRespawn);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) ->
                GmnhStructureDetector.onRightClickBlock(event));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
                GmnhStructureHighlights.onServerTick(event));
        NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) ->
                GmnhBloomRefresh.onBlockBroken(event));
        LOGGER.info("[GMNH Addon] initialized");
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(GmnhMapSyncPayload.TYPE, GmnhMapSyncPayload.STREAM_CODEC, GmnhAddon::handleMapSync);
        registrar.playToClient(GmnhRuneCelebratePayload.TYPE, GmnhRuneCelebratePayload.STREAM_CODEC, GmnhAddon::handleCelebrate);
        registrar.playToClient(GmnhBloomRefreshPayload.TYPE, GmnhBloomRefreshPayload.STREAM_CODEC, GmnhAddon::handleBloomRefresh);
    }

    private static void handleMapSync(GmnhMapSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GmnhClientState.onMapSync(payload));
    }

    private static void handleCelebrate(GmnhRuneCelebratePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GmnhClientState.onCelebrate(payload));
    }

    private static void handleBloomRefresh(GmnhBloomRefreshPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                GmnhBloomRefreshClient.refresh(payload.x(), payload.y(), payload.z());
            }
        });
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            GmnhClientBootstrap.init();
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GmnhMagicTracker.sendSync(sp, "login");
        }
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            GmnhMagicTracker.sendSync(sp, "respawn");
        }
    }
}
