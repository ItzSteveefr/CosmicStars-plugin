package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.gui.RecipeDetailGUI;
import com.cosmicstar.gui.StarRecipesGUI;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Handles all GUI click events for the Star Recipes system.
 * Prevents item stealing and processes navigation.
 */
public class GUIListener implements Listener {

    private final CosmicStarPlugin plugin;

    public GUIListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        String title = event.getView().getTitle();

        // Handle Star Recipes Main GUI
        if (StarRecipesGUI.isStarRecipesGUI(title)) {
            event.setCancelled(true); // Prevent all item movement

            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType() == Material.AIR) {
                return;
            }

            // Check if clicked on a star item
            for (StarType type : StarType.values()) {
                if (clicked.getType() == type.getMaterial() && 
                    clicked.getType() != Material.NETHER_STAR) { // Exclude info item
                    
                    // Open recipe detail GUI
                    plugin.getRecipeDetailGUI().open(player, type);
                    return;
                }
            }
            return;
        }

        // Handle Recipe Detail GUI
        if (RecipeDetailGUI.isRecipeDetailGUI(title)) {
            event.setCancelled(true); // Prevent all item movement

            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType() == Material.AIR) {
                return;
            }

            // Check for "Go Back" button (Red Dye)
            if (clicked.getType() == Material.RED_DYE) {
                plugin.getStarRecipesGUI().open(player);
                return;
            }
        }
    }

    /**
     * Prevent dragging items in GUIs.
     */
    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        String title = event.getView().getTitle();

        if (StarRecipesGUI.isStarRecipesGUI(title) || 
            RecipeDetailGUI.isRecipeDetailGUI(title)) {
            event.setCancelled(true);
        }
    }
}
