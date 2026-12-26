package net.justonedev.mc.backpacks.main.backpacks;

import net.justonedev.mc.backpacks.main.item.Config;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class BackpacksConfig extends Config {
    private boolean enableBackpacks = true;
    private boolean enableEnderBackpacks = true;
    private boolean allowBackpacksInBackpacks = false;

    public BackpacksConfig(File pluginDirectory) {
        super(pluginDirectory, "config.yml");
        read();
    }

    public void read() {
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        enableBackpacks = getOrDefault(cfg, "enableBackpacks", true);
        enableEnderBackpacks = getOrDefault(cfg, "enableEnderBackpacks", true);
        allowBackpacksInBackpacks = getOrDefault(cfg, "allowBackpacksInBackpacks", false);
    }

    public boolean isEnableBackpacks() {
        return enableBackpacks;
    }

    public boolean isEnableEnderBackpacks() {
        return enableEnderBackpacks;
    }

    public boolean isAllowBackpacksInBackpacks() {
        return allowBackpacksInBackpacks;
    }
}
