package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.pixeldreamstudios.difficultyplus.client.gui.Editable;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorText;
import net.pixeldreamstudios.difficultyplus.client.gui.MenuOption;
import net.pixeldreamstudios.difficultyplus.client.gui.NumberBox;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;
import net.pixeldreamstudios.difficultyplus.config.LevelColours;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public abstract class Setting {

    private static final int OPAQUE = 0xFF000000;

    private final String name;
    private final String tip;

    Setting(String name, String tip) {
        this.name = name;
        this.tip = tip;
    }

    abstract EditorRow row(SettingsScreen screen);

    String key() {
        return name;
    }

    Component label() {
        return SettingsText.field(name);
    }

    Component tipText() {
        return tip == null ? Component.empty() : SettingsText.tip(tip);
    }

    EditorRow base(Runnable open) {
        return EditorRow.of(ItemStack.EMPTY, label(), open).withHelp(tipText());
    }

    static final class Toggle extends Setting {

        private final BooleanSupplier get;
        private final Consumer<Boolean> set;

        Toggle(String name, String tip, BooleanSupplier get, Consumer<Boolean> set) {
            super(name, tip);
            this.get = get;
            this.set = set;
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            boolean on = get.getAsBoolean();
            return base(() -> {
                set.accept(!on);
                screen.changed();
            }).withSwitch(on);
        }
    }

    static final class MaybeToggle extends Setting {

        private final Supplier<Boolean> get;
        private final Consumer<Boolean> set;

        MaybeToggle(String name, String tip, Supplier<Boolean> get, Consumer<Boolean> set) {
            super(name, tip);
            this.get = get;
            this.set = set;
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            Boolean value = get.get();
            Component shown = value == null ? SettingsText.t("inherit") : CommonComponents.optionStatus(value);
            return base(null).withSide(shown, value == null ? EditorStyle.MUTED : EditorStyle.VALUE)
                    .withMenu(List.of(option(screen, null, value), option(screen, Boolean.TRUE, value),
                            option(screen, Boolean.FALSE, value)));
        }

        private MenuOption option(SettingsScreen screen, Boolean choice, Boolean current) {
            Component label = choice == null ? SettingsText.t("inherit") : CommonComponents.optionStatus(choice);
            return new MenuOption(label, choice == current, () -> {
                set.accept(choice);
                screen.changed();
            });
        }
    }

    static final class Choice<T> extends Setting {

        private final List<T> values;
        private final Supplier<T> get;
        private final Consumer<T> set;

        Choice(String name, String tip, List<T> values, Supplier<T> get, Consumer<T> set) {
            super(name, tip);
            this.values = values;
            this.get = get;
            this.set = set;
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            T value = get.get();
            List<MenuOption> options = values.stream().map(option -> new MenuOption(SettingsText.value(key(), option),
                    option.equals(value), () -> {
                set.accept(option);
                screen.changed();
            })).toList();
            return base(null).withSide(value == null ? SettingsText.t("not_set") : SettingsText.value(key(), value),
                    value == null ? EditorStyle.MUTED : EditorStyle.VALUE).withMenu(options);
        }
    }

    abstract static class Strip extends Setting {

        Strip(String name, String tip) {
            super(name, tip);
        }

        abstract String text();

        abstract boolean accept(String text);

        Component hint() {
            return label();
        }

        Editable.Kind kind() {
            return Editable.Kind.TEXT;
        }

        boolean clearable() {
            return false;
        }

        void clear() {
        }

        void finished() {
        }

        int colour() {
            return EditorStyle.VALUE;
        }

        Component shown(String text) {
            return Component.literal(text);
        }

        Editable editable(SettingsScreen screen) {
            Strip strip = this;
            return new Editable() {
                @Override
                public String key() {
                    return strip.key();
                }

                @Override
                public String text() {
                    return strip.text();
                }

                @Override
                public boolean accept(String text) {
                    return strip.accept(text);
                }

                @Override
                public Component hint() {
                    Component tip = strip.tipText();
                    return tip.getString().isEmpty() ? strip.hint() : SettingsText.t("edit_hint", strip.hint(), tip);
                }

                @Override
                public Kind kind() {
                    return strip.kind();
                }

                @Override
                public boolean clearable() {
                    return strip.clearable();
                }

                @Override
                public void clear() {
                    strip.clear();
                }

                @Override
                public void finished() {
                    strip.finished();
                    screen.changed();
                }
            };
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            String text = text();
            return base(null)
                    .withSide(text.isEmpty() ? SettingsText.t("not_set") : shown(text),
                            text.isEmpty() ? EditorStyle.MUTED : colour())
                    .withEdit(editable(screen));
        }
    }

    static final class Numeric extends Strip {

        private final boolean decimal;
        private final boolean optional;
        private final Supplier<Double> get;
        private final Consumer<Double> set;
        private double min = -Double.MAX_VALUE;
        private double max = Double.MAX_VALUE;

        Numeric(String name, String tip, boolean decimal, boolean optional, Supplier<Double> get, Consumer<Double> set) {
            super(name, tip);
            this.decimal = decimal;
            this.optional = optional;
            this.get = get;
            this.set = set;
        }

        Numeric between(double lowest, double highest) {
            min = lowest;
            max = highest;
            return this;
        }

        @Override
        String text() {
            Double value = get.get();
            return value == null ? "" : SettingsText.number(value, decimal);
        }

        @Override
        boolean accept(String text) {
            Double value = NumberBox.read(text);
            if (value == null) {
                if (optional) {
                    set.accept(null);
                }
                return optional;
            }
            boolean fits = value >= min && value <= max;
            if (fits) {
                set.accept(decimal ? value : Mth.clamp(value, Integer.MIN_VALUE, Integer.MAX_VALUE));
            }
            return fits;
        }

        @Override
        Editable.Kind kind() {
            if (min >= 0) {
                return decimal ? Editable.Kind.DECIMAL : Editable.Kind.WHOLE;
            }
            return decimal ? Editable.Kind.SIGNED_DECIMAL : Editable.Kind.SIGNED_WHOLE;
        }

        @Override
        Component hint() {
            if (min == -Double.MAX_VALUE && max == Double.MAX_VALUE) {
                return super.hint();
            }
            String lowest = SettingsText.number(min, decimal);
            return max == Double.MAX_VALUE ? SettingsText.t("at_least", label(), lowest)
                    : SettingsText.t("between", label(), lowest, SettingsText.number(max, decimal));
        }

        @Override
        boolean clearable() {
            return optional;
        }

        @Override
        void clear() {
            set.accept(null);
        }
    }

    static final class Text extends Strip {

        private final boolean required;
        private final Supplier<String> get;
        private final Consumer<String> set;

        Text(String name, String tip, boolean required, Supplier<String> get, Consumer<String> set) {
            super(name, tip);
            this.required = required;
            this.get = get;
            this.set = set;
        }

        @Override
        String text() {
            String value = get.get();
            return value == null ? "" : value;
        }

        @Override
        boolean accept(String text) {
            if (required && text.isBlank()) {
                return false;
            }
            set.accept(text.isEmpty() ? null : text);
            return true;
        }

        @Override
        boolean clearable() {
            return !required;
        }

        @Override
        void clear() {
            set.accept(null);
        }
    }

    static final class Colour extends Strip {

        private static final Pattern HEX = Pattern.compile("#?[0-9a-fA-F]{6}");
        private static final String HASH = "#";
        private static final String SWATCH = "■ ";

        private final Supplier<String> get;
        private final Consumer<String> set;

        Colour(String name, String tip, Supplier<String> get, Consumer<String> set) {
            super(name, tip);
            this.get = get;
            this.set = set;
        }

        @Override
        String text() {
            String value = get.get();
            return value == null ? "" : value;
        }

        @Override
        boolean accept(String text) {
            String clean = text.trim();
            if (!HEX.matcher(clean).matches()) {
                return false;
            }
            set.accept(HASH + clean.replace(HASH, "").toUpperCase(Locale.ROOT));
            return true;
        }

        @Override
        Component hint() {
            return SettingsText.t("colour_hint", label());
        }

        @Override
        int colour() {
            return EditorStyle.VALUE;
        }

        @Override
        Component shown(String text) {
            return Component.literal(SWATCH).withColor(OPAQUE | LevelColours.parse(text)).append(Component.literal(text)
                    .withColor(EditorStyle.VALUE));
        }
    }

    static final class Id extends Setting {

        private final Supplier<String> get;
        private final Consumer<String> set;
        private final Supplier<List<PickerOption>> options;
        private final Function<String, Component> naming;
        private final Accepts accepts;
        private final boolean matches;

        Id(String name, String tip, Supplier<String> get, Consumer<String> set, Supplier<List<PickerOption>> options,
           Function<String, Component> naming, Accepts accepts, boolean matches) {
            super(name, tip);
            this.get = get;
            this.set = set;
            this.options = options;
            this.naming = naming;
            this.accepts = accepts;
            this.matches = matches;
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            String value = get.get();
            boolean empty = matches ? SettingsWords.any(value) : SettingsWords.empty(value);
            EditorRow row = base(() -> screen.pick(label(), options, accepts, empty ? null : value, set))
                    .withSide(empty ? SettingsText.t(matches ? "any" : "not_set") : naming.apply(value),
                            empty ? EditorStyle.MUTED : EditorStyle.VALUE)
                    .withChevron();
            if (empty) {
                return row;
            }
            return row.withHelp(SettingsText.t("id_help", tipText(), value))
                    .withButtons(new EditorRow.RowButton(EditorText.t("clear"), () -> {
                        set.accept(null);
                        screen.changed();
                    }).onHover());
        }
    }

    static final class Link extends Setting {

        private final Supplier<Component> words;
        private final Supplier<Page> page;

        Link(String name, String tip, Supplier<Component> words, Supplier<Page> page) {
            super(name, tip);
            this.words = words;
            this.page = page;
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            return base(() -> screen.open(this::label, page.get())).withSide(words.get()).withChevron();
        }
    }

    static final class Note extends Setting {

        private final Component title;
        private final Component detail;
        private final EditorRow.RowButton button;

        Note(Component title, Component detail, EditorRow.RowButton button) {
            super("", null);
            this.title = title;
            this.detail = detail;
            this.button = button;
        }

        @Override
        EditorRow row(SettingsScreen screen) {
            if (button == null) {
                return EditorRow.note(title, detail);
            }
            return EditorRow.of(ItemStack.EMPTY, title, button.action()).withSide(button.label()).withHelp(detail).withChevron();
        }
    }
}
