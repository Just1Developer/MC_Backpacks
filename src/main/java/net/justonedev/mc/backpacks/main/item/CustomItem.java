package net.justonedev.mc.backpacks.main.item;

import net.justonedev.mc.backpacks.main.resourcepack.ModelDataInformation;
import org.bukkit.Material;

public class CustomItem extends CraftableItem {
    // Dye is suboptimal because of entity interaction with collar coloring. Sticks and such have problems with furnace fuel and villager trading.
    // Candidates are: prismarine shards / crystals, netherite scrap, turtle and dog scutes (i think?)
    private static final Material DEFAULT_MATERIAL = Material.PRISMARINE_SHARD;

    public CustomItem(String modelName) {
        super(DEFAULT_MATERIAL);
        withModel(ModelDataInformation.withName(modelName));
    }
}
