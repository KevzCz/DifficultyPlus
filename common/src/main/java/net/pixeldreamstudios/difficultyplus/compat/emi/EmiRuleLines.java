package net.pixeldreamstudios.difficultyplus.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.pixeldreamstudios.difficultyplus.client.loot.ClientLoot;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.loot.LootText;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class EmiRuleLines {

    private static final String EMI_LOOT = "emi_loot";
    private static final String FOLDER = "/";
    private static final int ID_PARTS = 3;
    private static final int MARK = 4;

    private static final Map<ResourceLocation, Map<Item, List<ClientLoot.ClientRule>>> CACHE = new ConcurrentHashMap<>();
    private static volatile int cachedRevision = -1;

    private EmiRuleLines() {}

    public static ResourceLocation tableOf(EmiRecipe recipe) {
        if (recipe == null || recipe.getId() == null || !EMI_LOOT.equals(recipe.getId().getNamespace())) {
            return null;
        }
        String[] parts = recipe.getId().getPath().substring(1).split(FOLDER, ID_PARTS);
        return parts.length < ID_PARTS ? null : ResourceLocation.tryBuild(parts[1], parts[2]);
    }

    private static List<ClientLoot.ClientRule> rules(EmiRecipe recipe, EmiIngredient ingredient) {
        ResourceLocation table = tableOf(recipe);
        if (table == null || ingredient == null || ingredient.isEmpty()) {
            return List.of();
        }
        if (cachedRevision != ClientLoot.revision()) {
            cachedRevision = ClientLoot.revision();
            CACHE.clear();
        }
        for (EmiStack stack : ingredient.getEmiStacks()) {
            ItemStack item = stack.getItemStack();
            if (!item.isEmpty()) {
                List<ClientLoot.ClientRule> found = CACHE.computeIfAbsent(table, key -> new ConcurrentHashMap<>())
                        .computeIfAbsent(item.getItem(), key -> ClientLoot.rulesFor(table, key));
                if (!found.isEmpty()) {
                    return found;
                }
            }
        }
        return List.of();
    }

    public static boolean ruled(EmiRecipe recipe, EmiIngredient ingredient) {
        return !rules(recipe, ingredient).isEmpty();
    }

    public static List<ClientTooltipComponent> tooltip(EmiRecipe recipe, EmiIngredient ingredient) {
        List<ClientLoot.ClientRule> rules = rules(recipe, ingredient);
        List<ClientTooltipComponent> lines = new ArrayList<>();
        for (ClientLoot.ClientRule rule : rules) {
            line(lines, LootText.t("emi.header").withStyle(ChatFormatting.GOLD));
            LootRule body = rule.rule();
            LootText.effects(body).forEach(effect -> line(lines, effect.copy().withStyle(ChatFormatting.GRAY)));
            if (!body.structures().isEmpty() || !body.dimensions().isEmpty()) {
                line(lines, LootText.t("emi.where", LootText.places(body)).withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    private static void line(List<ClientTooltipComponent> lines, Component text) {
        lines.add(ClientTooltipComponent.create(text.getVisualOrderText()));
    }

    public static void mark(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 1, y + 1, x + 1 + MARK, y + 2, EditorStyle.WARN);
        graphics.fill(x + 1, y + 2, x + 2, y + 1 + MARK, EditorStyle.WARN);
    }
}
