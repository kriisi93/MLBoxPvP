package hu.mlboxpvp.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

/**
 * 100% Paper / Purpur / Folia kompatibilis ütemező (nulla Bukkit.getScheduler() hívás).
 */
public final class FoliaScheduler {

    private final Plugin plugin;

    public FoliaScheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    public ScheduledTask runRegion(Location location, Runnable task) {
        return Bukkit.getRegionScheduler().run(plugin, location, s -> task.run());
    }

    public ScheduledTask runEntity(Entity entity, Runnable task) {
        return entity.getScheduler().run(plugin, s -> task.run(), null);
    }

    public ScheduledTask runEntityLater(Entity entity, Runnable task, long delayTicks) {
        return entity.getScheduler().runDelayed(plugin, s -> task.run(), null, Math.max(1L, delayTicks));
    }

    public void cancelAll() {
        Bukkit.getAsyncScheduler().cancelTasks(plugin);
        Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
    }
}
