package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.network.chat.Component;

public interface Editable {

    enum Kind {
        TEXT,
        WHOLE,
        DECIMAL,
        SIGNED_WHOLE,
        SIGNED_DECIMAL
    }

    String key();

    String text();

    boolean accept(String text);

    Component hint();

    default Kind kind() {
        return Kind.TEXT;
    }

    default boolean clearable() {
        return false;
    }

    default void clear() {
    }

    default void finished() {
    }
}
