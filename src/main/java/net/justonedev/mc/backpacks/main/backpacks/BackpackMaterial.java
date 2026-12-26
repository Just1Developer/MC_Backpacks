package net.justonedev.mc.backpacks.main.backpacks;

import org.bukkit.Material;

public enum BackpackMaterial {
    LEATHER(1, "leather", "§fBackpack", Material.IRON_INGOT, 8),
    IRON(2, "iron", "§fBackpack", Material.GOLD_INGOT, 8),
    GOLD(3, "gold", "§fBackpack", Material.DIAMOND, 8),
    DIAMOND(5, "diamond", "§eBackpack", Material.NETHERITE_INGOT, 9),   // disabled
    NETHERITE(9, "netherite", "§bBackpack", Material.AXOLOTL_SPAWN_EGG, 9),
    ENDER(3, "ender", "§5Ender Backpack", Material.END_PORTAL_FRAME, 9);

    private final String displayName;
    private final String modelName;
    private final int rows;
    private final Material upgradeMaterial;
    private final int requiredAmountToUpgrade;

    BackpackMaterial(int rows, String modelName, String displayName, Material upgradeMaterial, int requiredAmountToUpgrade) {
        this.displayName = displayName;
        this.modelName = modelName;
        this.rows = rows;
        this.upgradeMaterial = upgradeMaterial;
        this.requiredAmountToUpgrade = requiredAmountToUpgrade;
    }

    public String getModelName() {
        return modelName;
    }

    public int getRows() {
        return rows;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getUpgradeMaterial() {
        return upgradeMaterial;
    }

    public int getRequiredAmountToUpgrade() {
        return requiredAmountToUpgrade;
    }

    public boolean hasPrevious() {
        return this != getPrevious();
    }

    public boolean hasNext() {
        return this != getNext();
    }

    public BackpackMaterial getPrevious() {
        return switch (this) {
            case IRON -> LEATHER;
            case GOLD -> IRON;
            case DIAMOND -> GOLD;
            case NETHERITE -> DIAMOND;
            default -> this;
        };
    }

    public BackpackMaterial getNext() {
        return switch (this) {
            case LEATHER -> IRON;
            case IRON -> GOLD;
            case GOLD -> DIAMOND;
            case DIAMOND -> NETHERITE;
            default -> this;
        };
    }
}
