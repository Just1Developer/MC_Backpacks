package net.justonedev.mc.backpacks.main.item;

import org.bukkit.potion.PotionEffectType;

public record PotionEffectConfig(
        PotionEffectType effect,
        int duration,
        int amplifier,
        boolean particles,
        boolean showIcon
) {}
