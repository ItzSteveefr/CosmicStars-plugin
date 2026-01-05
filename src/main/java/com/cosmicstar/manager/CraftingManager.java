package com.cosmicstar.manager;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ShapedRecipe;

import java.util.List;

/**
 * Manages crafting recipes for all star types.
 * Recipes are loaded from config.yml for easy customization.
 */
public class CraftingManager {

    private final CosmicStarPlugin plugin;

    public CraftingManager(CosmicStarPlugin plugin) {
        this.plugin = plugin;
        registerAllRecipes();
    }

    /**
     * Register crafting recipes for all enabled stars.
     */
    private void registerAllRecipes() {
        for (StarType type : StarType.values()) {
            if (plugin.getStarManager().isStarEnabled(type)) {
                registerStarRecipe(type);
            }
        }
    }

    /**
     * Register a crafting recipe for a specific star type.
     */
    private void registerStarRecipe(StarType type) {
        NamespacedKey key = new NamespacedKey(plugin, type.name().toLowerCase() + "_star");

        ShapedRecipe recipe = new ShapedRecipe(key, StarItem.createStar(type));
        recipe.shape("ABC", "DEF", "GHI");

        // Load recipe from config
        ConfigurationSection recipeSection = plugin.getConfig()
            .getConfigurationSection("recipes." + type.getConfigKey());

        if (recipeSection == null) {
            plugin.getLogger().warning("No recipe found for " + type.name() + " star, using default.");
            setDefaultRecipe(recipe, type);
        } else {
            try {
                List<String> row1 = recipeSection.getStringList("row1");
                List<String> row2 = recipeSection.getStringList("row2");
                List<String> row3 = recipeSection.getStringList("row3");

                setRecipeIngredients(recipe, row1, row2, row3);
            } catch (Exception e) {
                plugin.getLogger().warning("Invalid recipe config for " + type.name() + " star: " + e.getMessage());
                setDefaultRecipe(recipe, type);
            }
        }

        try {
            Bukkit.addRecipe(recipe);
            plugin.getLogger().info("Registered crafting recipe for " + type.getDisplayName());
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to register recipe for " + type.name() + ": " + e.getMessage());
        }
    }

    /**
     * Set recipe ingredients from config lists.
     */
    private void setRecipeIngredients(ShapedRecipe recipe, List<String> row1, List<String> row2, List<String> row3) {
        char[] chars = {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I'};
        String[] ingredients = new String[9];

        // Combine all rows
        for (int i = 0; i < 3; i++) {
            ingredients[i] = row1.size() > i ? row1.get(i) : "AIR";
            ingredients[i + 3] = row2.size() > i ? row2.get(i) : "AIR";
            ingredients[i + 6] = row3.size() > i ? row3.get(i) : "AIR";
        }

        // Set ingredients
        for (int i = 0; i < 9; i++) {
            String materialName = ingredients[i];
            if (materialName == null || materialName.isEmpty() || materialName.equalsIgnoreCase("AIR")) {
                continue; // Skip air/empty slots
            }

            Material material = Material.matchMaterial(materialName);
            if (material != null) {
                recipe.setIngredient(chars[i], material);
            } else {
                plugin.getLogger().warning("Unknown material in recipe: " + materialName);
            }
        }
    }

    /**
     * Set a default recipe if config is missing or invalid.
     */
    private void setDefaultRecipe(ShapedRecipe recipe, StarType type) {
        // Simple default: Nether Star surrounded by related materials
        switch (type) {
            case FIRE:
                recipe.setIngredient('A', Material.BLAZE_POWDER);
                recipe.setIngredient('B', Material.NETHER_STAR);
                recipe.setIngredient('C', Material.BLAZE_POWDER);
                recipe.setIngredient('D', Material.MAGMA_CREAM);
                recipe.setIngredient('E', Material.FIRE_CHARGE);
                recipe.setIngredient('F', Material.MAGMA_CREAM);
                recipe.setIngredient('G', Material.BLAZE_POWDER);
                recipe.setIngredient('H', Material.NETHERITE_INGOT);
                recipe.setIngredient('I', Material.BLAZE_POWDER);
                break;
            case NATURE:
                recipe.setIngredient('A', Material.OAK_LEAVES);
                recipe.setIngredient('B', Material.NETHER_STAR);
                recipe.setIngredient('C', Material.OAK_LEAVES);
                recipe.setIngredient('D', Material.GOLDEN_APPLE);
                recipe.setIngredient('E', Material.EMERALD_BLOCK);
                recipe.setIngredient('F', Material.GOLDEN_APPLE);
                recipe.setIngredient('G', Material.OAK_LEAVES);
                recipe.setIngredient('H', Material.MOSS_BLOCK);
                recipe.setIngredient('I', Material.OAK_LEAVES);
                break;
            case WIND:
                recipe.setIngredient('A', Material.FEATHER);
                recipe.setIngredient('B', Material.NETHER_STAR);
                recipe.setIngredient('C', Material.FEATHER);
                recipe.setIngredient('D', Material.PHANTOM_MEMBRANE);
                recipe.setIngredient('E', Material.ELYTRA);
                recipe.setIngredient('F', Material.PHANTOM_MEMBRANE);
                recipe.setIngredient('G', Material.FEATHER);
                recipe.setIngredient('H', Material.DIAMOND_BLOCK);
                recipe.setIngredient('I', Material.FEATHER);
                break;
            case WATER:
                recipe.setIngredient('A', Material.PRISMARINE_SHARD);
                recipe.setIngredient('B', Material.NETHER_STAR);
                recipe.setIngredient('C', Material.PRISMARINE_SHARD);
                recipe.setIngredient('D', Material.HEART_OF_THE_SEA);
                recipe.setIngredient('E', Material.CONDUIT);
                recipe.setIngredient('F', Material.HEART_OF_THE_SEA);
                recipe.setIngredient('G', Material.PRISMARINE_SHARD);
                recipe.setIngredient('H', Material.DIAMOND_BLOCK);
                recipe.setIngredient('I', Material.PRISMARINE_SHARD);
                break;
            case LIGHT:
                recipe.setIngredient('A', Material.GLOWSTONE_DUST);
                recipe.setIngredient('B', Material.NETHER_STAR);
                recipe.setIngredient('C', Material.GLOWSTONE_DUST);
                recipe.setIngredient('D', Material.SUNFLOWER);
                recipe.setIngredient('E', Material.END_CRYSTAL);
                recipe.setIngredient('F', Material.SUNFLOWER);
                recipe.setIngredient('G', Material.GLOWSTONE_DUST);
                recipe.setIngredient('H', Material.GOLD_BLOCK);
                recipe.setIngredient('I', Material.GLOWSTONE_DUST);
                break;
            case SHADOW:
                recipe.setIngredient('A', Material.COAL_BLOCK);
                recipe.setIngredient('B', Material.NETHER_STAR);
                recipe.setIngredient('C', Material.COAL_BLOCK);
                recipe.setIngredient('D', Material.WITHER_ROSE);
                recipe.setIngredient('E', Material.DRAGON_EGG);
                recipe.setIngredient('F', Material.WITHER_ROSE);
                recipe.setIngredient('G', Material.COAL_BLOCK);
                recipe.setIngredient('H', Material.OBSIDIAN);
                recipe.setIngredient('I', Material.COAL_BLOCK);
                break;
        }
    }

    /**
     * Unregister all star recipes (called on plugin disable).
     */
    public void unregisterAllRecipes() {
        for (StarType type : StarType.values()) {
            NamespacedKey key = new NamespacedKey(plugin, type.name().toLowerCase() + "_star");
            Bukkit.removeRecipe(key);
        }
    }
}
