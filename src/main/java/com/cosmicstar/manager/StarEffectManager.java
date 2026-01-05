package com.cosmicstar.manager;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages passive effects applied based on held stars.
 * Uses a periodic task to refresh effects and handle star swapping.
 */
public class StarEffectManager {

    private final CosmicStarPlugin plugin;
    private final Map<UUID, StarType> lastHeldStar = new HashMap<>();

    // Effect durations (slightly longer than refresh rate to prevent flickering)
    private static final int EFFECT_DURATION = 60; // 3 seconds in ticks
    private static final int REFRESH_RATE = 40;    // 2 seconds in ticks

    public StarEffectManager(CosmicStarPlugin plugin) {
        this.plugin = plugin;
        startEffectTask();
    }

    /**
     * Start the periodic task that applies/removes passive effects.
     */
    private void startEffectTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    updatePlayerEffects(player);
                }
            }
        }.runTaskTimer(plugin, 20L, REFRESH_RATE);
    }

    /**
     * Update passive effects for a specific player.
     * Called periodically and on relevant events.
     * Now supports off-hand - passives apply if star is in EITHER hand.
     */
    public void updatePlayerEffects(Player player) {
        // Use the new helper that checks both hands
        StarType currentStar = StarItem.getHeldStarType(player);
        StarType previousStar = lastHeldStar.get(player.getUniqueId());

        // Star changed - remove old effects
        if (previousStar != null && previousStar != currentStar) {
            removeStarEffects(player, previousStar);
        }

        // Apply new star effects
        if (currentStar != null) {
            applyStarEffects(player, currentStar);
            lastHeldStar.put(player.getUniqueId(), currentStar);
        } else {
            lastHeldStar.remove(player.getUniqueId());
        }
    }

    /**
     * Apply passive effects for a specific star type.
     */
    private void applyStarEffects(Player player, StarType type) {
        switch (type) {
            case FIRE:
                applyFireEffects(player);
                break;
            case NATURE:
                applyNatureEffects(player);
                break;
            case WIND:
                // Wind has no passive potion effects
                break;
            case WATER:
                applyWaterEffects(player);
                break;
            case LIGHT:
                // Light has no passive effects
                break;
            case SHADOW:
                applyShadowEffects(player);
                break;
        }
    }

    /**
     * Remove passive effects for a specific star type.
     */
    private void removeStarEffects(Player player, StarType type) {
        switch (type) {
            case FIRE:
                player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
                break;
            case NATURE:
                player.removePotionEffect(PotionEffectType.REGENERATION);
                break;
            case WIND:
                // No effects to remove
                break;
            case WATER:
                player.removePotionEffect(PotionEffectType.WATER_BREATHING);
                player.removePotionEffect(PotionEffectType.DOLPHINS_GRACE);
                break;
            case LIGHT:
                // No effects to remove
                break;
            case SHADOW:
                removeShadowEffects(player);
                break;
        }
    }

    // ==================== Fire Star Effects ====================

    private void applyFireEffects(Player player) {
        player.addPotionEffect(new PotionEffect(
            PotionEffectType.FIRE_RESISTANCE,
            EFFECT_DURATION,
            0,
            false,  // ambient
            false,  // particles
            true    // icon
        ));
    }

    // ==================== Nature Star Effects ====================

    private void applyNatureEffects(Player player) {
        player.addPotionEffect(new PotionEffect(
            PotionEffectType.REGENERATION,
            EFFECT_DURATION,
            1,      // Level 2 (0-indexed)
            false,
            false,
            true
        ));
    }

    // ==================== Water Star Effects ====================

    private void applyWaterEffects(Player player) {
        player.addPotionEffect(new PotionEffect(
            PotionEffectType.WATER_BREATHING,
            EFFECT_DURATION,
            0,
            false,
            false,
            true
        ));

        player.addPotionEffect(new PotionEffect(
            PotionEffectType.DOLPHINS_GRACE,
            EFFECT_DURATION,
            0,
            false,
            false,
            true
        ));
    }

    // ==================== Shadow Star Effects ====================

    private void applyShadowEffects(Player player) {
        // Set max health to 15 hearts (30 HP)
        AttributeInstance maxHealth = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null && maxHealth.getBaseValue() != 30.0) {
            maxHealth.setBaseValue(30.0);
            // Heal to new max if current health is at max
            if (player.getHealth() >= 20.0) {
                player.setHealth(30.0);
            }
        }

        // Night invisibility (only if no armor)
        if (isNight(player) && !isWearingArmor(player)) {
            player.addPotionEffect(new PotionEffect(
                PotionEffectType.INVISIBILITY,
                EFFECT_DURATION,
                0,
                false,
                false,
                true
            ));
        } else {
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
        }
    }

    private void removeShadowEffects(Player player) {
        // Reset max health to default 20 HP (10 hearts)
        AttributeInstance maxHealth = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(20.0);
            // Cap health to new max
            if (player.getHealth() > 20.0) {
                player.setHealth(20.0);
            }
        }

        player.removePotionEffect(PotionEffectType.INVISIBILITY);
    }

    // ==================== Utility Methods ====================

    /**
     * Check if it's night time in the player's world.
     * Night is between 13000 and 23000 ticks.
     */
    public boolean isNight(Player player) {
        long time = player.getWorld().getTime();
        return time >= 13000 && time <= 23000;
    }

    /**
     * Check if the player is wearing any armor.
     */
    private boolean isWearingArmor(Player player) {
        ItemStack[] armor = player.getInventory().getArmorContents();
        for (ItemStack piece : armor) {
            if (piece != null && !piece.getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Force remove all star-related effects from a player.
     */
    public void removeAllEffects(Player player) {
        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        player.removePotionEffect(PotionEffectType.REGENERATION);
        player.removePotionEffect(PotionEffectType.WATER_BREATHING);
        player.removePotionEffect(PotionEffectType.DOLPHINS_GRACE);
        player.removePotionEffect(PotionEffectType.INVISIBILITY);

        // Reset max health
        AttributeInstance maxHealth = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null && maxHealth.getBaseValue() != 20.0) {
            maxHealth.setBaseValue(20.0);
            if (player.getHealth() > 20.0) {
                player.setHealth(20.0);
            }
        }

        lastHeldStar.remove(player.getUniqueId());
    }

    /**
     * Called when a player quits to clean up tracking.
     */
    public void handlePlayerQuit(UUID playerId) {
        lastHeldStar.remove(playerId);
    }
}
