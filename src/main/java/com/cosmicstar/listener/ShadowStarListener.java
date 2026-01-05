package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Shadow Star Listener
 * 
 * Passives:
 * - 15 Hearts max health (handled by StarEffectManager)
 * - Night invisibility when no armor (handled by StarEffectManager)
 * - Zombies do NOT attack Shadow Star holders
 * 
 * Primary Ability:
 * - Shadow Soldiers: Summon 5 minions at night (10min cooldown)
 * 
 * Context-Sensitive Ability (v1.3):
 * - Void Step: Stay unseen for 6s, next move triggers blink teleport
 */
public class ShadowStarListener implements Listener {

    private final CosmicStarPlugin plugin;
    private static final String SOLDIERS_KEY = "shadow-soldiers";
    private static final String VOID_STEP_KEY = "shadow-void-step";
    private static final String SHADOW_SOLDIER_META = "shadow_soldier";
    private static final String SHADOW_OWNER_META = "shadow_owner";

    private final Map<UUID, List<Zombie>> activeSoldiers = new HashMap<>();
    
    // Track stealth for Void Step: PlayerUUID -> stealth start time
    private final Map<UUID, Long> stealthTrackers = new HashMap<>();
    private final Set<UUID> voidStepReady = new HashSet<>();

    public ShadowStarListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
        startStealthTask();
    }

    // ==================== Primary Ability: Shadow Soldiers ====================

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() == null) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        boolean mainHandStar = StarItem.isStarType(player.getInventory().getItemInMainHand(), StarType.SHADOW);
        boolean offHandStar = StarItem.isStarType(player.getInventory().getItemInOffHand(), StarType.SHADOW);
        if (!mainHandStar && !offHandStar) return;
        if (event.getHand() == EquipmentSlot.HAND && !mainHandStar) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && !offHandStar) return;

        summonShadowSoldiers(player);
    }

    // ==================== Zombie Aggro Fix ====================

    @EventHandler(priority = EventPriority.HIGH)
    public void onZombieTarget(EntityTargetEvent event) {
        if (!(event.getEntity() instanceof Zombie)) return;
        if (!(event.getTarget() instanceof Player player)) return;
        if (!StarItem.isHoldingStarType(player, StarType.SHADOW)) return;
        if (!plugin.getEffectManager().isNight(player)) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSoldierTargetOwner(EntityTargetEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) return;
        if (!zombie.hasMetadata(SHADOW_SOLDIER_META)) return;
        if (!(event.getTarget() instanceof Player player)) return;
        if (zombie.hasMetadata(SHADOW_OWNER_META)) {
            String ownerIdStr = zombie.getMetadata(SHADOW_OWNER_META).get(0).asString();
            if (player.getUniqueId().equals(UUID.fromString(ownerIdStr))) {
                event.setCancelled(true);
            }
        }
    }

    private void summonShadowSoldiers(Player player) {
        UUID playerId = player.getUniqueId();

        if (!plugin.getEffectManager().isNight(player)) {
            player.sendMessage(ChatColor.RED + "✦ Shadow Soldiers can only be summoned at night!");
            player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 5, 0.2, 0.2, 0.2, 0.01);
            return;
        }

        if (plugin.getCooldownManager().isOnCooldown(playerId, SOLDIERS_KEY)) {
            String remaining = plugin.getCooldownManager().formatRemainingTime(playerId, SOLDIERS_KEY);
            player.sendMessage(ChatColor.RED + "✦ Shadow Soldiers on cooldown: " + ChatColor.GOLD + remaining);
            return;
        }

        List<Zombie> existing = activeSoldiers.get(playerId);
        if (existing != null) {
            existing.removeIf(z -> z == null || z.isDead());
            if (!existing.isEmpty()) {
                player.sendMessage(ChatColor.YELLOW + "✦ You already have " + existing.size() + " active Shadow Soldiers!");
                return;
            }
        }

        int soldierCount = plugin.getConfig().getInt("abilities.shadow.soldier-count", 5);
        int duration = plugin.getConfig().getInt("abilities.shadow.soldier-duration", 60);
        int cooldown = plugin.getConfig().getInt("cooldowns.shadow-soldiers", 600);

        List<Zombie> soldiers = new ArrayList<>();
        Location playerLoc = player.getLocation();

        for (int i = 0; i < soldierCount; i++) {
            double angle = (2 * Math.PI * i) / soldierCount;
            double x = playerLoc.getX() + Math.cos(angle) * 2;
            double z = playerLoc.getZ() + Math.sin(angle) * 2;
            Location spawnLoc = new Location(playerLoc.getWorld(), x, playerLoc.getY(), z);

            Zombie soldier = playerLoc.getWorld().spawn(spawnLoc, Zombie.class, zombie -> {
                zombie.setCustomName(ChatColor.DARK_GRAY + "Shadow Soldier");
                zombie.setCustomNameVisible(true);
                zombie.setBaby(false);
                zombie.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, false));
                zombie.setMetadata(SHADOW_SOLDIER_META, new FixedMetadataValue(plugin, true));
                zombie.setMetadata(SHADOW_OWNER_META, new FixedMetadataValue(plugin, playerId.toString()));
                zombie.getEquipment().clear();
                zombie.setShouldBurnInDay(false);
                zombie.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0, false, false));
            });

            soldiers.add(soldier);
            player.getWorld().spawnParticle(Particle.SMOKE, spawnLoc.add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.05);
            player.getWorld().spawnParticle(Particle.SOUL, spawnLoc, 10, 0.2, 0.3, 0.2, 0.02);
        }

        activeSoldiers.put(playerId, soldiers);
        player.getWorld().playSound(playerLoc, Sound.ENTITY_WITHER_SPAWN, 0.5f, 1.5f);
        player.sendMessage(ChatColor.DARK_GRAY + "✦ " + ChatColor.GRAY + "You summoned " + soldierCount + " Shadow Soldiers!");

        plugin.getCooldownManager().setCooldown(playerId, SOLDIERS_KEY, cooldown);

        new BukkitRunnable() {
            @Override
            public void run() {
                despawnSoldiers(playerId);
                if (player.isOnline()) player.sendMessage(ChatColor.GRAY + "✦ Your Shadow Soldiers have returned to darkness.");
            }
        }.runTaskLater(plugin, duration * 20L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        List<Zombie> soldiers = activeSoldiers.get(player.getUniqueId());
        if (soldiers == null || soldiers.isEmpty()) return;
        if (!StarItem.isHoldingStarType(player, StarType.SHADOW)) return;
        for (Zombie soldier : soldiers) {
            if (soldier != null && !soldier.isDead()) soldier.setTarget(target);
        }
    }

    @EventHandler
    public void onSoldierDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!entity.hasMetadata(SHADOW_SOLDIER_META)) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
        entity.getWorld().spawnParticle(Particle.SMOKE, entity.getLocation().add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.05);
        entity.getWorld().spawnParticle(Particle.SOUL, entity.getLocation().add(0, 1, 0), 10, 0.2, 0.3, 0.2, 0.02);
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_PHANTOM_DEATH, 0.5f, 1.5f);
    }

    private void despawnSoldiers(UUID playerId) {
        List<Zombie> soldiers = activeSoldiers.remove(playerId);
        if (soldiers == null) return;
        for (Zombie soldier : soldiers) {
            if (soldier != null && !soldier.isDead()) {
                soldier.getWorld().spawnParticle(Particle.SMOKE, soldier.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.05);
                soldier.remove();
            }
        }
    }

    // ==================== Context-Sensitive: Void Step ====================

    private void startStealthTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    checkStealthStatus(player);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void checkStealthStatus(Player player) {
        if (!StarItem.isHoldingStarType(player, StarType.SHADOW)) {
            stealthTrackers.remove(player.getUniqueId());
            voidStepReady.remove(player.getUniqueId());
            return;
        }
        if (!plugin.getConfig().getBoolean("context-abilities.void-step.enabled", true)) return;

        UUID playerId = player.getUniqueId();
        boolean inStealth = isInStealthCondition(player);

        if (!inStealth) {
            stealthTrackers.remove(playerId);
            voidStepReady.remove(playerId);
            return;
        }

        long now = System.currentTimeMillis();
        int requiredDuration = plugin.getConfig().getInt("context-abilities.void-step.stealth-duration", 6) * 1000;

        Long startTime = stealthTrackers.get(playerId);
        if (startTime == null) {
            stealthTrackers.put(playerId, now);
        } else {
            long elapsed = now - startTime;
            
            // Progress particles
            if (elapsed > 2000 && !voidStepReady.contains(playerId)) {
                player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0, 1, 0), 3, 0.2, 0.2, 0.2, 0.01);
            }

            if (elapsed >= requiredDuration && !voidStepReady.contains(playerId)) {
                if (!plugin.getCooldownManager().isOnCooldown(playerId, VOID_STEP_KEY)) {
                    voidStepReady.add(playerId);
                    player.sendMessage(ChatColor.DARK_GRAY + "✦ " + ChatColor.GRAY + "Void Step ready... move to blink!");
                    player.getWorld().spawnParticle(Particle.SOUL, player.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.02);
                    player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 0.5f);
                }
            }
        }
    }

    private boolean isInStealthCondition(Player player) {
        // Must be night OR low light
        boolean isNight = plugin.getEffectManager().isNight(player);
        int lightLevel = player.getLocation().getBlock().getLightLevel();
        boolean isLowLight = lightLevel <= 7;
        
        return isNight || isLowLight;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        
        if (!voidStepReady.contains(playerId)) return;

        // Check if actual movement (not just head turn)
        if (event.getFrom().getBlockX() == event.getTo().getBlockX() &&
            event.getFrom().getBlockY() == event.getTo().getBlockY() &&
            event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        triggerVoidStep(player);
        voidStepReady.remove(playerId);
        stealthTrackers.remove(playerId);
        int cooldown = plugin.getConfig().getInt("cooldowns.shadow-void-step", 25);
        plugin.getCooldownManager().setCooldown(playerId, VOID_STEP_KEY, cooldown);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDamaged(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        // Taking damage breaks stealth
        stealthTrackers.remove(player.getUniqueId());
        voidStepReady.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerAttacks(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        // Attacking breaks stealth
        stealthTrackers.remove(player.getUniqueId());
        voidStepReady.remove(player.getUniqueId());
    }

    private void triggerVoidStep(Player player) {
        int blinkDistance = plugin.getConfig().getInt("context-abilities.void-step.blink-distance", 8);
        int speedDuration = plugin.getConfig().getInt("context-abilities.void-step.speed-duration", 40);
        int speedLevel = plugin.getConfig().getInt("context-abilities.void-step.speed-level", 1);

        Location startLoc = player.getLocation();
        Vector direction = startLoc.getDirection().normalize();
        
        // Find safe teleport location
        Location targetLoc = startLoc.clone();
        for (int i = 1; i <= blinkDistance; i++) {
            Location check = startLoc.clone().add(direction.clone().multiply(i));
            Block block = check.getBlock();
            Block above = check.clone().add(0, 1, 0).getBlock();
            
            if (block.isPassable() && above.isPassable()) {
                targetLoc = check;
            } else {
                break;
            }
        }

        // Shadow trail effect from start to end
        Vector trailDir = targetLoc.toVector().subtract(startLoc.toVector()).normalize();
        double distance = startLoc.distance(targetLoc);
        for (double d = 0; d < distance; d += 0.5) {
            Location trailLoc = startLoc.clone().add(trailDir.clone().multiply(d));
            player.getWorld().spawnParticle(Particle.SMOKE, trailLoc.add(0, 1, 0), 5, 0.1, 0.2, 0.1, 0.01);
            player.getWorld().spawnParticle(Particle.SOUL, trailLoc, 2, 0.1, 0.1, 0.1, 0.01);
        }

        // Teleport
        targetLoc.setYaw(startLoc.getYaw());
        targetLoc.setPitch(startLoc.getPitch());
        player.teleport(targetLoc);

        // Apply speed
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, speedDuration, speedLevel, false, true, true));

        // Arrival effect
        player.getWorld().spawnParticle(Particle.SMOKE, targetLoc.add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.05);
        player.getWorld().spawnParticle(Particle.SOUL, targetLoc, 15, 0.3, 0.5, 0.3, 0.03);
        
        // Sound
        player.getWorld().playSound(startLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 0.8f);
        player.getWorld().playSound(targetLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);

        player.sendMessage(ChatColor.DARK_GRAY + "✦ " + ChatColor.GRAY + "VOID STEP! " + ChatColor.DARK_GRAY + "You blink through the shadows!");
    }
}
