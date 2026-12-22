package kz.aether.classes.gui;

import kz.aether.classes.PlayerClass;
import org.bukkit.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Собирает и открывает игроку меню выбора класса.
 */
public final class ClassSelectGui {

    public static final String TITLE = ChatColor.DARK_PURPLE + "Выбери свою специализацию";

    // слоты, в которые ставим предметы классов (ряд по центру, второй ряд)
    private static final int[] SLOTS = {10, 12, 13, 14, 16};

    private ClassSelectGui() {
    }

    public static void open(Player player) {
        ClassSelectHolder holder = new ClassSelectHolder();
        Inventory inventory = Bukkit.createInventory(holder, 27, TITLE);
        holder.setInventory(inventory);

        PlayerClass[] classes = PlayerClass.values();
        for (int i = 0; i < classes.length && i < SLOTS.length; i++) {
            inventory.setItem(SLOTS[i], buildIcon(classes[i]));
        }

        player.openInventory(inventory);
    }

    private static ItemStack buildIcon(PlayerClass pc) {
        ItemStack item = new ItemStack(pc.getIcon());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(pc.getDisplayName());
        meta.setLore(pc.getLore());
        item.setItemMeta(meta);
        return item;
    }

    /** По предмету в клетке меню определяет, какой это класс. */
    public static PlayerClass classFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        String name = ChatColor.stripColor(item.getItemMeta().getDisplayName());
        for (PlayerClass pc : PlayerClass.values()) {
            if (ChatColor.stripColor(pc.getDisplayName()).equals(name)) {
                return pc;
            }
        }
        return null;
    }
}
