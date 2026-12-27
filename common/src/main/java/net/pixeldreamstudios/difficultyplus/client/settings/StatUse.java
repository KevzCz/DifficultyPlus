package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

enum StatUse {
    MOB_LEVEL("attribute", "per_level", SettingsOptions::attributes, SettingsOptions::attributeName, Accepts.EXACT),
    MOB_PLAYER("player_attribute", "per_player", SettingsOptions::attributes, SettingsOptions::attributeName, Accepts.EXACT),
    ITEM("attribute", "per_level", SettingsOptions::itemStats, SettingsOptions::itemStatName, Accepts.STAT_PART);

    private static final String EACH = "each.";
    private static final String LIST = "list.";

    private final String tips;
    private final String per;
    private final Supplier<List<PickerOption>> options;
    private final Function<String, Component> naming;
    private final Accepts accepts;

    StatUse(String tips, String per, Supplier<List<PickerOption>> options, Function<String, Component> naming, Accepts accepts) {
        this.tips = tips;
        this.per = per;
        this.options = options;
        this.naming = naming;
        this.accepts = accepts;
    }

    String tips() {
        return tips;
    }

    Supplier<List<PickerOption>> options() {
        return options;
    }

    Accepts accepts() {
        return accepts;
    }

    Component name(String attribute) {
        return naming.apply(attribute);
    }

    Component each(String amount) {
        return SettingsText.t(EACH + per, amount);
    }

    Component list(Component changes) {
        return SettingsText.t(LIST + per, changes);
    }
}
