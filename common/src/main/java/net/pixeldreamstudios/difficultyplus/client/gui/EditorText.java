package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class EditorText {

    public static final String KEY = "gui.difficultyplus.editor.";

    private EditorText() {}

    public static MutableComponent t(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }
}
