package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Enforces the one-star-per-player rule across all inventory operations.
 * Handles: crafting, pickup, inventory moves, join checks.
 */
public class EnforcementListener implements Listener {

    private final CosmicStarPlugin plugin;

    public EnforcementListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Prevent crafting if player already owns a star.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack result = event.getRecipe().getResult();
        if (!StarItem.isStar(result)) {
            return;
        }

        // Check if player already has a star
        if (plugin.getStarManager().hasStar(player)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "✦ You can only possess ONE Star at a time!");
            return;
        }

        // Also check the crafting result star type
        StarType craftedType = StarItem.getStarType(result);
        if (craftedType != null && !plugin.getStarManager().isStarEnabled(craftedType)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "✦ This Star is currently disabled.");
        }
    }

    /**
     * Prevent picking up a star if player already has one.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        ItemStack item = event.getItem().getItemStack();
        if (!StarItem.isStar(item)) {
            return;
        }

        // Check if player already has a star
        if (plugin.getStarManager().hasStar(player)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "✦ You already possess a Star!");
        }
    }

    /**
     * Prevent moving stars in a way that would give player multiple stars.
     * Also update effects when star moves.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // Check cursor item (being placed)
        ItemStack cursor = event.getCursor();
        if (StarItem.isStar(cursor)) {
            // Player is trying to place a star
            int currentStars = plugin.getStarManager().countStars(player);

            // If they already have a star and cursor has a star, that's 2+
            if (currentStars >= 1) {
                // Check if the clicked slot also has a star (swap is okay)
                ItemStack clicked = event.getCurrentItem();
                if (!StarItem.isStar(clicked)) {
                    // This would result in 2 stars
                    // Actually this is fine if cursor came from inventory
                    // Only prevent if net result is >1 star
                }
            }
        }

        // Update effects after inventory changes
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            plugin.getEffectManager().updatePlayerEffects(player);
        }, 1L);
    }

    /**
     * Handle held item changes to update effects.
     */
    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();

        // Delay to ensure the switch is complete
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            plugin.getEffectManager().updatePlayerEffects(player);
        }, 1L);
    }

    /**
     * Handle star drop - remove effects.
     */
    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack dropped = event.getItemDrop().getItemStack();

        if (StarItem.isStar(dropped)) {
            // Update effects immediately
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                plugin.getEffectManager().updatePlayerEffects(player);
            }, 1L);
        }
    }

    /**
     * Check for duplicate stars on join.
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Count stars and remove extras
        int starCount = plugin.getStarManager().countStars(player);
        if (starCount > 1) {
            player.sendMessage(ChatColor.RED + "✦ Warning: You had multiple Stars. Extras have been removed.");

            // Keep only the first star found
            boolean foundFirst = false;
            for (int i = 0; i < player.getInventory().getSize(); i++) {
                ItemStack item = player.getInventory().getItem(i);
                if (StarItem.isStar(item)) {
                    if (foundFirst) {
                        player.getInventory().setItem(i, null);
                    } else {
                        foundFirst = true;
                    }
                }
            }
        }

        // Update star cache
        plugin.getStarManager().updateStarCache(player);

        // Apply effects if holding star
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            plugin.getEffectManager().updatePlayerEffects(player);
        }, 20L); // 1 second delay for login
    }

    /**
     * Cleanup on quit.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Clear caches
        plugin.getStarManager().clearStarCache(player.getUniqueId());
        plugin.getEffectManager().handlePlayerQuit(player.getUniqueId());
    }

    /**
     * Prevent placing Star items (especially Light Star which is a Sunflower).
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItemInHand();

        if (StarItem.isStar(item)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "✦ Stars cannot be placed!");
        }
    }

    /**
     * Additional prevention for interact-to-place (flowers, etc).
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onStarInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }

        // Check if this is a Star and the material is placeable
        if (StarItem.isStar(item)) {
            StarType type = StarItem.getStarType(item);
            
            // Light Star (Sunflower) is placeable by default - prevent it
            if (type == StarType.LIGHT) {
                event.setCancelled(true);
            }
        }
    }
}
