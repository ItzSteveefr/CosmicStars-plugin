package com.cosmicstar.gui;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/**
 * Main GUI displaying all available Stars.
 * Players can click a Star to view its crafting recipe.
 */
public class StarRecipesGUI {

    private static final String GUI_TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.LIGHT_PURPLE + "Cosmic Stars" + ChatColor.DARK_PURPLE + " ✦";
    private static final int GUI_SIZE = 45; // 5 rows

    private final CosmicStarPlugin plugin;

    public StarRecipesGUI(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Open the main star selection GUI for a player.
     */
    public void open(Player player) {
        Inventory gui = Bukkit.createInventory(null, GUI_SIZE, GUI_TITLE);

        // Fill with decorative glass panes
        ItemStack filler = createFillerItem();
        for (int i = 0; i < GUI_SIZE; i++) {
            gui.setItem(i, filler);
        }

        // Place stars in aesthetic layout (middle row)
        // Row 2: slots 10-16 (we'll use 10, 12, 14, 16 for spacing)
        // Row 3: slots 19-25

        // Fire Star - Slot 11
        gui.setItem(11, createStarDisplayItem(StarType.FIRE));

        // Nature Star - Slot 13
        gui.setItem(13, createStarDisplayItem(StarType.NATURE));

        // Wind Star - Slot 15
        gui.setItem(15, createStarDisplayItem(StarType.WIND));

        // Water Star - Slot 29
        gui.setItem(29, createStarDisplayItem(StarType.WATER));

        // Light Star - Slot 31
        gui.setItem(31, createStarDisplayItem(StarType.LIGHT));

        // Shadow Star - Slot 33
        gui.setItem(33, createStarDisplayItem(StarType.SHADOW));

        // Info item in center
        gui.setItem(22, createInfoItem());

        player.openInventory(gui);
    }

    /**
     * Create a display item for a star (not the actual star, for selection).
     */
    private ItemStack createStarDisplayItem(StarType type) {
        ItemStack item = new ItemStack(type.getMaterial());
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(type.getDisplayName());
            meta.setLore(Arrays.asList(
                "",
                ChatColor.GRAY + getStarTheme(type),
                "",
                ChatColor.YELLOW + "▶ Click to view recipe"
            ));
            item.setItemMeta(meta);
        }

        return item;
    }

    /**
     * Get a brief theme description for each star.
     */
    private String getStarTheme(StarType type) {
        return switch (type) {
            case FIRE -> "Harness flames and Nether power";
            case NATURE -> "Channel life and vitality";
            case WIND -> "Command the skies freely";
            case WATER -> "Master the ocean depths";
            case LIGHT -> "Wield radiant energy";
            case SHADOW -> "Embrace darkness and summon allies";
        };
    }

    /**
     * Create decorative filler item.
     */
    private ItemStack createFillerItem() {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            filler.setItemMeta(meta);
        }
        return filler;
    }

    /**
     * Create info item for center of GUI.
     */
    private ItemStack createInfoItem() {
        ItemStack info = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = info.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "✦ Star Recipes ✦");
            meta.setLore(Arrays.asList(
                "",
                ChatColor.GRAY + "Click any star to view",
                ChatColor.GRAY + "its crafting recipe.",
                "",
                ChatColor.RED + "⚠ " + ChatColor.YELLOW + "You may only possess",
                ChatColor.YELLOW + "ONE Star at a time!"
            ));
            info.setItemMeta(meta);
        }
        return info;
    }

    /**
     * Check if an inventory title matches this GUI.
     */
    public static boolean isStarRecipesGUI(String title) {
        return title.contains("Cosmic Stars");
    }
}
