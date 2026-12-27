package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum RuleAction implements StringRepresentable {
    REMOVE("remove"),
    REPLACE("replace"),
    REROLL("reroll"),
    KEEP("keep");

    public static final Codec<RuleAction> CODEC = StringRepresentable.fromEnum(RuleAction::values);

    private final String id;

    RuleAction(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
