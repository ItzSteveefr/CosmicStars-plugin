package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

/**
 * Light Star Listener
 * 
 * Primary Ability:
 * - Sun Grasp: Right-click to arm, next melee burns target (10min cooldown)
 * 
 * Context-Sensitive Ability (v1.3):
 * - Solar Flare: Stand in direct sunlight for 5s to emit radiant pulse
 */
public class LightStarListener implements Listener {

    private final CosmicStarPlugin plugin;
    private static final String SUN_GRASP_KEY = "light-sun-grasp";
    private static final String SOLAR_FLARE_KEY = "light-solar-flare";

    private final Set<UUID> sunGraspArmed = new HashSet<>();
    
    // Track sunlight exposure: PlayerUUID -> start time
    private final Map<UUID, Long> sunlightTrackers = new HashMap<>();

    public LightStarListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
        startSunlightTask();
    }

    private boolean isHoldingLightStar(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        return StarItem.isStarType(mainHand, StarType.LIGHT) || StarItem.isStarType(offHand, StarType.LIGHT);
    }

    // ==================== Primary Ability: Sun Grasp ====================

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() == null) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        boolean mainHandStar = StarItem.isStarType(player.getInventory().getItemInMainHand(), StarType.LIGHT);
        boolean offHandStar = StarItem.isStarType(player.getInventory().getItemInOffHand(), StarType.LIGHT);
        if (!mainHandStar && !offHandStar) return;
        if (event.getHand() == EquipmentSlot.HAND && !mainHandStar) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && !offHandStar) return;

        activateSunGrasp(player);
    }

    private void activateSunGrasp(Player player) {
        UUID playerId = player.getUniqueId();

        if (sunGraspArmed.contains(playerId)) {
            player.sendMessage(ChatColor.YELLOW + "✦ Sun Grasp is already armed!");
            return;
        }

        if (plugin.getCooldownManager().isOnCooldown(playerId, SUN_GRASP_KEY)) {
            String remaining = plugin.getCooldownManager().formatRemainingTime(playerId, SUN_GRASP_KEY);
            player.sendMessage(ChatColor.RED + "✦ Sun Grasp on cooldown: " + ChatColor.GOLD + remaining);
            player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0.01);
            player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.5f);
            return;
        }

        sunGraspArmed.add(playerId);
        player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.05);
        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1, 0), 20, 0.3, 0.3, 0.3, 0.03);
        player.playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1.0f, 0.5f);
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 0.8f, 1.2f);
        player.sendMessage(ChatColor.YELLOW + "✦ " + ChatColor.GOLD + "Sun Grasp armed! " + ChatColor.YELLOW + "Your next melee hit will burn the target!");

        new BukkitRunnable() {
            @Override
            public void run() {
                if (sunGraspArmed.remove(playerId) && player.isOnline()) {
                    player.sendMessage(ChatColor.YELLOW + "✦ Sun Grasp expired without use.");
                    player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.0f);
                }
            }
        }.runTaskLater(plugin, 600L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!sunGraspArmed.contains(player.getUniqueId())) return;
        if (!isHoldingLightStar(player)) return;
        if (!(event.getEntity() instanceof LivingEntity living)) return;

        int fireTicks = plugin.getConfig().getInt("abilities.sun-grasp.fire-ticks", 200);
        double bonusDamage = plugin.getConfig().getDouble("abilities.sun-grasp.bonus-damage", 8);
        int cooldown = plugin.getConfig().getInt("cooldowns.light-sun-grasp", 600);

        sunGraspArmed.remove(player.getUniqueId());
        living.setFireTicks(fireTicks);
        event.setDamage(event.getDamage() + bonusDamage);

        living.getWorld().spawnParticle(Particle.LAVA, living.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.05);
        living.getWorld().spawnParticle(Particle.FLAME, living.getLocation().add(0, 1, 0), 50, 0.5, 0.5, 0.5, 0.1);
        living.getWorld().spawnParticle(Particle.END_ROD, living.getLocation().add(0, 1, 0), 20, 0.3, 0.3, 0.3, 0.1);
        living.getWorld().playSound(living.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 0.8f);
        living.getWorld().playSound(living.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.5f);

        plugin.getCooldownManager().setCooldown(player.getUniqueId(), SUN_GRASP_KEY, cooldown);
        player.sendMessage(ChatColor.YELLOW + "✦ " + ChatColor.GOLD + "Sun Grasp consumed! " + ChatColor.YELLOW + "Target is burning!");
    }

    // ==================== Context-Sensitive: Solar Flare ====================

    private void startSunlightTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    checkSunlightExposure(player);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // Check every second
    }

    private void checkSunlightExposure(Player player) {
        if (!StarItem.isHoldingStarType(player, StarType.LIGHT)) {
            sunlightTrackers.remove(player.getUniqueId());
            return;
        }
        if (!plugin.getConfig().getBoolean("context-abilities.solar-flare.enabled", true)) return;
        if (player.isSneaking()) {
            sunlightTrackers.remove(player.getUniqueId());
            return;
        }

        UUID playerId = player.getUniqueId();
        boolean inSunlight = isInDirectSunlight(player);

        if (!inSunlight) {
            sunlightTrackers.remove(playerId);
            return;
        }

        long now = System.currentTimeMillis();
        int requiredDuration = plugin.getConfig().getInt("context-abilities.solar-flare.sunlight-duration", 5) * 1000;

        Long startTime = sunlightTrackers.get(playerId);
        if (startTime == null) {
            sunlightTrackers.put(playerId, now);
            player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 2, 0), 5, 0.2, 0.2, 0.2, 0.02);
        } else {
            long elapsed = now - startTime;
            
            // Progress particles
            if (elapsed > 1000) {
                int intensity = (int) ((elapsed / (double) requiredDuration) * 10);
                player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 2, 0), intensity, 0.3, 0.3, 0.3, 0.02);
            }

            if (elapsed >= requiredDuration) {
                if (!plugin.getCooldownManager().isOnCooldown(playerId, SOLAR_FLARE_KEY)) {
                    triggerSolarFlare(player);
                    int cooldown = plugin.getConfig().getInt("cooldowns.light-solar-flare", 45);
                    plugin.getCooldownManager().setCooldown(playerId, SOLAR_FLARE_KEY, cooldown);
                }
                sunlightTrackers.remove(playerId);
            }
        }
    }

    private boolean isInDirectSunlight(Player player) {
        Location loc = player.getLocation();
        // Check if daytime
        long time = player.getWorld().getTime();
        if (time >= 13000 && time <= 23000) return false; // Night
        
        // Check sky access
        return loc.getBlock().getLightFromSky() >= 15;
    }

    private void triggerSolarFlare(Player player) {
        double radius = plugin.getConfig().getDouble("context-abilities.solar-flare.effect-radius", 10);
        int blindnessDuration = plugin.getConfig().getInt("context-abilities.solar-flare.blindness-duration", 40);
        int glowingDuration = plugin.getConfig().getInt("context-abilities.solar-flare.glowing-duration", 100);

        Location center = player.getLocation();

        // Massive light burst
        player.getWorld().spawnParticle(Particle.FLASH, center.add(0, 1, 0), 2, 0, 0, 0, 0);
        player.getWorld().spawnParticle(Particle.END_ROD, center, 100, 3, 3, 3, 0.2);
        player.getWorld().spawnParticle(Particle.FLAME, center, 50, 2, 2, 2, 0.1);
        
        // Sound
        player.getWorld().playSound(center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 2.0f);
        player.getWorld().playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.5f);

        // Affect nearby entities
        for (Entity entity : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (entity == player) continue;
            if (!(entity instanceof LivingEntity living)) continue;

            // Apply glowing to all
            living.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, glowingDuration, 0, false, false, true));
            
            // Check if looking at player (for blindness)
            if (entity instanceof Player target) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, blindnessDuration, 0, false, true, true));
                target.sendMessage(ChatColor.YELLOW + "✦ You are blinded by Solar Flare!");
            } else if (entity instanceof Mob) {
                // Mobs get revealed
                living.getWorld().spawnParticle(Particle.END_ROD, living.getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0.02);
            }

            // Remove invisibility (counter to Shadow Star)
            living.removePotionEffect(PotionEffectType.INVISIBILITY);
        }

        player.sendMessage(ChatColor.YELLOW + "✦ " + ChatColor.GOLD + "SOLAR FLARE! " + ChatColor.YELLOW + "All enemies revealed!");
    }
}
