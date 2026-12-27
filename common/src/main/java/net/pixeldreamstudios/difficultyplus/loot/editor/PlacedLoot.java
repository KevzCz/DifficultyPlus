package net.pixeldreamstudios.difficultyplus.loot.editor;

import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.pixeldreamstudios.difficultyplus.internal.structure.LootOriginAccess;
import net.pixeldreamstudios.difficultyplus.internal.structure.StructureTargeting;

import java.util.List;

public final class PlacedLoot {

    private static final double REACH = 8.0;

    private PlacedLoot() {}

    public static List<FoundTable> inside(ServerLevel level, StructureStart start) {
        LootFinder finder = new LootFinder(level.getServer());
        BoundingBox box = start.getBoundingBox();
        int lastX = SectionPos.blockToSectionCoord(box.maxX());
        int lastZ = SectionPos.blockToSectionCoord(box.maxZ());
        for (int x = SectionPos.blockToSectionCoord(box.minX()); x <= lastX; x++) {
            for (int z = SectionPos.blockToSectionCoord(box.minZ()); z <= lastZ; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream()
                            .filter(entity -> StructureTargeting.nearPiece(start, entity.getBlockPos(), 0))
                            .forEach(entity -> look(finder, level, entity));
                }
            }
        }
        level.getEntitiesOfClass(Mob.class, StructureTargeting.aabbOf(box),
                        mob -> StructureTargeting.nearPiece(start, mob.blockPosition(), 0))
                .forEach(mob -> finder.mob(mob.getType()));
        return finder.found();
    }

    public static List<FoundTable> lookedAt(ServerPlayer player) {
        LootFinder finder = new LootFinder(player.server);
        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockEntity entity = player.serverLevel().getBlockEntity(block.getBlockPos());
            if (entity != null) {
                look(finder, player.serverLevel(), entity);
            }
        }
        return finder.found();
    }

    private static void look(LootFinder finder, ServerLevel level, BlockEntity entity) {
        if (entity instanceof LootOriginAccess origin) {
            ResourceKey<LootTable> table = origin.difficultyplus$originalLootTable();
            if (table != null) {
                finder.add(table.location(), FoundIn.PLACED);
            }
        }
        finder.nbt(entity.saveWithFullMetadata(level.registryAccess()), FoundIn.PLACED, LootFinder.NOTHING_ELSE);
    }
}
