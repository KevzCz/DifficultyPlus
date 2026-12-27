package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;

import java.util.List;
import java.util.function.Supplier;

record FieldsPage(Supplier<List<Setting>> fields, Supplier<Component> words) implements Page {

    FieldsPage(Supplier<List<Setting>> fields) {
        this(fields, Component::empty);
    }

    @Override
    public List<EditorRow> rows(SettingsScreen screen) {
        return fields.get().stream().map(setting -> setting.row(screen)).toList();
    }

    @Override
    public Component summary() {
        return words.get();
    }
}
