package co.AronHuisIn.faithly;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

public class PlayerConfig {
    private final JavaPlugin plugin;
    private FileConfiguration playerConfig = null;
    private File configFile = null;

    public PlayerConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        saveDefaultConfig();
    }

    public void reloadConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "players.yml");
        }
        playerConfig = YamlConfiguration.loadConfiguration(configFile);
    }

    public FileConfiguration getConfig() {
        if (playerConfig == null) {
            reloadConfig();
        }
        return playerConfig;
    }

    public void saveConfig() {
        if (playerConfig == null || configFile == null) {
            return;
        }
        try {
            getConfig().save(configFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save players config to " + configFile.getName());
        }
    }

    public void saveDefaultConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "players.yml");
        }
        if (!configFile.exists()) {
            plugin.saveResource("players.yml", false);
        }
    }
}