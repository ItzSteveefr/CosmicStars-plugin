package com.cosmicstar.listener;

import com.cosmicstar.CosmicStarPlugin;
import com.cosmicstar.star.StarItem;
import com.cosmicstar.star.StarType;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Nature Star Listener
 * 
 * Passives:
 * - Regeneration II (handled by StarEffectManager)
 * 
 * Primary Abilities:
 * - Right-click grass: Consume for hunger
 * - Right-click air: Heart Overflow (temporary extra hearts)
 * 
 * Context-Sensitive Ability (v1.3):
 * - Entangling Roots: 4s sustained attack on same target roots them
 */
public class NatureStarListener implements Listener {

    private final CosmicStarPlugin plugin;
    private static final String HEART_OVERFLOW_KEY = "nature-heart-overflow";
    private static final String ROOTS_KEY = "nature-entangling-roots";
    private static final UUID HEART_MODIFIER_UUID = UUID.fromString("d7a2c1e8-5f3b-4a9c-8e6d-2b1a0c9f8e7d");

    // Track sustained attacks: PlayerUUID -> AttackTracker
    private final Map<UUID, AttackTracker> attackTrackers = new HashMap<>();

    private static class AttackTracker {
        UUID targetId;
        long firstHitTime;
        long lastHitTime;

        AttackTracker(UUID targetId) {
            this.targetId = targetId;
            this.firstHitTime = System.currentTimeMillis();
            this.lastHitTime = System.currentTimeMillis();
        }
    }

    public NatureStarListener(CosmicStarPlugin plugin) {
        this.plugin = plugin;
    }

    // ==================== Primary Abilities ====================

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() == null) return;
        Player player = event.getPlayer();

        boolean mainHandStar = StarItem.isStarType(player.getInventory().getItemInMainHand(), StarType.NATURE);
        boolean offHandStar = StarItem.isStarType(player.getInventory().getItemInOffHand(), StarType.NATURE);
        if (!mainHandStar && !offHandStar) return;
        if (event.getHand() == EquipmentSlot.HAND && !mainHandStar) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && !offHandStar) return;

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Block block = event.getClickedBlock();
            if (block != null && isGrassBlock(block.getType())) {
                consumeGrass(player, block);
                event.setCancelled(true);
            } else {
                activateHeartOverflow(player);
            }
        } else if (event.getAction() == Action.RIGHT_CLICK_AIR) {
            activateHeartOverflow(player);
        }
    }

    private void consumeGrass(Player player, Block block) {
        Material blockType = block.getType();
        if (blockType == Material.GRASS_BLOCK) {
            block.setType(Material.DIRT);
        } else {
            block.setType(Material.AIR);
        }

        int currentFood = player.getFoodLevel();
        float currentSaturation = player.getSaturation();
        player.setSaturation(Math.min(currentSaturation + 0.5f, (float) currentFood));
        if (currentSaturation < 1 || currentFood < 20) {
            player.setFoodLevel(Math.min(currentFood + 1, 20));
        }

        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 0.5, 0.5), 10, 0.3, 0.3, 0.3, 0);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_BURP, 0.5f, 1.2f);
        player.sendMessage(ChatColor.GREEN + "✦ You consumed the grass and feel nourished.");
    }

    private void activateHeartOverflow(Player player) {
        UUID playerId = player.getUniqueId();

        if (plugin.getCooldownManager().isOnCooldown(playerId, HEART_OVERFLOW_KEY)) {
            String remaining = plugin.getCooldownManager().formatRemainingTime(playerId, HEART_OVERFLOW_KEY);
            player.sendMessage(ChatColor.RED + "✦ Heart Overflow on cooldown: " + ChatColor.GOLD + remaining);
            return;
        }

        int extraHearts = plugin.getConfig().getInt("abilities.heart-overflow.extra-hearts", 4);
        int durationSeconds = plugin.getConfig().getInt("abilities.heart-overflow.duration", 60);
        int cooldownSeconds = plugin.getConfig().getInt("cooldowns.nature-heart-overflow", 1200);

        AttributeInstance maxHealth = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth == null) return;

        maxHealth.removeModifier(HEART_MODIFIER_UUID);
        AttributeModifier modifier = new AttributeModifier(
            HEART_MODIFIER_UUID, "nature_heart_overflow", extraHearts * 2.0, AttributeModifier.Operation.ADD_NUMBER
        );
        maxHealth.addModifier(modifier);

        plugin.getCooldownManager().setCooldown(playerId, HEART_OVERFLOW_KEY, cooldownSeconds);

        player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 1.5, 0), 15, 0.5, 0.5, 0.5, 0);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
        player.sendMessage(ChatColor.GREEN + "✦ " + ChatColor.GOLD + "Heart Overflow activated! " +
            ChatColor.GREEN + "+" + extraHearts + " hearts for " + durationSeconds + " seconds.");

        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline()) {
                    AttributeInstance attr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
                    if (attr != null) {
                        attr.removeModifier(HEART_MODIFIER_UUID);
                        if (player.getHealth() > attr.getValue()) player.setHealth(attr.getValue());
                    }
                    player.sendMessage(ChatColor.YELLOW + "✦ Heart Overflow has worn off.");
                }
            }
        }.runTaskLater(plugin, durationSeconds * 20L);
    }

    // ==================== Context-Sensitive: Entangling Roots ====================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (!StarItem.isHoldingStarType(player, StarType.NATURE)) return;
        if (!plugin.getConfig().getBoolean("context-abilities.entangling-roots.enabled", true)) return;

        UUID playerId = player.getUniqueId();
        UUID targetId = target.getUniqueId();

        int requiredDuration = plugin.getConfig().getInt("context-abilities.entangling-roots.attack-duration", 4) * 1000;
        double maxDistance = plugin.getConfig().getDouble("context-abilities.entangling-roots.max-distance", 6);

        // Check distance
        if (player.getLocation().distance(target.getLocation()) > maxDistance) {
            attackTrackers.remove(playerId);
            return;
        }

        AttackTracker tracker = attackTrackers.get(playerId);
        long now = System.currentTimeMillis();

        if (tracker == null || !tracker.targetId.equals(targetId) || (now - tracker.lastHitTime) > 2000) {
            // New tracking or target switched or gap too long
            attackTrackers.put(playerId, new AttackTracker(targetId));
            player.getWorld().spawnParticle(Particle.COMPOSTER, target.getLocation().add(0, 0.5, 0), 5, 0.3, 0.3, 0.3, 0);
        } else {
            tracker.lastHitTime = now;
            long elapsed = now - tracker.firstHitTime;

            // Progress particles
            int particleCount = (int) ((elapsed / (double) requiredDuration) * 15);
            player.getWorld().spawnParticle(Particle.COMPOSTER, target.getLocation().add(0, 0.5, 0), particleCount, 0.5, 0.5, 0.5, 0);

            if (elapsed >= requiredDuration) {
                // Check cooldown
                if (!plugin.getCooldownManager().isOnCooldown(playerId, ROOTS_KEY)) {
                    triggerEntanglingRoots(player, target);
                    int cooldown = plugin.getConfig().getInt("cooldowns.nature-entangling-roots", 20);
                    plugin.getCooldownManager().setCooldown(playerId, ROOTS_KEY, cooldown);
                }
                attackTrackers.remove(playerId);
            }
        }
    }

    private void triggerEntanglingRoots(Player player, LivingEntity target) {
        int rootDuration = plugin.getConfig().getInt("context-abilities.entangling-roots.root-duration", 60);
        int slownessLevel = plugin.getConfig().getInt("context-abilities.entangling-roots.slowness-level", 4);

        // Apply root effects
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, rootDuration, slownessLevel, false, true, true));
        target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, rootDuration, 128, false, false, false)); // Can't jump

        // Visual effects - vines wrapping around
        target.getWorld().spawnParticle(Particle.COMPOSTER, target.getLocation().add(0, 1, 0), 40, 0.5, 0.8, 0.5, 0.02);
        target.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, target.getLocation().add(0, 0.5, 0), 20, 0.3, 0.3, 0.3, 0);
        
        // Sound
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_GRASS_BREAK, 1.5f, 0.5f);
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_VINE_BREAK, 1.0f, 0.8f);

        player.sendMessage(ChatColor.GREEN + "✦ " + ChatColor.DARK_GREEN + "ENTANGLING ROOTS! " + ChatColor.GREEN + "Target immobilized!");
        
        if (target instanceof Player targetPlayer) {
            targetPlayer.sendMessage(ChatColor.DARK_GREEN + "✦ You are entangled by roots and cannot move!");
        }
    }

    private boolean isGrassBlock(Material material) {
        return material == Material.GRASS_BLOCK || material == Material.SHORT_GRASS ||
               material == Material.TALL_GRASS || material == Material.FERN || material == Material.LARGE_FERN;
    }
}
