package com.cosmicstar.manager;

import com.cosmicstar.CosmicStarPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages ability cooldowns with persistence across server restarts.
 * Cooldowns are stored per player UUID and ability key.
 */
public class CooldownManager {

    private final CosmicStarPlugin plugin;
    private final File cooldownFile;
    private FileConfiguration cooldownConfig;

    // Map: UUID -> (AbilityKey -> EndTime in millis)
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public CooldownManager(CosmicStarPlugin plugin) {
        this.plugin = plugin;
        this.cooldownFile = new File(plugin.getDataFolder(), "cooldowns.yml");
        loadCooldowns();
    }

    /**
     * Check if a player is on cooldown for an ability.
     */
    public boolean isOnCooldown(UUID playerId, String abilityKey) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) {
            return false;
        }

        Long endTime = playerCooldowns.get(abilityKey);
        if (endTime == null) {
            return false;
        }

        if (System.currentTimeMillis() >= endTime) {
            // Cooldown expired, remove it
            playerCooldowns.remove(abilityKey);
            return false;
        }

        return true;
    }

    /**
     * Set a cooldown for a player's ability.
     * @param cooldownSeconds Duration in seconds
     */
    public void setCooldown(UUID playerId, String abilityKey, int cooldownSeconds) {
        long endTime = System.currentTimeMillis() + (cooldownSeconds * 1000L);

        cooldowns.computeIfAbsent(playerId, k -> new HashMap<>())
                .put(abilityKey, endTime);
    }

    /**
     * Get remaining cooldown time in seconds.
     */
    public int getRemainingTime(UUID playerId, String abilityKey) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) {
            return 0;
        }

        Long endTime = playerCooldowns.get(abilityKey);
        if (endTime == null) {
            return 0;
        }

        long remaining = endTime - System.currentTimeMillis();
        if (remaining <= 0) {
            return 0;
        }

        return (int) Math.ceil(remaining / 1000.0);
    }

    /**
     * Clear all cooldowns for a player.
     */
    public void clearCooldowns(UUID playerId) {
        cooldowns.remove(playerId);
    }

    /**
     * Load cooldowns from persistent storage.
     */
    public void loadCooldowns() {
        if (!cooldownFile.exists()) {
            return;
        }

        cooldownConfig = YamlConfiguration.loadConfiguration(cooldownFile);
        cooldowns.clear();

        for (String uuidString : cooldownConfig.getKeys(false)) {
            try {
                UUID playerId = UUID.fromString(uuidString);
                Map<String, Long> playerCooldowns = new HashMap<>();

                for (String abilityKey : cooldownConfig.getConfigurationSection(uuidString).getKeys(false)) {
                    long endTime = cooldownConfig.getLong(uuidString + "." + abilityKey);
                    // Only load if cooldown hasn't expired
                    if (endTime > System.currentTimeMillis()) {
                        playerCooldowns.put(abilityKey, endTime);
                    }
                }

                if (!playerCooldowns.isEmpty()) {
                    cooldowns.put(playerId, playerCooldowns);
                }
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid UUID in cooldowns.yml: " + uuidString);
            }
        }

        plugin.getLogger().info("Loaded cooldowns for " + cooldowns.size() + " players.");
    }

    /**
     * Save cooldowns to persistent storage.
     */
    public void saveCooldowns() {
        cooldownConfig = new YamlConfiguration();

        for (Map.Entry<UUID, Map<String, Long>> entry : cooldowns.entrySet()) {
            String uuidString = entry.getKey().toString();

            for (Map.Entry<String, Long> cooldownEntry : entry.getValue().entrySet()) {
                // Only save non-expired cooldowns
                if (cooldownEntry.getValue() > System.currentTimeMillis()) {
                    cooldownConfig.set(uuidString + "." + cooldownEntry.getKey(), cooldownEntry.getValue());
                }
            }
        }

        try {
            cooldownConfig.save(cooldownFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save cooldowns: " + e.getMessage());
        }
    }

    /**
     * Format remaining time for display.
     */
    public String formatRemainingTime(UUID playerId, String abilityKey) {
        int seconds = getRemainingTime(playerId, abilityKey);

        if (seconds <= 0) {
            return "Ready";
        }

        if (seconds >= 60) {
            int minutes = seconds / 60;
            int secs = seconds % 60;
            return String.format("%dm %ds", minutes, secs);
        }

        return seconds + "s";
    }
}
