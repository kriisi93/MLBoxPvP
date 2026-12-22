package hu.mlboxpvp;

import hu.mlboxpvp.command.MLBoxCommand;
import hu.mlboxpvp.gui.GuiListener;
import hu.mlboxpvp.messages.MessageManager;
import hu.mlboxpvp.mine.MineManager;
import hu.mlboxpvp.mob.MineMobManager;
import hu.mlboxpvp.npc.MineNpcManager;
import hu.mlboxpvp.shop.MineShopGui;
import hu.mlboxpvp.util.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * MLBoxPvP — Letisztult BoxPvP Bánya NPC Bolt & Bánya-Mob plugin (Paper / Purpur / Folia 1.21.8 – 26.4).
 */
public final class MLBoxPvPPlugin extends JavaPlugin {

    private FoliaScheduler scheduler;
    private MessageManager messages;
    private MineManager mineManager;
    private MineShopGui shopGui;
    private MineNpcManager npcManager;
    private MineMobManager mobManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.scheduler = new FoliaScheduler(this);
        this.messages = new MessageManager(this);
        this.mineManager = new MineManager(this);
        this.shopGui = new MineShopGui(this);
        this.npcManager = new MineNpcManager(this);
        this.mobManager = new MineMobManager(this);

        Bukkit.getPluginManager().registerEvents(new GuiListener(), this);
        Bukkit.getPluginManager().registerEvents(npcManager, this);
        Bukkit.getPluginManager().registerEvents(mobManager, this);

        MLBoxCommand cmd = new MLBoxCommand(this);
        PluginCommand pluginCmd = getCommand("mlbox");
        if (pluginCmd != null) {
            pluginCmd.setExecutor(cmd);
            pluginCmd.setTabCompleter(cmd);
        }

        getLogger().info("MLBoxPvP v" + getPluginMeta().getVersion() + " elindult! Betöltött bányák: " + mineManager.getAllMines().size());
    }

    @Override
    public void onDisable() {
        if (scheduler != null) {
            scheduler.cancelAll();
        }
        getLogger().info("MLBoxPvP sikeresen leállt.");
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        mineManager.reload();
        npcManager.reload();
    }

    public FoliaScheduler getScheduler() { return scheduler; }
    public MessageManager getMessages() { return messages; }
    public MineManager getMineManager() { return mineManager; }
    public MineShopGui getShopGui() { return shopGui; }
    public MineNpcManager getNpcManager() { return npcManager; }
    public MineMobManager getMobManager() { return mobManager; }
}
