package net.justonedev.mc.backpacks.main.resourcepack;

import net.justonedev.mc.backpacks.main.BackpacksMain;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class ResourcePackManager implements Listener {
    private Resourcepack resourcepack;

    public ResourcePackManager(JavaPlugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public Resourcepack getResourcepack() {
        return resourcepack;
    }

    public void setResourcepack(Resourcepack resourcepack) {
        BackpacksMain.singleton().getLogger().info("Loading Duplos Resource pack from " + resourcepack.getRESOURCE_PACK_URL());
        this.resourcepack = resourcepack;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (resourcepack == null) return;
        if (BackpacksMain.useResourcePack) event.getPlayer().addResourcePack(
                resourcepack.getRESOURCE_PACK_UUID(), resourcepack.getRESOURCE_PACK_URL(), resourcepack.getRESOURCE_PACK_SHA1(),
                "This server uses a resource pack. Usage is recommended.", resourcepack.isForce());
    }
}
