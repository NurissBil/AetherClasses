package kz.aether.classes;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.ArrayList;
import java.util.List;

/** Themed mastery screen. Paper's native plugin UI is an inventory window. */
public final class MasteryGui {
    private static final String TITLE = ChatColor.DARK_AQUA + "✦  " + ChatColor.AQUA + "МАСТЕРСТВО" + ChatColor.DARK_AQUA + "  ✦";
    private static final int[] SEASON_SLOTS = {20, 22, 24, 30, 32};
    private MasteryGui() {}

    public static void open(Player player, ClassManager classes, MasteryManager mastery) {
        PlayerClass pc = classes.getClass(player);
        if (pc == null) return;
        MenuHolder holder = new MenuHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, TITLE);
        holder.inventory = inv;
        paintFrame(inv);
        int season = mastery.getSeason(player), level = mastery.getLevel(player);
        inv.setItem(4, item(pc.getIcon(), ChatColor.AQUA + "Путь: " + ChatColor.WHITE + ChatColor.stripColor(pc.getDisplayName()),
                List.of(ChatColor.GRAY + "Сезон " + season + "  •  внутренний уровень " + level + "/10",
                        ChatColor.DARK_GRAY + "Всего мастерства: " + mastery.getPoints(player),
                        ChatColor.GRAY + "Уровни усиливают пассивные бонусы класса.")));
        for (int i = 1; i <= 5; i++) {
            boolean unlocked = i <= season;
            boolean current = i == season;
            Material icon = unlocked ? Material.AMETHYST_SHARD : Material.GRAY_DYE;
            List<String> lore = new ArrayList<>();
            lore.add(unlocked ? ChatColor.GREEN + "Открыт" : ChatColor.DARK_GRAY + "Пока закрыт");
            if (current) lore.add(ChatColor.AQUA + "Твой сезон • уровень " + level + "/10");
            lore.add("");
            lore.add(ChatColor.GRAY + perk(pc, i));
            if (i == 1) lore.add(ChatColor.DARK_GRAY + "Пассивный бонус усиливается");
            if (i == 2) lore.add(ChatColor.DARK_GRAY + "Открывается особый эффект класса");
            String name = (current ? ChatColor.AQUA + "◆ " : unlocked ? ChatColor.GREEN + "✦ " : ChatColor.DARK_GRAY + "◇ ")
                    + ChatColor.WHITE + "Сезон " + i;
            inv.setItem(SEASON_SLOTS[i - 1], unlocked ? seasonItem(pc, i, name, lore) : item(icon, name, lore));
        }
        int filledSegments = (level * 9 + 9) / 10;
        for (int i = 0; i < 9; i++) {
            boolean reached = i < filledSegments;
            Material bar = reached ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            inv.setItem(36 + i, item(bar, (reached ? ChatColor.GREEN : ChatColor.GRAY) + "Ход мастерства",
                    List.of(ChatColor.GRAY + "Уровень " + level + " из 10")));
        }
        int remaining = mastery.pointsToNextLevel(player);
        inv.setItem(49, item(Material.EXPERIENCE_BOTTLE, ChatColor.GREEN + "Следующая ступень",
                List.of(ChatColor.GRAY + "Очков мастерства: " + mastery.getPoints(player),
                        remaining == 0 ? ChatColor.GOLD + "Максимальный уровень сезона"
                                : ChatColor.AQUA + "Осталось набрать: " + remaining,
                        ChatColor.DARK_GRAY + "Боевые и ремесленные дела дают очки.")));
        inv.setItem(50, item(Material.WRITABLE_BOOK, ChatColor.YELLOW + "Как растёт мастерство",
                List.of(ChatColor.GRAY + "Воин — побеждай противников",
                        ChatColor.GRAY + "Охотник — попадай стрелами",
                        ChatColor.GRAY + "Алхимик — пей свои зелья",
                        ChatColor.GRAY + "Исследователь — открывай чанки",
                        ChatColor.GRAY + "Кузнец — чини предметы")));
        player.openInventory(inv);
    }

    private static void paintFrame(Inventory inv) {
        for (int slot = 0; slot < inv.getSize(); slot++) {
            inv.setItem(slot, backgroundTile(slot));
        }
        for (int slot : new int[]{10, 16, 28, 34}) inv.setItem(slot, item(Material.AMETHYST_SHARD, ChatColor.LIGHT_PURPLE + "✧"));
    }
    private static ItemStack seasonItem(PlayerClass pc, int season, String name, List<String> lore) {
        int classIndex = pc.ordinal() + 1;
        ItemStack stack = item(Material.AMETHYST_SHARD, name, lore);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(classIndex * 100 + season);
            stack.setItemMeta(meta);
        }
        return stack;
    }
    private static String perk(PlayerClass pc, int season) {
        return switch (pc) {
            case WARRIOR -> season == 2 ? "После победы ненадолго ускоряет восстановление здоровья." : "Урон в ближнем бою растёт с каждым внутренним уровнем.";
            case HUNTER -> season == 2 ? "Попавшая стрела подсвечивает цель." : "Урон стрел усиливается с каждым внутренним уровнем.";
            case ALCHEMIST -> "Выпитые зелья действуют дольше с каждым внутренним уровнем.";
            case EXPLORER -> "Скорость растёт, а урон от падения становится меньше.";
            case BLACKSMITH -> season == 2 ? "Есть шанс сохранить прочность предмета при использовании." : "Ремонт дешевле, снаряжение изнашивается медленнее.";
        };
    }
    private static ItemStack backgroundTile(int slot) {
        ItemStack tile = item(Material.BLACK_STAINED_GLASS_PANE, " ");
        ItemMeta meta = tile.getItemMeta();
        if (meta != null) {
            meta.setCustomModelData(9100 + slot);
            tile.setItemMeta(meta);
        }
        return tile;
    }
    private static ItemStack item(Material type, String name) { return item(type, name, List.of()); }
    private static ItemStack item(Material type, String name, List<String> lore) {
        ItemStack stack = new ItemStack(type);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) { meta.setDisplayName(name); meta.setLore(lore); stack.setItemMeta(meta); }
        return stack;
    }
    public static final class MenuHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }
}
