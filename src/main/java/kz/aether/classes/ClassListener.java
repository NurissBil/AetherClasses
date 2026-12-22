package kz.aether.classes;

import kz.aether.classes.gui.ClassSelectGui;
import kz.aether.classes.gui.ClassSelectHolder;
import org.bukkit.ChatColor;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/**
 * Открывает меню выбора класса новым игрокам, обрабатывает клики
 * по этому меню и применяет бонусы, которые нельзя сделать через
 * простой атрибут (лук, зелья, наковальня).
 */
public final class ClassListener implements Listener {

    private final AetherClassesPlugin plugin;
    private final ClassManager manager;

    public ClassListener(AetherClassesPlugin plugin, ClassManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (!manager.hasClass(player)) {
            // Открываем меню через тик, чтобы оно не потерялось
            // в процессе загрузки игрока на сервере.
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    ClassSelectGui.open(player);
                }
            }, 20L);
        } else {
            manager.applyBonuses(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        manager.saveData();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ClassSelectHolder)) {
            return;
        }
        event.setCancelled(true); // ничего нельзя забрать из этого меню

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        PlayerClass chosen = ClassSelectGui.classFromItem(clicked);
        if (chosen == null) {
            return;
        }

        if (manager.hasClass(player)) {
            player.sendMessage(ChatColor.RED + "У тебя уже есть класс: " + manager.getClass(player).getDisplayName());
            player.closeInventory();
            return;
        }

        manager.setClass(player, chosen);
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "Ты выбрал специализацию: " + chosen.getDisplayName());
        player.sendMessage(ChatColor.GRAY + "Посмотреть её снова можно командой /myclass");
    }

    // --- Охотник: бонус урона от стрел ---

    @EventHandler(priority = EventPriority.NORMAL)
    public void onArrowDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Arrow arrow)) {
            return;
        }
        if (!(arrow.getShooter() instanceof Player shooter)) {
            return;
        }
        if (manager.getClass(shooter) != PlayerClass.HUNTER) {
            return;
        }
        event.setDamage(event.getDamage() * 1.15);
    }

    // --- Алхимик: более долгие эффекты зелий, которые он выпил сам ---

    @EventHandler
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getAction() != EntityPotionEffectEvent.Action.ADDED
                && event.getAction() != EntityPotionEffectEvent.Action.CHANGED) {
            return;
        }
        if (event.getCause() != EntityPotionEffectEvent.Cause.POTION_DRINK) {
            return;
        }
        if (manager.getClass(player) != PlayerClass.ALCHEMIST) {
            return;
        }
        PotionEffect newEffect = event.getNewEffect();
        if (newEffect == null) {
            return;
        }
        int extendedDuration = (int) Math.round(newEffect.getDuration() * 1.5);
        PotionEffect extended = new PotionEffect(
                newEffect.getType(), extendedDuration, newEffect.getAmplifier(),
                newEffect.isAmbient(), newEffect.hasParticles(), newEffect.hasIcon()
        );
        event.setCancelled(true);
        player.addPotionEffect(extended);
    }

    // --- Кузнец: дешевле ремонт на наковальне ---

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        Player viewer = (Player) event.getView().getPlayer();
        if (manager.getClass(viewer) != PlayerClass.BLACKSMITH) {
            return;
        }
        int cost = event.getView().getRepairCost();
        if (cost <= 0) {
            return;
        }
        int discounted = Math.max(1, (int) Math.round(cost * 0.5));
        event.getView().setRepairCost(discounted);
    }
}
