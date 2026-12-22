package hu.mlboxpvp.mine;

import org.bukkit.Material;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class MineDefinition {

    private final String id;
    private String displayName;
    private String npcName;
    private String accentColor;
    private final Set<Material> blocks = new LinkedHashSet<>();
    private final MineMobConfig mobConfig;
    private final Map<TradeCategory, Map<String, TradeItem>> categories = new EnumMap<>(TradeCategory.class);

    public MineDefinition(String id, String displayName, String npcName, String accentColor, Set<Material> blocks, MineMobConfig mobConfig) {
        this.id = id.toLowerCase();
        this.displayName = displayName;
        this.npcName = npcName;
        this.accentColor = accentColor != null ? accentColor : "#38bdf8";
        if (blocks != null) this.blocks.addAll(blocks);
        this.mobConfig = mobConfig;
        for (TradeCategory cat : TradeCategory.values()) {
            categories.put(cat, new LinkedHashMap<>());
        }
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getNpcName() { return npcName; }
    public void setNpcName(String npcName) { this.npcName = npcName; }
    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }
    public Set<Material> getBlocks() { return blocks; }
    public MineMobConfig getMobConfig() { return mobConfig; }

    public Map<String, TradeItem> getTrades(TradeCategory category) {
        return categories.computeIfAbsent(category, k -> new LinkedHashMap<>());
    }
}
