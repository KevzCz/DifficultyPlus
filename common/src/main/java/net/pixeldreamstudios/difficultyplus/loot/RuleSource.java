package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum RuleSource implements StringRepresentable {
    DATAPACK("datapack"),
    EDITOR("editor"),
    OVERRIDE("override");

    public static final Codec<RuleSource> CODEC = StringRepresentable.fromEnum(RuleSource::values);

    private final String id;

    RuleSource(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
