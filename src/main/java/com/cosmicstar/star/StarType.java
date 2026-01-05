package com.cosmicstar.star;

import org.bukkit.ChatColor;
import org.bukkit.Material;

import java.util.Arrays;
import java.util.List;

/**
 * Enum defining all Star types with their properties.
 */
public enum StarType {
    FIRE(
        "Fire Star",
        Material.FIRE_CHARGE,
        ChatColor.RED,
        Arrays.asList(
            ChatColor.GRAY + "Harness the power of flame",
            "",
            ChatColor.GOLD + "Passives:",
            ChatColor.YELLOW + "• Permanent Fire Resistance",
            ChatColor.YELLOW + "• Nether mobs are neutral",
            "",
            ChatColor.GOLD + "Ability:",
            ChatColor.YELLOW + "• Right-click: Ghast Fireball"
        )
    ),
    NATURE(
        "Nature Star",
        Material.EMERALD,
        ChatColor.GREEN,
        Arrays.asList(
            ChatColor.GRAY + "Channel the essence of life",
            "",
            ChatColor.GOLD + "Passives:",
            ChatColor.YELLOW + "• Permanent Regeneration II",
            "",
            ChatColor.GOLD + "Abilities:",
            ChatColor.YELLOW + "• Right-click grass: Consume for hunger",
            ChatColor.YELLOW + "• Right-click air: Heart Overflow"
        )
    ),
    WIND(
        "Wind Star",
        Material.PHANTOM_MEMBRANE,
        ChatColor.WHITE,
        Arrays.asList(
            ChatColor.GRAY + "Command the skies",
            "",
            ChatColor.GOLD + "Passives:",
            ChatColor.YELLOW + "• Infinite Wind Charges",
            "",
            ChatColor.GOLD + "Ability:",
            ChatColor.YELLOW + "• Right-click: Sky Launch & Flight"
        )
    ),
    WATER(
        "Water Star",
        Material.HEART_OF_THE_SEA,
        ChatColor.AQUA,
        Arrays.asList(
            ChatColor.GRAY + "Master the depths",
            "",
            ChatColor.GOLD + "Passives:",
            ChatColor.YELLOW + "• Permanent Water Breathing",
            ChatColor.YELLOW + "• Dolphin's Grace",
            "",
            ChatColor.GOLD + "Ability:",
            ChatColor.YELLOW + "• Auto Water Cushion on fall"
        )
    ),
    LIGHT(
        "Light Star",
        Material.SUNFLOWER,
        ChatColor.YELLOW,
        Arrays.asList(
            ChatColor.GRAY + "Wield the power of radiance",
            "",
            ChatColor.GOLD + "Abilities:",
            ChatColor.YELLOW + "• Right-click: Flashbang (blind enemies)",
            ChatColor.YELLOW + "• Sneak + Right-click: Sun Grasp"
        )
    ),
    SHADOW(
        "Shadow Star",
        Material.WITHER_ROSE,
        ChatColor.DARK_GRAY,
        Arrays.asList(
            ChatColor.GRAY + "Embrace the darkness",
            "",
            ChatColor.GOLD + "Passives:",
            ChatColor.YELLOW + "• 15 Hearts maximum health",
            ChatColor.YELLOW + "• Night invisibility (no armor)",
            "",
            ChatColor.GOLD + "Ability:",
            ChatColor.YELLOW + "• Right-click at night: Shadow Soldiers"
        )
    );

    private final String displayName;
    private final Material material;
    private final ChatColor color;
    private final List<String> lore;

    StarType(String displayName, Material material, ChatColor color, List<String> lore) {
        this.displayName = displayName;
        this.material = material;
        this.color = color;
        this.lore = lore;
    }

    public String getDisplayName() {
        return color + displayName;
    }

    public Material getMaterial() {
        return material;
    }

    public ChatColor getColor() {
        return color;
    }

    public List<String> getLore() {
        return lore;
    }

    public String getConfigKey() {
        return name().toLowerCase();
    }

    /**
     * Get StarType from its name (case-insensitive).
     */
    public static StarType fromString(String name) {
        for (StarType type : values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }
}
