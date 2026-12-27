package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public final class SettingsText {

    public static final String KEY = "gui.difficultyplus.settings.";

    private static final String FIELD = "field.";
    private static final String TIP = "tip.";
    private static final String VALUE = "value.";
    private static final String SEPARATOR = ".";
    private static final int PLACES = 4;
    private static final float PERCENT = 100.0F;

    private SettingsText() {}

    public static MutableComponent t(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    public static MutableComponent field(String name) {
        return t(FIELD + name);
    }

    public static MutableComponent tip(String key) {
        return t(TIP + key);
    }

    public static MutableComponent value(String field, Object value) {
        String name = value instanceof Enum<?> constant ? constant.name() : String.valueOf(value);
        return t(VALUE + field + SEPARATOR + name.toLowerCase(Locale.ROOT));
    }

    public static String number(double value, boolean decimal) {
        return decimal ? decimal(value) : Long.toString(Math.round(value));
    }

    public static String decimal(double value) {
        BigDecimal rounded = new BigDecimal(Double.toString(value)).setScale(PLACES, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.signum() == 0 ? "0" : rounded.toPlainString();
    }

    public static String signed(double value) {
        return value > 0 ? "+" + decimal(value) : decimal(value);
    }

    public static String percent(double share) {
        return decimal(share * PERCENT) + "%";
    }

    public static String signedPercent(double share) {
        return share > 0 ? "+" + percent(share) : percent(share);
    }
}
