package net.pixeldreamstudios.difficultyplus.internal.config;

import net.dungeon_difficulty.DungeonDifficulty;
import net.dungeon_difficulty.config.Config;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

public final class ConfigSaver {
    private ConfigSaver() {}

    public static boolean saveAndReload(Config config) {
        try {
            DungeonDifficulty.config.value = config;
            DungeonDifficulty.config.save();
            DungeonDifficulty.reloadConfig();
            return true;
        } catch (Throwable t) {

            DifficultyPlus.LOGGER.error("Could not save Dungeon Difficulty config", t);
            return false;
        }
    }
}
