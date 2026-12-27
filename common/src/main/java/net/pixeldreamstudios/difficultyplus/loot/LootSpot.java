package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.core.BlockPos;

public final class LootSpot {

    private static final ThreadLocal<BlockPos> CURRENT = new ThreadLocal<>();

    private LootSpot() {}

    public static BlockPos current() {
        return CURRENT.get();
    }

    public static void during(BlockPos pos, Runnable roll) {
        BlockPos previous = CURRENT.get();
        CURRENT.set(pos);
        try {
            roll.run();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }
}
