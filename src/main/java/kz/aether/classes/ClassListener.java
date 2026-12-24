package kz.aether.classes;

import kz.aether.classes.gui.ClassSelectGui;
import kz.aether.classes.gui.ClassSelectHolder;
import org.bukkit.ChatColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.Material;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Handles class selection, capped mastery actions, and passive effects. */
public final class ClassListener implements Listener {
    private final AetherClassesPlugin plugin;
    private final ClassManager manager;
    public ClassListener(AetherClassesPlugin plugin, ClassManager manager) { this.plugin=plugin; this.manager=manager; }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        Player player=event.getPlayer();
        if(!manager.hasClass(player)) {
            if(manager.wasReset(player)) {
                player.sendMessage(ChatColor.YELLOW+"Твой класс и прогресс сброшены. Для выбора используй /class choose.");
                return;
            }
            plugin.getServer().getScheduler().runTaskLater(plugin,()->{
                if(player.isOnline()&&!manager.hasClass(player)&&!manager.wasReset(player)) ClassSelectGui.open(player);
            },20L);
        } else manager.applyBonuses(player);
    }
    @EventHandler public void onQuit(PlayerQuitEvent event) { manager.saveData(); plugin.getMasteryManager().save(); }

    @EventHandler public void onInventoryClick(InventoryClickEvent event) {
        if(event.getView().getTopInventory().getHolder() instanceof MasteryGui.MenuHolder holder) {
            event.setCancelled(true);
            if(event.getWhoClicked() instanceof Player player && event.getRawSlot()<event.getView().getTopInventory().getSize())
                MasteryGui.handleClick(player,holder,event.getRawSlot(),event.getClick(),manager,plugin.getMasteryManager());
            return;
        }
        if(event.getInventory().getHolder() instanceof ClassSelectHolder) {
            event.setCancelled(true);
            if(!(event.getWhoClicked() instanceof Player player)) return;
            PlayerClass chosen=ClassSelectGui.classFromItem(event.getCurrentItem());
            if(chosen==null)return;
            if(manager.hasClass(player)) {
                player.sendMessage(ChatColor.RED+"У тебя уже есть класс: "+manager.getClass(player).getDisplayName());
                player.closeInventory();return;
            }
            manager.setClass(player,chosen);player.closeInventory();
            player.sendMessage(ChatColor.GREEN+"Ты выбрал специализацию: "+chosen.getDisplayName());
            player.sendMessage(ChatColor.GRAY+"Древо способностей — /myclass");
            return;
        }
        if(event.getView().getTopInventory().getType()==InventoryType.ANVIL && event.getRawSlot()==2
                && event.getWhoClicked() instanceof Player smith && manager.getClass(smith)==PlayerClass.BLACKSMITH
                && event.getCurrentItem()!=null)
            plugin.getMasteryManager().award(smith,"blacksmith-repair",null);
    }

    @EventHandler public void onMobKill(EntityDeathEvent event) {
        PlayerClass killerClass=event.getEntity().getKiller()==null?null:manager.getClass(event.getEntity().getKiller());
        Player killer=event.getEntity().getKiller();
        if(killer==null)return;
        if(event.getEntity() instanceof Player victim && killerClass==PlayerClass.WARRIOR) {
            plugin.getMasteryManager().award(killer,"warrior-player",victim.getUniqueId().toString());return;
        }
        if(killerClass==PlayerClass.WARRIOR && event.getEntity() instanceof Monster
                && event.getEntity().getEntitySpawnReason()==org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.NATURAL)
            plugin.getMasteryManager().award(killer,"warrior-mob",event.getEntity().getUniqueId().toString());
    }
    @EventHandler(priority=EventPriority.NORMAL) public void onArrowDamage(EntityDamageByEntityEvent event) {
        if(!(event.getDamager() instanceof Arrow arrow)||!(arrow.getShooter() instanceof Player shooter)
                ||manager.getClass(shooter)!=PlayerClass.HUNTER||!(event.getEntity() instanceof LivingEntity target))return;
        int power=plugin.getMasteryManager().getPowerLevels(shooter);
        int utility=plugin.getMasteryManager().getUtilityLevels(shooter);
        event.setDamage(event.getDamage()*(1.0+plugin.getConfig().getDouble("skills.effects.hunter.arrow-damage-base",0.15)+power*plugin.getConfig().getDouble("skills.effects.hunter.arrow-damage-per-rank",0.004)+utility*plugin.getConfig().getDouble("skills.effects.hunter.utility-arrow-damage-per-rank",0.002)));
        if(target instanceof Player || target instanceof Monster monster
                && monster.getEntitySpawnReason()==org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.NATURAL)
            plugin.getMasteryManager().award(shooter,"hunter-hit",target.getUniqueId().toString());
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onAbilityItemUse(PlayerInteractEvent event) {
        if(event.getHand()!=EquipmentSlot.HAND
                ||(event.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                &&event.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)
                ||event.getItem()==null)return;
        Player player=event.getPlayer();PlayerClass pc=manager.getClass(player);
        if(pc==null)return;
        MasteryManager mastery=plugin.getMasteryManager();
        for(int tier=1;tier<=5;tier++){
            if(!mastery.isTierUnlocked(player,tier))continue;
            for(SkillCatalog.Ability ability:SkillCatalog.forClass(plugin,pc,tier)){
                if(!ability.active()||mastery.getNodeLevel(player,ability.id())<1)continue;
                Material trigger=Material.matchMaterial(ability.triggerItem());
                if(trigger!=event.getItem().getType()||ability.sneak()!=player.isSneaking())continue;
                event.setCancelled(true);
                mastery.activate(player,ability);
                return;
            }
        }
    }

    @EventHandler public void onPotionDrink(PlayerItemConsumeEvent event) {
        Player player=event.getPlayer();
        if(manager.getClass(player)==PlayerClass.ALCHEMIST&&event.getItem().getType()==org.bukkit.Material.POTION)
            plugin.getMasteryManager().award(player,"alchemist-potion",null);
    }
    @EventHandler public void onPotionEffect(EntityPotionEffectEvent event) {
        if(!(event.getEntity() instanceof Player player)||manager.getClass(player)!=PlayerClass.ALCHEMIST
                ||event.getCause()!=EntityPotionEffectEvent.Cause.POTION_DRINK
                ||(event.getAction()!=EntityPotionEffectEvent.Action.ADDED&&event.getAction()!=EntityPotionEffectEvent.Action.CHANGED))return;
        PotionEffect effect=event.getNewEffect();if(effect==null)return;
        boolean negative=isNegative(effect.getType());
        double multiplier=negative?Math.max(plugin.getConfig().getDouble("skills.effects.alchemist.negative-duration-min",0.5),1.0-plugin.getConfig().getDouble("skills.effects.alchemist.negative-reduction-per-rank",0.02)*plugin.getMasteryManager().getUtilityLevels(player))
                :plugin.getConfig().getDouble("skills.effects.alchemist.duration-base",1.5)+plugin.getConfig().getDouble("skills.effects.alchemist.duration-per-rank",0.015)*plugin.getMasteryManager().getPowerLevels(player);
        PotionEffect adjusted=new PotionEffect(effect.getType(),Math.max(1,(int)Math.round(effect.getDuration()*multiplier)),
                effect.getAmplifier(),effect.isAmbient(),effect.hasParticles(),effect.hasIcon());
        event.setCancelled(true);player.addPotionEffect(adjusted);
    }
    private boolean isNegative(PotionEffectType type) {
        return type.equals(PotionEffectType.POISON)||type.equals(PotionEffectType.WEAKNESS)
                ||type.equals(PotionEffectType.SLOWNESS)||type.equals(PotionEffectType.MINING_FATIGUE)
                ||type.equals(PotionEffectType.WITHER)||type.equals(PotionEffectType.BLINDNESS)
                ||type.equals(PotionEffectType.NAUSEA)||type.equals(PotionEffectType.HUNGER);
    }
    @EventHandler public void onExplore(PlayerMoveEvent event) {
        if(event.getTo()==null||manager.getClass(event.getPlayer())!=PlayerClass.EXPLORER
                ||event.getFrom().getChunk().equals(event.getTo().getChunk()))return;
        String key=event.getTo().getWorld().getName()+":"+event.getTo().getChunk().getX()+":"+event.getTo().getChunk().getZ();
        plugin.getMasteryManager().award(event.getPlayer(),"explorer-chunk",key);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onWarriorDefense(EntityDamageEvent event) {
        if(!(event.getEntity() instanceof Player player)||manager.getClass(player)!=PlayerClass.WARRIOR)return;
        var cause=event.getCause();
        if(cause!=EntityDamageEvent.DamageCause.ENTITY_ATTACK && cause!=EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK
                && cause!=EntityDamageEvent.DamageCause.PROJECTILE)return;
        double reduction=Math.min(plugin.getConfig().getDouble("skills.effects.warrior.defense-cap",0.12),
                plugin.getMasteryManager().getUtilityLevels(player)*plugin.getConfig().getDouble("skills.effects.warrior.defense-per-rank",0.004));
        event.setDamage(event.getDamage()*(1-Math.max(0,reduction)));
    }
    @EventHandler public void onFallDamage(EntityDamageEvent event) {
        if(event.getCause()==EntityDamageEvent.DamageCause.FALL&&event.getEntity() instanceof Player player
                &&manager.getClass(player)==PlayerClass.EXPLORER) {
            double reduction=Math.min(plugin.getConfig().getDouble("skills.effects.explorer.fall-reduction-cap",0.5),plugin.getMasteryManager().getUtilityLevels(player)*plugin.getConfig().getDouble("skills.effects.explorer.fall-reduction-per-rank",0.015));
            event.setDamage(event.getDamage()*(1-reduction));
        }
    }
    @EventHandler public void onItemDamage(PlayerItemDamageEvent event) {
        Player player=event.getPlayer();if(manager.getClass(player)!=PlayerClass.BLACKSMITH)return;
        int ranks=plugin.getMasteryManager().getUtilityLevels(player);
        if(ranks>0&&Math.random()<Math.min(plugin.getConfig().getDouble("skills.effects.blacksmith.durability-chance-cap",0.25),ranks*plugin.getConfig().getDouble("skills.effects.blacksmith.durability-save-chance-per-rank",0.01)))event.setCancelled(true);
    }
    @EventHandler public void onPrepareAnvil(PrepareAnvilEvent event) {
        if(!(event.getView().getPlayer() instanceof Player viewer)||manager.getClass(viewer)!=PlayerClass.BLACKSMITH)return;
        int cost=event.getView().getRepairCost();if(cost<=0)return;
        double discount=Math.max(plugin.getConfig().getDouble("skills.effects.blacksmith.minimum-repair-multiplier",0.25),plugin.getConfig().getDouble("skills.effects.blacksmith.base-repair-multiplier",0.50)-plugin.getMasteryManager().getPowerLevels(viewer)*plugin.getConfig().getDouble("skills.effects.blacksmith.repair-discount-per-rank",0.008));
        event.getView().setRepairCost(Math.max(1,(int)Math.ceil(cost*discount)));
    }
}
