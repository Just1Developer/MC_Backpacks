package net.justonedev.mc.backpacks.main.item;

import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class ItemEffectInjection {

    private final Map<String, Consumer<Item>> modifiers;

    public ItemEffectInjection(final Plugin plugin) {
        modifiers = new HashMap<>();
    }

    public Item inject(Item item) {
        String modifier = item.getEffectInjectionKey();
        var function = modifiers.getOrDefault(modifier, null);
        if (function != null) {
            function.accept(item);
        }
        return item;
    }

}
