package hu.mlboxpvp.command;

import hu.mlboxpvp.MLBoxPvPPlugin;
import hu.mlboxpvp.mine.MineDefinition;
import hu.mlboxpvp.mine.MineMobConfig;
import hu.mlboxpvp.mine.TradeCategory;
import hu.mlboxpvp.mine.TradeItem;
import hu.mlboxpvp.npc.MineNpcManager;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Teljes /mlbox parancskezelő:
 *  • /mlbox npc <spawn|remove|list>
 *  • /mlbox mine <create|delete|list|info|addblock|removeblock>
 *  • /mlbox trade <add|remove|list>
 *  • /mlbox mob <set|spawn>
 *  • /mlbox open <bánya>
 *  • /mlbox reload
 */
public final class MLBoxCommand implements CommandExecutor, TabCompleter {

    private final MLBoxPvPPlugin plugin;

    public MLBoxCommand(MLBoxPvPPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("mlboxpvp.admin")) {
            plugin.getMessages().send(sender, "general.no-permission");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadAll();
                plugin.getMessages().send(sender, "general.reloaded");
            }
            case "open" -> {
                if (!(sender instanceof Player p)) { plugin.getMessages().send(sender, "general.player-only"); return true; }
                if (args.length < 2) { plugin.getMessages().sendRaw(p, "&#facc15Használat: /mlbox open <bánya>"); return true; }
                MineDefinition mine = plugin.getMineManager().getMine(args[1]).orElse(null);
                if (mine == null) { plugin.getMessages().send(p, "mine.not-found", Map.of("mine", args[1])); return true; }
                plugin.getShopGui().openCategories(p, mine);
            }
            case "npc" -> handleNpc(sender, args);
            case "mine" -> handleMine(sender, args);
            case "trade" -> handleTrade(sender, args);
            case "mob" -> handleMob(sender, args);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleNpc(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox npc <spawn <bánya>|remove|list>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "spawn" -> {
                if (!(sender instanceof Player p)) { plugin.getMessages().send(sender, "general.player-only"); return; }
                if (args.length < 3) { plugin.getMessages().sendRaw(p, "&#facc15Használat: /mlbox npc spawn <bánya>"); return; }
                MineDefinition mine = plugin.getMineManager().getMine(args[2]).orElse(null);
                if (mine == null) { plugin.getMessages().send(p, "mine.not-found", Map.of("mine", args[2])); return; }
                plugin.getNpcManager().spawnNpc(p, mine);
            }
            case "remove" -> {
                if (!(sender instanceof Player p)) { plugin.getMessages().send(sender, "general.player-only"); return; }
                if (plugin.getNpcManager().removeNearestNpc(p)) {
                    plugin.getMessages().send(p, "npc.removed");
                } else {
                    plugin.getMessages().send(p, "npc.none-nearby");
                }
            }
            case "list" -> {
                plugin.getMessages().sendNoPrefix(sender, "npc.list-header", Map.of());
                if (plugin.getNpcManager().getTrackedNpcs().isEmpty()) {
                    plugin.getMessages().send(sender, "npc.list-empty");
                    return;
                }
                for (MineNpcManager.NpcRecord r : plugin.getNpcManager().getTrackedNpcs().values()) {
                    plugin.getMessages().sendNoPrefix(sender, "npc.list-entry", Map.of(
                            "mine", r.mineId(), "world", r.world(),
                            "x", Integer.toString(r.x()), "y", Integer.toString(r.y()), "z", Integer.toString(r.z())
                    ));
                }
            }
        }
    }

    private void handleMine(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mine <create|delete|list|info|addblock|removeblock>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "list" -> {
                plugin.getMessages().sendPlain(sender, "<gradient:#38bdf8:#6366f1><bold>=== MLBoxPvP Bányák ===</bold></gradient>");
                for (MineDefinition m : plugin.getMineManager().getAllMines()) {
                    plugin.getMessages().sendPlain(sender, " &#475569• &#f8fafc" + m.getId() + " &#64748b— " + m.getDisplayName()
                            + " &#64748b| Mob: &#38bdf8" + m.getMobConfig().getBlocksToSpawn() + " blokk / "
                            + (int) m.getMobConfig().getMaxHealth() + " HP");
                }
            }
            case "create" -> {
                if (args.length < 5) {
                    plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mine create <id> <blokk_material> <drop_material>");
                    return;
                }
                Material block = Material.matchMaterial(args[3]);
                if (block == null || !block.isBlock()) {
                    plugin.getMessages().send(sender, "general.invalid-material", Map.of("value", args[3]));
                    return;
                }
                Material drop = Material.matchMaterial(args[4]);
                if (drop == null) {
                    plugin.getMessages().send(sender, "general.invalid-material", Map.of("value", args[4]));
                    return;
                }
                if (!plugin.getMineManager().createMine(args[2], block, drop)) {
                    plugin.getMessages().send(sender, "mine.already-exists", Map.of("mine", args[2]));
                    return;
                }
                plugin.getMessages().send(sender, "mine.created", Map.of(
                        "mine", args[2].toLowerCase(), "block", block.name(), "drop", drop.name()
                ));
            }
            case "delete" -> {
                if (args.length < 3) { plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mine delete <id>"); return; }
                if (!plugin.getMineManager().deleteMine(args[2])) {
                    plugin.getMessages().send(sender, "mine.not-found", Map.of("mine", args[2]));
                    return;
                }
                plugin.getMessages().send(sender, "mine.deleted", Map.of("mine", args[2].toLowerCase()));
            }
            case "info" -> {
                if (args.length < 3) { plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mine info <id>"); return; }
                MineDefinition m = plugin.getMineManager().getMine(args[2]).orElse(null);
                if (m == null) { plugin.getMessages().send(sender, "mine.not-found", Map.of("mine", args[2])); return; }
                MineMobConfig mob = m.getMobConfig();
                plugin.getMessages().sendPlain(sender, m.getDisplayName() + " &#64748b(" + m.getId() + ")");
                plugin.getMessages().sendPlain(sender, " &#94a3b8Blokkok: &#f8fafc" + m.getBlocks());
                plugin.getMessages().sendPlain(sender, " &#94a3b8Mob: " + mob.getName() + " &#64748b| Aktív: &#f8fafc" + mob.isEnabled()
                        + " &#64748b| Blokk: &#38bdf8" + mob.getBlocksToSpawn()
                        + " &#64748b| HP: &#22c55e" + (int) mob.getMaxHealth()
                        + " &#64748b| Drop: &#facc15" + mob.getDropMin() + "-" + mob.getDropMax() + "x " + mob.getDropMaterial().name());
            }
            case "addblock", "removeblock" -> {
                if (args.length < 4) { plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mine " + args[1] + " <bánya> <material>"); return; }
                MineDefinition m = plugin.getMineManager().getMine(args[2]).orElse(null);
                if (m == null) { plugin.getMessages().send(sender, "mine.not-found", Map.of("mine", args[2])); return; }
                Material mat = Material.matchMaterial(args[3]);
                if (mat == null || !mat.isBlock()) { plugin.getMessages().send(sender, "general.invalid-material", Map.of("value", args[3])); return; }
                if (args[1].equalsIgnoreCase("addblock")) {
                    m.getBlocks().add(mat);
                    plugin.getMineManager().save();
                    plugin.getMessages().send(sender, "mine.block-added", Map.of("mine", m.getId(), "block", mat.name()));
                } else {
                    m.getBlocks().remove(mat);
                    plugin.getMineManager().save();
                    plugin.getMessages().send(sender, "mine.block-removed", Map.of("mine", m.getId(), "block", mat.name()));
                }
            }
        }
    }

    private void handleTrade(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox trade <add|remove|list> ...");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "add" -> {
                if (!(sender instanceof Player p)) { plugin.getMessages().send(sender, "general.player-only"); return; }
                // /mlbox trade add <bánya> <swords|armor|pickaxes> <id> <mennyiség> [ár_material] [előző_gear_id]
                if (args.length < 6) {
                    plugin.getMessages().sendRaw(p, "&#facc15Használat: /mlbox trade add <bánya> <swords|armor|pickaxes> <id> <db> [ár_material] [előző_gear_id]");
                    plugin.getMessages().sendRaw(p, "&#94a3b8Tipp: Fő kéz = jutalom tárgy, Másodkéz vagy [ár_material] = fizető tárgy, [előző_gear_id] = opcionális fejlesztési előfeltétel!");
                    return;
                }
                MineDefinition mine = plugin.getMineManager().getMine(args[2]).orElse(null);
                if (mine == null) { plugin.getMessages().send(p, "mine.not-found", Map.of("mine", args[2])); return; }
                TradeCategory cat = TradeCategory.fromString(args[3]);
                if (cat == null) { plugin.getMessages().send(p, "trade.invalid-category"); return; }

                ItemStack rewardHand = p.getInventory().getItemInMainHand();
                if (rewardHand.getType().isAir()) {
                    plugin.getMessages().send(p, "trade.hold-reward");
                    return;
                }
                int costAmount;
                try { costAmount = Integer.parseInt(args[5]); } catch (NumberFormatException e) {
                    plugin.getMessages().send(p, "general.invalid-number");
                    return;
                }
                if (costAmount < 1) { plugin.getMessages().send(p, "general.invalid-number"); return; }

                Material costMat;
                String costDisplayName;
                String costBase64 = null;

                if (args.length >= 7 && !args[6].equalsIgnoreCase("-")) {
                    costMat = Material.matchMaterial(args[6]);
                    if (costMat == null) {
                        plugin.getMessages().send(p, "general.invalid-material", Map.of("value", args[6]));
                        return;
                    }
                    costDisplayName = TradeItem.prettyMaterialName(costMat);
                } else {
                    ItemStack offhand = p.getInventory().getItemInOffHand();
                    if (!offhand.getType().isAir()) {
                        costMat = offhand.getType();
                        ItemStack single = offhand.clone();
                        single.setAmount(1);
                        if (single.hasItemMeta() && single.getItemMeta().hasDisplayName()) {
                            costDisplayName = PlainTextComponentSerializer.plainText().serialize(single.getItemMeta().displayName());
                            costBase64 = Base64.getEncoder().encodeToString(single.serializeAsBytes());
                        } else {
                            costDisplayName = TradeItem.prettyMaterialName(costMat);
                        }
                    } else {
                        costMat = mine.getMobConfig().getDropMaterial();
                        costDisplayName = TradeItem.prettyMaterialName(costMat);
                    }
                }

                String requiresGearId = args.length >= 8 ? args[7].toLowerCase() : null;
                String rewardB64 = Base64.getEncoder().encodeToString(rewardHand.serializeAsBytes());
                String tradeId = args[4].toLowerCase();
                TradeItem created = new TradeItem(
                        tradeId, -1,
                        tradeId, requiresGearId, requiresGearId,
                        costMat, costAmount, costDisplayName, costBase64,
                        rewardHand.getType(), rewardHand.getAmount(), null, null, List.of(), Map.of(), rewardB64
                );
                mine.getTrades(cat).put(tradeId, created);
                plugin.getMineManager().save();

                plugin.getMessages().send(p, "trade.added", Map.of(
                        "mine", mine.getId(), "category", cat.getId(), "id", tradeId,
                        "amount", Integer.toString(costAmount), "cost", costDisplayName
                ));
            }
            case "remove" -> {
                if (args.length < 5) {
                    plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox trade remove <bánya> <swords|armor|pickaxes> <id>");
                    return;
                }
                MineDefinition mine = plugin.getMineManager().getMine(args[2]).orElse(null);
                if (mine == null) { plugin.getMessages().send(sender, "mine.not-found", Map.of("mine", args[2])); return; }
                TradeCategory cat = TradeCategory.fromString(args[3]);
                if (cat == null) { plugin.getMessages().send(sender, "trade.invalid-category"); return; }
                if (mine.getTrades(cat).remove(args[4].toLowerCase()) == null) {
                    plugin.getMessages().send(sender, "trade.not-found", Map.of("id", args[4]));
                    return;
                }
                plugin.getMineManager().save();
                plugin.getMessages().send(sender, "trade.removed", Map.of(
                        "mine", mine.getId(), "category", cat.getId(), "id", args[4].toLowerCase()
                ));
            }
            case "list" -> {
                if (args.length < 3) { plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox trade list <bánya>"); return; }
                MineDefinition mine = plugin.getMineManager().getMine(args[2]).orElse(null);
                if (mine == null) { plugin.getMessages().send(sender, "mine.not-found", Map.of("mine", args[2])); return; }
                plugin.getMessages().sendPlain(sender, mine.getDisplayName() + " &#64748b— Cserék:");
                for (TradeCategory cat : TradeCategory.values()) {
                    plugin.getMessages().sendPlain(sender, " &#38bdf8[" + cat.getId() + "]");
                    for (TradeItem ti : mine.getTrades(cat).values()) {
                        plugin.getMessages().sendPlain(sender, "  &#475569• &#f8fafc" + ti.getId()
                                + " &#64748b-> &#facc15" + ti.getCostAmount() + "x " + ti.getCostDisplayName());
                    }
                }
            }
        }
    }

    private void handleMob(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mob set <bánya> <blocks|hp|type|drop|min|max|damage|name|despawn|toggle> <érték>");
            plugin.getMessages().sendRaw(sender, "&#facc15Vagy teszt: /mlbox mob spawn <bánya>");
            return;
        }
        if (args[1].equalsIgnoreCase("spawn")) {
            if (!(sender instanceof Player p)) { plugin.getMessages().send(sender, "general.player-only"); return; }
            MineDefinition mine = plugin.getMineManager().getMine(args[2]).orElse(null);
            if (mine == null) { plugin.getMessages().send(p, "mine.not-found", Map.of("mine", args[2])); return; }
            plugin.getMobManager().spawnMineMob(mine, p.getLocation(), null);
            plugin.getMessages().send(p, "mob.manual-spawned", Map.of("mob_name", mine.getMobConfig().getName()));
            return;
        }
        if (args[1].equalsIgnoreCase("set")) {
            if (args.length < 5) {
                plugin.getMessages().sendRaw(sender, "&#facc15Használat: /mlbox mob set <bánya> <blocks|hp|type|drop|min|max|damage|name|despawn|toggle> <érték>");
                return;
            }
            MineDefinition mine = plugin.getMineManager().getMine(args[2]).orElse(null);
            if (mine == null) { plugin.getMessages().send(sender, "mine.not-found", Map.of("mine", args[2])); return; }
            MineMobConfig mob = mine.getMobConfig();
            String field = args[3].toLowerCase();
            String value = String.join(" ", Arrays.copyOfRange(args, 4, args.length));

            try {
                switch (field) {
                    case "blocks" -> mob.setBlocksToSpawn(Integer.parseInt(value));
                    case "hp" -> mob.setMaxHealth(Double.parseDouble(value));
                    case "damage" -> mob.setAttackDamage(Double.parseDouble(value));
                    case "min" -> mob.setDropMin(Integer.parseInt(value));
                    case "max" -> mob.setDropMax(Integer.parseInt(value));
                    case "despawn" -> mob.setDespawnSeconds(Integer.parseInt(value));
                    case "toggle" -> mob.setEnabled(Boolean.parseBoolean(value));
                    case "name" -> mob.setName(value);
                    case "type" -> mob.setEntityType(EntityType.valueOf(value.toUpperCase()));
                    case "drop" -> {
                        Material mat = Material.matchMaterial(value);
                        if (mat == null) { plugin.getMessages().send(sender, "general.invalid-material", Map.of("value", value)); return; }
                        mob.setDropMaterial(mat);
                    }
                    default -> {
                        plugin.getMessages().sendRaw(sender, "&#ef4444Ismeretlen mező! Használd: blocks, hp, type, drop, min, max, damage, name, despawn, toggle");
                        return;
                    }
                }
            } catch (IllegalArgumentException e) {
                plugin.getMessages().send(sender, "general.invalid-number");
                return;
            }
            plugin.getMineManager().save();
            plugin.getMessages().send(sender, "mob.updated", Map.of("mine", mine.getId(), "field", field, "value", value));
        }
    }

    private void sendHelp(CommandSender sender) {
        plugin.getMessages().sendPlain(sender, "<gradient:#38bdf8:#6366f1><bold>=== MLBoxPvP Parancsok ===</bold></gradient>");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox npc spawn <bánya> &#64748b— &#94a3b8Bánya kereskedő NPC lerakása");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox npc remove | list &#64748b— &#94a3b8Legközelebbi NPC törlése / lista");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox trade add <bánya> <swords|armor|pickaxes> <id> <db> [ár_mat] &#64748b— &#94a3b8Csere mentése kézből");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox trade remove|list <bánya> ... &#64748b— &#94a3b8Cserék kezelése");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox mob set <bánya> <blocks|hp|type|drop|min|max|name|toggle> <érték>");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox mob spawn <bánya> &#64748b— &#94a3b8Bánya-mob teszt spawnolása");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox mine create <id> <blokk> <drop> | list | info <id> | addblock");
        plugin.getMessages().sendPlain(sender, " &#38bdf8/mlbox open <bánya> | reload &#64748b— &#94a3b8GUI megnyitás / újratöltés");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("mlboxpvp.admin")) return List.of();
        List<String> mineIds = plugin.getMineManager().getAllMines().stream().map(MineDefinition::getId).toList();
        if (args.length == 1) return List.of("npc", "mine", "trade", "mob", "open", "reload", "help");
        if (args.length == 2) {
            return switch (args[0].toLowerCase()) {
                case "npc" -> List.of("spawn", "remove", "list");
                case "mine" -> List.of("create", "delete", "list", "info", "addblock", "removeblock");
                case "trade" -> List.of("add", "remove", "list");
                case "mob" -> List.of("set", "spawn");
                case "open" -> mineIds;
                default -> List.of();
            };
        }
        if (args.length == 3) {
            if (args[0].equalsIgnoreCase("npc") && args[1].equalsIgnoreCase("spawn")) return mineIds;
            if (args[0].equalsIgnoreCase("mine") && List.of("delete", "info", "addblock", "removeblock").contains(args[1].toLowerCase())) return mineIds;
            if (args[0].equalsIgnoreCase("trade") || args[0].equalsIgnoreCase("mob")) return mineIds;
        }
        if (args.length == 4) {
            if (args[0].equalsIgnoreCase("trade") && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
                return List.of("swords", "armor", "pickaxes");
            }
            if (args[0].equalsIgnoreCase("mob") && args[1].equalsIgnoreCase("set")) {
                return List.of("blocks", "hp", "type", "drop", "min", "max", "damage", "name", "despawn", "toggle");
            }
        }
        if (args.length == 5 && args[0].equalsIgnoreCase("mob") && args[1].equalsIgnoreCase("set")) {
            if (args[3].equalsIgnoreCase("toggle")) return List.of("true", "false");
            if (args[3].equalsIgnoreCase("type")) return List.of("ZOMBIE", "SKELETON", "STRAY", "HUSK", "WITHER_SKELETON", "PIGLIN");
            if (args[3].equalsIgnoreCase("hp")) return List.of("20", "25", "30");
            if (args[3].equalsIgnoreCase("blocks")) return List.of("15", "20", "25", "30");
        }
        return new ArrayList<>();
    }
}
