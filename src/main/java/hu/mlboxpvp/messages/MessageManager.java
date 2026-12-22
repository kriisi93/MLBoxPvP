package hu.mlboxpvp.messages;

import hu.mlboxpvp.util.ColorUtil;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.Map;

public final class MessageManager {

    private final Plugin plugin;
    private FileConfiguration config;
    private String prefix;

    public MessageManager(Plugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        this.prefix = config.getString("prefix", "<gradient:#38bdf8:#6366f1><bold>MLBoxPvP</bold></gradient> &#475569» &r");
    }

    public String raw(String path) {
        return config.getString(path, "&#ef4444Missing message: " + path);
    }

    public String raw(String path, Map<String, String> placeholders) {
        String text = raw(path);
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            text = text.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        return text;
    }

    public Component component(String path) {
        return ColorUtil.parse(raw(path));
    }

    public Component component(String path, Map<String, String> placeholders) {
        return ColorUtil.parse(raw(path, placeholders));
    }

    public Component componentNoItalic(String path, Map<String, String> placeholders) {
        return ColorUtil.parseNoItalic(raw(path, placeholders));
    }

    public void send(Audience target, String path) {
        target.sendMessage(ColorUtil.parse(prefix + raw(path)));
    }

    public void send(Audience target, String path, Map<String, String> placeholders) {
        target.sendMessage(ColorUtil.parse(prefix + raw(path, placeholders)));
    }

    public void sendNoPrefix(Audience target, String path, Map<String, String> placeholders) {
        target.sendMessage(ColorUtil.parse(raw(path, placeholders)));
    }

    public void sendRaw(Audience target, String text) {
        target.sendMessage(ColorUtil.parse(prefix + text));
    }

    public void sendPlain(Audience target, String text) {
        target.sendMessage(ColorUtil.parse(text));
    }

    public void actionBar(Player player, String path, Map<String, String> placeholders) {
        player.sendActionBar(ColorUtil.parse(raw(path, placeholders)));
    }
}
