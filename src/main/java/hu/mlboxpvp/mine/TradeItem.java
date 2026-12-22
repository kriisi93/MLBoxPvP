package hu.mlboxpvp.mine;

import hu.mlboxpvp.util.ColorUtil;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Egyetlen bolt csere / fejlesztési szint (Trade):
 * - Támogatja a nyersanyag árat (pl. 64x Lapis Lazuli)
 * - Támogatja a fejlesztési láncot (gearId + requiresGearId + requiresGearName)
 * - Támogatja a HEX színű bőr páncél festést (leatherColorHex)
 * - Támogatja a játékon belül fő/másodkézből mentett egyedi ItemStack-eket (Base64)
 */
public final class TradeItem {

    public static final NamespacedKey GEAR_ID_KEY = new NamespacedKey("mlboxpvp", "gear_id");

    private final String id;
    private final int slot;

    private final String gearId;
    private final String requiresGearId;
    private final String requiresGearName;

    private final Material costMaterial;
    private final int costAmount;
    private final String costDisplayName;
    private final String costSerializedBase64;

    private final Material rewardMaterial;
    private final int rewardAmount;
    private final String rewardName;
    private final String leatherColorHex;
    private final List<String> rewardLore;
    private final Map<String, Integer> rewardEnchants;
    private final String rewardSerializedBase64;

    public TradeItem(
            String id, int slot,
            String gearId, String requiresGearId, String requiresGearName,
            Material costMaterial, int costAmount, String costDisplayName, String costSerializedBase64,
            Material rewardMaterial, int rewardAmount, String rewardName, String leatherColorHex,
            List<String> rewardLore, Map<String, Integer> rewardEnchants, String rewardSerializedBase64
    ) {
        this.id = id;
        this.slot = slot;
        this.gearId = (gearId != null && !gearId.isBlank()) ? gearId.toLowerCase() : id.toLowerCase();
        this.requiresGearId = (requiresGearId != null && !requiresGearId.isBlank()) ? requiresGearId.toLowerCase() : null;
        this.requiresGearName = (requiresGearName != null && !requiresGearName.isBlank()) ? requiresGearName : this.requiresGearId;

        this.costMaterial = costMaterial != null ? costMaterial : Material.LAPIS_LAZULI;
        this.costAmount = Math.max(1, costAmount);
        this.costDisplayName = costDisplayName != null && !costDisplayName.isBlank()
                ? costDisplayName
                : prettyMaterialName(this.costMaterial);
        this.costSerializedBase64 = costSerializedBase64;

        this.rewardMaterial = rewardMaterial != null ? rewardMaterial : Material.WOODEN_SWORD;
        this.rewardAmount = Math.max(1, rewardAmount);
        this.rewardName = rewardName;
        this.leatherColorHex = (leatherColorHex != null && !leatherColorHex.isBlank()) ? leatherColorHex : null;
        this.rewardLore = rewardLore != null ? new ArrayList<>(rewardLore) : new ArrayList<>();
        this.rewardEnchants = rewardEnchants != null ? new LinkedHashMap<>(rewardEnchants) : new LinkedHashMap<>();
        this.rewardSerializedBase64 = rewardSerializedBase64;
    }

    public String getId() { return id; }
    public int getSlot() { return slot; }
    public String getGearId() { return gearId; }
    public String getRequiresGearId() { return requiresGearId; }
    public String getRequiresGearName() { return requiresGearName; }
    public boolean hasGearRequirement() { return requiresGearId != null && !requiresGearId.isBlank(); }

    public Material getCostMaterial() { return costMaterial; }
    public int getCostAmount() { return costAmount; }
    public String getCostDisplayName() { return costDisplayName; }
    public String getCostSerializedBase64() { return costSerializedBase64; }

    public Material getRewardMaterial() { return rewardMaterial; }
    public int getRewardAmount() { return rewardAmount; }
    public String getRewardName() { return rewardName; }
    public String getLeatherColorHex() { return leatherColorHex; }
    public List<String> getRewardLore() { return rewardLore; }
    public Map<String, Integer> getRewardEnchants() { return rewardEnchants; }
    public String getRewardSerializedBase64() { return rewardSerializedBase64; }

    public boolean isCustomCost() {
        return costSerializedBase64 != null && !costSerializedBase64.isBlank();
    }

    public ItemStack buildCostTemplate() {
        if (isCustomCost()) {
            try {
                ItemStack decoded = ItemStack.deserializeBytes(Base64.getDecoder().decode(costSerializedBase64));
                decoded.setAmount(1);
                return decoded;
            } catch (Exception ignored) {}
        }
        return new ItemStack(costMaterial, 1);
    }

    public ItemStack buildRewardItem() {
        ItemStack stack;
        if (rewardSerializedBase64 != null && !rewardSerializedBase64.isBlank()) {
            try {
                stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(rewardSerializedBase64));
            } catch (Exception e) {
                stack = new ItemStack(rewardMaterial, rewardAmount);
            }
        } else {
            stack = new ItemStack(rewardMaterial, rewardAmount);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (rewardName != null && !rewardName.isBlank()) {
                    meta.displayName(ColorUtil.parseNoItalic(rewardName));
                }
                if (!rewardLore.isEmpty()) {
                    List<Component> comps = new ArrayList<>();
                    for (String line : rewardLore) {
                        comps.add(ColorUtil.parseNoItalic(line));
                    }
                    meta.lore(comps);
                }
                if (meta instanceof LeatherArmorMeta leatherMeta && leatherColorHex != null) {
                    Color parsedColor = parseHexColor(leatherColorHex);
                    if (parsedColor != null) {
                        leatherMeta.setColor(parsedColor);
                        leatherMeta.addItemFlags(ItemFlag.HIDE_DYE);
                    }
                }
                var encRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
                for (Map.Entry<String, Integer> e : rewardEnchants.entrySet()) {
                    Enchantment ench = encRegistry.get(NamespacedKey.minecraft(e.getKey().toLowerCase()));
                    if (ench != null) {
                        meta.addEnchant(ench, Math.max(1, e.getValue()), true);
                    }
                }
                stack.setItemMeta(meta);
            }
        }

        // Mindig ráírjuk a PDC gear_id-t, hogy a következő fejlesztési szint felismerje
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(GEAR_ID_KEY, PersistentDataType.STRING, gearId);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String readGearId(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(GEAR_ID_KEY, PersistentDataType.STRING);
    }

    public static Color parseHexColor(String hex) {
        if (hex == null) return null;
        String clean = hex.trim().replace("&#", "").replace("#", "");
        if (clean.length() != 6) return null;
        try {
            int rgb = Integer.parseInt(clean, 16);
            return Color.fromRGB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String prettyMaterialName(Material material) {
        if (material == null) return "Ismeretlen";
        String[] parts = material.name().toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(' ');
            if (!parts[i].isEmpty()) {
                sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
            }
        }
        return sb.toString();
    }
}
