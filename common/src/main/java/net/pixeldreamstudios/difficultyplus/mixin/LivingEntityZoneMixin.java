package net.pixeldreamstudios.difficultyplus.mixin;

import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.LivingEntity;
import net.pixeldreamstudios.difficultyplus.internal.level.ScaledZoneAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityZoneMixin implements ScaledZoneAccess {

    @Unique
    private static final String DIFFICULTYPLUS$ZONE = "difficultyplus_zone";
    @Unique
    private static final String DIFFICULTYPLUS$ZONE_LEVEL = "difficultyplus_zone_level";
    @Unique
    private static final String DIFFICULTYPLUS$ZONE_MATCH = "difficultyplus_zone_match";
    @Unique
    private static final String DIFFICULTYPLUS$SPAWN_PLACE = "difficultyplus_spawn_place";

    @Unique
    private String difficultyplus$zone;
    @Unique
    private int difficultyplus$zoneLevel = ScaledZoneAccess.NO_LEVEL;
    @Unique
    private String difficultyplus$zoneMatch;
    @Unique
    private GlobalPos difficultyplus$spawnPlace;

    @Override
    public String difficultyplus$scaledZone() {
        return difficultyplus$zone;
    }

    @Override
    public void difficultyplus$setScaledZone(String zone) {
        this.difficultyplus$zone = zone;
    }

    @Override
    public int difficultyplus$scaledZoneLevel() {
        return difficultyplus$zoneLevel;
    }

    @Override
    public void difficultyplus$setScaledZoneLevel(int level) {
        this.difficultyplus$zoneLevel = level;
    }

    @Override
    public String difficultyplus$scaledZoneMatch() {
        return difficultyplus$zoneMatch;
    }

    @Override
    public void difficultyplus$setScaledZoneMatch(String match) {
        this.difficultyplus$zoneMatch = match;
    }

    @Override
    public GlobalPos difficultyplus$spawnPlace() {
        return difficultyplus$spawnPlace;
    }

    @Override
    public void difficultyplus$setSpawnPlace(GlobalPos place) {
        this.difficultyplus$spawnPlace = place;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void difficultyplus$write(CompoundTag tag, CallbackInfo ci) {
        if (difficultyplus$zone == null) {
            return;
        }
        tag.putString(DIFFICULTYPLUS$ZONE, difficultyplus$zone);
        tag.putInt(DIFFICULTYPLUS$ZONE_LEVEL, difficultyplus$zoneLevel);
        if (difficultyplus$zoneMatch != null) {
            tag.putString(DIFFICULTYPLUS$ZONE_MATCH, difficultyplus$zoneMatch);
        }
        if (difficultyplus$spawnPlace != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, difficultyplus$spawnPlace).result()
                    .ifPresent(place -> tag.put(DIFFICULTYPLUS$SPAWN_PLACE, place));
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void difficultyplus$read(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains(DIFFICULTYPLUS$ZONE)) {
            return;
        }
        difficultyplus$zone = tag.getString(DIFFICULTYPLUS$ZONE);
        difficultyplus$zoneLevel = tag.contains(DIFFICULTYPLUS$ZONE_LEVEL)
                ? tag.getInt(DIFFICULTYPLUS$ZONE_LEVEL)
                : ScaledZoneAccess.NO_LEVEL;
        difficultyplus$zoneMatch = tag.contains(DIFFICULTYPLUS$ZONE_MATCH)
                ? tag.getString(DIFFICULTYPLUS$ZONE_MATCH)
                : null;
        difficultyplus$spawnPlace = tag.contains(DIFFICULTYPLUS$SPAWN_PLACE)
                ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(DIFFICULTYPLUS$SPAWN_PLACE)).result().orElse(null)
                : null;
    }
}
