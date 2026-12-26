package net.justonedev.mc.backpacks.main.item;

import net.justonedev.mc.backpacks.main.BackpacksMain;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.Collection;
import java.util.Map;

public class Config {
    protected File file;

    public Config(File parentDirectory, String fileName) {
        this.file = new File(parentDirectory, fileName);
    }

    private void saveCfg(FileConfiguration config) {
        try {
            config.save(file);
        } catch (Exception e) {
            BackpacksMain.singleton().getLogger().severe("Error while saving config to " + file + ": " + e.getMessage() + System.lineSeparator() + e.fillInStackTrace());
        }
    }

    //region getOrDefault

    private static <T> void setIfNotNull(FileConfiguration config, String attribute, T value) {
        if (value != null) config.set(attribute, value);
    }

    private static <T> void setIfNotEmpty(FileConfiguration config, String attribute, Collection<T> value) {
        if (value != null && !value.isEmpty()) config.set(attribute, value);
    }

    private static <K, V> void setIfNotEmpty(FileConfiguration config, String attribute, Map<K, V> value) {
        if (value != null && !value.isEmpty()) config.set(attribute, value);
    }

    public static <T> T getOrDefault(FileConfiguration config, String attribute, T defaultValue) {
        var obj = config.get(attribute);
        if (obj == null) return defaultValue;
        if (defaultValue != null && obj.getClass() == defaultValue.getClass()) {
            //noinspection unchecked
            return (T) obj;
        }
        try {
            //noinspection unchecked
            return (T) obj;
        } catch (ClassCastException e) {
            return defaultValue;
        }
    }
}
