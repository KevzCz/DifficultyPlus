package net.pixeldreamstudios.difficultyplus.client.settings;

import net.pixeldreamstudios.difficultyplus.client.gui.PickerScreen;

import java.util.Locale;

enum Accepts {
    PATTERNS,
    REGEX,
    LOOT_TABLE,
    TAGS,
    STAT_PART,
    EXACT;

    private static final String KEY = "picker.";

    PickerScreen.Typed typed() {
        return new PickerScreen.Typed(SettingsText.t(KEY + "hint"), SettingsText.t(KEY + name().toLowerCase(Locale.ROOT)),
                SettingsText.t(KEY + "none"), text -> !text.isBlank());
    }
}
