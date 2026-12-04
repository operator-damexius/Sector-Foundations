package data.scripts.api;

/**
 * Data holder for a Foundations Tech Foundry recipe.
 * Other mods can add recipes without editing TechDialog — see {@link FoundationsRecipeAPI}.
 *
 * <p>Usage from another mod:
 * <pre>
 * if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
 *     FoundationsRecipeAPI.addRecipe(new FoundationsRecipe(
 *         "my_item", "My Cool Item", "metals", 100, "heavy_machinery", 10));
 * }
 * </pre>
 */
public class FoundationsRecipe {
    public String itemId;
    public String name;
    public String tech = "Foundations Remnant";
    public String com1; public int amt1;
    public String com2; public int amt2;
    public String com3; public int amt3; // optional
    public int days = 0; // fabrication duration (token economy)
    /** Optional condition gate — if non-null, recipe only shows when test(market) returns true. */
    public FoundationsRecipeCondition condition;

    public FoundationsRecipe(String itemId, String name, String com1, int amt1, String com2, int amt2) {
        this(itemId, name, com1, amt1, com2, amt2, null, 0);
    }
    public FoundationsRecipe(String itemId, String name, String com1, int amt1, String com2, int amt2, String com3, int amt3) {
        this.itemId = itemId; this.name = name;
        this.com1 = com1; this.amt1 = amt1;
        this.com2 = com2; this.amt2 = amt2;
        this.com3 = com3; this.amt3 = amt3;
    }
}
