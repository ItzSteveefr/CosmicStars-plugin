package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Wind Star Listener
 * 
 * Passives:
 * - Infinite Wind Charges
 * 
 * Primary Ability:
 * - Right-click: Sky Launch & Controlled Flight (8s, 60s cooldown)
 * 
 * Context-Sensitive Ability (v1.3):
 * - Gale Blast: Deflect 2 projectiles to release forward wind cone
 */
public class WindStarListener implements Listener {

    private final CosmicStarPlugin plugin;
    private static final String FLIGHT_KEY = "wind-flight";
    private static final String GALE_KEY = "wind-gale-blast";

    private final Set<UUID> flyingPlayers = new HashSet<>();
    private final Set<UUID> fallDamageImmune = new HashSet<>();
    
    // Track projectile deflections: PlayerUUID -> DeflectTracker
    private final Map<UUID, DeflectTracker> deflectTrackers = new HashMap<>();

    private static class DeflectTracker {
        int deflectCount;
        long lastDeflectTime;

        DeflectTracker() {
            this.deflectCount = 1;
            this.lastDeflectTime = System.currentTimeMillis();
        }
    }

    public WindStarListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== Primary Ability: Flight ====================

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() == null) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        boolean mainHandStar = StarItem.isStarType(player.getInventory().getItemInMainHand(), StarType.WIND);
        boolean offHandStar = StarItem.isStarType(player.getInventory().getItemInOffHand(), StarType.WIND);
        if (!mainHandStar && !offHandStar) return;
        if (event.getHand() == EquipmentSlot.HAND && !mainHandStar) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && !offHandStar) return;

        UUID playerId = player.getUniqueId();
        if (plugin.getCooldownManager().isOnCooldown(playerId, FLIGHT_KEY)) {
            String remaining = plugin.getCooldownManager().formatRemainingTime(playerId, FLIGHT_KEY);
            player.sendMessage(ChatColor.RED + "✦ Flight on cooldown: " + ChatColor.GOLD + remaining);
            return;
        }
        if (flyingPlayers.contains(playerId)) {
            player.sendMessage(ChatColor.YELLOW + "✦ You are already in flight mode!");
            return;
        }
        activateFlight(player);
    }

    private void activateFlight(Player player) {
        UUID playerId = player.getUniqueId();
        int duration = plugin.getConfig().getInt("abilities.wind-flight.duration", 8);
        double launchPower = plugin.getConfig().getDouble("abilities.wind-flight.launch-power", 2.0);
        int cooldown = plugin.getConfig().getInt("cooldowns.wind-flight", 60);

        flyingPlayers.add(playerId);
        fallDamageImmune.add(playerId);
        player.setVelocity(new Vector(0, launchPower, 0));

        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline() && flyingPlayers.contains(playerId)) {
                    player.setAllowFlight(true);
                    player.setFlying(true);
                }
            }
        }.runTaskLater(plugin, 10L);

        player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 30, 0.5, 0.2, 0.5, 0.1);
        player.getWorld().spawnParticle(Particle.GUST, player.getLocation(), 10, 0.3, 0.3, 0.3, 0);
        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.0f, 1.2f);
        player.sendMessage(ChatColor.WHITE + "✦ " + ChatColor.AQUA + "Wind lifts you into the sky! " + ChatColor.WHITE + "Flight active for " + duration + " seconds.");

        plugin.getCooldownManager().setCooldown(playerId, FLIGHT_KEY, cooldown);

        new BukkitRunnable() {
            @Override
            public void run() { endFlight(player); }
        }.runTaskLater(plugin, duration * 20L);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || !flyingPlayers.contains(playerId)) { this.cancel(); return; }
                player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 5, 0.2, 0.1, 0.2, 0.02);
            }
        }.runTaskTimer(plugin, 5L, 5L);
    }

    private void endFlight(Player player) {
        UUID playerId = player.getUniqueId();
        if (!flyingPlayers.remove(playerId)) return;
        if (player.isOnline()) {
            if (player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR) {
                player.setFlying(false);
                player.setAllowFlight(false);
            }
            player.sendMessage(ChatColor.YELLOW + "✦ Your flight has ended. Safe landing guaranteed.");
            new BukkitRunnable() {
                @Override
                public void run() { fallDamageImmune.remove(playerId); }
            }.runTaskLater(plugin, 100L);
        } else {
            fallDamageImmune.remove(playerId);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (fallDamageImmune.contains(player.getUniqueId())) {
            event.setCancelled(true);
            player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 15, 0.5, 0.1, 0.5, 0.05);
        }
    }

    @EventHandler
    public void onFlightToggle(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        if (!flyingPlayers.contains(player.getUniqueId())) return;
        if (!event.isFlying()) endFlight(player);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!flyingPlayers.contains(player.getUniqueId())) return;
        if (!StarItem.isHoldingStarType(player, StarType.WIND)) {
            endFlight(player);
            player.sendMessage(ChatColor.RED + "✦ You released the Wind Star! Flight cancelled.");
        }
    }

    // ==================== Context-Sensitive: Gale Blast ====================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProjectileDodge(EntityDamageByEntityEvent event) {
        // Check if a projectile nearly hit a Wind Star holder
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getDamager() instanceof Projectile)) return;
        if (!StarItem.isHoldingStarType(player, StarType.WIND)) return;
        if (!plugin.getConfig().getBoolean("context-abilities.gale-blast.enabled", true)) return;

        // This counts as a "deflection" - the player was hit but survived
        trackDeflection(player);
    }

    @EventHandler
    public void onProjectileNearMiss(ProjectileHitEvent event) {
        // Track projectiles that miss nearby to a Wind Star holder
        if (event.getHitEntity() != null) return; // Hit something, not a miss
        
        Location hitLoc = event.getEntity().getLocation();
        Projectile projectile = event.getEntity();
        
        for (Player player : hitLoc.getWorld().getPlayers()) {
            if (player.getLocation().distance(hitLoc) > 3) continue;
            if (!StarItem.isHoldingStarType(player, StarType.WIND)) continue;
            if (!plugin.getConfig().getBoolean("context-abilities.gale-blast.enabled", true)) continue;
            
            // Check if player was facing towards the projectile source
            if (projectile.getShooter() instanceof Entity shooter) {
                Vector toShooter = shooter.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
                double dot = player.getLocation().getDirection().dot(toShooter);
                if (dot > 0.3) { // Facing somewhat towards shooter
                    trackDeflection(player);
                }
            }
        }
    }

    private void trackDeflection(Player player) {
        UUID playerId = player.getUniqueId();
        int requiredDeflects = plugin.getConfig().getInt("context-abilities.gale-blast.projectile-count", 2);
        int deflectWindow = plugin.getConfig().getInt("context-abilities.gale-blast.deflect-window", 6) * 1000;

        DeflectTracker tracker = deflectTrackers.get(playerId);
        long now = System.currentTimeMillis();

        if (tracker == null || (now - tracker.lastDeflectTime) > deflectWindow) {
            deflectTrackers.put(playerId, new DeflectTracker());
            player.getWorld().spawnParticle(Particle.GUST, player.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0);
            player.playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 0.5f, 1.2f);
        } else {
            tracker.deflectCount++;
            tracker.lastDeflectTime = now;

            player.getWorld().spawnParticle(Particle.GUST, player.getLocation().add(0, 1, 0), 10 * tracker.deflectCount, 0.3, 0.3, 0.3, 0);
            
            if (tracker.deflectCount >= requiredDeflects) {
                if (!plugin.getCooldownManager().isOnCooldown(playerId, GALE_KEY)) {
                    triggerGaleBlast(player);
                    int cooldown = plugin.getConfig().getInt("cooldowns.wind-gale-blast", 15);
                    plugin.getCooldownManager().setCooldown(playerId, GALE_KEY, cooldown);
                }
                deflectTrackers.remove(playerId);
            }
        }
    }

    private void triggerGaleBlast(Player player) {
        double knockbackPower = plugin.getConfig().getDouble("context-abilities.gale-blast.knockback-power", 1.2);
        double coneAngle = plugin.getConfig().getDouble("context-abilities.gale-blast.cone-angle", 60);
        double coneRange = plugin.getConfig().getDouble("context-abilities.gale-blast.cone-range", 8);

        Vector direction = player.getLocation().getDirection();
        Location playerLoc = player.getLocation();

        // Visual effect - wind cone
        player.getWorld().spawnParticle(Particle.GUST, playerLoc.add(direction.multiply(2)), 30, 1, 1, 1, 0.1);
        player.getWorld().spawnParticle(Particle.CLOUD, playerLoc, 50, 2, 1, 2, 0.15);
        player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, playerLoc.add(direction), 5, 0.5, 0.5, 0.5, 0);

        // Sound
        player.getWorld().playSound(playerLoc, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.5f, 1.0f);
        player.getWorld().playSound(playerLoc, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.0f, 1.5f);

        // Knock back entities in cone
        for (Entity entity : player.getNearbyEntities(coneRange, coneRange, coneRange)) {
            if (entity == player) continue;
            
            Vector toEntity = entity.getLocation().toVector().subtract(player.getLocation().toVector()).normalize();
            double angle = Math.toDegrees(Math.acos(direction.dot(toEntity)));
            
            if (angle <= coneAngle / 2) {
                Vector knockback = toEntity.multiply(knockbackPower).setY(0.4);
                entity.setVelocity(knockback);
                
                if (entity instanceof LivingEntity) {
                    entity.getWorld().spawnParticle(Particle.CLOUD, entity.getLocation().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.05);
                }
            }
        }

        // Destroy nearby projectiles
        for (Entity entity : player.getNearbyEntities(coneRange, coneRange, coneRange)) {
            if (entity instanceof Projectile && !(((Projectile) entity).getShooter() == player)) {
                entity.remove();
                entity.getWorld().spawnParticle(Particle.POOF, entity.getLocation(), 5, 0.1, 0.1, 0.1, 0);
            }
        }

        player.sendMessage(ChatColor.WHITE + "✦ " + ChatColor.AQUA + "GALE BLAST! " + ChatColor.WHITE + "Enemies scattered by wind!");
    }
}
