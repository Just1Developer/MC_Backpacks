package net.justonedev.mc.backpacks.main.item;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.justonedev.mc.backpacks.main.resourcepack.ItemModelHandler;
import net.justonedev.mc.backpacks.main.resourcepack.ModelDataInformation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.SoundCategory;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

@SuppressWarnings("UnusedReturnValue")
public class Item {
    private final ItemStack itemStackBase;
    private String displayName;
    private final List<TextComponent> itemLore;
    private final Map<NamespacedKey, Object> tags;

    private final List<Consumer<ItemMeta>> metaModding;
    private final List<Consumer<ItemStack>> itemStackModifiers;
    private final List<Consumer<PlayerItemConsumeEvent>> onConsumeEvents;

    // for default items we bundle these into one consumer, but we still register them for export
    private final List<EnchantmentConfig> registeredEnchants;
    private final List<SoundConfig> registeredSounds;
    private final List<PotionEffectConfig> registeredPotionEffects;

    private String effectInjectionKey;
    private boolean hideEffects;
    private boolean ignoreMaxStackSize;
    private ModelDataInformation modelDataInformation;

    public Item(Material material) {
        this(ItemStack.of(material));
    }

    public Item(ItemStack itemStackBase) {
        this.itemStackBase = itemStackBase;
        this.itemLore = new ArrayList<>();
        this.tags = new HashMap<>();
        this.metaModding = new ArrayList<>();
        this.itemStackModifiers = new ArrayList<>();
        this.onConsumeEvents = new ArrayList<>();

        this.registeredEnchants = new ArrayList<>();
        this.registeredSounds = new ArrayList<>();
        this.registeredPotionEffects = new ArrayList<>();

        ignoreMaxStackSize = false;
    }

    public Item withDisplayName(String displayName) {
        this.displayName = displayName;
        return this;
    }

    public Item withLore(String... lines) {
        itemLore.addAll(Arrays.stream(lines).map(Component::text).toList());
        return this;
    }

    public Item withLore(TextComponent... lines) {
        itemLore.addAll(Arrays.asList(lines));
        return this;
    }

    public Item withModel(ModelDataInformation modelDataInformation) {
        this.modelDataInformation = modelDataInformation;
        return this;
    }

    public Item withTag(NamespacedKey name, Object value) {
        this.tags.put(name, value);
        return this;
    }

    public Item onConsumed(Consumer<PlayerItemConsumeEvent> consumer) {
        this.onConsumeEvents.add(consumer);
        return this;
    }

    @SuppressWarnings("unchecked")
    public Item withHiddenEffects() {
        this.hideEffects = true;
        withItemStackModifiers(MODIFIER_HIDE_POTION_EFFECTS);
        return this;
    }

    public void consumed(PlayerItemConsumeEvent event) {
        this.onConsumeEvents.forEach(consumer -> consumer.accept(event));
    }

    public Item ignoreMaxStackSize() {
        this.ignoreMaxStackSize = true;
        withMeta(meta -> meta.setMaxStackSize(64));
        return this;
    }

    @SuppressWarnings("unchecked")
    public Item withItemStackModifiers(Consumer<ItemStack>... consumers) {
        itemStackModifiers.addAll(Arrays.asList(consumers));
        return this;
    }

    public ItemStack create() {
        return create(1);
    }

    public ItemStack create(int amount) {
        ItemStack itemStack = itemStackBase.clone();
        itemStack.setAmount(amount);

        itemStack.editMeta(meta -> {
            meta.displayName(Component.text(this.displayName));
            meta.lore(this.itemLore);
            var container = meta.getPersistentDataContainer();
            for (var entry : this.tags.entrySet()) {
                setToPCD(container, entry.getKey(), entry.getValue());
            }
        });

        for (var metaModding : this.metaModding) {
            itemStack.editMeta(metaModding);
        }

        ItemModelHandler.applyModelData(itemStack, modelDataInformation);

        for (var modifier : itemStackModifiers) {
            modifier.accept(itemStack);
        }
        return itemStack;
    }

    public Item registerOtherwiseAppliedEnchantment(Enchantment enchantment, int level) {
        registeredEnchants.add(new EnchantmentConfig(enchantment, level));
        return this;
    }

    public Item registerOtherwisePlayingSound(String sound, float volume) {
        registeredSounds.add(new SoundConfig(sound, volume, 1.0f));
        return this;
    }

    public Item registerOtherwiseAppliedEffect(PotionEffectType type, int duration, int amplifier) {
        return registerOtherwiseAppliedEffect(type, duration, amplifier, true);
    }

    public Item registerOtherwiseAppliedEffect(PotionEffectType type, int duration, int amplifier, boolean particles) {
        return registerOtherwiseAppliedEffect(type, duration, amplifier, particles, true);
    }

    public Item registerOtherwiseAppliedEffect(PotionEffectType type, int duration, int amplifier, boolean particles, boolean showIcon) {
        registeredPotionEffects.add(new PotionEffectConfig(type, duration, amplifier, particles, showIcon));
        return this;
    }

    public Item withEffectInjectionKey(String effectInjectionKey) {
        this.effectInjectionKey = effectInjectionKey;
        return this;
    }

    private static void setToPCD(PersistentDataContainer container, NamespacedKey key, Object value) {
        if (value instanceof String v) {
            container.set(key, PersistentDataType.STRING, v);
        } else if (value instanceof Integer v) {
            container.set(key, PersistentDataType.INTEGER, v);
        } else if (value instanceof Double v) {
            container.set(key, PersistentDataType.DOUBLE, v);
        } else if (value instanceof Long v) {
            container.set(key, PersistentDataType.LONG, v);
        } else if (value instanceof Byte v) {
            container.set(key, PersistentDataType.BYTE, v);
        } else if (value instanceof Short v) {
            container.set(key, PersistentDataType.SHORT, v);
        } else if (value instanceof Float v) {
            container.set(key, PersistentDataType.FLOAT, v);
        } else if (value instanceof byte[] v) {
            container.set(key, PersistentDataType.BYTE_ARRAY, v);
        } else if (value instanceof int[] v) {
            container.set(key, PersistentDataType.INTEGER_ARRAY, v);
        } else if (value instanceof long[] v) {
            container.set(key, PersistentDataType.LONG_ARRAY, v);
        }
    }

    public Item withMeta(Consumer<ItemMeta> consumer) {
        this.metaModding.add(consumer);
        return this;
    }

    public Item withEnchantment(Enchantment enchantment, int level) {
        registerOtherwiseAppliedEnchantment(enchantment, level);
        withMeta(meta -> meta.addEnchant(enchantment, level, true));
        return this;
    }

    public Item withSoundEffect(String soundEffect, float volume) {
        registerOtherwisePlayingSound(soundEffect, volume);
        onConsumed(event -> {
            event.getPlayer().playSound(event.getPlayer().getLocation(), soundEffect, SoundCategory.PLAYERS, volume, 1.0f);
        });
        return this;
    }

    public Item withPotionEffects(PotionEffect... effects) {
        for (PotionEffect effect : effects) {
            registerOtherwiseAppliedEffect(effect.getType(), effect.getDuration(), effect.getAmplifier(), effect.hasParticles(), effect.hasIcon());
        }
        if (itemStackBase.getItemMeta() instanceof PotionMeta) {
            this.withMeta(_meta -> {
                PotionMeta potionMeta = (PotionMeta) _meta;
                for (PotionEffect effect : effects) {
                    potionMeta.addCustomEffect(effect, true);
                }
            });
        } else {
            this.onConsumed(event -> {
                for (PotionEffect effect : effects) {
                    event.getPlayer().addPotionEffect(effect);
                }
            });
        }
        return this;
    }


    // doesnt work that good

    record PersistentValue<T>(NamespacedKey key, PersistentDataType<?, T> type, T value) {
    }
    private static PersistentValue<?> toPersistentValue(NamespacedKey key, Object value) {
        if (value instanceof String v) {
            return new PersistentValue<>(key, PersistentDataType.STRING, v);
        } else if (value instanceof Integer v) {
            return new PersistentValue<>(key, PersistentDataType.INTEGER, v);
        } else if (value instanceof Double v) {
            return new PersistentValue<>(key, PersistentDataType.DOUBLE, v);
        } else if (value instanceof Long v) {
            return new PersistentValue<>(key, PersistentDataType.LONG, v);
        } else if (value instanceof Byte v) {
            return new PersistentValue<>(key, PersistentDataType.BYTE, v);
        } else if (value instanceof Short v) {
            return new PersistentValue<>(key, PersistentDataType.SHORT, v);
        } else if (value instanceof Float v) {
            return new PersistentValue<>(key, PersistentDataType.FLOAT, v);
        } else if (value instanceof byte[] v) {
            return new PersistentValue<>(key, PersistentDataType.BYTE_ARRAY, v);
        } else if (value instanceof int[] v) {
            return new PersistentValue<>(key, PersistentDataType.INTEGER_ARRAY, v);
        } else if (value instanceof long[] v) {
            return new PersistentValue<>(key, PersistentDataType.LONG_ARRAY, v);
        }
        return null;
    }

    public boolean is(ItemStack itemStack) {
        if (itemStack == null) return false;
        ItemStack local = create(itemStack.getAmount());
        local.editMeta(meta -> meta.displayName(itemStack.displayName()));
        return local.equals(itemStack);
    }

    public boolean hasSameModel(ItemStack itemStack) {
        var data = ItemModelHandler.getModelData(itemStack);
        return data.equals(this.modelDataInformation);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Item item)) return false;
        return itemStackBase.getType() == item.itemStackBase.getType() && Objects.equals(displayName, item.displayName) && Objects.equals(itemLore, item.itemLore) && Objects.equals(tags, item.tags) && Objects.equals(modelDataInformation, item.modelDataInformation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemStackBase, displayName, itemLore, tags, modelDataInformation);
    }

    //region Getters

    public Material getMaterial() {
        return this.itemStackBase.getType();
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<TextComponent> getItemLore() {
        return itemLore;
    }

    public Map<NamespacedKey, Object> getTags() {
        return tags;
    }

    public ModelDataInformation getModelDataInformation() {
        return modelDataInformation;
    }

    public boolean isIgnoreMaxStackSize() {
        return ignoreMaxStackSize;
    }

    public List<EnchantmentConfig> getRegisteredEnchants() {
        return registeredEnchants;
    }

    public List<SoundConfig> getRegisteredSounds() {
        return registeredSounds;
    }

    public List<PotionEffectConfig> getRegisteredPotionEffects() {
        return registeredPotionEffects;
    }

    public boolean isHideEffects() {
        return hideEffects;
    }

    public String getEffectInjectionKey() {
        return effectInjectionKey;
    }

    //endregion

    private static final Consumer<ItemStack> MODIFIER_HIDE_POTION_EFFECTS = (itemStack) -> {
        itemStack.setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay()
                        .addHiddenComponents(DataComponentTypes.POTION_CONTENTS)
                        .addHiddenComponents(DataComponentTypes.ENCHANTMENTS)
                        .build()
        );
    };
}
