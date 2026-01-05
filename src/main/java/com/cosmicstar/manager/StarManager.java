package com.cosmicstar.manager;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages star ownership and enforces the one-star-per-player rule.
 */
public class StarManager {

    private final CosmicStarPlugin plugin;

    // Cache of which star type each player owns (for quick lookups)
    private final Map<UUID, StarType> playerStars = new HashMap<>();

    public StarManager(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Check if a player has any star in their inventory.
     */
    public boolean hasStar(Player player) {
        return findStarInInventory(player) != null;
    }

    /**
     * Get the star type a player currently owns, or null if none.
     */
    public StarType getPlayerStarType(Player player) {
        ItemStack star = findStarInInventory(player);
        return star != null ? StarItem.getStarType(star) : null;
    }

    /**
     * Find the star item in a player's inventory.
     * Returns null if no star is found.
     */
    public ItemStack findStarInInventory(Player player) {
        PlayerInventory inv = player.getInventory();

        // Check main inventory
        for (ItemStack item : inv.getContents()) {
            if (StarItem.isStar(item)) {
                return item;
            }
        }

        // Check offhand
        if (StarItem.isStar(inv.getItemInOffHand())) {
            return inv.getItemInOffHand();
        }

        return null;
    }

    /**
     * Count the number of stars in a player's inventory.
     */
    public int countStars(Player player) {
        int count = 0;
        PlayerInventory inv = player.getInventory();

        for (ItemStack item : inv.getContents()) {
            if (StarItem.isStar(item)) {
                count++;
            }
        }

        if (StarItem.isStar(inv.getItemInOffHand())) {
            count++;
        }

        return count;
    }

    /**
     * Check if player is currently holding a star (main or offhand).
     */
    public boolean isHoldingStar(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        return StarItem.isStar(mainHand) || StarItem.isStar(offHand);
    }

    /**
     * Check if player is holding a specific star type in main hand.
     */
    public boolean isHoldingStarType(Player player, StarType type) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        return StarItem.isStarType(mainHand, type);
    }

    /**
     * Get the star the player is currently holding in main hand, or null.
     */
    public StarType getHeldStarType(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        return StarItem.getStarType(mainHand);
    }

    /**
     * Check if a star type is enabled in config.
     */
    public boolean isStarEnabled(StarType type) {
        return plugin.getConfig().getBoolean("stars." + type.getConfigKey() + ".enabled", true);
    }

    /**
     * Update cached star ownership for a player.
     */
    public void updateStarCache(Player player) {
        StarType type = getPlayerStarType(player);
        if (type != null) {
            playerStars.put(player.getUniqueId(), type);
        } else {
            playerStars.remove(player.getUniqueId());
        }
    }

    /**
     * Clear cached star ownership for a player.
     */
    public void clearStarCache(UUID playerId) {
        playerStars.remove(playerId);
    }

    /**
     * Get cached star type for a player (faster than scanning inventory).
     * Note: May be stale, use getPlayerStarType for accurate results.
     */
    public StarType getCachedStarType(UUID playerId) {
        return playerStars.get(playerId);
    }
}
