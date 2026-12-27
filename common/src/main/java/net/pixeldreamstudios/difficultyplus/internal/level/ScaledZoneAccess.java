package net.pixeldreamstudios.difficultyplus.internal.level;

import net.minecraft.core.GlobalPos;

public interface ScaledZoneAccess {
    int NO_LEVEL = Integer.MIN_VALUE;

    String difficultyplus$scaledZone();

    void difficultyplus$setScaledZone(String zone);

    int difficultyplus$scaledZoneLevel();

    void difficultyplus$setScaledZoneLevel(int level);

    String difficultyplus$scaledZoneMatch();

    void difficultyplus$setScaledZoneMatch(String match);

    GlobalPos difficultyplus$spawnPlace();

    void difficultyplus$setSpawnPlace(GlobalPos place);
}
