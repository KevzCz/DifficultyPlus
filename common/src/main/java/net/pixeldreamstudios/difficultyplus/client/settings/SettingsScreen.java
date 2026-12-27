package net.pixeldreamstudios.difficultyplus.client.settings;

import net.dungeon_difficulty.config.Config;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorText;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.RowList;
import net.pixeldreamstudios.difficultyplus.internal.ClientConfig;
import net.pixeldreamstudios.difficultyplus.internal.ConfigBridge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class SettingsScreen extends EditorScreen {

    private static final String TAB = "tab.";
    private static final int INFO_LEAST = 2;

    private final SettingsSession session;
    private final Supplier<Component> name;
    private final Page page;
    private Tab tab;
    private RowList list;
    private Object removing;
    private boolean leaving;
    private int infoShown;

    public enum Tab {
        GENERAL(false),
        MAP(true),
        TYPES(false),
        DIMENSIONS(false),
        LOOT_SCALING(false),
        LOOT_RULES(true);

        private final boolean own;

        Tab(boolean own) {
            this.own = own;
        }
    }

    private SettingsScreen(Screen parent, SettingsSession session, Supplier<Component> name, Page page, Tab tab) {
        super(parent, name.get());
        this.session = session;
        this.name = name;
        this.page = page;
        this.tab = tab;
    }

    public static Screen create(Screen parent) {
        return create(parent, Tab.GENERAL);
    }

    public static Screen create(Screen parent, Tab tab) {
        Config config = ConfigBridge.config();
        return config == null ? parent : new SettingsScreen(parent, new SettingsSession(config, ClientConfig.get()),
                () -> SettingsText.t("title"), null, tab);
    }

    @Override
    protected Component crumb() {
        return name.get();
    }

    @Override
    protected List<Crumb> trail() {
        if (!(parent instanceof SettingsScreen from)) {
            return List.of(new Crumb(crumb(), this));
        }
        List<Crumb> trail = new ArrayList<>(from.trail());
        if (from.tab != null) {
            trail.add(new Crumb(tabName(from.tab), from));
        }
        trail.add(new Crumb(crumb(), this));
        return trail;
    }

    @Override
    protected boolean holdsChanges() {
        return tab != null && session.changed();
    }

    private Page page() {
        return tab == null ? page : SettingsPages.tab(tab, session);
    }

    private static Component tabName(Tab tab) {
        return SettingsText.t(TAB + tab.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected List<Action> actions() {
        List<Action> actions = new ArrayList<>(page().buttons(this));
        actions.add(Action.of(tab == null ? CommonComponents.GUI_BACK : CommonComponents.GUI_DONE, this::onClose));
        actions.add(Action.of(EditorText.t("save"), this::save).primary().when(session::changed));
        return actions;
    }

    @Override
    protected void build() {
        int top = firstRow();
        if (tab != null) {
            top = tabs(top, Stream.of(Tab.values()).map(SettingsScreen::tabName).toList(), tab.ordinal(),
                    index -> choose(Tab.values()[index])).bottom() + EditorStyle.GAP;
        }
        infoShown = neededInfo();
        list = rowList(LEFT, top, innerWidth(), contentBottom() - top);
    }

    void edit(String key) {
        refresh();
        startEdit(key);
    }

    boolean removing(Object item) {
        return removing != null && removing == item;
    }

    void askRemove(Object item) {
        removing = item;
        refresh();
    }

    void changed() {
        leaving = false;
        refresh();
    }

    void open(Supplier<Component> crumb, Page opened) {
        stopEditing();
        removing = null;
        minecraft.setScreen(new SettingsScreen(this, session, crumb, opened, null));
    }

    void pick(Component title, Supplier<List<PickerOption>> options, Accepts accepts, String current, Consumer<String> picked) {
        stopEditing();
        minecraft.setScreen(new PickerScreen(this, title, options, false, accepts.typed(),
                SettingsWords.empty(current) ? List.of() : List.of(current), values -> {
                    picked.accept(values.iterator().next());
                    changed();
                }));
    }

    void pickMany(Supplier<List<PickerOption>> options, Accepts accepts, Collection<String> already,
                  Consumer<Collection<String>> picked) {
        stopEditing();
        minecraft.setScreen(new PickerScreen(this, SettingsText.t("add"), options, true, accepts.typed(), already,
                values -> {
                    picked.accept(values);
                    changed();
                }));
    }

    private void choose(Tab chosen) {
        stopEditing();
        removing = null;
        tab = chosen;
        rebuildWidgets();
    }

    private void save() {
        stopEditing();
        boolean saved = session.save();
        leaving = false;
        notice(saved, SettingsText.t(saved ? "saved" : "save_failed"));
        refresh();
    }

    @Override
    public void refresh() {
        if (list != null) {
            list.show(page().rows(this));
        }
    }

    private boolean elsewhere() {
        return minecraft.getConnection() != null && !minecraft.hasSingleplayerServer();
    }

    @Override
    protected Component summary() {
        return tab == null || tab.own || !elsewhere() ? page().summary() : SettingsText.t("elsewhere");
    }

    @Override
    protected int infoLines() {
        return infoShown;
    }

    private int neededInfo() {
        return infoFor(page().rows(this), INFO_LEAST);
    }

    @Override
    protected boolean outgrown() {
        return super.outgrown() || neededInfo() != infoShown;
    }

    @Override
    public void onClose() {
        stopEditing();
        if (tab != null && !leaving && session.changed()) {
            leaving = true;
            notice(false, SettingsText.t("unsaved"));
            return;
        }
        super.onClose();
    }
}
