package data.scripts.api;

import com.fs.starfarer.api.campaign.econ.MarketAPI;

/**
 * Condition gate for Foundations Tech Foundry recipes.
 * Other mods can implement this to restrict crafting based on colony state,
 * faction commission, player skills, or any other criteria.
 *
 * <p>Usage from another mod:
 * <pre>
 * public class MyRecipeCondition implements FoundationsRecipeCondition {
 *     public boolean test(MarketAPI market) {
 *         // Only allow crafting if player is commissioned with Hegemony
 *         return market != null
 *             && market.isPlayerOwned()
 *             && Global.getSector().getPlayerFaction().getId().equals("hegemony");
 *     }
 * }
 * FoundationsRecipe r = new FoundationsRecipe("my_item", "My Item", "metals", 100, null, 0);
 * r.condition = new MyRecipeCondition();
 * FoundationsRecipeAPI.addRecipe(r);
 * </pre>
 */
public interface FoundationsRecipeCondition {
    /** Return true if this recipe should be available for crafting on the given market. */
    boolean test(MarketAPI market);
}
