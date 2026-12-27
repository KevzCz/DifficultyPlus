package net.pixeldreamstudios.difficultyplus.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipeSorting;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.client.loot.ClientLoot;

import java.util.List;

@EmiEntrypoint
public final class DifficultyPlusEmi implements EmiPlugin {

    public static final ResourceLocation CATEGORY_ID =
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "loot_rules");

    @Override
    public void register(EmiRegistry registry) {
        EmiStack icon = EmiStack.of(Items.TRIAL_KEY);
        EmiRecipeCategory category = new EmiRecipeCategory(CATEGORY_ID, icon, icon, EmiRecipeSorting.identifier());
        registry.addCategory(category);
        List<ClientLoot.ClientRule> rules = ClientLoot.rules();
        EmiRuleSync.shown(ClientLoot.sheets());
        rules.stream().filter(rule -> rule.rule().enabled())
                .forEach(rule -> registry.addRecipe(new LootRuleRecipe(category, rule.named())));
    }
}
