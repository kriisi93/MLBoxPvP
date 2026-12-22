package hu.mlboxpvp.gui;

import hu.mlboxpvp.util.ColorUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class GuiView implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> clickActions = new HashMap<>();

    public GuiView(int rows, Component title) {
        int size = Math.max(1, Math.min(6, rows)) * 9;
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    public void setItem(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, item);
        if (action != null) clickActions.put(slot, action);
        else clickActions.remove(slot);
    }

    public void setItem(int slot, ItemStack item) {
        setItem(slot, item, null);
    }

    public void fillFrame(Material borderMat, Material accentMat) {
        ItemStack border = filler(borderMat);
        ItemStack accent = filler(accentMat);
        int size = inventory.getSize();
        int rows = size / 9;
        for (int i = 0; i < size; i++) {
            int r = i / 9;
            int c = i % 9;
            if (inventory.getItem(i) != null) continue;
            if (r == 0 || r == rows - 1) {
                inventory.setItem(i, (c == 0 || c == 8) ? accent : border);
            } else if (c == 0 || c == 8) {
                inventory.setItem(i, border);
            }
        }
    }

    private ItemStack filler(Material mat) {
        ItemStack stack = new ItemStack(mat == null ? Material.BLACK_STAINED_GLASS_PANE : mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(ColorUtil.parseNoItalic(" "));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public void handleClick(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = clickActions.get(event.getRawSlot());
        if (action != null) action.accept(event);
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
