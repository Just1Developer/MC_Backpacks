package net.justonedev.mc.backpacks.main;

import net.justonedev.mc.backpacks.main.backpacks.Backpacks;
import net.justonedev.mc.backpacks.main.backpacks.BackpacksConfig;
import net.justonedev.mc.backpacks.main.item.Item;
import net.justonedev.mc.backpacks.main.item.ItemEffectInjection;
import net.justonedev.mc.backpacks.main.item.ItemLoader;
import net.justonedev.mc.backpacks.main.resourcepack.CrossVersionResourceHandler;
import net.justonedev.mc.backpacks.main.resourcepack.ItemModelHandler;
import net.justonedev.mc.backpacks.main.resourcepack.ResourceHandler;
import net.justonedev.mc.backpacks.main.resourcepack.ResourcePackManager;
import net.justonedev.mc.backpacks.main.resourcepack.Resourcepack;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SuppressWarnings("StaticNonFinalField")
public final class BackpacksMain extends JavaPlugin implements Listener {
    private static final boolean FORCE_RESOURCE_PACK = true;
	
	public static BackpacksMain main;
	public static Backpacks backpacks;
	public static String PLUGIN_PREFIX = "&7[&6Backpacks&7] &e";
	public static int RECIPE_LOAD_DELAY_TICKS = 10;
    public static final String TEXTURE_PACK_NAMESPACE = "backpacks";
    private static final List<Integer> LEGACY_MODELS_VERSION_CUTOFF = List.of(1, 21, 3);

    public static boolean USE_NEW_TEXTURE_PACK_SYSTEM;

    private ResourcePackManager resourcePackManager;
    static ResourceHandler resourceHandler;
    static boolean isDevelopmentBuild = false;
    public static boolean useResourcePack = false;
    private ItemEffectInjection itemEffectInjection;
    public ItemLoader itemLoader;

    public static final String DEFAULT_PACK_URL = "https://www.dropbox.com/scl/fi/ngxhog980l3c089c339ll/eDuplos.zip?rlkey=04p92dgpgg8gi26ydfocwjx7c&st=upekjcje&dl=1";
    public static final String DEFAULT_PACK_HASH = "ca7a758f51d4444ce48831a60823a329719d09a4";

	@Override
	public void onEnable() {
        singleton = this;
        if (this.getDescription().getVersion().toLowerCase().contains("dev")) {
            isDevelopmentBuild = true;
            getLogger().warning("[" + this.getDescription().getPrefix() + "] Please note that this is a developer build and could contain bugs or untested features.");
        }

        resourceHandler = new CrossVersionResourceHandler();
        resourcePackManager = new ResourcePackManager(this);
        getLogger().info("Using new models: " + resourceHandler.shouldUseNewModels());

        BackpacksConfig config = new BackpacksConfig(getDataFolder());
        backpacks = new Backpacks(resourceHandler, config);

        itemEffectInjection = new ItemEffectInjection(this);
        itemLoader = new ItemLoader(resourceHandler, itemEffectInjection, new File(getDataFolder(), "items"));
        itemLoader.loadItemsFromCode();

        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(backpacks, this);
		//Bukkit.getPluginManager().registerEvents(new BackpackCrafting(), this);

        var command = this.getCommand("backpacks");
		if (command != null) {
            command.setTabCompleter(this);
            command.setExecutor(this);
        }
	}

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        itemLoader.getCraftKeys().forEach(key -> {
            System.out.println("Learning " + key);
            event.getPlayer().discoverRecipe(key);
        });    // event.getPlayer()::discoverRecipe
    }

    private boolean isNewModelVersion() {
        String versionString = Bukkit.getVersion();
        Matcher matcher = Pattern.compile("^(\\d+(?:\\.\\d+)+).*").matcher(versionString);
        if (!matcher.matches()) return true;
        String parsedVersion = matcher.group(1);

        List<Integer> version = Arrays.stream(parsedVersion
                .split("\\."))
                .map(Integer::parseInt)
                .toList();
        for (int i = 0; i < Math.min(version.size(), LEGACY_MODELS_VERSION_CUTOFF.size()); i++) {
            if (LEGACY_MODELS_VERSION_CUTOFF.get(i) < version.get(i)) {
                return true;
            } else if (LEGACY_MODELS_VERSION_CUTOFF.get(i) > version.get(i)) {
                return false;
            }
        }
        return false;
    }
	
	@Override
	public void onDisable() {
		// Plugin shutdown logic
	}

    public static void setResourcePack(String link, String hash) {
        singleton().resourcePackManager.setResourcepack(new Resourcepack(link, hash, FORCE_RESOURCE_PACK));
    }

    public static void setDefaultResourcePack() {
        singleton().resourcePackManager.setResourcepack(new Resourcepack(DEFAULT_PACK_URL, DEFAULT_PACK_HASH, FORCE_RESOURCE_PACK));
    }

    public static ResourceHandler getResourceHandler() {
        return resourceHandler;
    }

    static boolean isCustomItem(ItemStack item) {
        if (ItemModelHandler.hasModelData(item)) return true;
        return singleton().itemLoader.getLoadedItems().stream().anyMatch(_item -> _item.is(item));
    }

    private static BackpacksMain singleton;
    public static BackpacksMain singleton() {
        return singleton;
    }
	
	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if(!(sender instanceof ConsoleCommandSender) && !sender.isOp())
		{
			sender.sendMessage(PLUGIN_PREFIX + "§cYou don't have permission for that!");
			return true;
		}
		if(args.length < 1 || args.length > 3)
		{
			sendHelp(sender);
			return true;
		}
		
		String subcmd = args[0].toLowerCase();
        Player p;
		switch(subcmd)
		{
			case "reloadrecipes":
                itemLoader.loadItemsFromCode();
				if(args.length != 1)
				{
					sender.sendMessage(PLUGIN_PREFIX + "/backpacks reloadRecipes §c<no other arguments here>");
					sender.sendMessage(PLUGIN_PREFIX + "Recipes reloaded anyway.");
				}
				else sender.sendMessage(PLUGIN_PREFIX + "Recipes reloaded.");
				break;
			case "giveender":
			case "give":
				int amount = 1;
                if(args.length == 1) {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(PLUGIN_PREFIX + "/backpacks " + subcmd + " §6<Player> §9[amount]");
                        return true;
                    }
                    p = (Player) sender;
				} else {
                    p = Bukkit.getPlayer(args[1]);
                }
                if(p == null) {
                    sender.sendMessage(PLUGIN_PREFIX + "§cSorry, but §6" + args[1] + "§c isn't online right now.");
                    return true;
                }

				if(args.length == 3)
				{
					try { amount = Integer.parseInt(args[2]); } catch (NumberFormatException ignored)
					{ sender.sendMessage(PLUGIN_PREFIX + "/backpacks " + subcmd + " §6<Player> §9[amount]§e. §cThe amount should be an integer though :)"); return false; }
				}
				ItemStack t;
				if(subcmd.length() == 4) t = backpacks.getItems().getFirst().create();
				else t = backpacks.getItems().stream().filter(item -> item.getModelDataInformation().getModelName().contains("ender")).findAny().get().create();
				t.setAmount(amount);
				p.getInventory().addItem(t);
				if(subcmd.length() == 4) sender.sendMessage(PLUGIN_PREFIX + "Gave " + amount + " Backpack" + (amount == 1 ? "" : "s") + " to §c" + p.getName());
				else sender.sendMessage(PLUGIN_PREFIX + "Gave " + amount + " Ender-Backpack" + (amount == 1 ? "" : "s") + " to §c" + p.getName());
				break;
            case "info":
                if (isDevelopmentBuild) {
                    if (!(sender instanceof Player player)) {
                        sender.sendMessage(PLUGIN_PREFIX + "This command can only be executed by a player");
                        return true;
                    }
                    player.sendMessage(backpacks.getDebugInfo(player.getInventory().getItemInMainHand()));
                }
                break;
            case "modeldata":
                if (isDevelopmentBuild) {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(PLUGIN_PREFIX + "This command can only be executed by a player");
                        return true;
                    }
                    p = (Player) sender;
                    ItemStack item = p.getInventory().getItemInMainHand();
                    if (item.getType() == Material.AIR) item = p.getInventory().getItemInOffHand();
                    if (item.getType() == Material.AIR) {
                        p.sendMessage(PLUGIN_PREFIX + "You need to hold something.");
                        return true;
                    }

                    ItemMeta meta = item.getItemMeta();

                    assert meta != null;

                    var prev = meta.getItemModel();
                    if (prev == null) prev = new NamespacedKey("unknown", "unknown");
                    var _new = new NamespacedKey("backpacks", "backpack");

                    meta.setItemModel(_new);
                    item.setItemMeta(meta);
                    p.sendMessage("§eDone. | %s:%s -> %s:%s".formatted(prev.getNamespace(), prev.getKey(), _new.getNamespace(), _new.getKey()));
                    break;
                }
			default:
				sendHelp(sender);
		}
		return true;
	}
	
	void sendHelp(CommandSender sender)
	{
		sender.sendMessage(PLUGIN_PREFIX + "§cUnknown command. Here's some help:");
		sender.sendMessage(PLUGIN_PREFIX + "/backpacks reloadRecipes");
		sender.sendMessage(PLUGIN_PREFIX + "/backpacks give §6<Player> §9[amount]");
		sender.sendMessage(PLUGIN_PREFIX + "/backpacks giveender §6<Player> §9[amount]");
	}
	
	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if(!sender.isOp()) return new ArrayList<>();
		if(args.length == 1) return Arrays.asList("reloadRecipes", "give", "giveender");
		
		
		String subcmd = args[0].toLowerCase();
		if(!subcmd.equals("give") && !subcmd.equals("giveender")) return new ArrayList<>();
		
		if(args.length == 2)
		{
			ArrayList<String> s = new ArrayList<>();
			for(Player p : Bukkit.getOnlinePlayers()) s.add(p.getName());
			return s;
		}
		if(args.length == 3) return Collections.singletonList("[Amount]");
		return new ArrayList<>();
	}

    public static List<Item> generateDefaultItems() {
        return backpacks.generateDefaultItems();
    }
}
