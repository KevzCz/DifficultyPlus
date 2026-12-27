package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public record Action(Supplier<Component> label, Runnable run, FlatButton.Kind kind, Side side, BooleanSupplier enabled) {

    private static final BooleanSupplier ALWAYS = () -> true;

    public enum Side {
        START,
        END
    }

    public static Action of(Component label, Runnable run) {
        return new Action(() -> label, run, FlatButton.Kind.NORMAL, Side.END, ALWAYS);
    }

    public static Action of(Supplier<Component> label, Runnable run) {
        return new Action(label, run, FlatButton.Kind.NORMAL, Side.END, ALWAYS);
    }

    public Action primary() {
        return new Action(label, run, FlatButton.Kind.PRIMARY, side, enabled);
    }

    public Action quiet() {
        return new Action(label, run, FlatButton.Kind.QUIET, side, enabled);
    }

    public Action danger() {
        return new Action(label, run, FlatButton.Kind.DANGER, side, enabled);
    }

    public Action start() {
        return new Action(label, run, kind, Side.START, enabled);
    }

    public Action when(BooleanSupplier test) {
        return new Action(label, run, kind, side, test);
    }
}
