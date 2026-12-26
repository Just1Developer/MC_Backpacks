package net.justonedev.mc.backpacks.main.backpacks;

import io.papermc.paper.persistence.PersistentDataContainerView;
import net.justonedev.mc.backpacks.main.BackpacksMain;
import net.justonedev.mc.backpacks.main.item.CraftableItem;
import net.justonedev.mc.backpacks.main.item.Item;
import net.justonedev.mc.backpacks.main.resourcepack.InventoryReader;
import net.justonedev.mc.backpacks.main.resourcepack.ItemModelHandler;
import net.justonedev.mc.backpacks.main.resourcepack.ModelDataInformation;
import net.justonedev.mc.backpacks.main.resourcepack.ResourceHandler;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

public class Backpacks implements Listener {

    private static final Material MATERIAL = Material.MAGENTA_DYE;
    private static final String MODEL_FORMAT = "backpack_%s_%s";
    private static final int NO_UUID = -1;
    private static final int UUID_LENGTH = 9;

    private static final String backpackInventoryTitleStart = "§8Backpack - ", backpackInventoryTitleSeparator = " - ";

    private final Map<BackpackMaterial, Map<BackpackColor, ItemStack>> defaultItems;

    private final ResourceHandler resourceHandler;
    private final NamespacedKey keyColor;
    private final NamespacedKey keyMaterial;
    private final NamespacedKey keyUUID;

    private final BackpacksConfig config;

    private final List<Item> items;

    public Backpacks(ResourceHandler resourceHandler, BackpacksConfig config) {
        this.resourceHandler = resourceHandler;
        this.keyColor = resourceHandler.getKey("color");
        this.keyMaterial = resourceHandler.getKey("material");
        this.keyUUID = resourceHandler.getKey("uuid");
        this.config = config;
        defaultItems = new HashMap<>();
        items = new ArrayList<>();
    }

    //region Item Generation

    public List<Item> generateDefaultItems() {
        System.out.println("Generating default items...");
        // Don't register recipes with this, but its needed so that export
        // recognizes the presence of recipes
        ArrayList<Item> items = new ArrayList<>();
        for (BackpackMaterial material : BackpackMaterial.values()) {
            Map<BackpackColor, ItemStack> map = new HashMap<>();
            if (material == BackpackMaterial.ENDER) {
                CraftableItem item = new CraftableItem(MATERIAL)
                        .withDisplayName(material.getDisplayName())
                        .withTag(keyMaterial, material.toString())
                        .withModel(ModelDataInformation.withName(material.getModelName()))
                        .withShapedRecipeKey(resourceHandler.getKey(material.getModelName()))
                        .withCraftCount(1)
                        .withMeta(meta -> meta.setMaxStackSize(1))
                        .withRecipeShape("OEO", "OCO", "OOO")
                        .withIngredient('E', Material.ENDER_EYE)
                        .withIngredient('C', Material.CHEST)
                        .withIngredient('O', Material.OBSIDIAN);
                map.put(BackpackColor.DEFAULT, item.create(1));
                defaultItems.put(material, map);
                items.add(item);
                continue;
            }
            for (BackpackColor color : BackpackColor.values()) {
                CraftableItem item = new CraftableItem(MATERIAL)
                        .withDisplayName(material.getDisplayName())
                        .withTag(keyColor, color.toString())
                        .withTag(keyMaterial, material.toString())
                        .withModel(ModelDataInformation.withName(compileName(material, color)))
                        .withMeta(meta -> meta.setMaxStackSize(1));
                if (color == BackpackColor.DEFAULT && material == BackpackMaterial.LEATHER) {
                    item.withShapedRecipeKey(resourceHandler.getKey(compileName(material, color)))
                            .withCraftCount(1)
                            .withRecipeShape("LLL", "LCL", "LLL")
                            .withIngredient('L', Material.LEATHER)
                            .withIngredient('C', Material.CHEST);
                }

                if (color != BackpackColor.DEFAULT) {
                    item.withUnshapedRecipeKey(resourceHandler.getKey("color_" + compileName(material, color)))
                            .withCraftCount(1)
                            .withRecipeGroup("group_coloring")
                            .withIngredients(color.getCraftingMaterial())
                            .withUnshapedModifier(recipe -> {
                                recipe.addIngredient(RecipeChoice.predicateChoice(backpack ->
                                                getMaterialOfBackpackNullable(backpack) == material
                                                        && getColorOfBackpack(backpack) != color,
                                        map.get(BackpackColor.DEFAULT)));
                            });
                }

                if (material.hasPrevious() && material.getPrevious().getRequiredAmountToUpgrade() < 9) {

                    item.withShapedRecipeKey(resourceHandler.getKey("upgrade" + compileName(material, color)))
                            .withCraftCount(1)
                            .withRecipeGroup("group_" + compileName(material, BackpackColor.DEFAULT))
                            .withRecipeShape("MMM", "MBM", "MMM")
                            .withIngredient('M', material.getPrevious().getUpgradeMaterial())
                            .withShapedModifier(recipe -> {
                                recipe.setIngredient('B', RecipeChoice.predicateChoice(backpack ->
                                                getMaterialOfBackpackNullable(backpack) == material.getPrevious()
                                                && getColorOfBackpack(backpack) == color,
                                        defaultItems.get(material.getPrevious()).get(color)));
                            });
                            //.withIngredient('B', MATERIAL); // this is filtered out later when its just dye
                }
                map.put(color, item.create(1));
                items.add(item);
            }
            defaultItems.put(material, map);
        }
        System.out.println("Generated %d items.".formatted(items.size()));
        return items;
    }

    public List<Item> getItems() {
        return items;
    }

    //region Event Handling

    //region Crafting

    // Players to receive a bucket, stores which slot
    private static final Map<UUID, Integer> bucketList = new HashMap<>();

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onColorBackpack(PrepareItemCraftEvent e) {
        // Top to Bottom, Left to Right. Null if empty
        ItemStack[] items = e.getInventory().getMatrix();
        ItemStack backpack = null;
        BackpackColor newColor = null;
        for (ItemStack item : items) {
            if (item == null) continue;
            if (item.getAmount() > 1) return;

            Optional<BackpackColor> mappedColor = BackpackColor.getByCraftingMaterial(item.getType());
            BackpackMaterial material = getMaterialOfBackpackNullable(item);

            if (material != null && material != BackpackMaterial.ENDER) {
                // is colorable backpack
                if (backpack == null) backpack = item;
                else return;
            } else if (mappedColor.isPresent() && !ItemModelHandler.hasModelData(item)) {
                if (newColor == null) newColor = mappedColor.get();
                else return;
            } else if (item.getType() != Material.AIR) return;
        }

        if (backpack == null || newColor == null) return;
        ItemStack result = backpack.clone();
        applyToItem(result, newColor);

        if (getColorOfBackpack(backpack) == getColorOfBackpack(result)) return;
        e.getInventory().setResult(result);
        Bukkit.broadcastMessage("§eAllowed Coloring Discovered. Un-deleting Result");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onUpgradeBackpack(PrepareItemCraftEvent e) {
        // Top to Bottom, Left to Right. Null if empty
        ItemStack[] items = e.getInventory().getMatrix();
        ItemStack backpack = null;
        BackpackMaterial currentMaterial = null;
        Material upgradeMaterial = null;
        int count = 0;
        for (ItemStack item : items) {
            if (item == null) continue;
            if (item.getAmount() > 1) return;

            BackpackMaterial material = getMaterialOfBackpackNullable(item);
            if (material != null && material.hasNext()) {
                // is upgradable backpack
                if (backpack == null) {
                    backpack = item;
                    currentMaterial = material;
                    continue;
                }
                else return;
            }

            Material mat = item.getType();
            if (mat == Material.AIR) return;
            if (upgradeMaterial == null) {
                upgradeMaterial = mat;
                count = 1;
            } else if (upgradeMaterial != mat) return;
            else count++;
        }

        if (backpack == null || upgradeMaterial == null
                || upgradeMaterial != currentMaterial.getUpgradeMaterial()
                || count != currentMaterial.getRequiredAmountToUpgrade()) return;
        ItemStack result = backpack.clone();
        applyToItem(result, currentMaterial.getNext());
        e.getInventory().setResult(result);
        Bukkit.broadcastMessage("§eAllowed Upgrade Discovered. Un-deleting Result");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void cancelRegularRecipes(PrepareItemCraftEvent e) {
        if (e.getInventory().getResult() == null) return;
        if (getMaterialOfBackpack(e.getInventory().getResult()).hasPrevious()) {
            // registered recipe for upgrading with regular dye instead of backpack
            // if its a backpack it will be emplaced by the upgrade event
            Bukkit.broadcastMessage("Upgraded backpack discovered as craft result. Not allowed. Cancelling.");
            e.getInventory().setResult(null);
        }
        for (ItemStack item : e.getInventory().getMatrix()) {
            if (getMaterialOfBackpackNullable(item) != null) {
                Bukkit.broadcastMessage("Illegal Recipe Discovered. Deleting Result");
                e.getInventory().setResult(null);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;

        if (e.getClickedInventory() == null) return;
        InventoryType type = e.getClickedInventory().getType();
        if (type != InventoryType.CRAFTING && type != InventoryType.WORKBENCH) return;
        if (e.getSlotType() != InventoryType.SlotType.RESULT) return;

        ItemStack itemStack = e.getCurrentItem();
        if (getMaterialOfBackpackNullable(itemStack) == null) return;

        ItemMeta meta = itemStack.getItemMeta();
        if (meta == null) return;

        // If it's a colored backpack, return.
        if (getColorOfBackpack(itemStack) != BackpackColor.DEFAULT) return;

        Inventory inventory = e.getClickedInventory();
        ItemStack[] items = inventory.getStorageContents();

        for (int i = 0; i < items.length; i++) {
            ItemStack item = items[i];
            if (item == null) continue;
            if (item.getType() == Material.WATER_BUCKET) {
                bucketList.put(e.getWhoClicked().getUniqueId(), i);
                Bukkit.getScheduler().scheduleSyncDelayedTask(BackpacksMain.singleton(), () -> {
                    int slot = bucketList.getOrDefault(p.getUniqueId(), -500);
                    if (slot >= 0) {
                        bucketList.remove(p.getUniqueId());
                        ItemStack bucket = new ItemStack(Material.BUCKET, 1);
                        try {
                            inventory.setItem(slot, bucket);
                        } catch (Exception ignored) {
                            // Anything went wrong with the inventory
                            addItem(p, bucket);
                        }
                    }
                }, 1);
            }
        }
        // If the Player is disconnected here, the event doesn't go through, so they lose their items.
        // Honestly this is not my problem I guess. If this happens for some reason, tough luck.

        // If the player's inventory is closed immediately, the crafting also doesn't go through. In this case, the water bucket
        // is still emptied, but that is a thing that'll just happen.
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;

        if (e.getInventory().getType() != InventoryType.CRAFTING && e.getInventory().getType() != InventoryType.WORKBENCH) return;

        int slot = bucketList.getOrDefault(p.getUniqueId(), -500);
        if (slot >= 0) {
            bucketList.remove(p.getUniqueId());
            // This is the crafting table of: 0: Result, 1 - 9 (or 4): Matrix
            // See if player is receiving a water bucket
            ItemStack[] items = e.getInventory().getContents();
            for (ItemStack item : items) {
                if (item.getType().equals(Material.WATER_BUCKET))
                    return;	// Cancel. Player is already receiving this water bucket.
            }
            addItem(p, new ItemStack(Material.BUCKET, 1));
        }
    }

    private static void addItem(Player player, ItemStack item) {
        Map<Integer, ItemStack> remainder = player.getInventory().addItem(item);
        if (remainder.isEmpty()) return;
        player.getWorld().dropItemNaturally(player.getLocation(), item);
    }

    //endregion

    //region Backpack Opening / Closing

    private static final List<Material> INTERACTABLES = Arrays.asList(Material.CHEST, Material.TRAPPED_CHEST, Material.BREWING_STAND, Material.ANVIL, Material.CHIPPED_ANVIL, Material.DAMAGED_ANVIL, Material.LOOM, Material.SMITHING_TABLE, Material.ENDER_CHEST, Material.STONECUTTER, Material.GRINDSTONE, Material.FURNACE, Material.BLAST_FURNACE, Material.HOPPER,
            Material.COMMAND_BLOCK, Material.BEACON, Material.CRAFTING_TABLE, Material.SMOKER, Material.DAYLIGHT_DETECTOR,
            Material.LEVER, Material.STONE_BUTTON, Material.ARMOR_STAND, Material.ITEM_FRAME, Material.BELL, Material.ENCHANTING_TABLE, Material.CHISELED_BOOKSHELF, Material.LECTERN, Material.CARTOGRAPHY_TABLE, Material.BARREL,
            Material.WHITE_BED, Material.LIGHT_GRAY_BED, Material.GRAY_BED, Material.BLACK_BED, Material.BROWN_BED, Material.RED_BED, Material.ORANGE_BED, Material.YELLOW_BED, Material.LIME_BED, Material.GREEN_BED, Material.CYAN_BED, Material.LIGHT_BLUE_BED, Material.BLUE_BED, Material.PURPLE_BED, Material.MAGENTA_BED, Material.PINK_BED,
            Material.DARK_OAK_DOOR, Material.ACACIA_DOOR, Material.BAMBOO_DOOR, Material.BIRCH_DOOR, Material.OAK_DOOR, Material.CHERRY_DOOR, Material.CRIMSON_DOOR, Material.JUNGLE_DOOR, Material.MANGROVE_DOOR, Material.SPRUCE_DOOR, Material.WARPED_DOOR,
            Material.DARK_OAK_WALL_SIGN, Material.ACACIA_WALL_SIGN, Material.BAMBOO_WALL_SIGN, Material.BIRCH_WALL_SIGN, Material.OAK_WALL_SIGN, Material.CHERRY_WALL_SIGN, Material.CRIMSON_WALL_SIGN, Material.JUNGLE_WALL_SIGN, Material.MANGROVE_WALL_SIGN, Material.SPRUCE_WALL_SIGN, Material.WARPED_WALL_SIGN,
            Material.DARK_OAK_HANGING_SIGN, Material.ACACIA_HANGING_SIGN, Material.BAMBOO_HANGING_SIGN, Material.BIRCH_HANGING_SIGN, Material.OAK_HANGING_SIGN, Material.CHERRY_HANGING_SIGN, Material.CRIMSON_HANGING_SIGN, Material.JUNGLE_HANGING_SIGN, Material.MANGROVE_HANGING_SIGN, Material.SPRUCE_HANGING_SIGN, Material.WARPED_HANGING_SIGN,
            Material.DARK_OAK_SIGN, Material.ACACIA_SIGN, Material.BAMBOO_SIGN, Material.BIRCH_SIGN, Material.OAK_SIGN, Material.CHERRY_SIGN, Material.CRIMSON_SIGN, Material.JUNGLE_SIGN, Material.MANGROVE_SIGN, Material.SPRUCE_SIGN, Material.WARPED_SIGN,
            Material.DARK_OAK_BUTTON, Material.ACACIA_BUTTON, Material.BAMBOO_BUTTON, Material.BIRCH_BUTTON, Material.OAK_BUTTON, Material.CHERRY_BUTTON, Material.CRIMSON_BUTTON, Material.JUNGLE_BUTTON, Material.MANGROVE_BUTTON, Material.SPRUCE_BUTTON, Material.WARPED_BUTTON,
            Material.DARK_OAK_FENCE_GATE, Material.ACACIA_FENCE_GATE, Material.BAMBOO_FENCE_GATE, Material.BIRCH_FENCE_GATE, Material.OAK_FENCE_GATE, Material.CHERRY_FENCE_GATE, Material.CRIMSON_FENCE_GATE, Material.JUNGLE_FENCE_GATE, Material.MANGROVE_FENCE_GATE, Material.SPRUCE_FENCE_GATE, Material.WARPED_FENCE_GATE,
            Material.DARK_OAK_TRAPDOOR, Material.ACACIA_TRAPDOOR, Material.BAMBOO_TRAPDOOR, Material.BIRCH_TRAPDOOR, Material.OAK_TRAPDOOR, Material.CHERRY_TRAPDOOR, Material.CRIMSON_TRAPDOOR, Material.JUNGLE_TRAPDOOR, Material.MANGROVE_TRAPDOOR, Material.SPRUCE_TRAPDOOR, Material.WARPED_TRAPDOOR);

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Bukkit.broadcastMessage("Use item in hand: " + e.useItemInHand());
        if (e.getItem() == null) return;
        if (e.getAction().equals(Action.LEFT_CLICK_AIR) || e.getAction().equals(Action.LEFT_CLICK_BLOCK)) return;
        if (e.getAction().equals(Action.RIGHT_CLICK_BLOCK) && !e.getPlayer().isSneaking() && INTERACTABLES.contains(Objects.requireNonNull(e.getClickedBlock()).getType())) return;
        Player p = e.getPlayer();
        ItemStack item = e.getItem();
        ItemStack itemStack = p.getInventory().getItemInMainHand();
        boolean mainHand = item.equals(itemStack);

        if (ItemModelHandler.getModelData(item).equals(ModelDataInformation.none())) return;

        BackpackMaterial material = getMaterialOfBackpack(item);
        if (material == null) return;
        e.setCancelled(true);

        Inventory inventory;

        if(material == BackpackMaterial.ENDER) {
            if (!ItemModelHandler.hasModelData(item)) {
                // Backwards compatability.
                applyToItem(item, BackpackMaterial.ENDER);
            }

            if(!config.isEnableEnderBackpacks()) return;
            inventory = p.getEnderChest();
        } else {
            int uuid = getUUID(item);
            inventory = getFromFile(uuid, material.getRows());
            if (inventory == null) {
                // missing file or no uuid. either way, generate new
                uuid = generateRandomUUID();
                if (item.getAmount() > 1) {
                    ItemStack remaining = item.clone();
                    remaining.setAmount(remaining.getAmount() - 1);
                    if (p.getGameMode() == GameMode.CREATIVE) {
                        // addItem() doesnt work because it ignores if the inventory is full -> avoid
                        for (int i = 0; i <= p.getInventory().getSize(); i++) {
                            if (i == p.getInventory().getSize()) {
                                p.getWorld().dropItemNaturally(p.getLocation(), remaining);
                                break;
                            }
                            if (p.getInventory().getItem(i) != null) continue;
                            p.getInventory().setItem(i, remaining);
                            break;
                        }
                    } else {
                        int remainingItems = 0;
                        for (var entry : p.getInventory().addItem(remaining).values()) {
                            remainingItems += entry.getAmount();
                        }
                        if (remainingItems > 0) {
                            ItemStack dropped = remaining.clone();
                            dropped.setAmount(remainingItems);
                            p.getWorld().dropItemNaturally(p.getLocation(), dropped);
                        }
                    }
                    item.setAmount(1);
                }
                applyToItem(item, uuid);
                if (mainHand) p.getInventory().setItemInMainHand(item);
                else p.getInventory().setItemInOffHand(item);
                inventory = Bukkit.createInventory(null, material.getRows() * 9, Component.text(backpackInventoryTitleStart + uuid));
            }
        }

        // Update item in main hand, just for the lil animation for interaction
        if (mainHand) {
            p.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            p.getInventory().setItemInMainHand(item);
        } else {
            p.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
            p.getInventory().setItemInOffHand(item);
        }
        p.openInventory(inventory);
        p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 4.0f, 1.0f);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        ItemStack item = e.getCurrentItem();
        if (!(e.getWhoClicked() instanceof Player p) || !hasBackpackInventoryOpen(p)) return;
        int openUuid = getOpenBackpackUUID(p);

        if (e.isShiftClick() && isSameBackpackAsOpened(p, e.getCurrentItem())) {
            e.setCancelled(true);
            return;
        }

        int clickedUuid = getUUID(item);
        ItemStack cursor = e.getCursor();
        int cursorUuid = getUUID(cursor);
        Inventory inventory = e.getClickedInventory();

        // if cursor is nullable depends on API version
        if(item == null && (cursor == null || cursor.getType() == Material.AIR)) return;

        // Backpacks without UUID have no items and can be stored in backpacks
        boolean isClickedBackpack = getUUID(item) != NO_UUID;
        boolean isCursorBackpack = getUUID(cursor) != NO_UUID;

        if(!(inventory instanceof PlayerInventory) || e.isShiftClick()) {
            // shift click -> clicked is relevant; no shift click -> cursor is relevant
            if ((e.isShiftClick() && (isClickedBackpack && !config.isAllowBackpacksInBackpacks() || clickedUuid == openUuid))
                    || (!e.isShiftClick() && (isCursorBackpack && !config.isAllowBackpacksInBackpacks() || cursorUuid == openUuid))) {
                e.setCancelled(true);
            } else if (e.getClick() == ClickType.NUMBER_KEY) {
                int referencedUuid = getUUID(p.getInventory().getItem(e.getHotbarButton()));
                if (referencedUuid == openUuid || (referencedUuid != NO_UUID && !config.isAllowBackpacksInBackpacks())) {
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() != null) return;
        if (e.getInventory() instanceof PlayerInventory) return;    // dragging own inventory. This is legacy, but I think it's redundant with the check above
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int openUuid = getOpenBackpackUUID(p);
        if (openUuid == NO_UUID) return;

        int cursorUuid = getUUID(e.getCursor());
        int oldCursorUuid = getUUID(e.getOldCursor());

        if(cursorUuid == openUuid || oldCursorUuid == openUuid || !config.isAllowBackpacksInBackpacks() && (cursorUuid != NO_UUID || oldCursorUuid != NO_UUID)) {
            for(int i : e.getRawSlots()) {
                // Backpack inv is open, get size and check if affected slots contains size;
                if(i >= p.getOpenInventory().getTopInventory().getSize()) continue;
                e.setCancelled(true);
                e.setResult(Event.Result.DENY);
            }
        }
    }

    @EventHandler
    public void onItemDropped(PlayerDropItemEvent e) {
        if (isSameBackpackAsOpened(e.getPlayer(), e.getItemDrop().getItemStack())) {
            e.getPlayer().closeInventory();
        }
    }

    @EventHandler
    public void onInvClose(InventoryCloseEvent e) {
        Inventory inv = e.getInventory();
        if (inv.getHolder() != null) return;

        String[] title = InventoryReader.getInventoryViewTitle(e.getView()).split(" - ", 2);
        if (title.length != 2) return;

        if(title[0].equals(backpackInventoryTitleStart.replace(backpackInventoryTitleSeparator, ""))) {
            int uuid;
            uuid = Integer.parseInt(title[1]);
            saveInvToFile(inv, uuid);
        }
    }

    //endregion

    //region Util Functions

    public void applyToItem(ItemStack item, int uuid) {
        item.editMeta(meta -> {
            meta.getPersistentDataContainer()
                    .set(keyUUID, PersistentDataType.INTEGER, uuid);
        });
    }

    public void applyToItem(ItemStack item, BackpackMaterial material) {
        item.editMeta(meta -> {
            meta.getPersistentDataContainer()
                    .set(keyMaterial, PersistentDataType.STRING, material.toString());
        });
        ItemModelHandler.applyModelData(item, ModelDataInformation.withName(compileName(item, material)));
    }

    public void applyToItem(ItemStack item, BackpackColor color) {
        item.editMeta(meta -> {
            meta.getPersistentDataContainer()
                    .set(keyColor, PersistentDataType.STRING, color.toString());
        });
        ItemModelHandler.applyModelData(item, ModelDataInformation.withName(compileName(item, color)));
    }

    private BackpackColor getColorOfBackpack(ItemStack item) {
        PersistentDataContainerView container = item.getPersistentDataContainer();
        if (!container.has(keyColor)) return BackpackColor.DEFAULT;
        String name = container.get(keyColor, PersistentDataType.STRING);
        if (name == null) return BackpackColor.DEFAULT;
        try {
            return BackpackColor.valueOf(name);
        } catch (IllegalArgumentException e) {
            return BackpackColor.DEFAULT;
        }
    }

    private BackpackMaterial getMaterialOfBackpack(ItemStack item) {
        BackpackMaterial material = getMaterialOfBackpackNullable(item);
        return material == null ? BackpackMaterial.LEATHER : material;
    }

    private BackpackMaterial getMaterialOfBackpackNullable(ItemStack item) {
        if (item == null) return null;
        PersistentDataContainerView container = item.getPersistentDataContainer();
        if (!container.has(keyMaterial)) return null;
        String name = container.get(keyMaterial, PersistentDataType.STRING);
        if (name == null) return null;
        try {
            return BackpackMaterial.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private int getUUID(ItemStack backpack) {
        if (backpack == null) return NO_UUID;
        PersistentDataContainerView container = backpack.getPersistentDataContainer();
        if (!container.has(keyMaterial)) return NO_UUID;
        Integer uuid = container.get(keyUUID, PersistentDataType.INTEGER);
        if (uuid == null) return NO_UUID;
        return uuid;
    }

    private boolean hasBackpackInventoryOpen(Player p) {
        String title = InventoryReader.getInventoryViewTitle(p.getOpenInventory());
        return title.startsWith(backpackInventoryTitleStart);
    }

    private int getOpenBackpackUUID(Player p) {
        String title = InventoryReader.getInventoryViewTitle(p.getOpenInventory());
        if (!title.startsWith(backpackInventoryTitleStart)) return NO_UUID;
        try {
            return Integer.parseInt(title.replaceFirst(backpackInventoryTitleStart, ""));
        } catch (NumberFormatException e) {
            return NO_UUID;
        }
    }

    private boolean isSameBackpackAsOpened(Player p, ItemStack itemStack) {
        if (itemStack == null) return false;
        int openUuid = getOpenBackpackUUID(p);
        if (openUuid == NO_UUID) return false;
        int droppedUuid = getUUID(itemStack);
        return openUuid == droppedUuid;
    }

    private String compileName(ItemStack backpack, BackpackColor color) {
        return compileName(getMaterialOfBackpack(backpack), color);
    }

    private String compileName(ItemStack backpack, BackpackMaterial material) {
        return compileName(material, getColorOfBackpack(backpack));
    }

    private String compileName(BackpackMaterial material, BackpackColor color) {
        if (material == BackpackMaterial.ENDER) return material.getModelName();
        return MODEL_FORMAT.formatted(material.getModelName(), color.getModelName());
    }

    private static int generateRandomUUID() {
        int id = randomInt((int) Math.pow(10, UUID_LENGTH - 1), (int) Math.pow(10, UUID_LENGTH));
        while(true) {
            if(!new File(BackpacksMain.singleton().getDataFolder() + "/backpacks/", id + ".yml").exists()) break;
            else id = randomInt((int) Math.pow(10, UUID_LENGTH - 1), (int) Math.pow(10, UUID_LENGTH));
        }
        return id;
    }

    private static int randomInt(int min, int max) {
        Random r = new Random();
        return r.nextInt(max - min) + min;
    }

    //endregion

    //endregion

    //region File Management

    private static void saveInvToFile(Inventory inv, int UUID) {
        File f = new File(BackpacksMain.singleton().getDataFolder() + "/backpacks/", UUID + ".yml");
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(f);

        cfg.set("inv.size", inv.getSize());

        for(int i = 0; i < inv.getSize(); i++) {
            cfg.set("invSlot." + i, inv.getContents()[i]);
        }

        try {
            cfg.save(f);
        } catch (IOException e) {
            BackpacksMain.singleton().getLogger().severe("An error occurred while saving config file " + f.getName() + ": " + e.fillInStackTrace());
        }
    }

    private static Inventory getFromFile(int UUID, int minRows) {

        File f = new File(BackpacksMain.singleton().getDataFolder() + "/backpacks/", UUID + ".yml");
        if(UUID == NO_UUID || !f.exists()) {
            return null;
        }

        FileConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        int size = cfg.getInt("inv.size");
        if (size == 0) return null;
        size = Math.max(size, minRows * 9);

        ConfigurationSection slotSection = cfg.getConfigurationSection("invSlot");

        if (slotSection == null) return Bukkit.createInventory(null, size, Component.text(backpackInventoryTitleStart + UUID));	// Slots there

        // Iterate through all keys and find if something is in a slot that would be outside the bounds of the inventory
        for (String key : slotSection.getKeys(false))
        {
            int parse = Integer.parseInt(key);
            if (parse > size) size = parse;
        }

        size = (int) Math.max(Math.ceil((double) size / 9.0) * 9, 9);	// Size >= 9
        Inventory inv = Bukkit.createInventory(null, size, Component.text(backpackInventoryTitleStart + UUID));
        // Inventory size is either the preferred size, the set size, or the size it needs to be to fit all the items

        for(int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, cfg.getItemStack("invSlot." + i));
        }

        return inv;

    }

    //endregion

    public String getDebugInfo(ItemStack itemStack) {
        if (itemStack == null) return "§cItem is null.";
        return String.join(System.lineSeparator(), List.of(
                "§eMaterial: §f" + getMaterialOfBackpack(itemStack),
                "§eMaterial (nullable): §f" + getMaterialOfBackpackNullable(itemStack),
                "§bColor: §f" + getColorOfBackpack(itemStack),
                "§cUUID: §f" + getUUID(itemStack),
                "§6Model name: §e" + ItemModelHandler.getModelData(itemStack)
        ));
    }
}
