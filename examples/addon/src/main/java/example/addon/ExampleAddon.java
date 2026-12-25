package example.addon;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import work.maiotanet.modernwarfare.api.ModernWarfareApi;
import work.maiotanet.modernwarfare.api.event.FighterKillEvent;
import work.maiotanet.modernwarfare.api.event.MatchEndEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.BiConsumer;

/** ModernWarfare に銃と戦車を足し、撃破と決着を受け取る見本。 / Adds a gun and a tank, and listens to kills and results. */
public final class ExampleAddon extends JavaPlugin implements Listener {
    @Override
    public void onEnable() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource("content.yml"), StandardCharsets.UTF_8));
        ModernWarfareApi.get().register(this, c -> {
            each(y, "weapons", c::weapon);
            each(y, "guns", c::gun);
            each(y, "vehicles", c::vehicle);
            c.translations("en_us", Map.of(
                    "item.example_rifle.name", "Prototype Rifle", "item.example_rifle.desc", "A rifle added by the example addon",
                    "weapon.example_cannon.name", "Prototype cannon",
                    "item.example_tank.name", "Prototype Tank", "item.example_tank.desc", "A tank added by the example addon"));
        });
        getServer().getPluginManager().registerEvents(this, this);
    }

    private static void each(YamlConfiguration y, String key, BiConsumer<String, ConfigurationSection> to) {
        ConfigurationSection s = y.getConfigurationSection(key);
        for (String id : s.getKeys(false)) to.accept(id, s.getConfigurationSection(id));
    }

    @EventHandler
    public void onKill(FighterKillEvent e) {
        if (e.getKiller().entity().orElse(null) instanceof Player p) p.giveExp(1);
    }

    @EventHandler
    public void onEnd(MatchEndEvent e) {
        getLogger().info(e.getMatch().map().name() + ": " + e.getWinner().map(Enum::name).orElse("-"));
    }
}
