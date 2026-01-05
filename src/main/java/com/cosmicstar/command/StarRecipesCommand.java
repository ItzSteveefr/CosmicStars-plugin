package com.cosmicstar.command;

import com.cosmicstar.CosmicStarPlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Command to open the Star Recipes GUI.
 * Usage: /star-recipes
 */
public class StarRecipesCommand implements CommandExecutor {

    private final CosmicStarPlugin plugin;

    public StarRecipesCommand(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        // Open the Star Recipes GUI
        plugin.getStarRecipesGUI().open(player);
        return true;
    }
}
