package net.pixeldreamstudios.difficultyplus.internal.zone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Optional;

public final class StructureLookup {
    private static final ThreadLocal<Memo> LAST = new ThreadLocal<>();

    private StructureLookup() {}

    private record Memo(WeakReference<ServerLevel> level, long time, Long2ObjectMap<List<StructureStart>> chunks) {}

    private static List<StructureStart> startsAt(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        long time = level.getGameTime();
        Memo memo = LAST.get();
        if (memo == null || memo.level().get() != level || memo.time() != time) {
            memo = new Memo(new WeakReference<>(level), time, new Long2ObjectOpenHashMap<>());
            LAST.set(memo);
        }
        List<StructureStart> starts = memo.chunks().get(chunk.toLong());
        if (starts == null) {
            starts = level.structureManager().startsForStructure(chunk, s -> true);
            memo.chunks().put(chunk.toLong(), starts);
        }
        return starts;
    }

    public static Optional<LocatedStructure> matchingAt(ServerLevel level, BlockPos pos, ResourceLocation matchedId) {
        if (matchedId == null) {
            return Optional.empty();
        }
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart start : startsAt(level, pos)) {
            if (!start.isValid()) {
                continue;
            }
            ResourceLocation id = registry.getKey(start.getStructure());
            if (id == null || !id.equals(matchedId)) {
                continue;
            }
            if (StructureContainment.contains(start, pos)) {
                return Optional.of(LocatedStructure.of(id, start));
            }
        }
        return Optional.empty();
    }

    public static Optional<LocatedStructure> enclosing(ServerLevel level, BlockPos pos) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart start : startsAt(level, pos)) {
            if (!StructureContainment.contains(start, pos)) {
                continue;
            }
            ResourceLocation id = registry.getKey(start.getStructure());
            if (id != null) {
                return Optional.of(LocatedStructure.of(id, start));
            }
        }
        return Optional.empty();
    }

    public static List<Holder<Structure>> everyAt(ServerLevel level, BlockPos pos) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return startsAt(level, pos).stream()
                .filter(start -> StructureContainment.contains(start, pos))
                .map(StructureStart::getStructure)
                .map(registry::wrapAsHolder)
                .toList();
    }

    public static void markUnsaved(ServerLevel level, StructureStart start) {
        ChunkPos chunk = start.getChunkPos();
        level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS).setUnsaved(true);
    }

    public static Optional<StructureStart> startAt(ServerLevel level, BlockPos pos) {
        for (StructureStart start : startsAt(level, pos)) {
            if (StructureContainment.contains(start, pos)) {
                return Optional.of(start);
            }
        }
        return Optional.empty();
    }
}
