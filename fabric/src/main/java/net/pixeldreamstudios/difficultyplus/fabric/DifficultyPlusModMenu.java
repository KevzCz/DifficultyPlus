package net.pixeldreamstudios.difficultyplus.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.pixeldreamstudios.difficultyplus.client.settings.SettingsScreen;

public class DifficultyPlusModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SettingsScreen::create;
    }
}
