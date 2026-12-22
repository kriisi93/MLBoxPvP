package hu.mlboxpvp.mob;

import hu.mlboxpvp.MLBoxPvPPlugin;
import hu.mlboxpvp.mine.MineDefinition;
import hu.mlboxpvp.mine.MineMobConfig;
import hu.mlboxpvp.mine.TradeItem;
import hu.mlboxpvp.util.ColorUtil;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Bánya-mob rendszer: megadott számú kiütött bánya-blokk után lespawnol egy élő HP kijelzős
 * bánya-őrző mobot (pl. 20 HP), amely megöléskor az adott bánya nyersanyagát adja (pl. Lapis).
 */
public final class MineMobManager implements Listener {

    private final MLBoxPvPPlugin plugin;
    private final NamespacedKey mobMineKey;
    private final Map<UUID, Map<String, Integer>> blockCounters = new ConcurrentHashMap<>();

    public MineMobManager(MLBoxPvPPlugin plugin) {
        this.plugin = plugin;
        this.mobMineKey = new NamespacedKey(plugin, "mlbox_mob_mine");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMineBlockBreak(BlockBreakEvent event) {
        Optional<MineDefinition> mineOpt = plugin.getMineManager().findMineByBlock(event.getBlock().getType());
        if (mineOpt.isEmpty()) return;

        MineDefinition mine = mineOpt.get();
        MineMobConfig mob = mine.getMobConfig();
        if (!mob.isEnabled()) return;

        Player player = event.getPlayer();
        Map<String, Integer> perMine = blockCounters.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>());
        int count = perMine.merge(mine.getId(), 1, Integer::sum);
        int target = mob.getBlocksToSpawn();

        if (count >= target) {
            perMine.put(mine.getId(), 0);
            Location spawnLoc = event.getBlock().getLocation().add(0.5, 0.2, 0.5);
            spawnMineMob(mine, spawnLoc, player);
        } else if (plugin.getConfig().getBoolean("mine-mobs.show-progress-actionbar", true)) {
            plugin.getMessages().actionBar(player, "mob.progress-actionbar", Map.of(
                    "mine_name", mine.getDisplayName(),
                    "current", Integer.toString(count),
                    "target", Integer.toString(target)
            ));
        }
    }

    public void spawnMineMob(MineDefinition mine, Location location, Player triggerPlayer) {
        MineMobConfig cfg = mine.getMobConfig();
        if (location.getWorld() == null) return;

        plugin.getScheduler().runRegion(location, () -> {
            Entity spawned = location.getWorld().spawnEntity(location, cfg.getEntityType());
            if (!(spawned instanceof LivingEntity mob)) {
                spawned.remove();
                return;
            }

            AttributeInstance maxHpAttr = mob.getAttribute(Attribute.MAX_HEALTH);
            if (maxHpAttr != null) {
                maxHpAttr.setBaseValue(cfg.getMaxHealth());
            }
            mob.setHealth(cfg.getMaxHealth());

            AttributeInstance dmgAttr = mob.getAttribute(Attribute.ATTACK_DAMAGE);
            if (dmgAttr != null) {
                dmgAttr.setBaseValue(cfg.getAttackDamage());
            }

            mob.getPersistentDataContainer().set(mobMineKey, PersistentDataType.STRING, mine.getId());
            mob.setCustomNameVisible(true);
            mob.setRemoveWhenFarAway(true);
            updateNametag(mob, cfg, cfg.getMaxHealth());

            location.getWorld().spawnParticle(Particle.ENCHANTED_HIT, location.clone().add(0, 1, 0), 22, 0.4, 0.6, 0.4, 0.1);
            location.getWorld().playSound(location, Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 0.6f, 1.4f);

            if (triggerPlayer != null && triggerPlayer.isOnline()) {
                plugin.getMessages().send(triggerPlayer, "mob.spawned", Map.of(
                        "mob_name", cfg.getName(),
                        "hp", formatHp(cfg.getMaxHealth())
                ));
            }

            // Automatikus eltűnés, ha nem ölik meg időben (Folia EntityScheduler)
            long despawnTicks = cfg.getDespawnSeconds() * 20L;
            plugin.getScheduler().runEntityLater(mob, () -> {
                if (mob.isValid() && !mob.isDead()) {
                    mob.remove();
                }
            }, despawnTicks);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMobDamaged(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity mob)) return;
        String mineId = mob.getPersistentDataContainer().get(mobMineKey, PersistentDataType.STRING);
        if (mineId == null) return;

        Optional<MineDefinition> mineOpt = plugin.getMineManager().getMine(mineId);
        if (mineOpt.isEmpty()) return;
        MineMobConfig cfg = mineOpt.get().getMobConfig();

        plugin.getScheduler().runEntityLater(mob, () -> {
            if (mob.isValid() && !mob.isDead()) {
                updateNametag(mob, cfg, mob.getHealth());
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onMobDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        String mineId = mob.getPersistentDataContainer().get(mobMineKey, PersistentDataType.STRING);
        if (mineId == null) return;

        Optional<MineDefinition> mineOpt = plugin.getMineManager().getMine(mineId);
        if (mineOpt.isEmpty()) return;
        MineMobConfig cfg = mineOpt.get().getMobConfig();

        if (plugin.getConfig().getBoolean("mine-mobs.clear-vanilla-drops", true)) {
            event.getDrops().clear();
        }

        int amount = cfg.getDropMin() >= cfg.getDropMax()
                ? cfg.getDropMin()
                : ThreadLocalRandom.current().nextInt(cfg.getDropMin(), cfg.getDropMax() + 1);
        ItemStack reward = new ItemStack(cfg.getDropMaterial(), amount);

        Player killer = mob.getKiller();
        boolean direct = plugin.getConfig().getBoolean("mine-mobs.direct-to-inventory", true);
        if (killer != null && direct) {
            Map<Integer, ItemStack> overflow = killer.getInventory().addItem(reward);
            overflow.values().forEach(rem -> mob.getWorld().dropItemNaturally(mob.getLocation(), rem));
            killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
            plugin.getMessages().send(killer, "mob.killed-reward", Map.of(
                    "mob_name", cfg.getName(),
                    "amount", Integer.toString(amount),
                    "drop", TradeItem.prettyMaterialName(cfg.getDropMaterial())
            ));
        } else {
            event.getDrops().add(reward);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        blockCounters.remove(event.getPlayer().getUniqueId());
    }

    public void updateNametag(LivingEntity mob, MineMobConfig cfg, double currentHp) {
        double maxHp = cfg.getMaxHealth();
        double clamped = Math.max(0.0, Math.min(maxHp, currentHp));
        String formatted = formatNametag(
                plugin.getConfig().getString("mine-mobs.nametag-format", "{name} &#64748b| {hp_color}❤ {hp}/{max_hp}"),
                cfg.getName(),
                clamped,
                maxHp
        );
        mob.customName(ColorUtil.parse(formatted));
    }

    public static String formatNametag(String template, String mobName, double hp, double maxHp) {
        double ratio = maxHp <= 0 ? 0.0 : hp / maxHp;
        String hpColor = ratio > 0.6 ? "&#22c55e" : (ratio > 0.3 ? "&#facc15" : "&#ef4444");
        return template
                .replace("{name}", mobName)
                .replace("{hp_color}", hpColor)
                .replace("{hp}", formatHp(hp))
                .replace("{max_hp}", formatHp(maxHp));
    }

    public static String formatHp(double hp) {
        return Integer.toString((int) Math.ceil(Math.max(0.0, hp)));
    }
}
