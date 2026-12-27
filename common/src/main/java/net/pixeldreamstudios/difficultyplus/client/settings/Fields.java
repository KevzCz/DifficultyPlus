package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class Fields {

    private final List<Setting> settings = new ArrayList<>();
    private String page;

    Fields(String page) {
        this.page = page;
    }

    Fields tips(String from) {
        page = from;
        return this;
    }

    List<Setting> build() {
        return settings;
    }

    private String tip(String name) {
        return page + "." + name;
    }

    private Fields add(Setting setting) {
        settings.add(setting);
        return this;
    }

    Fields toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        return add(new Setting.Toggle(name, tip(name), get, set));
    }

    Fields maybeToggle(String name, Supplier<Boolean> get, Consumer<Boolean> set) {
        return add(new Setting.MaybeToggle(name, tip(name), get, set));
    }

    <T> Fields choice(String name, List<T> values, Supplier<T> get, Consumer<T> set) {
        return add(new Setting.Choice<>(name, tip(name), values, get, set));
    }

    Fields whole(String name, IntSupplier get, IntConsumer set) {
        return add(numeric(name, false, get, set));
    }

    Fields whole(String name, IntSupplier get, IntConsumer set, int lowest, int highest) {
        return add(numeric(name, false, get, set).between(lowest, highest));
    }

    Fields wholeAtLeast(String name, IntSupplier get, IntConsumer set, int lowest) {
        return add(numeric(name, false, get, set).between(lowest, Double.MAX_VALUE));
    }

    private Setting.Numeric numeric(String name, boolean decimal, IntSupplier get, IntConsumer set) {
        return new Setting.Numeric(name, tip(name), decimal, false, () -> (double) get.getAsInt(),
                value -> set.accept((int) Math.round(value)));
    }

    Fields decimal(String name, DoubleSupplier get, DoubleConsumer set) {
        return add(new Setting.Numeric(name, tip(name), true, false, get::getAsDouble, set::accept));
    }

    Fields share(String name, DoubleSupplier get, DoubleConsumer set) {
        return add(new Setting.Numeric(name, tip(name), true, false, get::getAsDouble, set::accept).between(0, 1));
    }

    Fields maybeWhole(String name, Supplier<Integer> get, Consumer<Integer> set) {
        return add(new Setting.Numeric(name, tip(name), false, true,
                () -> get.get() == null ? null : get.get().doubleValue(),
                value -> set.accept(value == null ? null : (int) Math.round(value))));
    }

    Fields maybeDecimal(String name, Supplier<Double> get, Consumer<Double> set) {
        return add(new Setting.Numeric(name, tip(name), true, true, get, set));
    }

    Fields text(String name, Supplier<String> get, Consumer<String> set) {
        return add(new Setting.Text(name, tip(name), false, get, set));
    }

    Fields requiredText(String name, Supplier<String> get, Consumer<String> set) {
        return add(new Setting.Text(name, tip(name), true, get, set));
    }

    Fields colour(String name, Supplier<String> get, Consumer<String> set) {
        return add(new Setting.Colour(name, tip(name), get, set));
    }

    Fields match(String name, Supplier<String> get, Consumer<String> set, Supplier<List<PickerOption>> options,
                 Function<String, Component> naming, Accepts accepts) {
        return add(new Setting.Id(name, tip(name), get, set, options, naming, accepts, true));
    }

    Fields pick(String name, Supplier<String> get, Consumer<String> set, Supplier<List<PickerOption>> options,
                Function<String, Component> naming, Accepts accepts) {
        return add(new Setting.Id(name, tip(name), get, set, options, naming, accepts, false));
    }

    Fields link(String name, Supplier<Component> words, Supplier<Page> page) {
        return add(new Setting.Link(name, tip(name), words, page));
    }

    <T> Fields list(String name, ListPage<T> list) {
        return add(new Setting.Link(name, tip(name), () -> count(list.size()), () -> list));
    }

    Fields texts(String name, TextsPage list) {
        return add(new Setting.Link(name, tip(name), () -> count(list.size()), () -> list));
    }

    private static Component count(int size) {
        return size == 0 ? SettingsWords.muted(SettingsText.t("none")) : SettingsText.t(size == 1 ? "one" : "count", size);
    }
}
