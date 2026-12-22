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
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffectType;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/**
 * Открывает меню выбора класса новым игрокам, обрабатывает клики
 * по этому меню и применяет бонусы, которые нельзя сделать через
 * простой атрибут (лук, зелья, наковальня).
 */
public final class ClassListener implements Listener {
    private final java.util.Set<String> seenChunks = new java.util.HashSet<>();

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
        plugin.getMasteryManager().save();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MasteryGui.MenuHolder) {
            event.setCancelled(true);
            return;
        }
        if (event.getView().getTopInventory().getType() == InventoryType.ANVIL
                && event.getRawSlot() == 2 && event.getWhoClicked() instanceof Player smith
                && manager.getClass(smith) == PlayerClass.BLACKSMITH
                && event.getCurrentItem() != null) {
            plugin.getMasteryManager().award(smith, "blacksmith.anvil");
            return;
        }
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

    @EventHandler
    public void onMobKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer != null && manager.getClass(killer) == PlayerClass.WARRIOR) {
            plugin.getMasteryManager().award(killer, "warrior.kill");
            if (plugin.getMasteryManager().getSeason(killer) >= 2) {
                killer.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 30, 0, true, false, false));
            }
        }
    }

    @EventHandler
    public void onExplore(PlayerMoveEvent event) {
        if (event.getTo() == null || manager.getClass(event.getPlayer()) != PlayerClass.EXPLORER) return;
        String key = event.getPlayer().getUniqueId() + ":" + event.getTo().getWorld().getName() + ":" + event.getTo().getChunk().getX() + ":" + event.getTo().getChunk().getZ();
        if (seenChunks.add(key)) plugin.getMasteryManager().award(event.getPlayer(), "explorer.new-chunk");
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
        event.setDamage(event.getDamage() * (1.15 + 0.03 * plugin.getMasteryManager().getPower(shooter)));
        plugin.getMasteryManager().award(shooter, "hunter.arrow-hit");
        if (plugin.getMasteryManager().getSeason(shooter) >= 2 && event.getEntity() instanceof LivingEntity target) {
            int duration = 40 * (plugin.getMasteryManager().getSeason(shooter) - 1);
            target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, duration, 0, true, false, true));
        }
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
        plugin.getMasteryManager().award(player, "alchemist.potion-drink");
        int extendedDuration = (int) Math.round(newEffect.getDuration() * (1.5 + 0.10 * plugin.getMasteryManager().getPower(player)));
        PotionEffect extended = new PotionEffect(
                newEffect.getType(), extendedDuration, newEffect.getAmplifier(),
                newEffect.isAmbient(), newEffect.hasParticles(), newEffect.hasIcon()
        );
        event.setCancelled(true);
        player.addPotionEffect(extended);
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)
                || manager.getClass(player) != PlayerClass.EXPLORER) return;
        event.setDamage(event.getDamage() * Math.max(0.5, 1.0 - 0.10 * plugin.getMasteryManager().getPower(player)));
    }

    @EventHandler
    public void onItemDamage(PlayerItemDamageEvent event) {
        Player player = event.getPlayer();
        if (manager.getClass(player) != PlayerClass.BLACKSMITH) return;
        double chance = plugin.getMasteryManager().getPower(player) * 5.0;
        if (ThreadLocalRandom.current().nextDouble(100.0) < chance) event.setCancelled(true);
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
        double discount = Math.max(0.25, 0.50 - 0.05 * plugin.getMasteryManager().getPower(viewer));
        int discounted = Math.max(1, (int) Math.round(cost * discount));
        event.getView().setRepairCost(discounted);
    }
}
