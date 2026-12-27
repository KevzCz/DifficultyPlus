package net.pixeldreamstudios.difficultyplus.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.Optional;

public record StructureContext(ServerLevel level,
                               StructureKey key,
                               BlockPos origin,
                               String difficulty,
                               int configured,
                               int min,
                               int max,
                               Optional<StructureStart> start) {

    public boolean isRanged() {
        return max > min;
    }

    public ResourceLocation structureId() {
        return key.structureId();
    }
}
