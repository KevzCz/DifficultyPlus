package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.regex.Pattern;

public final class NumberBox extends EditBox {

    private static final int LONGEST = 7;
    private static final int SIGNED_LONGEST = 12;
    private static final Pattern WHOLE = Pattern.compile("[0-9]*");
    private static final Pattern DECIMAL = Pattern.compile("[0-9]*[.,]?[0-9]*");
    private static final Pattern SIGNED_WHOLE = Pattern.compile("-?[0-9]*");
    private static final Pattern SIGNED_DECIMAL = Pattern.compile("-?[0-9]*[.,]?[0-9]*");
    private static final String MINUS = "-";
    private static final String POINT = ".";

    private NumberBox(Font font, int x, int y, int width, Component name) {
        super(font, x, y, width, EditorStyle.BOX_HEIGHT, name);
        setMaxLength(LONGEST);
    }

    public static NumberBox whole(Font font, int x, int y, int width, Component name, int value, DoubleConsumer changed) {
        return create(font, x, y, width, name, WHOLE, value <= 0 ? "" : Integer.toString(value), changed);
    }

    public static NumberBox typed(Font font, int x, int y, int width, Component name, Editable.Kind kind, String value,
                                  Consumer<String> changed) {
        NumberBox box = new NumberBox(font, x, y, width, name);
        boolean signed = kind == Editable.Kind.SIGNED_WHOLE || kind == Editable.Kind.SIGNED_DECIMAL;
        box.setMaxLength(signed ? SIGNED_LONGEST : LONGEST);
        Pattern allowed = switch (kind) {
            case WHOLE -> WHOLE;
            case DECIMAL -> DECIMAL;
            case SIGNED_WHOLE -> SIGNED_WHOLE;
            case SIGNED_DECIMAL, TEXT -> SIGNED_DECIMAL;
        };
        box.setFilter(text -> allowed.matcher(text).matches());
        box.setValue(value);
        box.setResponder(changed);
        return box;
    }

    public static Double read(String text) {
        String clean = text.replace(",", POINT);
        return clean.isEmpty() || clean.equals(POINT) || clean.equals(MINUS) || clean.equals(MINUS + POINT)
                ? null : Double.valueOf(clean);
    }

    private static NumberBox create(Font font, int x, int y, int width, Component name, Pattern allowed, String value,
                                    DoubleConsumer changed) {
        NumberBox box = new NumberBox(font, x, y, width, name);
        box.setFilter(text -> allowed.matcher(text).matches());
        box.setValue(value);
        box.setResponder(text -> changed.accept(parse(text)));
        return box;
    }

    private static double parse(String text) {
        Double value = read(text);
        return value == null ? 0 : value;
    }
}
