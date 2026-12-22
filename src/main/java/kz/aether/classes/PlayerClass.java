package kz.aether.classes;

import org.bukkit.ChatColor;
import org.bukkit.Material;

import java.util.List;

/**
 * Пять специализаций AETHER SMP. Игрок выбирает одну при первом входе
 * и получает от неё пассивный бонус.
 */
public enum PlayerClass {

    WARRIOR(
            "warrior",
            ChatColor.RED + "Воин",
            Material.IRON_SWORD,
            List.of(
                    ChatColor.GRAY + "Мастер ближнего боя.",
                    ChatColor.GREEN + "+10% урона в ближнем бою"
            )
    ),
    HUNTER(
            "hunter",
            ChatColor.GREEN + "Охотник",
            Material.BOW,
            List.of(
                    ChatColor.GRAY + "Меткий стрелок и следопыт.",
                    ChatColor.GREEN + "+15% урона от стрел"
            )
    ),
    ALCHEMIST(
            "alchemist",
            ChatColor.LIGHT_PURPLE + "Алхимик",
            Material.BREWING_STAND,
            List.of(
                    ChatColor.GRAY + "Варит зелья лучше других.",
                    ChatColor.GREEN + "+50% к длительности зелий"
            )
    ),
    EXPLORER(
            "explorer",
            ChatColor.AQUA + "Исследователь",
            Material.COMPASS,
            List.of(
                    ChatColor.GRAY + "Всегда в движении.",
                    ChatColor.GREEN + "+8% скорости передвижения"
            )
    ),
    BLACKSMITH(
            "blacksmith",
            ChatColor.GOLD + "Кузнец",
            Material.ANVIL,
            List.of(
                    ChatColor.GRAY + "Чинит и улучшает снаряжение.",
                    ChatColor.GREEN + "Дешевле ремонт на наковальне"
            )
    );

    private final String id;
    private final String displayName;
    private final Material icon;
    private final List<String> lore;

    PlayerClass(String id, String displayName, Material icon, List<String> lore) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.lore = lore;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public List<String> getLore() {
        return lore;
    }

    public static PlayerClass byId(String id) {
        for (PlayerClass pc : values()) {
            if (pc.id.equalsIgnoreCase(id)) {
                return pc;
            }
        }
        return null;
    }
}
