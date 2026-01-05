package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Water Star Listener
 * 
 * Passives:
 * - Water Breathing (handled by StarEffectManager)
 * - Dolphin's Grace (handled by StarEffectManager)
 * 
 * Primary Ability:
 * - Auto Water Cushion: If falling 5+ blocks, spawn water below before impact
 * 
 * Context-Sensitive Ability (v1.3):
 * - Hydro Shield: Drops below 40% health triggers auto-defense
 */
public class WaterStarListener implements Listener {

    private final CosmicStarPlugin plugin;
    private static final String HYDRO_KEY = "water-hydro-shield";
    
    // Track players with active hydro shield to prevent re-triggering
    private final Set<UUID> hydroShieldActive = new HashSet<>();

    public WaterStarListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== Primary Ability: Water Cushion ====================

    @EventHandler(priority = EventPriority.HIGH)
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!StarItem.isHoldingStarType(player, StarType.WATER)) return;

        double minFall = plugin.getConfig().getDouble("abilities.water-cushion.min-fall-distance", 5.0);
        float actualFall = player.getFallDistance();
        if (actualFall < minFall) return;

        Location playerLoc = player.getLocation();
        Block groundBlock = null;
        for (int i = 0; i < 3; i++) {
            Block check = playerLoc.getBlock().getRelative(0, -1 - i, 0);
            if (check.getType().isSolid()) { groundBlock = check; break; }
        }
        if (groundBlock == null) return;

        Block waterBlock = groundBlock.getRelative(BlockFace.UP);
        if (waterBlock.getType().isAir() || (waterBlock.isLiquid() && waterBlock.getType() != Material.WATER)) {
            waterBlock.setType(Material.WATER);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (waterBlock.getType() == Material.WATER) waterBlock.setType(Material.AIR);
            }, 5L);

            player.getWorld().spawnParticle(Particle.SPLASH, waterBlock.getLocation().add(0.5, 1, 0.5), 50, 0.5, 0.2, 0.5, 0.1);
            player.getWorld().playSound(waterBlock.getLocation(), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.0f, 1.0f);
            event.setCancelled(true);
            player.sendMessage(ChatColor.AQUA + "✦ Water Cushion saved you from a fatal fall!");
        }
    }

    // ==================== Context-Sensitive: Hydro Shield ====================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDamaged(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!StarItem.isHoldingStarType(player, StarType.WATER)) return;
        if (!plugin.getConfig().getBoolean("context-abilities.hydro-shield.enabled", true)) return;

        UUID playerId = player.getUniqueId();
        
        // Already has active shield
        if (hydroShieldActive.contains(playerId)) return;
        
        // Check cooldown
        if (plugin.getCooldownManager().isOnCooldown(playerId, HYDRO_KEY)) return;

        // Calculate health after damage
        double healthThreshold = plugin.getConfig().getDouble("context-abilities.hydro-shield.health-threshold", 0.4);
        double maxHealth = player.getMaxHealth();
        double healthAfterDamage = player.getHealth() - event.getFinalDamage();
        
        if (healthAfterDamage <= maxHealth * healthThreshold && healthAfterDamage > 0) {
            triggerHydroShield(player);
            int cooldown = plugin.getConfig().getInt("cooldowns.water-hydro-shield", 60);
            plugin.getCooldownManager().setCooldown(playerId, HYDRO_KEY, cooldown);
        }
    }

    private void triggerHydroShield(Player player) {
        UUID playerId = player.getUniqueId();
        hydroShieldActive.add(playerId);

        int resistDuration = plugin.getConfig().getInt("context-abilities.hydro-shield.resistance-duration", 200);
        int attackerSlowDuration = plugin.getConfig().getInt("context-abilities.hydro-shield.attacker-slow-duration", 40);

        // Apply defensive effects
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, resistDuration, 0, false, true, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, resistDuration, 0, false, true, true));

        // Visual effects - water shield
        player.getWorld().spawnParticle(Particle.SPLASH, player.getLocation().add(0, 1, 0), 100, 1, 1, 1, 0.2);
        player.getWorld().spawnParticle(Particle.DRIPPING_WATER, player.getLocation().add(0, 1.5, 0), 30, 0.5, 0.5, 0.5, 0);
        player.getWorld().spawnParticle(Particle.BUBBLE_POP, player.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5, 0.05);

        // Sound
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.5f, 0.8f);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 1.0f, 1.2f);

        // Slow nearby attackers
        for (Entity entity : player.getNearbyEntities(5, 5, 5)) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, attackerSlowDuration, 0, false, true, true));
                living.getWorld().spawnParticle(Particle.DRIPPING_WATER, living.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0);
            }
        }

        player.sendMessage(ChatColor.AQUA + "✦ " + ChatColor.DARK_AQUA + "HYDRO SHIELD! " + ChatColor.AQUA + "Water protects you!");

        // Clear active state after duration
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            hydroShieldActive.remove(playerId);
        }, resistDuration);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAttackerHit(EntityDamageByEntityEvent event) {
        // Apply wet debuff when attacking hydro shield holder
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!hydroShieldActive.contains(victim.getUniqueId())) return;
        
        if (event.getDamager() instanceof LivingEntity attacker) {
            int slowDuration = plugin.getConfig().getInt("context-abilities.hydro-shield.attacker-slow-duration", 40);
            attacker.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowDuration, 0, false, true, true));
            attacker.getWorld().spawnParticle(Particle.SPLASH, attacker.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.05);
        }
    }
}
