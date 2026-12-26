package net.justonedev.mc.backpacks.main.resourcepack;

import org.bukkit.NamespacedKey;

public interface ResourceHandler {
    boolean shouldUseNewModels();
    String getResourceDomain();
    NamespacedKey getKey(String resourceKey);
}
