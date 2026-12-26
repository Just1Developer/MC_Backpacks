package net.justonedev.mc.backpacks.main.item;

import org.bukkit.enchantments.Enchantment;

public record EnchantmentConfig(
        Enchantment enchantment,
        int level
) {}
