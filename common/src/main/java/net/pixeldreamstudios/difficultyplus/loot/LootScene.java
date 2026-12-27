package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.pixeldreamstudios.difficultyplus.api.DifficultyPlusAPI;
import net.pixeldreamstudios.difficultyplus.internal.DifficultyPlusInternals;
import net.pixeldreamstudios.difficultyplus.internal.zone.StructureLookup;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public final class LootScene {

    private final ServerLevel world;
    private final BlockPos pos;
    private final OptionalInt level;
    private List<Holder<Structure>> structures;

    private LootScene(ServerLevel world, BlockPos pos, OptionalInt level) {
        this.world = world;
        this.pos = pos;
        this.level = level;
    }

    public static Optional<LootScene> of(LootContext context) {
        ServerLevel world = context.getLevel();
        if (!world.getServer().isSameThread()) {
            return Optional.empty();
        }
        Entity entity = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        BlockPos pos = position(context, entity);
        if (pos == null) {
            return Optional.empty();
        }
        Optional<LivingEntity> mob = mobOf(entity);
        Optional<DifficultyPlusAPI.ScaledZone> spawned = mob.flatMap(DifficultyPlusAPI::scaledZoneOf);
        if (spawned.isPresent()) {
            OptionalInt level = OptionalInt.of(spawned.get().level());
            return Optional.of(mob.flatMap(living -> spawnScene(world, living, level))
                    .orElseGet(() -> new LootScene(world, pos, level)));
        }
        return Optional.of(new LootScene(world, pos, DifficultyPlusAPI.levelAt(world, pos)));
    }

    private static BlockPos position(LootContext context, Entity entity) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin != null) {
            return BlockPos.containing(origin);
        }
        return entity == null ? LootSpot.current() : entity.blockPosition();
    }

    private static Optional<LivingEntity> mobOf(Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity instanceof Player) {
            return Optional.empty();
        }
        return Optional.of(living);
    }

    private static Optional<LootScene> spawnScene(ServerLevel world, LivingEntity mob, OptionalInt level) {
        return DifficultyPlusInternals.spawnPlaceOf(mob).flatMap(place ->
                Optional.ofNullable(world.getServer().getLevel(place.dimension()))
                        .map(spawnWorld -> new LootScene(spawnWorld, place.pos(), level)));
    }

    public OptionalInt level() {
        return level;
    }

    public ResourceLocation dimension() {
        return world.dimension().location();
    }

    public List<Holder<Structure>> structures() {
        if (structures == null) {
            structures = StructureLookup.everyAt(world, pos);
        }
        return structures;
    }
}
