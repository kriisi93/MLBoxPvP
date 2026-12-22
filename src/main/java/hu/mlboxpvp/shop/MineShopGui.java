package hu.mlboxpvp.shop;

import hu.mlboxpvp.MLBoxPvPPlugin;
import hu.mlboxpvp.gui.GuiView;
import hu.mlboxpvp.mine.MineDefinition;
import hu.mlboxpvp.mine.TradeCategory;
import hu.mlboxpvp.mine.TradeItem;
import hu.mlboxpvp.util.ColorUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 2 lépcsős BoxPvP Bánya NPC Bolt & Fejlesztési GUI:
 *   1. szint: Kategória választó (Kardok / Bőr Szettek / Csákányok)
 *   2. szint: Többszintű fejlesztések — ellenőrzi a nyersanyagot ÉS az előző felszerelést
 *             (inventoryban, páncélslotban vagy másodkézben is), majd HELYBEN átalakítja az új szintre!
 */
public final class MineShopGui {

    private final MLBoxPvPPlugin plugin;

    public MineShopGui(MLBoxPvPPlugin plugin) {
        this.plugin = plugin;
    }

    public void openCategories(Player player, MineDefinition mine) {
        Component title = plugin.getMessages().component("shop.gui-category-title", Map.of(
                "mine_name", mine.getDisplayName(),
                "mine_id", mine.getId()
        ));
        GuiView gui = new GuiView(3, title);
        Material border = matchMaterial(plugin.getConfig().getString("gui.border-material"), Material.BLACK_STAINED_GLASS_PANE);
        Material accent = matchMaterial(plugin.getConfig().getString("gui.accent-material"), Material.GRAY_STAINED_GLASS_PANE);
        gui.fillFrame(border, accent);

        for (TradeCategory cat : TradeCategory.values()) {
            ConfigurationSection sec = plugin.getConfig().getConfigurationSection("gui.categories." + cat.getId());
            int slot = sec != null ? sec.getInt("slot", defaultSlot(cat)) : defaultSlot(cat);
            Material iconMat = sec != null ? matchMaterial(sec.getString("icon"), defaultIcon(cat)) : defaultIcon(cat);
            String name = sec != null ? sec.getString("name", cat.getId()) : cat.getId();
            List<String> loreCfg = sec != null ? sec.getStringList("lore") : List.of();

            int count = mine.getTrades(cat).size();
            ItemStack icon = new ItemStack(iconMat);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.displayName(ColorUtil.parseNoItalic(name));
                List<Component> lore = new ArrayList<>();
                for (String line : loreCfg) {
                    lore.add(ColorUtil.parseNoItalic(line));
                }
                lore.add(ColorUtil.parseNoItalic("&#64748bElérhető szintek: &#f8fafc" + count + " db"));
                meta.lore(lore);
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_DYE);
                icon.setItemMeta(meta);
            }

            gui.setItem(slot, icon, click -> {
                playSound(player, "sounds.gui-click", Sound.UI_BUTTON_CLICK);
                openCategory(player, mine, cat);
            });
        }

        Material closeMat = matchMaterial(plugin.getConfig().getString("gui.close-button-material"), Material.BARRIER);
        gui.setItem(22, simpleItem(closeMat, plugin.getMessages().raw("shop.close-button")), click -> player.closeInventory());

        gui.open(player);
    }

    public void openCategory(Player player, MineDefinition mine, TradeCategory category) {
        String catName = plugin.getConfig().getString("gui.categories." + category.getId() + ".name", category.getId());
        Component title = plugin.getMessages().component("shop.gui-items-title", Map.of(
                "mine_name", mine.getDisplayName(),
                "category_name", catName
        ));

        Map<String, TradeItem> trades = mine.getTrades(category);
        int rows = trades.size() > 7 ? 5 : 4;
        int maxContentSlot = (rows - 1) * 9 - 1;
        int backSlot = (rows - 1) * 9 + 3;
        int closeSlot = (rows - 1) * 9 + 5;

        GuiView gui = new GuiView(rows, title);
        Material border = matchMaterial(plugin.getConfig().getString("gui.border-material"), Material.BLACK_STAINED_GLASS_PANE);
        Material accent = matchMaterial(plugin.getConfig().getString("gui.accent-material"), Material.GRAY_STAINED_GLASS_PANE);
        gui.fillFrame(border, accent);

        if (trades.isEmpty()) {
            gui.setItem(13, simpleItem(Material.PAPER, plugin.getMessages().raw("shop.empty-category")));
        } else {
            int autoSlot = 10;
            for (TradeItem trade : trades.values()) {
                int slot = trade.getSlot();
                if (slot < 0 || slot >= maxContentSlot) {
                    while (autoSlot % 9 == 0 || autoSlot % 9 == 8) autoSlot++;
                    if (autoSlot >= maxContentSlot) break;
                    slot = autoSlot++;
                }

                ItemStack display = buildShopDisplayItem(player, trade);
                gui.setItem(slot, display, click -> handlePurchase(player, mine, category, trade));
            }
        }

        Material backMat = matchMaterial(plugin.getConfig().getString("gui.back-button-material"), Material.ARROW);
        gui.setItem(backSlot, simpleItem(backMat, plugin.getMessages().raw("shop.back-button")), click -> {
            playSound(player, "sounds.gui-click", Sound.UI_BUTTON_CLICK);
            openCategories(player, mine);
        });
        Material closeMat = matchMaterial(plugin.getConfig().getString("gui.close-button-material"), Material.BARRIER);
        gui.setItem(closeSlot, simpleItem(closeMat, plugin.getMessages().raw("shop.close-button")), click -> player.closeInventory());

        gui.open(player);
    }

    private ItemStack buildShopDisplayItem(Player player, TradeItem trade) {
        ItemStack stack = trade.buildRewardItem();
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        int have = countCostItems(player, trade);
        boolean hasResources = have >= trade.getCostAmount();
        boolean hasPrevGear = !trade.hasGearRequirement() || findGearSlot(player, trade.getRequiresGearId()) != null;
        boolean canBuy = hasResources && hasPrevGear;

        List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(ColorUtil.parseNoItalic("&#334155&m                        "));
        lore.add(plugin.getMessages().componentNoItalic("shop.lore-cost-header", Map.of()));
        lore.add(plugin.getMessages().componentNoItalic("shop.lore-cost-line", Map.of(
                "amount", Integer.toString(trade.getCostAmount()),
                "item", trade.getCostDisplayName(),
                "have", Integer.toString(have)
        )));

        if (trade.hasGearRequirement()) {
            String key = hasPrevGear ? "shop.lore-gear-have" : "shop.lore-gear-missing";
            lore.add(plugin.getMessages().componentNoItalic(key, Map.of(
                    "gear", trade.getRequiresGearName()
            )));
        }

        lore.add(ColorUtil.parseNoItalic(""));
        if (canBuy) {
            lore.add(plugin.getMessages().componentNoItalic(
                    trade.hasGearRequirement() ? "shop.lore-can-upgrade" : "shop.lore-can-buy", Map.of()));
        } else {
            lore.add(plugin.getMessages().componentNoItalic("shop.lore-cannot-buy", Map.of()));
        }
        meta.lore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private void handlePurchase(Player player, MineDefinition mine, TradeCategory category, TradeItem trade) {
        GearLocation prevGearLoc = null;
        if (trade.hasGearRequirement()) {
            prevGearLoc = findGearSlot(player, trade.getRequiresGearId());
            if (prevGearLoc == null) {
                playSound(player, "sounds.purchase-fail", Sound.ENTITY_VILLAGER_NO);
                plugin.getMessages().send(player, "shop.missing-gear", Map.of(
                        "gear", trade.getRequiresGearName()
                ));
                return;
            }
        }

        int have = countCostItems(player, trade);
        if (have < trade.getCostAmount()) {
            playSound(player, "sounds.purchase-fail", Sound.ENTITY_VILLAGER_NO);
            plugin.getMessages().send(player, "shop.not-enough-items", Map.of(
                    "cost", trade.getCostAmount() + "x " + trade.getCostDisplayName()
            ));
            return;
        }

        if (!removeCostItems(player, trade)) {
            playSound(player, "sounds.purchase-fail", Sound.ENTITY_VILLAGER_NO);
            return;
        }

        ItemStack reward = trade.buildRewardItem();
        if (prevGearLoc != null) {
            // Helyben átalakítja a játékosnál lévő előző tárgyat/páncélt az új fejlesztésre!
            replaceGearInPlace(player, prevGearLoc, reward);
        } else {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(reward);
            overflow.values().forEach(rem -> player.getWorld().dropItemNaturally(player.getLocation(), rem));
        }

        String rewardLabel = reward.hasItemMeta() && reward.getItemMeta().hasDisplayName()
                ? PlainTextComponentSerializer.plainText().serialize(reward.getItemMeta().displayName())
                : TradeItem.prettyMaterialName(reward.getType());

        playSound(player, "sounds.purchase-success", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        plugin.getMessages().send(player, prevGearLoc != null ? "shop.upgraded" : "shop.purchased",
                Map.of("item", rewardLabel));
        openCategory(player, mine, category);
    }

    // ------------------- GEAR SEARCH & IN-PLACE TRANSFORM -------------------

    public enum SlotZone { STORAGE, ARMOR, OFFHAND }
    public record GearLocation(SlotZone zone, int index) {}

    public static GearLocation findGearSlot(Player player, String requiredGearId) {
        if (requiredGearId == null || requiredGearId.isBlank()) return null;
        PlayerInventory inv = player.getInventory();

        // 1. Először a felvett páncélslotokban keressük (ha rajtad van, rajtad alakul át!)
        ItemStack[] armor = inv.getArmorContents();
        for (int i = 0; i < armor.length; i++) {
            if (requiredGearId.equalsIgnoreCase(TradeItem.readGearId(armor[i]))) {
                return new GearLocation(SlotZone.ARMOR, i);
            }
        }

        // 2. Másodkéz
        if (requiredGearId.equalsIgnoreCase(TradeItem.readGearId(inv.getItemInOffHand()))) {
            return new GearLocation(SlotZone.OFFHAND, 0);
        }

        // 3. Hotbar + Inventory
        ItemStack[] storage = inv.getStorageContents();
        for (int i = 0; i < storage.length; i++) {
            if (requiredGearId.equalsIgnoreCase(TradeItem.readGearId(storage[i]))) {
                return new GearLocation(SlotZone.STORAGE, i);
            }
        }
        return null;
    }

    public static void replaceGearInPlace(Player player, GearLocation loc, ItemStack upgraded) {
        PlayerInventory inv = player.getInventory();
        switch (loc.zone()) {
            case ARMOR -> {
                ItemStack[] armor = inv.getArmorContents();
                armor[loc.index()] = upgraded;
                inv.setArmorContents(armor);
            }
            case OFFHAND -> inv.setItemInOffHand(upgraded);
            case STORAGE -> {
                ItemStack[] storage = inv.getStorageContents();
                storage[loc.index()] = upgraded;
                inv.setStorageContents(storage);
            }
        }
    }

    // ------------------- COST COUNT & REMOVAL -------------------

    public static int countCostItems(Player player, TradeItem trade) {
        ItemStack template = trade.buildCostTemplate();
        boolean custom = trade.isCustomCost();
        int total = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.getType().isAir()) continue;
            if (matchesCost(item, template, custom)) total += item.getAmount();
        }
        return total;
    }

    public static boolean removeCostItems(Player player, TradeItem trade) {
        if (countCostItems(player, trade) < trade.getCostAmount()) return false;
        ItemStack template = trade.buildCostTemplate();
        boolean custom = trade.isCustomCost();
        int remaining = trade.getCostAmount();
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir()) continue;
            if (matchesCost(item, template, custom)) {
                int take = Math.min(remaining, item.getAmount());
                item.setAmount(item.getAmount() - take);
                if (item.getAmount() <= 0) contents[i] = null;
                remaining -= take;
            }
        }
        player.getInventory().setStorageContents(contents);
        return remaining == 0;
    }

    private static boolean matchesCost(ItemStack candidate, ItemStack template, boolean custom) {
        return custom ? candidate.isSimilar(template) : candidate.getType() == template.getType();
    }

    private ItemStack simpleItem(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ColorUtil.parseNoItalic(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    private void playSound(Player player, String cfgPath, Sound fallback) {
        String raw = plugin.getConfig().getString(cfgPath, "");
        Sound sound = fallback;
        if (raw != null && !raw.isBlank()) {
            var registry = io.papermc.paper.registry.RegistryAccess.registryAccess()
                    .getRegistry(io.papermc.paper.registry.RegistryKey.SOUND_EVENT);
            Sound resolved = registry.get(NamespacedKey.minecraft(raw.toLowerCase().replace('_', '.')));
            if (resolved != null) sound = resolved;
        }
        player.playSound(player.getLocation(), sound, 0.8f, 1.2f);
    }

    private Material matchMaterial(String name, Material fallback) {
        if (name == null) return fallback;
        Material m = Material.matchMaterial(name);
        return m != null ? m : fallback;
    }

    private int defaultSlot(TradeCategory cat) {
        return switch (cat) {
            case SWORDS -> 11;
            case ARMOR -> 13;
            case PICKAXES -> 15;
        };
    }

    private Material defaultIcon(TradeCategory cat) {
        return switch (cat) {
            case SWORDS -> Material.WOODEN_SWORD;
            case ARMOR -> Material.LEATHER_CHESTPLATE;
            case PICKAXES -> Material.STONE_PICKAXE;
        };
    }
}
