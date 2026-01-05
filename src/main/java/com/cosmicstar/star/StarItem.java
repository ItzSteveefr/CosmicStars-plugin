package com.cosmicstar.star;

import com.cosmicstar.CosmicStarPlugin;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Utility class for creating and identifying Star items using PDC.
 */
public class StarItem {

    private static final String STAR_KEY = "cosmic_star_type";

    /**
     * Creates a new Star item of the specified type.
     */
    public static ItemStack createStar(StarType type) {
        ItemStack item = new ItemStack(type.getMaterial());
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            // Set display name with color
            meta.setDisplayName(type.getDisplayName());

            // Set lore
            meta.setLore(type.getLore());

            // Add enchant glow effect
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

            // Store star type in PDC
            NamespacedKey key = new NamespacedKey(CosmicStarPlugin.getInstance(), STAR_KEY);
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, type.name());

            item.setItemMeta(meta);
        }

        return item;
    }

    /**
     * Checks if an ItemStack is any type of Star.
     */
    public static boolean isStar(ItemStack item) {
        return getStarType(item) != null;
    }

    /**
     * Gets the StarType of an ItemStack, or null if not a Star.
     */
    public static StarType getStarType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }

        NamespacedKey key = new NamespacedKey(CosmicStarPlugin.getInstance(), STAR_KEY);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        if (!pdc.has(key, PersistentDataType.STRING)) {
            return null;
        }

        String typeName = pdc.get(key, PersistentDataType.STRING);
        return StarType.fromString(typeName);
    }

    /**
     * Checks if an ItemStack is a specific type of Star.
     */
    public static boolean isStarType(ItemStack item, StarType type) {
        StarType itemType = getStarType(item);
        return itemType != null && itemType == type;
    }

    /**
     * Check if player is holding a specific star type in either hand.
     * This is the primary method for off-hand support.
     */
    public static boolean isHoldingStarType(org.bukkit.entity.Player player, StarType type) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        return isStarType(mainHand, type) || isStarType(offHand, type);
    }

    /**
     * Check if player is holding any star in either hand.
     */
    public static boolean isHoldingAnyStar(org.bukkit.entity.Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        return isStar(mainHand) || isStar(offHand);
    }

    /**
     * Get the star type the player is holding in either hand.
     */
    public static StarType getHeldStarType(org.bukkit.entity.Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        StarType type = getStarType(mainHand);
        if (type != null) {
            return type;
        }
        return getStarType(player.getInventory().getItemInOffHand());
    }
}
