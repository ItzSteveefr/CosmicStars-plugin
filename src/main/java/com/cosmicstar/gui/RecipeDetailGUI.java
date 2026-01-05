package com.cosmicstar.gui;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;

/**
 * GUI showing the crafting recipe for a specific Star.
 * Displays a visual crafting grid layout.
 */
public class RecipeDetailGUI {

    private static final String GUI_TITLE_PREFIX = ChatColor.DARK_PURPLE + "✦ Recipe: ";
    private static final int GUI_SIZE = 54; // 6 rows

    private final CosmicStarPlugin plugin;

    public RecipeDetailGUI(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Open the recipe detail GUI for a specific star.
     */
    public void open(Player player, StarType starType) {
        String title = GUI_TITLE_PREFIX + starType.getDisplayName() + ChatColor.DARK_PURPLE + " ✦";
        Inventory gui = Bukkit.createInventory(null, GUI_SIZE, title);

        // Fill with purple glass panes for aesthetic
        ItemStack purpleFiller = createFillerItem(Material.PURPLE_STAINED_GLASS_PANE);
        ItemStack blackFiller = createFillerItem(Material.BLACK_STAINED_GLASS_PANE);

        for (int i = 0; i < GUI_SIZE; i++) {
            gui.setItem(i, purpleFiller);
        }

        // Create crafting grid area (3x3) - slots 10-12, 19-21, 28-30
        // Surround with black glass for contrast
        int[] gridBorder = {0, 1, 2, 3, 4, 9, 13, 18, 22, 27, 31, 36, 37, 38, 39, 40};
        for (int slot : gridBorder) {
            gui.setItem(slot, blackFiller);
        }

        // Crafting grid slots
        int[] gridSlots = {10, 11, 12, 19, 20, 21, 28, 29, 30};

        // Load recipe from config
        ConfigurationSection recipeSection = plugin.getConfig()
            .getConfigurationSection("recipes." + starType.getConfigKey());

        if (recipeSection != null) {
            List<String> row1 = recipeSection.getStringList("row1");
            List<String> row2 = recipeSection.getStringList("row2");
            List<String> row3 = recipeSection.getStringList("row3");

            String[] ingredients = new String[9];
            for (int i = 0; i < 3; i++) {
                ingredients[i] = row1.size() > i ? row1.get(i) : "AIR";
                ingredients[i + 3] = row2.size() > i ? row2.get(i) : "AIR";
                ingredients[i + 6] = row3.size() > i ? row3.get(i) : "AIR";
            }

            // Place ingredients in grid
            for (int i = 0; i < 9; i++) {
                ItemStack ingredient = createIngredientItem(ingredients[i]);
                gui.setItem(gridSlots[i], ingredient);
            }
        }

        // Arrow indicator (slot 23)
        ItemStack arrow = new ItemStack(Material.ARROW);
        ItemMeta arrowMeta = arrow.getItemMeta();
        if (arrowMeta != null) {
            arrowMeta.setDisplayName(ChatColor.GREEN + "➜ Crafts Into");
            arrow.setItemMeta(arrowMeta);
        }
        gui.setItem(23, arrow);

        // Result star (slot 24)
        gui.setItem(24, StarItem.createStar(starType));

        // Star info (slot 25)
        gui.setItem(25, createStarInfoItem(starType));

        // Go Back button (slot 53 - bottom right)
        gui.setItem(53, createGoBackItem());

        // Also place go back in slot 45 (bottom left) for convenience
        gui.setItem(45, createGoBackItem());

        player.openInventory(gui);
    }

    /**
     * Create an ingredient display item.
     */
    private ItemStack createIngredientItem(String materialName) {
        if (materialName == null || materialName.isEmpty() || materialName.equalsIgnoreCase("AIR")) {
            // Empty slot - show as air/barrier
            ItemStack empty = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
            ItemMeta meta = empty.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.GRAY + "Empty Slot");
                empty.setItemMeta(meta);
            }
            return empty;
        }

        Material material = Material.matchMaterial(materialName);
        if (material == null) {
            // Unknown material
            ItemStack unknown = new ItemStack(Material.BARRIER);
            ItemMeta meta = unknown.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.RED + "Unknown: " + materialName);
                unknown.setItemMeta(meta);
            }
            return unknown;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            // Format name nicely
            String displayName = formatMaterialName(material);
            meta.setDisplayName(ChatColor.AQUA + displayName);
            meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Required ingredient"
            ));
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Format material name to readable form.
     */
    private String formatMaterialName(Material material) {
        String name = material.name().replace("_", " ");
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;

        for (char c : name.toLowerCase().toCharArray()) {
            if (c == ' ') {
                result.append(c);
                capitalizeNext = true;
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }

    /**
     * Create star info item showing abilities.
     */
    private ItemStack createStarInfoItem(StarType type) {
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta meta = info.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "✦ " + type.getDisplayName() + " Info");
            meta.setLore(type.getLore());
            info.setItemMeta(meta);
        }
        return info;
    }

    /**
     * Create the "Go Back" button.
     */
    private ItemStack createGoBackItem() {
        ItemStack back = new ItemStack(Material.RED_DYE);
        ItemMeta meta = back.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.RED + "◀ Go Back");
            meta.setLore(Arrays.asList(
                ChatColor.GRAY + "Return to star selection"
            ));
            back.setItemMeta(meta);
        }
        return back;
    }

    /**
     * Create decorative filler item.
     */
    private ItemStack createFillerItem(Material material) {
        ItemStack filler = new ItemStack(material);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            filler.setItemMeta(meta);
        }
        return filler;
    }

    /**
     * Check if an inventory title matches this GUI.
     */
    public static boolean isRecipeDetailGUI(String title) {
        return title.contains("Recipe:");
    }
}
