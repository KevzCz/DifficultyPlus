package net.pixeldreamstudios.difficultyplus.neoforge;

import net.pixeldreamstudios.difficultyplus.client.DifficultyPlusClient;
import net.pixeldreamstudios.difficultyplus.client.settings.SettingsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

@Mod(DifficultyPlus.MOD_ID)
public final class DifficultyPlusNeoForge {

    public DifficultyPlusNeoForge(IEventBus modBus, ModContainer container) {
        DifficultyPlus.init();

        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class,
                event -> DifficultyPlus.registerCommands(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class,
                event -> DifficultyPlus.onServerStarted(event.getServer()));
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, event -> {
            if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
                DifficultyPlus.onDataReloaded();
            }
        });

        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class,
                event -> event.getRelevantPlayers().forEach(DifficultyPlus::onDataSent));

        if (FMLEnvironment.dist == Dist.CLIENT) {
            DifficultyPlusClient.init();
            NeoForgeConfigScreen.register(container);
        }
    }

    private static final class NeoForgeConfigScreen {
        private NeoForgeConfigScreen() {}

        static void register(ModContainer container) {
            container.registerExtensionPoint(IConfigScreenFactory.class,
                    (ignored, parent) -> SettingsScreen.create(parent));
        }
    }
}
