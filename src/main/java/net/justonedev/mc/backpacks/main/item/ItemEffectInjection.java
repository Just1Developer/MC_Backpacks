package net.justonedev.mc.backpacks.main.item;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.TitlePart;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class ItemEffectInjection {

    public static final String KEY_KNABEMALZ = "knabemalz";
    public static final String KEY_REDBULL = "redbull";
    public static final String KEY_REDBULL_LONG = "redbull2";

    private final Map<String, Consumer<Item>> modifiers;

    public ItemEffectInjection(final Plugin plugin) {
        modifiers = new HashMap<>();

        modifiers.put(KEY_KNABEMALZ, (item) -> {
            item.onConsumed(event -> {
                event.getPlayer().playSound(event.getPlayer().getLocation(), "duplos:knabemalz", SoundCategory.PLAYERS, 3.0f, 1.0f);
                final Player player = event.getPlayer();

                Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                    player.sendTitlePart(TitlePart.TITLE, Component.text("§3Erst knackt's"));
                }, 3);
                Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                    player.sendTitlePart(TitlePart.TITLE, Component.text("§fDann knallt's"));
                }, 28);
                Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                    player.sendTitlePart(TitlePart.TITLE, Component.empty());
                }, 62);
                Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                    player.sendTitlePart(TitlePart.TITLE, Component.text("§6Knabe §f     §f"));
                }, 73);
                Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                    player.sendTitlePart(TitlePart.TITLE, Component.text("§6Knabe §fMalz"));
                }, 90);
                Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
                    player.sendTitlePart(TitlePart.TITLE, Component.empty());
                    player.removePotionEffect(PotionEffectType.NAUSEA);
                }, 120);
            });
        });
    }

    public Item inject(Item item) {
        String modifier = item.getEffectInjectionKey();
        var function = modifiers.getOrDefault(modifier, null);
        if (function != null) {
            function.accept(item);
        }
        return item;
    }

}
