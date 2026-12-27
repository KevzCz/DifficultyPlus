package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;

import java.util.List;
import java.util.function.Function;

public final class CompactList {
    private CompactList() {}

    public static <T> Codec<List<T>> of(Codec<T> codec) {
        return Codec.either(codec.listOf(), codec).xmap(
                either -> either.map(Function.identity(), List::of),
                list -> list.size() == 1 ? Either.right(list.getFirst()) : Either.left(list));
    }
}
