package com.familylink;

import com.familylink.commands.FamilyChatCommand;
import com.familylink.commands.FamilyCommand;
import com.familylink.commands.SOSCommand;
import com.familylink.commands.TpKidCommand;
import com.familylink.listeners.DeathListener;
import com.familylink.listeners.JoinQuitListener;
import com.familylink.listeners.RespawnListener;
import com.familylink.managers.CooldownManager;
import com.familylink.managers.DatabaseManager;
import com.familylink.managers.FamilyManager;
import com.familylink.tasks.ProximityCheckTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

public class FamilyLink extends JavaPlugin {

    private static FamilyLink instance;
    private DatabaseManager databaseManager;
    private FamilyManager familyManager;
    private CooldownManager cooldownManager;
    private MiniMessage miniMessage;
    private ProximityCheckTask proximityTask;

    @Override
    public void onEnable() {
        instance = this;

        // Save default config
        saveDefaultConfig();

        // Initialize MiniMessage for text formatting
        miniMessage = MiniMessage.miniMessage();

        // Initialize managers
        databaseManager = new DatabaseManager(this);
        if (!databaseManager.initialize()) {
            getLogger().severe("Failed to initialize database! Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        cooldownManager = new CooldownManager();
        familyManager = new FamilyManager(this, databaseManager);
        familyManager.loadAllFamilies();

        // Register commands
        registerCommands();

        // Register listeners
        registerListeners();

        // Start proximity check task
        startProximityTask();

        getLogger().info("FamilyLink v" + getDescription().getVersion() + " enabled!");
        getLogger().info("Real parental controls for Minecraft families.");
    }

    @Override
    public void onDisable() {
        // Stop proximity task
        if (proximityTask != null) {
            proximityTask.cancel();
        }

        // Close database
        if (databaseManager != null) {
            databaseManager.close();
        }

        getLogger().info("FamilyLink disabled.");
    }

    private void registerCommands() {
        var familyCmd = getCommand("family");
        if (familyCmd != null) {
            FamilyCommand familyCommand = new FamilyCommand(this);
            familyCmd.setExecutor(familyCommand);
            familyCmd.setTabCompleter(familyCommand);
        }

        var tpkidCmd = getCommand("tpkid");
        if (tpkidCmd != null) {
            TpKidCommand tpKidCommand = new TpKidCommand(this);
            tpkidCmd.setExecutor(tpKidCommand);
            tpkidCmd.setTabCompleter(tpKidCommand);
        }

        var sosCmd = getCommand("sos");
        if (sosCmd != null) {
            sosCmd.setExecutor(new SOSCommand(this));
        }

        var fcCmd = getCommand("fc");
        if (fcCmd != null) {
            fcCmd.setExecutor(new FamilyChatCommand(this));
        }
    }

    private void registerListeners() {
        var pm = getServer().getPluginManager();
        pm.registerEvents(new DeathListener(this), this);
        pm.registerEvents(new RespawnListener(this), this);
        pm.registerEvents(new JoinQuitListener(this), this);
    }

    private void startProximityTask() {
        int interval = getConfig().getInt("proximity.check-interval", 60) * 20; // Convert to ticks
        proximityTask = new ProximityCheckTask(this);
        proximityTask.runTaskTimer(this, interval, interval);
    }

    /**
     * Get a formatted message from config
     */
    public Component getMessage(String key) {
        String prefix = getConfig().getString("messages.prefix", "");
        String message = getConfig().getString("messages." + key, "<red>Missing message: " + key + "</red>");
        return miniMessage.deserialize(prefix + message);
    }

    /**
     * Get a formatted message with placeholders
     */
    public Component getMessage(String key, Map<String, String> placeholders) {
        String prefix = getConfig().getString("messages.prefix", "");
        String message = getConfig().getString("messages." + key, "<red>Missing message: " + key + "</red>");

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("%" + entry.getKey() + "%", entry.getValue());
        }

        return miniMessage.deserialize(prefix + message);
    }

    /**
     * Get a raw message without prefix (for special formatting)
     */
    public Component getMessageRaw(String key, Map<String, String> placeholders) {
        String message = getConfig().getString("messages." + key, "<red>Missing message: " + key + "</red>");

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("%" + entry.getKey() + "%", entry.getValue());
        }

        return miniMessage.deserialize(message);
    }

    public static FamilyLink getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public FamilyManager getFamilyManager() {
        return familyManager;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public MiniMessage getMiniMessage() {
        return miniMessage;
    }
}
