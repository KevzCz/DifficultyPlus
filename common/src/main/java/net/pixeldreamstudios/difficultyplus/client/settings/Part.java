package net.pixeldreamstudios.difficultyplus.client.settings;

import java.util.function.Consumer;
import java.util.function.Supplier;

final class Part<T> {

    private final T value;
    private final Consumer<T> attach;

    private Part(T value, Consumer<T> attach) {
        this.value = value;
        this.attach = attach;
    }

    static <T> Part<T> of(T current, Supplier<T> fresh, Consumer<T> attach) {
        return current == null ? new Part<>(fresh.get(), attach) : new Part<>(current, ignored -> {});
    }

    T read() {
        return value;
    }

    T write() {
        attach.accept(value);
        return value;
    }
}
