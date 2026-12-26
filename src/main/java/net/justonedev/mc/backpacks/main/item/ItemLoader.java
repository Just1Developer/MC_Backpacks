package net.justonedev.mc.backpacks.main.item;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.justonedev.mc.backpacks.main.BackpacksMain;
import net.justonedev.mc.backpacks.main.backpacks.Backpacks;
import net.justonedev.mc.backpacks.main.fetcher.ItemFetchResult;
import net.justonedev.mc.backpacks.main.fetcher.ItemFetcher;
import net.justonedev.mc.backpacks.main.resourcepack.ModelDataInformation;
import net.justonedev.mc.backpacks.main.resourcepack.ResourceHandler;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ItemLoader {

    private static final String PACK_INFO_KEY_LINK = "link";
    private static final String PACK_INFO_KEY_HASH = "sha1";

    private static final String KEY_MATERIAL = "material";
    private static final String KEY_DISPLAY_NAME = "displayName";
    private static final String KEY_LORE = "lore";
    private static final String KEY_ITEM_TAGS = "tags";
    private static final String KEY_MODEL = "model";
    private static final String KEY_MODEL_ID = "modelId";
    private static final String KEY_HIDE_EFFECTS = "hideEffects";
    private static final String KEY_LEAVE_EMPTY_BUCKET = "leaveEmptyBucket";
    private static final String KEY_CRAFTABLE = "craftable";
    private static final String KEY_UNSHAPED_INGREDIENTS = "unshapedIngredients";
    private static final String KEY_CRAFT_SHAPE = "shape";
    private static final String KEY_INGREDIENT_MAPPINGS = "ingredientMappings";
    private static final String KEY_CRAFT_AMOUNT = "craftAmount";
    private static final String KEY_IGNORE_STACK_SIZE = "ignoreMaxStackSize";
    private static final String KEY_ENCHANTMENTS = "enchantments";
    private static final String KEY_SOUND_EFFECTS = "sounds";
    private static final String KEY_POTION_EFFECTS = "potionEffects";
    private static final String KEY_EFFECT_INJECTION_KEY = "effectInjectionKey";

    private final ItemFetcher itemFetcher;
    private final ResourceHandler resourceHandler;
    private final ItemEffectInjection itemEffectInjection;
    private final File parentFolder;

    private final List<Item> loadedItems;
    private final List<NamespacedKey> craftKeys;

    public ItemLoader(ResourceHandler resourceHandler, ItemEffectInjection itemEffectInjection, File parentFolder) {
        this.resourceHandler = resourceHandler;
        this.itemEffectInjection = itemEffectInjection;
        this.parentFolder = parentFolder;
        this.itemFetcher = new ItemFetcher(parentFolder);
        loadedItems = new ArrayList<>();
        craftKeys = new ArrayList<>();
    }

    public void loadItems() {
        loadItems(true, false);
    }

    public void loadItemsFromCode() {
        this.loadedItems.clear();
        this.craftKeys.forEach(key -> Bukkit.getOnlinePlayers().forEach(player -> player.undiscoverRecipe(key)));
        this.craftKeys.clear();
        for (Item item : BackpacksMain.backpacks.generateDefaultItems()) {
            this.loadedItems.add(item);
            if (item instanceof CraftableItem craftableItem) {
                System.out.println("Is Craftable: " + craftableItem.getDisplayName() + ", " + craftableItem.getMaterial());
                if (craftableItem.hasShapedRecipe()) {
                    System.out.println("Even has shaped recipe: " + craftableItem.getShapedKey().toString());
                    craftKeys.add(craftableItem.getShapedKey());
                    craftableItem.registerRecipe();
                }
                else if (craftableItem.hasUnshapedRecipe()) craftKeys.add(craftableItem.getUnshapedKey());
            }
        }
        System.out.println("Loaded %d items with %d craft keys".formatted(this.loadedItems.size(), this.craftKeys.size()));
    }

    public void reloadItems() {
        BackpacksMain.singleton().getLogger().info("Reloading Duplo Items...");
        loadItems(false, true);
    }

    private void loadItems(boolean resetOnFailure, boolean unloadItems) {
        ItemFetchResult result = itemFetcher.fetch();
        if (result.isUpToDate()) {
            BackpacksMain.singleton().getLogger().info("Loaded items are already up to date. Skipping...");
            return;
        }
        if (result.isError()) {
            BackpacksMain.singleton().getLogger().info("Failed to load items.");
            if (resetOnFailure) {
                BackpacksMain.setDefaultResourcePack();
                loadItemsFrom(parentFolder);
            }
            return;
        }

        BackpacksMain.singleton().getLogger().info("Loading items. Unloading old: " + unloadItems);
        if (unloadItems) unloadItems();
        readPackInfo(result.packInfo());
        for (File file : result.items()) {
            loadItem(file);
        }
        discoverRecipes();
        result.wipe();
    }

    private void loadItemsFrom(File parentFolder) {
        boolean recreate = !parentFolder.exists() && parentFolder.mkdirs();

        File[] files = parentFolder.listFiles();
        recreate |= files == null || files.length == 0;
        if (recreate) saveDefaultItems(parentFolder);
        files = parentFolder.listFiles(file -> file.getName().matches(".*\\.ya?ml$"));

        if (files == null) return;
        for (File file : files) {
            try {
                loadItem(file);
            } catch (Exception e) {
                BackpacksMain.singleton().getLogger().severe("Error while loading %s, skipping..: %s%n%s".formatted(file.getName(), e, e.fillInStackTrace()));
            }
        }
        discoverRecipes();
    }

    private void discoverRecipes() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            for (NamespacedKey namespacedKey : craftKeys) {
                player.discoverRecipe(namespacedKey);
            }
        }
    }

    public void unloadItems() {
        for (Item item : loadedItems) {
            if (item instanceof CraftableItem craftableItem) {
                craftableItem.unregisterRecipe();
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            for (NamespacedKey namespacedKey : craftKeys) {
                player.undiscoverRecipe(namespacedKey);
            }
        }
        loadedItems.clear();
        craftKeys.clear();
    }

    private void readPackInfo(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        String link = getOrDefault(config, PACK_INFO_KEY_LINK, null);
        String hash = getOrDefault(config, PACK_INFO_KEY_HASH, null);
        // keep as hardcoded values
        if (hash == null || link == null) return;
        BackpacksMain.setResourcePack(link, hash);
    }

    private void loadItem(File file) {
        BackpacksMain.singleton().getLogger().info("Loading " + file.getName());
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        Material material = Registry.MATERIAL.get(Objects.requireNonNull(NamespacedKey.fromString(getOrDefault(config, KEY_MATERIAL, ""))));
        String customDisplayName = getOrDefault(config, KEY_DISPLAY_NAME, null);
        String effectInjectionKey = getOrDefault(config, KEY_EFFECT_INJECTION_KEY, null);
        List<String> lore = getOrDefault(config, KEY_LORE, null);
        String model = getOrDefault(config, KEY_MODEL, null);
        Integer modelId = getOrDefault(config, KEY_MODEL_ID, null);
        boolean hideEffects = getOrDefault(config, KEY_HIDE_EFFECTS, false);
        boolean leaveEmptyBucket = getOrDefault(config, KEY_LEAVE_EMPTY_BUCKET, false);

        boolean craftable = getOrDefault(config, KEY_CRAFTABLE, false);
        boolean ignoreMaxStackSize = getOrDefault(config, KEY_IGNORE_STACK_SIZE, false);

        Item item = craftable ? new CraftableItem(material) : new Item(material);
        if (customDisplayName != null) item.withDisplayName(customDisplayName);
        if (lore != null) item.withLore(lore.toArray(new String[0]));
        if (model != null) item.withModel(ModelDataInformation.withName(model));
        else if (modelId != null) item.withModel(ModelDataInformation.withInteger(modelId));
        if (hideEffects) item.withHiddenEffects();
        if (ignoreMaxStackSize) item.withMeta(meta -> meta.setMaxStackSize(64));
        if (effectInjectionKey != null) item.withEffectInjectionKey(effectInjectionKey);

        List<EnchantmentConfig> enchants = getEnchants(config);
        for (EnchantmentConfig enchantmentConfig : enchants) {
            item.withEnchantment(enchantmentConfig.enchantment(), enchantmentConfig.level());
        }

        List<SoundConfig> sounds = getSoundEffects(config);
        for (SoundConfig sound : sounds) {
            item.withSoundEffect(sound.name(), sound.volume());
        }

        List<PotionEffectConfig> potionEffects = getPotionEffects(config);
        item.withPotionEffects(
                potionEffects.stream()
                        .map(cfg -> new PotionEffect(cfg.effect(), cfg.duration(), cfg.amplifier(), false, cfg.particles(), cfg.showIcon()))
                        .toArray(PotionEffect[]::new)
        );

        if (craftable) {
            List<String> ingredients = getOrDefault(config, KEY_UNSHAPED_INGREDIENTS, null);
            List<String> shape = getOrDefault(config, KEY_CRAFT_SHAPE, null);

            ConfigurationSection section = config.getConfigurationSection(KEY_INGREDIENT_MAPPINGS);
            Map<Character, String> ingredientMappings = new HashMap<>();
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    ingredientMappings.put(key.charAt(0), section.getString(key));
                }
            }

            CraftableItem craftableItem = (CraftableItem) item;
            if (leaveEmptyBucket) craftableItem.leaveEmptyBucket();

            if (ingredients != null) craftableItem
                    .withIngredients(ingredients.stream().map(Material::getMaterial).toArray(Material[]::new))
                    .withUnshapedRecipeKey(getCraftKey(craftableItem));
            else if (shape != null) {
                craftableItem
                        .withRecipeShape(shape.toArray(new String[0]))
                        .withShapedRecipeKey(getCraftKey(craftableItem));
                for (var ingredient : ingredientMappings.entrySet()) {
                    craftableItem.withIngredient(ingredient.getKey(), Material.getMaterial(ingredient.getValue()));
                }
            }
            craftableItem.withCraftCount(getOrDefault(config, KEY_CRAFT_AMOUNT, 1));
        }
        itemEffectInjection.inject(item);
        if (craftable) ((CraftableItem) item).registerRecipe();
        loadedItems.add(item);
    }

    private List<EnchantmentConfig> getEnchants(FileConfiguration config) {
        return config.getMapList(KEY_ENCHANTMENTS)
                .stream()
                .map(map -> new EnchantmentConfig(
                        RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)
                                .get(Objects.requireNonNull(NamespacedKey.fromString(map.get("enchantment").toString()))),
                        ((Number) map.get("level")).intValue()
                ))
                .toList();
    }

    private List<SoundConfig> getSoundEffects(FileConfiguration config) {
        return config.getMapList(KEY_SOUND_EFFECTS)
                .stream()
                .map(map -> new SoundConfig(
                        (String) map.get("name"),
                        ((Number) map.get("volume")).floatValue(),
                        ((Number) map.get("pitch")).floatValue()
                ))
                .toList();
    }

    private List<PotionEffectConfig> getPotionEffects(FileConfiguration config) {
        return config.getMapList(KEY_POTION_EFFECTS)
                .stream()
                .map(map -> new PotionEffectConfig(
                        Registry.EFFECT.get(Objects.requireNonNull(NamespacedKey.fromString(map.get("effect").toString().toLowerCase()))),
                        ((Number) map.get("duration")).intValue(),
                        ((Number) map.get("amplifier")).intValue(),
                        ((Boolean) map.get("particles")),
                        ((Boolean) map.get("showIcon"))
                ))
                .toList();
    }

    private NamespacedKey getCraftKey(CraftableItem craftableItem) {
        String baseName = craftableItem.getModelDataInformation().hasModelName()
                ? craftableItem.getModelDataInformation().getModelName().toLowerCase().replaceAll("[^a-z\\d_./-]", "")
                : "custom_recipe";
        NamespacedKey key;
        int i = 0;
        do {
            String name = i == 0 ? baseName : baseName + "_" + i;
            key = resourceHandler.getKey(name);
            i++;

        } while (Bukkit.getRecipe(key) != null);
        craftKeys.add(key);
        return key;
    }

    private void saveItem(File file, Item item) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        config.set(KEY_MATERIAL, item.getMaterial().getKey().toString());
        setIfNotNull(config, KEY_DISPLAY_NAME, item.getDisplayName());
        setIfNotEmpty(config, KEY_LORE, item.getItemLore().stream().map(TextComponent::content).toList());
        Map<String, Object> mappedTags = new HashMap<>();
        item.getTags().forEach((key, value) -> {
            mappedTags.put(key.getKey(), value);
        });
        setIfNotEmpty(config, KEY_ITEM_TAGS, mappedTags);
        ModelDataInformation data = item.getModelDataInformation();
        if (data.hasModelName()) setIfNotNull(config, KEY_MODEL, data.getModelName());
        if (data.hasModelInteger()) setIfNotNull(config, KEY_MODEL_ID, data.getModelInteger());
        config.set(KEY_IGNORE_STACK_SIZE, item.isIgnoreMaxStackSize());
        config.set(KEY_HIDE_EFFECTS, item.isHideEffects());
        setIfNotNull(config, KEY_EFFECT_INJECTION_KEY, item.getEffectInjectionKey());

        config.set(KEY_ENCHANTMENTS, item.getRegisteredEnchants().stream()
                .map(enchant -> Map.of(
                        "enchantment", enchant.enchantment().getKey().toString(),
                        "level", enchant.level()
                ))
                .toList());

        config.set(KEY_SOUND_EFFECTS, item.getRegisteredSounds().stream()
                .map(sound -> Map.of(
                        "name", sound.name(),
                        "volume", sound.volume(),
                        "pitch", sound.pitch()
                ))
                .toList());

        config.set(KEY_POTION_EFFECTS, item.getRegisteredPotionEffects().stream()
                .map(effect -> Map.of(
                        "effect", effect.effect().getKey().toString(),
                        "amplifier", effect.amplifier(),
                        "duration", effect.duration(),
                        "particles", effect.particles(),
                        "showIcon", effect.showIcon()
                ))
                .toList());

        if (item instanceof CraftableItem craftableItem) {
            config.set(KEY_CRAFTABLE, true);
            config.set(KEY_LEAVE_EMPTY_BUCKET, craftableItem.isLeaveEmptyBucket());
            if (craftableItem.hasUnshapedRecipe()) {
                List<String> ingredients = new ArrayList<>();
                for (var entry : craftableItem.getShapelessMaterials().entrySet()) {
                    for (int i = 0; i < entry.getValue(); i++) {
                        ingredients.add(entry.getKey().toString());
                    }
                }
                setIfNotEmpty(config, KEY_UNSHAPED_INGREDIENTS, ingredients);
            }
            if (craftableItem.hasShapedRecipe()) {
                config.set(KEY_CRAFT_SHAPE, craftableItem.getShape());
                Map<String, String> mappings = new HashMap<>();
                craftableItem.getMappedMaterials().forEach((key, value) ->
                        mappings.put(key.toString(), value.name())
                );
                config.set(KEY_INGREDIENT_MAPPINGS, mappings);
            }
            setIfNotNull(config, KEY_CRAFT_AMOUNT, craftableItem.getCraftCount());
        }

        BackpacksMain.singleton().getLogger().info("Done. Saving...");
        saveCfg(config, file);
    }

    public void saveDefaultItems(File folder) {
        BackpacksMain.singleton().getLogger().info("Saving default items...");
        for (Item item : BackpacksMain.generateDefaultItems()) {
            BackpacksMain.singleton().getLogger().info("Loading " + item.getDisplayName());
            File file = new File(folder, "%s.yml".formatted(item.getModelDataInformation().getModelName()));
            saveItem(file, item);
        }
    }

    private static void saveCfg(FileConfiguration config, File file) {
        try {
            config.save(file);
        } catch (Exception e) {
            BackpacksMain.singleton().getLogger().severe("Error while saving config to " + file + ": " + e.getMessage());
            e.printStackTrace();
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

    //endregion

    public List<Item> getLoadedItems() {
        return loadedItems;
    }

    public List<NamespacedKey> getCraftKeys() {
        return craftKeys;
    }
}
