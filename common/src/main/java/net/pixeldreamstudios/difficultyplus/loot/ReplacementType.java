package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum ReplacementType implements StringRepresentable {
    ITEM("item"),
    TAG("tag"),
    LOOT_TABLE("loot_table");

    public static final Codec<ReplacementType> CODEC = StringRepresentable.fromEnum(ReplacementType::values);

    private final String id;

    ReplacementType(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
