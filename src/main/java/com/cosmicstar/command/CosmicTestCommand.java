package com.cosmicstar.command;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Testing command for OPs to receive all stars.
 * Usage: /cosmic-test
 * Requires a 4-digit code from config.
 */
public class CosmicTestCommand implements CommandExecutor, Listener {

    private final CosmicStarPlugin plugin;
    
    // Track players awaiting code input
    private final Map<UUID, Long> awaitingCode = new HashMap<>();
    private static final long CODE_TIMEOUT = 30000; // 30 seconds

    public CosmicTestCommand(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        // Check OP status
        if (!player.isOp() && !player.hasPermission("cosmicstar.test")) {
            player.sendMessage(ChatColor.RED + "✦ You don't have permission to use this command.");
            return true;
        }

        // Prompt for code
        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "Cosmic Test Mode");
        player.sendMessage(ChatColor.GRAY + "Enter the 4-digit test code in chat:");
        player.sendMessage(ChatColor.DARK_GRAY + "(Type 'cancel' to abort)");
        player.sendMessage("");

        // Mark player as awaiting code
        awaitingCode.put(player.getUniqueId(), System.currentTimeMillis());

        return true;
    }

    /**
     * Handle chat input for code verification.
     */
    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Check if player is awaiting code
        if (!awaitingCode.containsKey(playerId)) {
            return;
        }

        // Check timeout
        long startTime = awaitingCode.get(playerId);
        if (System.currentTimeMillis() - startTime > CODE_TIMEOUT) {
            awaitingCode.remove(playerId);
            player.sendMessage(ChatColor.RED + "✦ Code entry timed out.");
            return;
        }

        // Cancel the chat message (don't broadcast the code)
        event.setCancelled(true);
        awaitingCode.remove(playerId);

        String input = event.getMessage().trim();

        // Check for cancel
        if (input.equalsIgnoreCase("cancel")) {
            player.sendMessage(ChatColor.YELLOW + "✦ Test mode cancelled.");
            return;
        }

        // Get the correct code from config
        String correctCode = plugin.getConfig().getString("testing.code", "1234");

        // Verify code
        if (input.equals(correctCode)) {
            // Success! Grant all stars
            grantAllStars(player);
        } else {
            player.sendMessage(ChatColor.RED + "✦ Incorrect code. Access denied.");
        }
    }

    /**
     * Grant all star items to a player (bypassing restrictions).
     */
    private void grantAllStars(Player player) {
        // Run on main thread
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            player.sendMessage("");
            player.sendMessage(ChatColor.GREEN + "✦ " + ChatColor.GOLD + "Test Mode Activated!");
            player.sendMessage(ChatColor.GRAY + "Granting all Stars...");
            player.sendMessage("");

            int given = 0;
            for (StarType type : StarType.values()) {
                if (plugin.getStarManager().isStarEnabled(type)) {
                    player.getInventory().addItem(StarItem.createStar(type));
                    player.sendMessage(ChatColor.GRAY + "  ✓ " + type.getDisplayName());
                    given++;
                }
            }

            player.sendMessage("");
            player.sendMessage(ChatColor.GREEN + "✦ Granted " + given + " Stars for testing.");
            player.sendMessage(ChatColor.YELLOW + "⚠ " + ChatColor.GRAY + "Note: Normal one-star limit bypassed.");
        });
    }

    /**
     * Clean up expired entries periodically.
     */
    public void cleanup() {
        long now = System.currentTimeMillis();
        awaitingCode.entrySet().removeIf(entry -> 
            now - entry.getValue() > CODE_TIMEOUT);
    }
}
