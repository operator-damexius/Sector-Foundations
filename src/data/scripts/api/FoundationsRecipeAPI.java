package data.scripts.api;

import java.util.ArrayList;
import java.util.List;

/**
 * EASY API for Sector Foundations - Recipe System
 * Other mods (and you) can add recipes without editing TechDialog.java
 *
 * Usage from any mod:
 *   if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
 *       FoundationsRecipeAPI.addRecipe(new FoundationsRecipe("my_item", "My Cool Item", "metals", 100, "heavy_machinery", 10));
 *   }
 */
public class FoundationsRecipeAPI {

    private static final List<FoundationsRecipe> BUILTIN_RECIPES = new ArrayList<>();
    private static final List<FoundationsRecipe> CUSTOM_RECIPES = new ArrayList<>();

    /** Call this to add a new craftable item to Foundations Tech Foundry */
    public static void addRecipe(FoundationsRecipe recipe) {
        if (recipe != null) CUSTOM_RECIPES.add(recipe);
    }

    /** Luna toggle that gates a built-in recipe, or null when the recipe cannot be disabled. */
    private static String toggleKey(String itemId) {
        if ("foundations_biospores".equals(itemId)) return "foundations_enable_crafting";
        if ("foundations_plasma_core".equals(itemId)) return "foundations_enable_crafting_plasma";
        if ("foundations_quantum_router".equals(itemId)) return "foundations_enable_crafting_router";
        if ("foundations_matter_converter".equals(itemId)) return "foundations_enable_crafting_converter";
        if ("foundations_genesis_core".equals(itemId)) return "foundations_enable_crafting_genesis";
        if ("foundations_bastion_core".equals(itemId)) return "foundations_enable_crafting_bastion";
        if ("foundations_forge_matrix".equals(itemId)) return "foundations_enable_crafting_forge_matrix";
        if ("foundations_overload_core".equals(itemId)) return "foundations_enable_crafting_overload";
        return null;
    }

    private static boolean isEnabled(String itemId) {
        String key = toggleKey(itemId);
        if (key == null) return true;
        Boolean v = data.scripts.util.LunaCache.getBoolean(data.scripts.SectorFoundationsPlugin.MOD_ID, key);
        return v == null || v;
    }

    /** Get all recipes (built-in, minus any disabled in LunaLib, + added via API) */
    public static List<FoundationsRecipe> getRecipes() {
        java.util.List<FoundationsRecipe> out = new ArrayList<>();
        for (FoundationsRecipe r : BUILTIN_RECIPES) {
            if (r != null && isEnabled(r.itemId)) out.add(r);
        }
        out.addAll(CUSTOM_RECIPES);
        return out;
    }

    private static int i(String id, int def) {
        Integer v = data.scripts.util.LunaCache.getInt(data.scripts.SectorFoundationsPlugin.MOD_ID, id);
        return v != null ? v : def;
    }
    /** Internal - clears and loads defaults. Called by SectorFoundationsPlugin onApplicationLoad */
    public static void initDefaults() {
        BUILTIN_RECIPES.clear();
        data.scripts.util.LunaCache.clear();
        // Token economy: single foundations_token + duration scaled by colony size output
        FoundationsRecipe r;
        r = new FoundationsRecipe("foundations_biospores", "Agrodome Biospores", "foundations_token", i("foundations_token_cost_biospores",500), null, 0); r.days = i("foundations_token_days_biospores",2); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_plasma_core", "Plasma Forge Core", "foundations_token", i("foundations_token_cost_plasma",500), null, 0); r.days = i("foundations_token_days_plasma",3); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_quantum_router", "Quantum Entanglement Router", "foundations_token", i("foundations_token_cost_router",500), null, 0); r.days = i("foundations_token_days_router",5); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_matter_converter", "Matter-Energy Converter", "foundations_token", i("foundations_token_cost_converter",500), null, 0); r.days = i("foundations_token_days_converter",5); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_genesis_core", "Genesis Core", "foundations_token", i("foundations_token_cost_genesis",500), null, 0); r.days = i("foundations_token_days_genesis",7); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_bastion_core", "Bastion Core", "foundations_token", i("foundations_token_cost_bastion",500), null, 0); r.days = i("foundations_token_days_bastion",10); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_forge_matrix", "Forge Matrix", "foundations_token", i("foundations_token_cost_forge_matrix",500), null, 0); r.days = i("foundations_token_days_forge_matrix",12); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
        r = new FoundationsRecipe("foundations_overload_core", "Overload Core", "foundations_token", i("foundations_token_cost_overload",1000), "metals", 500); r.days = i("foundations_token_days_overload",3); r.tech="Foundations Remnant"; BUILTIN_RECIPES.add(r);
    }
    /** Rebuild recipes from current LunaSettings - call after Luna changes without restart */
    public static void reloadFromLuna() { initDefaults(); }

    public static void clear() { BUILTIN_RECIPES.clear(); CUSTOM_RECIPES.clear(); }
}
