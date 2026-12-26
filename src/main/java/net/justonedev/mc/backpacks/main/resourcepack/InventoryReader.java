package net.justonedev.mc.backpacks.main.resourcepack;

import net.justonedev.mc.backpacks.main.Backpacks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.InventoryView;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryReader {
    private InventoryReader() { }

    private static final Map<Class<?>, Method> GET_TITLE_CACHE = new ConcurrentHashMap<>();

    // For cross-version, since it's a different type depending on the version (class vs interface)
    public static String getInventoryViewTitle(Object inventoryView) {
        if (Backpacks.getResourceHandler().shouldUseNewModels()) {
            return getNewViewTitle((InventoryView) inventoryView);
        } else {
            return safeGetViewTitle(inventoryView);
        }
    }

    private static String getNewViewTitle(InventoryView inventoryView) {
        try {
            Method m = inventoryView.getClass().getMethod("title");
            Component component = (Component) m.invoke(inventoryView);
            return PlainTextComponentSerializer.plainText().serialize(component);
        } catch (NoSuchMethodException | InvocationTargetException | IllegalAccessException e) {
            //noinspection deprecation
            return inventoryView.getTitle();
        }
    }

    /**
     * Gets InventoryView title in a way that works whether InventoryView is an interface or a class
     * (avoids invokeinterface/invokevirtual bytecode mismatch by using reflection).
     *
     * @author Just1Developer
     * @author ChatGPT
     */
    private static String safeGetViewTitle(Object inventoryView) {
        try {
            Method m = GET_TITLE_CACHE.computeIfAbsent(inventoryView.getClass(), cls -> {
                try {
                    return cls.getMethod("getTitle");
                } catch (NoSuchMethodException ex) {
                    return null;
                }
            });

            if (m == null) return "";

            Object result = m.invoke(inventoryView);
            return (result != null) ? result.toString() : "";

        } catch (Exception e) {
            Backpacks.singleton().getLogger().warning("Failed to get title from inventoryView, please contact the JustOneDeveloper if this issue is reproducible.");
            return "";
        }
    }
}
