package net.pixeldreamstudios.difficultyplus.compat.emi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.client.loot.LootText;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.Replacement;
import net.pixeldreamstudios.difficultyplus.loot.ReplacementType;
import net.pixeldreamstudios.difficultyplus.loot.RuleAction;
import net.pixeldreamstudios.difficultyplus.loot.RuleOutcome;

import java.util.ArrayList;
import java.util.List;

public final class LootRuleRecipe extends BasicEmiRecipe {

    private static final int WIDTH = 162;
    private static final int SLOT = 18;
    private static final int PER_ROW = WIDTH / SLOT;
    private static final int LINE = 10;
    private static final int GAP = 3;
    private static final int TEXT = 0xFF404040;
    private static final int MUTED = 0xFF6A6A6A;
    private static final String PATH = "/loot_rules/";
    private static final String FOLDER = "/";

    private final List<TextPart> texts = new ArrayList<>();
    private final List<SlotPart> slots = new ArrayList<>();
    private int y;

    private record TextPart(FormattedCharSequence text, int y, int colour) {}

    private record SlotPart(EmiIngredient ingredient, int x, int y, List<Component> tooltip, boolean output) {}

    public LootRuleRecipe(EmiRecipeCategory category, NamedRule named) {
        super(category, ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID,
                PATH + named.id().getNamespace() + FOLDER + named.id().getPath()), WIDTH, 0);
        LootRule rule = named.rule();
        Font font = Minecraft.getInstance().font;
        text(font, LootText.items(rule), TEXT);
        gated(font, rule);
        text(font, LootText.limits(rule), TEXT);
        if (!rule.lootTables().isEmpty() || !rule.structures().isEmpty() || !rule.dimensions().isEmpty()) {
            text(font, LootText.t("emi.where", LootText.places(rule)), MUTED);
        }
        rule.always().ifPresent(always -> outcome(font, LootText.t("emi.always"), always));
        if (rule.hasMinimum()) {
            outcome(font, LootText.t("emi.below", rule.minLevel()), rule.below());
        }
        if (rule.hasMaximum()) {
            outcome(font, LootText.t("emi.above", rule.maxLevel()), rule.above());
        }
        if (!rule.odds().isEmpty()) {
            text(font, LootText.t("effect.odds", LootText.odds(rule.odds())), TEXT);
        }
        height = y;
    }

    private void text(Font font, Component text, int colour) {
        for (FormattedCharSequence line : font.split(text, WIDTH)) {
            texts.add(new TextPart(line, y, colour));
            y += LINE;
        }
    }

    private void slotRow(List<EmiIngredient> ingredients, List<List<Component>> tooltips, boolean output) {
        for (int index = 0; index < ingredients.size(); index++) {
            slots.add(new SlotPart(ingredients.get(index), (index % PER_ROW) * SLOT, y + (index / PER_ROW) * SLOT,
                    tooltips.get(index), output));
        }
        if (!ingredients.isEmpty()) {
            y += ((ingredients.size() - 1) / PER_ROW + 1) * SLOT + GAP;
        }
    }

    private void gated(Font font, LootRule rule) {
        List<EmiIngredient> shown = new ArrayList<>();
        List<Component> other = new ArrayList<>();
        for (String pattern : rule.items()) {
            EmiIngredient ingredient = ingredient(pattern);
            if (ingredient == null) {
                other.add(LootText.itemName(pattern));
            } else {
                shown.add(ingredient);
                ingredient.getEmiStacks().forEach(outputs::add);
            }
        }
        slotRow(shown, shown.stream().<List<Component>>map(ingredient -> List.of()).toList(), true);
        other.forEach(name -> text(font, LootText.t("emi.also", name), MUTED));
    }

    private static EmiIngredient ingredient(String pattern) {
        if (pattern.startsWith(Patterns.TAG)) {
            ResourceLocation tag = ResourceLocation.tryParse(pattern.substring(Patterns.TAG.length()));
            return tag == null ? null : EmiIngredient.of(TagKey.create(Registries.ITEM, tag));
        }
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        return id != null && BuiltInRegistries.ITEM.containsKey(id) ? EmiStack.of(BuiltInRegistries.ITEM.get(id)) : null;
    }

    private void outcome(Font font, Component heading, RuleOutcome outcome) {
        text(font, heading, TEXT);
        if (outcome.action() != RuleAction.REPLACE || outcome.with().isEmpty()) {
            text(font, LootText.outcome(outcome), MUTED);
            return;
        }
        if (outcome.chance() < RuleOutcome.ALWAYS) {
            text(font, LootText.t("outcome.sometimes", LootText.chance(outcome.chance()), Component.empty()), MUTED);
        }
        text(font, LootText.t(outcome.all() ? "emi.give_all" : "emi.give_one"), MUTED);
        int total = outcome.with().stream().mapToInt(Replacement::weight).sum();
        List<EmiIngredient> given = new ArrayList<>();
        List<List<Component>> tooltips = new ArrayList<>();
        for (Replacement replacement : outcome.with()) {
            given.add(replacementIngredient(replacement));
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(LootText.replacementName(replacement));
            if (!outcome.all()) {
                tooltip.add(LootText.t("emi.weight", replacement.weight(), LootText.chance(replacement.weight() / (float) total)));
            }
            tooltips.add(tooltip);
        }
        slotRow(given, tooltips, false);
    }

    private static EmiIngredient replacementIngredient(Replacement replacement) {
        if (replacement.type() == ReplacementType.TAG) {
            return EmiIngredient.of(TagKey.create(Registries.ITEM, replacement.id()));
        }
        if (replacement.type() == ReplacementType.LOOT_TABLE || !BuiltInRegistries.ITEM.containsKey(replacement.id())) {
            return EmiStack.of(Items.CHEST);
        }
        EmiStack stack = EmiStack.of(BuiltInRegistries.ITEM.get(replacement.id()));
        return replacement.counted() ? stack.copy().setAmount(Math.max(1, replacement.minCount())) : stack;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        texts.forEach(part -> widgets.addText(part.text(), 0, part.y(), part.colour(), false));
        for (SlotPart part : slots) {
            SlotWidget slot = widgets.addSlot(part.ingredient(), part.x(), part.y());
            if (part.output()) {
                slot.recipeContext(this);
            }
            part.tooltip().forEach(slot::appendTooltip);
        }
    }
}
