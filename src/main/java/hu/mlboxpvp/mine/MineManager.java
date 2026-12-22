package hu.mlboxpvp.mine;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;

/**
 * A mines.yml kezelője: betöltés, O(1) blokk-bánya keresés és élő mentés szerveroldali parancsokból.
 */
public final class MineManager {

    private final Plugin plugin;
    private final File file;
    private final Map<String, MineDefinition> mines = new LinkedHashMap<>();
    private final Map<Material, MineDefinition> blockLookup = new HashMap<>();

    public MineManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "mines.yml");
        reload();
    }

    public void reload() {
        mines.clear();
        blockLookup.clear();
        if (!file.exists()) {
            plugin.saveResource("mines.yml", false);
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = cfg.getConfigurationSection("mines");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;

            String displayName = sec.getString("display-name", "&#38bdf8&l" + id);
            String npcName = sec.getString("npc-name", "&#38bdf8&l✦ " + id + " Kereskedő ✦");
            String accent = sec.getString("accent-color", "#38bdf8");

            Set<Material> blocks = new LinkedHashSet<>();
            for (String matName : sec.getStringList("blocks")) {
                Material m = Material.matchMaterial(matName);
                if (m != null) blocks.add(m);
            }

            ConfigurationSection mobSec = sec.getConfigurationSection("mob");
            MineMobConfig mobConfig = parseMobConfig(id, mobSec);

            MineDefinition def = new MineDefinition(id, displayName, npcName, accent, blocks, mobConfig);

            ConfigurationSection catsSec = sec.getConfigurationSection("categories");
            if (catsSec != null) {
                for (TradeCategory cat : TradeCategory.values()) {
                    ConfigurationSection cSec = catsSec.getConfigurationSection(cat.getId());
                    if (cSec == null) continue;
                    for (String tradeId : cSec.getKeys(false)) {
                        ConfigurationSection tSec = cSec.getConfigurationSection(tradeId);
                        if (tSec == null) continue;
                        TradeItem item = parseTradeItem(tradeId, tSec);
                        def.getTrades(cat).put(tradeId.toLowerCase(), item);
                    }
                }
            }

            mines.put(def.getId(), def);
            for (Material b : def.getBlocks()) {
                blockLookup.put(b, def);
            }
        }
    }

    private MineMobConfig parseMobConfig(String mineId, ConfigurationSection s) {
        if (s == null) {
            return new MineMobConfig(true, 25, EntityType.ZOMBIE, "&#38bdf8&l" + mineId + " Őrző",
                    20.0, 4.0, Material.LAPIS_LAZULI, 8, 16, 120);
        }
        EntityType entityType = EntityType.ZOMBIE;
        try {
            entityType = EntityType.valueOf(s.getString("entity-type", "ZOMBIE").toUpperCase());
        } catch (IllegalArgumentException ignored) {}
        Material drop = Material.matchMaterial(s.getString("drop-material", "LAPIS_LAZULI"));
        if (drop == null) drop = Material.LAPIS_LAZULI;

        return new MineMobConfig(
                s.getBoolean("enabled", true),
                s.getInt("blocks-to-spawn", 25),
                entityType,
                s.getString("name", "&#38bdf8&l" + mineId + " Őrző"),
                s.getDouble("max-health", 20.0),
                s.getDouble("attack-damage", 4.0),
                drop,
                s.getInt("drop-min", 8),
                s.getInt("drop-max", 16),
                s.getInt("despawn-seconds", plugin.getConfig().getInt("mine-mobs.default-despawn-seconds", 120))
        );
    }

    private TradeItem parseTradeItem(String tradeId, ConfigurationSection t) {
        int slot = t.getInt("slot", -1);
        String gearId = t.getString("gear-id", tradeId.toLowerCase());
        String requiresGear = t.getString("requires-gear", null);
        String requiresGearName = t.getString("requires-gear-name", null);

        ConfigurationSection cost = t.getConfigurationSection("cost");
        Material costMat = cost != null ? Material.matchMaterial(cost.getString("material", "LAPIS_LAZULI")) : Material.LAPIS_LAZULI;
        int costAmt = cost != null ? cost.getInt("amount", 64) : 64;
        String costName = cost != null ? cost.getString("display-name", null) : null;
        String costB64 = cost != null ? cost.getString("custom-item-base64", null) : null;

        ConfigurationSection reward = t.getConfigurationSection("reward");
        Material rewardMat = reward != null ? Material.matchMaterial(reward.getString("material", "WOODEN_SWORD")) : Material.WOODEN_SWORD;
        int rewardAmt = reward != null ? reward.getInt("amount", 1) : 1;
        String rewardName = reward != null ? reward.getString("name", null) : null;
        String leatherColor = reward != null ? reward.getString("leather-color", null) : null;
        List<String> rewardLore = reward != null ? reward.getStringList("lore") : List.of();
        String rewardB64 = reward != null ? reward.getString("custom-item-base64", null) : null;

        Map<String, Integer> enchants = new LinkedHashMap<>();
        if (reward != null && reward.isConfigurationSection("enchants")) {
            ConfigurationSection es = reward.getConfigurationSection("enchants");
            if (es != null) {
                for (String k : es.getKeys(false)) {
                    enchants.put(k.toUpperCase(), es.getInt(k, 1));
                }
            }
        }
        return new TradeItem(tradeId.toLowerCase(), slot, gearId, requiresGear, requiresGearName,
                costMat, costAmt, costName, costB64,
                rewardMat, rewardAmt, rewardName, leatherColor, rewardLore, enchants, rewardB64);
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (MineDefinition m : mines.values()) {
            String base = "mines." + m.getId();
            cfg.set(base + ".display-name", m.getDisplayName());
            cfg.set(base + ".npc-name", m.getNpcName());
            cfg.set(base + ".accent-color", m.getAccentColor());
            cfg.set(base + ".blocks", m.getBlocks().stream().map(Material::name).toList());

            MineMobConfig mob = m.getMobConfig();
            cfg.set(base + ".mob.enabled", mob.isEnabled());
            cfg.set(base + ".mob.blocks-to-spawn", mob.getBlocksToSpawn());
            cfg.set(base + ".mob.entity-type", mob.getEntityType().name());
            cfg.set(base + ".mob.name", mob.getName());
            cfg.set(base + ".mob.max-health", mob.getMaxHealth());
            cfg.set(base + ".mob.attack-damage", mob.getAttackDamage());
            cfg.set(base + ".mob.drop-material", mob.getDropMaterial().name());
            cfg.set(base + ".mob.drop-min", mob.getDropMin());
            cfg.set(base + ".mob.drop-max", mob.getDropMax());
            cfg.set(base + ".mob.despawn-seconds", mob.getDespawnSeconds());

            for (TradeCategory cat : TradeCategory.values()) {
                for (TradeItem ti : m.getTrades(cat).values()) {
                    String tb = base + ".categories." + cat.getId() + "." + ti.getId();
                    if (ti.getSlot() >= 0) cfg.set(tb + ".slot", ti.getSlot());
                    cfg.set(tb + ".gear-id", ti.getGearId());
                    if (ti.hasGearRequirement()) {
                        cfg.set(tb + ".requires-gear", ti.getRequiresGearId());
                        if (ti.getRequiresGearName() != null) {
                            cfg.set(tb + ".requires-gear-name", ti.getRequiresGearName());
                        }
                    }
                    cfg.set(tb + ".cost.material", ti.getCostMaterial().name());
                    cfg.set(tb + ".cost.amount", ti.getCostAmount());
                    cfg.set(tb + ".cost.display-name", ti.getCostDisplayName());
                    if (ti.getCostSerializedBase64() != null) {
                        cfg.set(tb + ".cost.custom-item-base64", ti.getCostSerializedBase64());
                    }
                    cfg.set(tb + ".reward.material", ti.getRewardMaterial().name());
                    cfg.set(tb + ".reward.amount", ti.getRewardAmount());
                    if (ti.getRewardName() != null) cfg.set(tb + ".reward.name", ti.getRewardName());
                    if (ti.getLeatherColorHex() != null) cfg.set(tb + ".reward.leather-color", ti.getLeatherColorHex());
                    if (!ti.getRewardLore().isEmpty()) cfg.set(tb + ".reward.lore", ti.getRewardLore());
                    if (!ti.getRewardEnchants().isEmpty()) {
                        for (Map.Entry<String, Integer> e : ti.getRewardEnchants().entrySet()) {
                            cfg.set(tb + ".reward.enchants." + e.getKey(), e.getValue());
                        }
                    }
                    if (ti.getRewardSerializedBase64() != null) {
                        cfg.set(tb + ".reward.custom-item-base64", ti.getRewardSerializedBase64());
                    }
                }
            }
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Nem sikerült menteni a mines.yml fájlt!", e);
        }
        rebuildBlockLookup();
    }

    public void rebuildBlockLookup() {
        blockLookup.clear();
        for (MineDefinition m : mines.values()) {
            for (Material b : m.getBlocks()) {
                blockLookup.put(b, m);
            }
        }
    }

    public Optional<MineDefinition> getMine(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(mines.get(id.toLowerCase()));
    }

    public Optional<MineDefinition> findMineByBlock(Material blockType) {
        return Optional.ofNullable(blockLookup.get(blockType));
    }

    public Collection<MineDefinition> getAllMines() {
        return Collections.unmodifiableCollection(mines.values());
    }

    public boolean createMine(String id, Material block, Material drop) {
        String key = id.toLowerCase();
        if (mines.containsKey(key)) return false;
        String cap = Character.toUpperCase(key.charAt(0)) + key.substring(1);
        MineMobConfig mob = new MineMobConfig(true, 25, EntityType.ZOMBIE,
                "&#38bdf8&l" + cap + " Őrző", 20.0, 4.0, drop, 8, 16, 120);
        MineDefinition def = new MineDefinition(
                key,
                "<gradient:#38bdf8:#6366f1><bold>" + cap + " Bánya</bold></gradient>",
                "<gradient:#38bdf8:#6366f1><bold>✦ " + cap + " Kereskedő ✦</bold></gradient>",
                "#38bdf8",
                Set.of(block),
                mob
        );
        mines.put(key, def);
        save();
        return true;
    }

    public boolean deleteMine(String id) {
        MineDefinition removed = mines.remove(id.toLowerCase());
        if (removed == null) return false;
        save();
        return true;
    }
}
