package hu.mlboxpvp.npc;

import hu.mlboxpvp.MLBoxPvPPlugin;
import hu.mlboxpvp.mine.MineDefinition;
import hu.mlboxpvp.util.ColorUtil;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Beépített, nulla külső függőségű Bánya NPC kezelő (PDC + npcs.yml nyilvántartás).
 */
public final class MineNpcManager implements Listener {

    public record NpcRecord(UUID entityUuid, String mineId, String world, int x, int y, int z) {}

    private final MLBoxPvPPlugin plugin;
    private final NamespacedKey npcMineKey;
    private final File file;
    private final Map<UUID, NpcRecord> trackedNpcs = new LinkedHashMap<>();

    public MineNpcManager(MLBoxPvPPlugin plugin) {
        this.plugin = plugin;
        this.npcMineKey = new NamespacedKey(plugin, "mlbox_npc_mine");
        this.file = new File(plugin.getDataFolder(), "npcs.yml");
        reload();
    }

    public void reload() {
        trackedNpcs.clear();
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("npcs");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                ConfigurationSection s = sec.getConfigurationSection(key);
                if (s == null) continue;
                trackedNpcs.put(id, new NpcRecord(
                        id, s.getString("mine", "lapis"),
                        s.getString("world", "world"),
                        s.getInt("x"), s.getInt("y"), s.getInt("z")));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (NpcRecord r : trackedNpcs.values()) {
            String base = "npcs." + r.entityUuid();
            cfg.set(base + ".mine", r.mineId());
            cfg.set(base + ".world", r.world());
            cfg.set(base + ".x", r.x());
            cfg.set(base + ".y", r.y());
            cfg.set(base + ".z", r.z());
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Nem sikerült menteni az npcs.yml fájlt.", e);
        }
    }

    public void spawnNpc(Player admin, MineDefinition mine) {
        Location loc = admin.getLocation();
        plugin.getScheduler().runRegion(loc, () -> {
            Villager npc = (Villager) loc.getWorld().spawnEntity(loc, EntityType.VILLAGER);
            npc.customName(ColorUtil.parse(mine.getNpcName()));
            npc.setCustomNameVisible(true);
            npc.setAI(false);
            npc.setInvulnerable(true);
            npc.setSilent(true);
            npc.setCollidable(false);
            npc.setRemoveWhenFarAway(false);
            npc.setProfession(Villager.Profession.WEAPONSMITH);
            npc.getPersistentDataContainer().set(npcMineKey, PersistentDataType.STRING, mine.getId());

            trackedNpcs.put(npc.getUniqueId(), new NpcRecord(
                    npc.getUniqueId(), mine.getId(), loc.getWorld().getName(),
                    loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
            save();

            plugin.getMessages().send(admin, "npc.spawned", Map.of("mine", mine.getDisplayName()));
        });
    }

    public boolean removeNearestNpc(Player admin) {
        for (Entity e : admin.getNearbyEntities(5, 5, 5)) {
            if (e.getPersistentDataContainer().has(npcMineKey, PersistentDataType.STRING)) {
                UUID id = e.getUniqueId();
                plugin.getScheduler().runEntity(e, e::remove);
                trackedNpcs.remove(id);
                save();
                return true;
            }
        }
        return false;
    }

    public Map<UUID, NpcRecord> getTrackedNpcs() {
        return trackedNpcs;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Entity clicked = event.getRightClicked();
        String mineId = clicked.getPersistentDataContainer().get(npcMineKey, PersistentDataType.STRING);
        if (mineId == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!player.hasPermission("mlboxpvp.use")) {
            plugin.getMessages().send(player, "general.no-permission");
            return;
        }
        Optional<MineDefinition> mine = plugin.getMineManager().getMine(mineId);
        if (mine.isEmpty()) {
            plugin.getMessages().send(player, "mine.not-found", Map.of("mine", mineId));
            return;
        }
        plugin.getShopGui().openCategories(player, mine.get());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcDamaged(EntityDamageEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(npcMineKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
    }
}
