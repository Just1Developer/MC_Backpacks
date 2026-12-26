package net.justonedev.mc.backpacks.main.item;

import net.justonedev.mc.backpacks.main.BackpacksMain;
import net.justonedev.mc.backpacks.main.resourcepack.ModelDataInformation;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class CraftableItem extends Item {
    private String[] shape;
    private final Map<Material, Integer> shapelessMaterials;
    private final Map<Character, Material> mappedMaterials;

    private String recipeGroup = null;
    private NamespacedKey shapedKey;
    private NamespacedKey unshapedKey;
    private final List<Consumer<ShapedRecipe>> shapedRecipeModifiers = new ArrayList<>();
    private final List<Consumer<ShapelessRecipe>> shapelessRecipeModifiers = new ArrayList<>();
    private int craftCount = 1;

    private boolean leaveEmptyBucket = false;

    public CraftableItem(Material material) {
        this(ItemStack.of(material));
    }

    public CraftableItem(ItemStack itemStack) {
        super(itemStack);
        this.shapelessMaterials = new HashMap<>();
        this.mappedMaterials = new HashMap<>();
    }

    public CraftableItem withRecipeShape(String... shape) {
        this.shape = shape;
        return this;
    }

    public CraftableItem withIngredients(Material... material) {
        for (Material mat : material) {
            increaseUnshaped(mat, 1);
        }
        return this;
    }

    public CraftableItem withIngredient(Material material, int count) {
        increaseUnshaped(material, count);
        return this;
    }

    public CraftableItem withIngredient(char c, Material material) {
        this.mappedMaterials.put(c, material);
        return this;
    }

    public CraftableItem withShapedRecipeKey(NamespacedKey key) {
        this.shapedKey = key;
        return this;
    }

    public CraftableItem withUnshapedRecipeKey(NamespacedKey key) {
        this.unshapedKey = key;
        return this;
    }

    public CraftableItem withCraftCount(int count) {
        craftCount = count;
        return this;
    }

    public CraftableItem withRecipeGroup(String groupName) {
        recipeGroup = groupName;
        return this;
    }

    public CraftableItem removeRecipeGroup() {
        recipeGroup = "";
        return this;
    }

    public CraftableItem withShapedModifier(Consumer<ShapedRecipe> consumer) {
        this.shapedRecipeModifiers.add(consumer);
        return this;
    }

    public CraftableItem withUnshapedModifier(Consumer<ShapelessRecipe> consumer) {
        this.shapelessRecipeModifiers.add(consumer);
        return this;
    }

    public CraftableItem registerRecipe() {
        registerShapedRecipe();
        registerUnshapedRecipe();
        return this;
    }

    public CraftableItem unregisterRecipe() {
        if (shapedKey != null && Bukkit.hasRecipe(this.shapedKey)) Bukkit.removeRecipe(this.shapedKey);
        if (unshapedKey != null && Bukkit.hasRecipe(this.unshapedKey)) Bukkit.removeRecipe(this.unshapedKey);
        return this;
    }

    public CraftableItem leaveEmptyBucket() {
        this.leaveEmptyBucket = true;
        return this;
    }

    public CraftableItem clearIngredients() {
        shapelessMaterials.clear();
        mappedMaterials.clear();
        return this;
    }

    private void registerUnshapedRecipe() {
        if (!hasUnshapedRecipe()) return;
        BackpacksMain.singleton().getLogger().info("Registering Unshaped Recipe with key " + unshapedKey + " for item " + getDisplayName());
        ShapelessRecipe craftingRecipe = new ShapelessRecipe(unshapedKey, super.create(craftCount));
        if (hasGroupName()) craftingRecipe.setGroup(recipeGroup);
        for (var entry : shapelessMaterials.entrySet()) {
            craftingRecipe.addIngredient(entry.getValue(), entry.getKey());
        }
        shapelessRecipeModifiers.forEach(consumer -> consumer.accept(craftingRecipe));
        Bukkit.addRecipe(craftingRecipe);
    }

    private void registerShapedRecipe() {
        if (!hasShapedRecipe()) return;
        BackpacksMain.singleton().getLogger().info("Registering Shaped Recipe with key " + shapedKey + " for item " + getDisplayName());
        ShapedRecipe shapedRecipe = new ShapedRecipe(shapedKey, super.create(craftCount));
        shapedRecipe.shape(shape);
        if (hasGroupName()) shapedRecipe.setGroup(recipeGroup);
        for (var entry : mappedMaterials.entrySet()) {
            shapedRecipe.setIngredient(entry.getKey(), entry.getValue());
        }
        shapedRecipeModifiers.forEach(consumer -> consumer.accept(shapedRecipe));
        Bukkit.addRecipe(shapedRecipe);
    }

    private int countUnshaped(Material material) {
        return shapelessMaterials.getOrDefault(material, 0);
    }

    private void increaseUnshaped(Material material, int by) {
        shapelessMaterials.put(material, countUnshaped(material) + by);
    }

    public boolean isLeaveEmptyBucket() {
        return leaveEmptyBucket;
    }

    public boolean hasUnshapedRecipe() {
        return unshapedKey != null && !shapelessMaterials.isEmpty();
    }

    public boolean hasShapedRecipe() {
        return shapedKey != null && shape != null && shape.length > 0 && !mappedMaterials.isEmpty();
    }

    //region method overrides for return type

    @Override
    public CraftableItem withTag(NamespacedKey name, Object value) {
        super.withTag(name, value);
        return this;
    }

    @Override
    public CraftableItem withModel(ModelDataInformation modelDataInformation) {
        super.withModel(modelDataInformation);
        return this;
    }

    @Override
    public CraftableItem withLore(TextComponent... lines) {
        super.withLore(lines);
        return this;
    }

    @Override
    public CraftableItem withLore(String... lines) {
        super.withLore(lines);
        return this;
    }

    @Override
    public CraftableItem withDisplayName(String displayName) {
        super.withDisplayName(displayName);
        return this;
    }

    @Override
    public CraftableItem withMeta(Consumer<ItemMeta> consumer) {
        super.withMeta(consumer);
        return this;
    }

    @Override
    public CraftableItem onConsumed(Consumer<PlayerItemConsumeEvent> consumer) {
        super.onConsumed(consumer);
        return this;
    }

    @SafeVarargs
    @Override
    public final CraftableItem withItemStackModifiers(Consumer<ItemStack>... consumers) {
        super.withItemStackModifiers(consumers);
        return this;
    }

    @Override
    public CraftableItem withEnchantment(Enchantment enchantment, int level) {
        super.withEnchantment(enchantment, level);
        return this;
    }

    @Override
    public CraftableItem withSoundEffect(String soundEffect, float volume) {
        super.withSoundEffect(soundEffect, volume);
        return this;
    }

    @Override
    public CraftableItem withPotionEffects(PotionEffect... effects) {
        super.withPotionEffects(effects);
        return this;
    }

    @Override
    public CraftableItem withHiddenEffects() {
        super.withHiddenEffects();
        return this;
    }

    @Override
    public CraftableItem ignoreMaxStackSize() {
        super.ignoreMaxStackSize();
        return this;
    }

    @Override
    public CraftableItem registerOtherwiseAppliedEnchantment(Enchantment enchantment, int level) {
        super.registerOtherwiseAppliedEnchantment(enchantment, level);
        return this;
    }

    @Override
    public CraftableItem registerOtherwisePlayingSound(String sound, float volume) {
        super.registerOtherwisePlayingSound(sound, volume);
        return this;
    }

    @Override
    public CraftableItem registerOtherwiseAppliedEffect(PotionEffectType type, int duration, int amplifier) {
        super.registerOtherwiseAppliedEffect(type, duration, amplifier);
        return this;
    }

    @Override
    public CraftableItem registerOtherwiseAppliedEffect(PotionEffectType type, int duration, int amplifier, boolean particles) {
        super.registerOtherwiseAppliedEffect(type, duration, amplifier, particles);
        return this;
    }

    @Override
    public CraftableItem registerOtherwiseAppliedEffect(PotionEffectType type, int duration, int amplifier, boolean particles, boolean showIcon) {
        super.registerOtherwiseAppliedEffect(type, duration, amplifier, particles, showIcon);
        return this;
    }

    @Override
    public CraftableItem withEffectInjectionKey(String effectInjectionKey) {
        super.withEffectInjectionKey(effectInjectionKey);
        return this;
    }

    //endregion

    //region Getters

    public String[] getShape() {
        return shape;
    }

    public Map<Material, Integer> getShapelessMaterials() {
        return shapelessMaterials;
    }

    public Map<Character, Material> getMappedMaterials() {
        return mappedMaterials;
    }

    public int getCraftCount() {
        return craftCount;
    }

    public NamespacedKey getShapedKey() {
        return shapedKey;
    }

    public NamespacedKey getUnshapedKey() {
        return unshapedKey;
    }

    public List<NamespacedKey> getRecipeKeys() {
        if (hasShapedRecipe()) return hasUnshapedRecipe() ? List.of(shapedKey, unshapedKey) : List.of(shapedKey);
        return hasUnshapedRecipe() ? List.of(unshapedKey) : List.of();
    }

    public boolean hasGroupName() {
        return this.recipeGroup != null && !this.recipeGroup.isEmpty();
    }

    public String getRecipeGroup() {
        return recipeGroup;
    }

    //endregion
}
