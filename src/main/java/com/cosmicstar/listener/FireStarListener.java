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
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fire Star Listener
 * 
 * Passives:
 * - Fire Resistance (handled by StarEffectManager)
 * - Nether mobs neutral (except Skeletons, Creepers, Bosses)
 * 
 * Primary Ability:
 * - Right-click: Ghast Fireball (30s cooldown)
 * 
 * Context-Sensitive Ability (v1.3):
 * - Combustion Nova: 3 consecutive crits on same target triggers AoE explosion
 */
public class FireStarListener implements Listener {

    private final CosmicStarPlugin plugin;
    private static final String FIREBALL_KEY = "fire-fireball";
    private static final String NOVA_KEY = "fire-combustion-nova";

    // Track crit combos: PlayerUUID -> CritData
    private final Map<UUID, CritTracker> critTrackers = new HashMap<>();

    private static class CritTracker {
        UUID targetId;
        int critCount;
        long lastCritTime;

        CritTracker(UUID targetId) {
            this.targetId = targetId;
            this.critCount = 1;
            this.lastCritTime = System.currentTimeMillis();
        }
    }

    public FireStarListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== Primary Ability: Fireball ====================

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() == null) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();

        boolean mainHandStar = StarItem.isStarType(player.getInventory().getItemInMainHand(), StarType.FIRE);
        boolean offHandStar = StarItem.isStarType(player.getInventory().getItemInOffHand(), StarType.FIRE);
        
        if (!mainHandStar && !offHandStar) return;
        if (event.getHand() == EquipmentSlot.HAND && !mainHandStar) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && !offHandStar) return;

        UUID playerId = player.getUniqueId();
        if (plugin.getCooldownManager().isOnCooldown(playerId, FIREBALL_KEY)) {
            String remaining = plugin.getCooldownManager().formatRemainingTime(playerId, FIREBALL_KEY);
            player.sendMessage(ChatColor.RED + "✦ Fireball on cooldown: " + ChatColor.GOLD + remaining);
            player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0.01);
            player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.5f);
            return;
        }

        shootFireball(player);
        int cooldown = plugin.getConfig().getInt("cooldowns.fire-fireball", 30);
        plugin.getCooldownManager().setCooldown(playerId, FIREBALL_KEY, cooldown);
        player.sendMessage(ChatColor.RED + "✦ " + ChatColor.GOLD + "Fireball launched!");
    }

    private void shootFireball(Player player) {
        Vector direction = player.getLocation().getDirection();

        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1.5, 0), 30, 0.3, 0.3, 0.3, 0.05);
        player.getWorld().spawnParticle(Particle.LAVA, player.getLocation().add(0, 1.5, 0), 10, 0.2, 0.2, 0.2, 0);

        Fireball fireball = player.getWorld().spawn(
            player.getEyeLocation().add(direction.multiply(1.5)),
            Fireball.class
        );

        fireball.setDirection(direction);
        fireball.setYield(2.0f);
        fireball.setIsIncendiary(true);
        fireball.setShooter(player);

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GHAST_SHOOT, 1.0f, 1.0f);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.8f, 0.8f);

        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (fireball.isDead() || ticks > 100) { this.cancel(); return; }
                fireball.getWorld().spawnParticle(Particle.FLAME, fireball.getLocation(), 5, 0.1, 0.1, 0.1, 0.02);
                fireball.getWorld().spawnParticle(Particle.SMOKE, fireball.getLocation(), 3, 0.1, 0.1, 0.1, 0.01);
                ticks += 2;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    // ==================== Context-Sensitive: Combustion Nova ====================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        
        // Check if holding Fire Star
        if (!StarItem.isHoldingStarType(player, StarType.FIRE)) return;
        
        // Check if ability is enabled
        if (!plugin.getConfig().getBoolean("context-abilities.combustion-nova.enabled", true)) return;
        
        // Check if this was a critical hit
        if (!isCriticalHit(player)) return;
        
        UUID playerId = player.getUniqueId();
        UUID targetId = target.getUniqueId();
        
        // Get config values
        int requiredCrits = plugin.getConfig().getInt("context-abilities.combustion-nova.crit-count", 3);
        int critWindow = plugin.getConfig().getInt("context-abilities.combustion-nova.crit-window", 5) * 1000;
        
        CritTracker tracker = critTrackers.get(playerId);
        long now = System.currentTimeMillis();
        
        if (tracker == null || !tracker.targetId.equals(targetId) || (now - tracker.lastCritTime) > critWindow) {
            // New combo or reset
            critTrackers.put(playerId, new CritTracker(targetId));
            player.getWorld().spawnParticle(Particle.SMALL_FLAME, target.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0.02);
        } else {
            tracker.critCount++;
            tracker.lastCritTime = now;
            
            // Show combo progress
            player.getWorld().spawnParticle(Particle.FLAME, target.getLocation().add(0, 1, 0), 10 * tracker.critCount, 0.3, 0.3, 0.3, 0.03);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.0f + (tracker.critCount * 0.2f));
            
            if (tracker.critCount >= requiredCrits) {
                // Check cooldown
                if (!plugin.getCooldownManager().isOnCooldown(playerId, NOVA_KEY)) {
                    triggerCombustionNova(player, target);
                    int cooldown = plugin.getConfig().getInt("cooldowns.fire-combustion-nova", 30);
                    plugin.getCooldownManager().setCooldown(playerId, NOVA_KEY, cooldown);
                }
                critTrackers.remove(playerId);
            }
        }
    }

    private boolean isCriticalHit(Player player) {
        // Critical hit conditions: falling, not on ground, not in water, not on ladder
        return player.getFallDistance() > 0 && 
               !player.isOnGround() && 
               !player.isInWater() && 
               !player.isClimbing();
    }

    private void triggerCombustionNova(Player player, LivingEntity primaryTarget) {
        Location center = primaryTarget.getLocation();
        
        double knockback = plugin.getConfig().getDouble("context-abilities.combustion-nova.knockback-power", 1.5);
        double radius = plugin.getConfig().getDouble("context-abilities.combustion-nova.aoe-radius", 5);
        double damage = plugin.getConfig().getDouble("context-abilities.combustion-nova.damage", 4);
        int fireTicks = plugin.getConfig().getInt("context-abilities.combustion-nova.fire-duration", 100);

        // Massive explosion effect
        player.getWorld().spawnParticle(Particle.EXPLOSION, center, 3, 0.5, 0.5, 0.5, 0);
        player.getWorld().spawnParticle(Particle.FLAME, center, 100, 2, 2, 2, 0.1);
        player.getWorld().spawnParticle(Particle.LAVA, center, 30, 1.5, 1.5, 1.5, 0);
        player.getWorld().spawnParticle(Particle.SMOKE, center, 50, 2, 2, 2, 0.05);
        
        // Sound effects
        player.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.8f);
        player.getWorld().playSound(center, Sound.ENTITY_BLAZE_DEATH, 1.0f, 0.5f);
        
        // Affect nearby entities
        for (Entity entity : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (entity == player) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            
            // Knockback
            Vector knockbackDir = entity.getLocation().toVector()
                .subtract(center.toVector())
                .normalize()
                .multiply(knockback)
                .setY(0.5);
            entity.setVelocity(knockbackDir);
            
            // Damage and fire
            living.damage(damage, player);
            living.setFireTicks(fireTicks);
        }
        
        player.sendMessage(ChatColor.RED + "✦ " + ChatColor.GOLD + "COMBUSTION NOVA! " + ChatColor.YELLOW + "Enemies engulfed in flames!");
    }

    // ==================== Nether Mob Neutrality ====================

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityTarget(EntityTargetEvent event) {
        if (!(event.getTarget() instanceof Player player)) return;
        if (!StarItem.isHoldingStarType(player, StarType.FIRE)) return;
        Entity entity = event.getEntity();
        if (isNetherMob(entity) && !isExcludedMob(entity)) {
            event.setCancelled(true);
        }
    }

    private boolean isNetherMob(Entity entity) {
        return entity instanceof Blaze || entity instanceof Ghast || entity instanceof MagmaCube ||
               entity instanceof PigZombie || entity instanceof Piglin || entity instanceof PiglinBrute ||
               entity instanceof Hoglin || entity instanceof Zoglin || entity instanceof Strider ||
               entity instanceof WitherSkeleton;
    }

    private boolean isExcludedMob(Entity entity) {
        return entity instanceof Skeleton || entity instanceof Stray || entity instanceof Creeper ||
               entity instanceof Wither || entity instanceof EnderDragon || entity instanceof ElderGuardian ||
               entity instanceof Warden;
    }
}
