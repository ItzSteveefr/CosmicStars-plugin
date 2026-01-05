package com.cosmicstar;

import com.cosmicstar.command.*;
import com.cosmicstar.gui.*;
import com.cosmicstar.listener.*;
import com.cosmicstar.manager.*;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * CosmicStarPlugin - Main plugin class
 * 
 * A Minecraft plugin featuring 6 unique craftable Stars
 * with passive effects and right-click abilities.
 * 
 * @author CosmicDev
 * @version 1.1.0
 */
public class CosmicStarPlugin extends JavaPlugin {

    private static CosmicStarPlugin instance;

    // Managers
    private CooldownManager cooldownManager;
    private StarManager starManager;
    private StarEffectManager effectManager;
    private CraftingManager craftingManager;

    // GUIs
    private StarRecipesGUI starRecipesGUI;
    private RecipeDetailGUI recipeDetailGUI;

    // Commands
    private CosmicTestCommand cosmicTestCommand;

    @Override
    public void onEnable() {
        instance = this;

        // Save default config
        saveDefaultConfig();

        // Initialize managers
        cooldownManager = new CooldownManager(this);
        starManager = new StarManager(this);
        effectManager = new StarEffectManager(this);
        craftingManager = new CraftingManager(this);

        // Initialize GUIs
        starRecipesGUI = new StarRecipesGUI(this);
        recipeDetailGUI = new RecipeDetailGUI(this);

        // Register listeners
        registerListeners();

        // Register commands
        registerCommands();

        getLogger().info("=================================");
        getLogger().info("CosmicStarPlugin v" + getDescription().getVersion() + " enabled!");
        getLogger().info("6 Stars loaded and ready.");
        getLogger().info("Commands: /star-recipes, /cosmic-test");
        getLogger().info("=================================");
    }

    @Override
    public void onDisable() {
        // Save cooldowns
        if (cooldownManager != null) {
            cooldownManager.saveCooldowns();
        }

        // Unregister recipes
        if (craftingManager != null) {
            craftingManager.unregisterAllRecipes();
        }

        getLogger().info("CosmicStarPlugin disabled. Cooldowns saved.");
    }

    /**
     * Register all event listeners.
     */
    private void registerListeners() {
        // Core enforcement listener
        getServer().getPluginManager().registerEvents(new EnforcementListener(this), this);

        // GUI listener
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);

        // Register cosmic test command as listener (for chat input)
        cosmicTestCommand = new CosmicTestCommand(this);
        getServer().getPluginManager().registerEvents(cosmicTestCommand, this);

        // Star-specific listeners
        if (getConfig().getBoolean("stars.fire.enabled", true)) {
            getServer().getPluginManager().registerEvents(new FireStarListener(this), this);
        }

        if (getConfig().getBoolean("stars.nature.enabled", true)) {
            getServer().getPluginManager().registerEvents(new NatureStarListener(this), this);
        }

        if (getConfig().getBoolean("stars.wind.enabled", true)) {
            getServer().getPluginManager().registerEvents(new WindStarListener(this), this);
        }

        if (getConfig().getBoolean("stars.water.enabled", true)) {
            getServer().getPluginManager().registerEvents(new WaterStarListener(this), this);
        }

        if (getConfig().getBoolean("stars.light.enabled", true)) {
            getServer().getPluginManager().registerEvents(new LightStarListener(this), this);
        }

        if (getConfig().getBoolean("stars.shadow.enabled", true)) {
            getServer().getPluginManager().registerEvents(new ShadowStarListener(this), this);
        }
    }

    /**
     * Register all commands.
     */
    private void registerCommands() {
        getCommand("star-recipes").setExecutor(new StarRecipesCommand(this));
        getCommand("cosmic-test").setExecutor(cosmicTestCommand);
    }

    // ==================== Getters ====================

    public static CosmicStarPlugin getInstance() {
        return instance;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public StarManager getStarManager() {
        return starManager;
    }

    public StarEffectManager getEffectManager() {
        return effectManager;
    }

    public CraftingManager getCraftingManager() {
        return craftingManager;
    }

    public StarRecipesGUI getStarRecipesGUI() {
        return starRecipesGUI;
    }

    public RecipeDetailGUI getRecipeDetailGUI() {
        return recipeDetailGUI;
    }
}
