# CosmicStarPlugin

## Introduction

Welcome to CosmicStarPlugin! This plugin enhances your Minecraft SMP experience by introducing six powerful, craftable **Stars**, each granting unique passive effects and potent abilities. Designed for PaperMC 1.21.1 and above, this plugin offers a new layer of strategy and power for players to explore.

## Features

There are six unique Stars to discover, each with its own theme, passive bonuses, and special abilities that can turn the tide of battle.

---

### 🔥 The Fire Star

Forged in the heat of the Nether, the Fire Star grants its wielder mastery over flames.

*   **Passive Effects:**
    *   **Fire Resistance:** You are immune to all forms of fire damage.
    *   **Nether Kinship:** Most Nether mobs will not attack you unless provoked.
*   **Primary Ability (Right-Click): Ghast Fireball**
    *   Launch a destructive fireball, just like a Ghast.
    *   *Cooldown: 30 seconds*
*   **Context-Sensitive Ability: Combustion Nova**
    *   Landing three consecutive critical hits on a single enemy triggers a massive fiery explosion, damaging and igniting all nearby foes.
    *   *Cooldown: 30 seconds*

---

### 🌿 The Nature Star

Embodying the life force of the Overworld, the Nature Star is a source of vitality and control.

*   **Passive Effect:**
    *   **Regeneration:** You constantly regenerate health.
*   **Primary Abilities (Right-Click):**
    *   **Consume (on grass/plants):** Consume a plant block to restore your hunger.
    *   **Heart Overflow (in air):** Gain a significant boost of temporary extra hearts.
    *   *Cooldown: 20 minutes*
*   **Context-Sensitive Ability: Entangling Roots**
    *   Sustaining an attack on the same enemy for 4 seconds will cause roots to burst from the ground, immobilizing them completely.
    *   *Cooldown: 20 seconds*

---

### 💨 The Wind Star

Harnessing the power of the sky, the Wind Star offers unparalleled mobility and control over the air.

*   **Passive Effect:**
    *   **Feather Fall:** You are immune to fall damage.
*   **Primary Ability (Right-Click): Sky Launch**
    *   Launch yourself high into the sky and gain controlled flight for 8 seconds.
    *   *Cooldown: 60 seconds*
*   **Context-Sensitive Ability: Gale Blast**
    *   After deflecting two projectiles, you can unleash a powerful cone of wind that knocks back enemies and destroys incoming projectiles.
    *   *Cooldown: 15 seconds*

---

### 💧 The Water Star

Drawing from the depths of the ocean, the Water Star is a symbol of defense and adaptation.

*   **Passive Effects:**
    *   **Water Breathing:** You can breathe indefinitely underwater.
    *   **Dolphin's Grace:** You gain a significant speed boost while swimming.
*   **Primary Ability: Water Cushion**
    *   When falling from a great height, a pool of water will automatically appear beneath you to break your fall.
*   **Context-Sensitive Ability: Hydro Shield**
    *   When your health drops dangerously low, a shield of water forms around you, granting you defensive buffs and slowing nearby enemies.
    *   *Cooldown: 60 seconds*

---

### ☀️ The Light Star

A beacon of pure energy, the Light Star allows its user to command the power of the sun itself.

*   **Primary Ability (Right-Click): Sun Grasp**
    *   Arm your next melee attack with the power of the sun. Your next hit will deal massive bonus fire damage to your target.
    *   *Cooldown: 10 minutes*
*   **Context-Sensitive Ability: Solar Flare**
    *   After standing in direct sunlight for 5 seconds, you will emit a blinding flash of light, revealing and disorienting all nearby enemies.
    *   *Cooldown: 45 seconds*

---

### 🌑 The Shadow Star

Born from darkness, the Shadow Star offers stealth, subterfuge, and control over undead minions.

*   **Passive Effects:**
    *   **Nocturnal Invisibility:** At night, you become invisible if you are not wearing armor.
    *   **Undead Allegiance:** Zombies will not attack you.
*   **Primary Ability (Right-Click): Shadow Soldiers**
    *   Summon a squad of loyal Shadow Soldiers to fight for you. This ability can only be used at night.
    *   *Cooldown: 10 minutes*
*   **Context-Sensitive Ability: Void Step**
    *   After remaining unseen in the shadows for 6 seconds, your next movement will be a short-range teleport, allowing you to close gaps or escape instantly.
    *   *Cooldown: 25 seconds*

## Crafting Recipes

All recipes are centered around a **Nether Star**. The default recipes are shown below, but they can be fully customized in the `config.yml` file.

To view the recipes in-game, use the `/star-recipes` command.

*   **Fire Star:** Nether Star, Blaze Powder, Magma Cream, Fire Charge, Netherite Ingot.
*   **Nature Star:** Nether Star, Oak Leaves, Golden Apple, Emerald Block, Moss Block.
*   **Wind Star:** Nether Star, Feather, Phantom Membrane, Elytra, Diamond Block.
*   **Water Star:** Nether Star, Prismarine Shard, Heart of the Sea, Conduit, Diamond Block.
*   **Light Star:** Nether Star, Glowstone Dust, Sunflower, End Crystal, Gold Block.
*   **Shadow Star:** Nether Star, Coal Block, Wither Rose, Dragon Egg, Obsidian.

## Commands

| Command         | Description                                     | Permission                      | Default  |
| --------------- | ----------------------------------------------- | ------------------------------- | -------- |
| `/star-recipes` | Opens a GUI to view all Star crafting recipes. | `cosmicstar.command.recipes`    | Everyone |
| `/cosmic-test`  | A command for testing plugin features.          | `cosmicstar.command.test`       | OP Only  |

## Configuration

The plugin's behavior can be customized in the `config.yml` file, located in `/plugins/CosmicStarPlugin/`.

You can configure:
*   Enable or disable each of the six Stars individually.
*   Change all crafting recipes to your liking.
*   Adjust the cooldowns for every ability.
*   Fine-tune ability parameters, such as damage, duration, and range.

## Installation

1.  Download the latest `CosmicStarPlugin-x.x.x.jar` from the releases page.
2.  Ensure you are running a **PaperMC** server for Minecraft version **1.21.1 or newer**.
3.  Place the downloaded `.jar` file into your server's `/plugins` directory.
4.  Restart or reload your server.
5.  (Optional) Modify the `config.yml` file to customize the plugin to your needs.
