package net.pixeldreamstudios.difficultyplus.client.settings;

import com.google.gson.Gson;
import net.dungeon_difficulty.config.Config;
import net.pixeldreamstudios.difficultyplus.client.zone.ZoneRefresh;
import net.pixeldreamstudios.difficultyplus.config.ClientData;
import net.pixeldreamstudios.difficultyplus.internal.ClientConfig;
import net.pixeldreamstudios.difficultyplus.internal.config.ConfigSaver;

final class SettingsSession {

    private static final Gson GSON = new Gson();

    private final Config config;
    private final ClientData client;
    private String savedConfig;
    private String savedClient;

    SettingsSession(Config live, ClientData liveClient) {
        config = copy(live, Config.class);
        client = copy(liveClient, ClientData.class);
        remember();
    }

    Config config() {
        return config;
    }

    ClientData client() {
        return client;
    }

    boolean changed() {
        return !GSON.toJson(config).equals(savedConfig) || !GSON.toJson(client).equals(savedClient);
    }

    boolean save() {
        ClientConfig.replace(copy(client, ClientData.class));
        boolean saved = ConfigSaver.saveAndReload(copy(config, Config.class));
        ZoneRefresh.requestFullRedraw();
        if (saved) {
            remember();
        }
        return saved;
    }

    private void remember() {
        savedConfig = GSON.toJson(config);
        savedClient = GSON.toJson(client);
    }

    private static <T> T copy(T value, Class<T> type) {
        return GSON.fromJson(GSON.toJson(value), type);
    }
}
