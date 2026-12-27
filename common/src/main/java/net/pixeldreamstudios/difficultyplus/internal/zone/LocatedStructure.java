package net.pixeldreamstudios.difficultyplus.internal.zone;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.pixeldreamstudios.difficultyplus.api.StructureKey;

public record LocatedStructure(StructureKey key, StructureStart start) {

    public static LocatedStructure of(ResourceLocation id, StructureStart start) {
        return new LocatedStructure(StructureKey.of(id, start.getBoundingBox().getCenter()), start);
    }
}
