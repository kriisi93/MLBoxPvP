package hu.mlboxpvp;

import hu.mlboxpvp.mine.MineMobConfig;
import hu.mlboxpvp.mine.TradeCategory;
import hu.mlboxpvp.mine.TradeItem;
import hu.mlboxpvp.mob.MineMobManager;
import hu.mlboxpvp.util.ColorUtil;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MLBoxPvPTest {

    @Test
    void convertsHexLegacyAndMiniMessageCleanly() {
        String converted = ColorUtil.toMiniMessage("&#3b82f6&lLapis Őrző &r#22c55eOK");
        assertTrue(converted.contains("<#3b82f6>"));
        assertTrue(converted.contains("<bold>"));
        assertTrue(converted.contains("<#22c55e>"));

        String gradient = "<gradient:#38bdf8:#6366f1><bold>MLBoxPvP</bold></gradient>";
        assertEquals(gradient, ColorUtil.toMiniMessage(gradient));

        String plain = PlainTextComponentSerializer.plainText().serialize(ColorUtil.parse(converted));
        assertEquals("Lapis Őrző OK", plain);
    }

    @Test
    void formatsMobHpNametagWithDynamicColorThresholds() {
        String template = "{name} | {hp_color}❤ {hp}/{max_hp}";

        String full = MineMobManager.formatNametag(template, "&#3b82f6Lapis Őrző", 20.0, 20.0);
        assertTrue(full.contains("&#22c55e❤ 20/20"));

        String mid = MineMobManager.formatNametag(template, "&#3b82f6Lapis Őrző", 9.4, 20.0);
        assertTrue(mid.contains("&#facc15❤ 10/20"));

        String low = MineMobManager.formatNametag(template, "&#3b82f6Lapis Őrző", 4.1, 20.0);
        assertTrue(low.contains("&#ef4444❤ 5/20"));
    }

    @Test
    void parsesLeatherHexColorsAndCategories() {
        Color blue = TradeItem.parseHexColor("#1d4ed8");
        assertNotNull(blue);
        assertEquals(0x1d, blue.getRed());
        assertEquals(0x4e, blue.getGreen());
        assertEquals(0xd8, blue.getBlue());
        assertNull(TradeItem.parseHexColor("invalid"));

        assertEquals(TradeCategory.SWORDS, TradeCategory.fromString("kard"));
        assertEquals(TradeCategory.ARMOR, TradeCategory.fromString("szett"));
        assertEquals(TradeCategory.PICKAXES, TradeCategory.fromString("csákány"));
    }

    @Test
    void validatesDefaultMinesProgressionUsesOnlyLeatherArmorWoodAndStoneSwordsAndValidChains() {
        var stream = getClass().getClassLoader().getResourceAsStream("mines.yml");
        assertNotNull(stream, "mines.yml must exist on classpath");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        ConfigurationSection mines = cfg.getConfigurationSection("mines");
        assertNotNull(mines);

        Set<String> allGearIds = new HashSet<>();
        Set<String> requiredGearIds = new HashSet<>();

        for (String mineId : mines.getKeys(false)) {
            ConfigurationSection armor = mines.getConfigurationSection(mineId + ".categories.armor");
            assertNotNull(armor);
            for (String tid : armor.getKeys(false)) {
                String mat = armor.getString(tid + ".reward.material");
                assertNotNull(mat);
                assertTrue(mat.startsWith("LEATHER_"), "Armor must be leather only: " + mat);
                assertNotNull(armor.getString(tid + ".reward.leather-color"), "Leather armor must have leather-color");
                allGearIds.add(armor.getString(tid + ".gear-id", tid));
                String req = armor.getString(tid + ".requires-gear");
                if (req != null) requiredGearIds.add(req);
            }

            ConfigurationSection swords = mines.getConfigurationSection(mineId + ".categories.swords");
            assertNotNull(swords);
            for (String tid : swords.getKeys(false)) {
                String mat = swords.getString(tid + ".reward.material");
                if (mineId.equals("diamond")) {
                    assertEquals("STONE_SWORD", mat, "Top mine sword must be STONE_SWORD");
                } else {
                    assertEquals("WOODEN_SWORD", mat, "Lower mines must use WOODEN_SWORD");
                }
                allGearIds.add(swords.getString(tid + ".gear-id", tid));
                String req = swords.getString(tid + ".requires-gear");
                if (req != null) requiredGearIds.add(req);
            }

            ConfigurationSection picks = mines.getConfigurationSection(mineId + ".categories.pickaxes");
            assertNotNull(picks);
            for (String tid : picks.getKeys(false)) {
                allGearIds.add(picks.getString(tid + ".gear-id", tid));
                String req = picks.getString(tid + ".requires-gear");
                if (req != null) requiredGearIds.add(req);
            }
        }

        // Every requires-gear in the upgrade chain must match a real gear-id!
        for (String req : requiredGearIds) {
            assertTrue(allGearIds.contains(req), "Broken upgrade chain: missing gear-id " + req);
        }
        assertTrue(requiredGearIds.size() >= 20, "Expected rich multi-tier upgrade chain");
    }

    @Test
    void enforcesSafeMineMobConfigBounds() {
        MineMobConfig mob = new MineMobConfig(true, 0, EntityType.ZOMBIE, "Test", -5.0, 0.0, Material.LAPIS_LAZULI, 12, 5, 5);
        assertEquals(1, mob.getBlocksToSpawn());
        assertEquals(1.0, mob.getMaxHealth(), 0.001);
        assertEquals(12, mob.getDropMin());
        assertEquals(12, mob.getDropMax());
        assertEquals(15, mob.getDespawnSeconds());
    }
}
