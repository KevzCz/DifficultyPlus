package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;

import java.util.List;

interface Page {

    List<EditorRow> rows(SettingsScreen screen);

    default Component summary() {
        return Component.empty();
    }

    default List<Action> buttons(SettingsScreen screen) {
        return List.of();
    }
}
