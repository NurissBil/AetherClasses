package kz.aether.classes;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

/** Персональные очки мастерства, древо навыков и защита от простого фарма. */
public final class MasteryManager {
    private static final long WINDOW = 10 * 60_000L;
    private final AetherClassesPlugin plugin;
    private final Map<UUID,Integer> balance = new HashMap<>(), earned = new HashMap<>();
    private final Map<UUID,Map<String,Integer>> nodeLevels = new HashMap<>();
    private final Map<UUID,Set<Integer>> unlockedTiers = new HashMap<>();
    private final Map<UUID,Set<String>> exploredChunks = new HashMap<>();
    private final Map<String,ArrayDeque<Long>> awardWindows = new HashMap<>();
    private final Map<String,Long> targetTimes = new HashMap<>(), actionTimes = new HashMap<>(), activeCooldowns = new HashMap<>();
    private File file;
    private YamlConfiguration data;

    public MasteryManager(AetherClassesPlugin plugin) { this.plugin = plugin; }

    public void load() {
        file = new File(plugin.getDataFolder(), "mastery.yml");
        data = YamlConfiguration.loadConfiguration(file);
        balance.clear(); earned.clear(); nodeLevels.clear(); unlockedTiers.clear(); exploredChunks.clear(); awardWindows.clear();
        if (!data.isConfigurationSection("players")) return;
        for (String id : data.getConfigurationSection("players").getKeys(false)) {
            UUID uuid;
            try { uuid = UUID.fromString(id); } catch (IllegalArgumentException ignored) { continue; }
            String root = "players." + id;
            Object legacy = data.get(root);
            int old = legacy instanceof Number n ? n.intValue() : 0;
            balance.put(uuid, Math.max(0, data.getInt(root + ".balance", old)));
            earned.put(uuid, Math.max(0, data.getInt(root + ".earned", old)));
            if (data.isConfigurationSection(root + ".nodes")) {
                Map<String,Integer> levels = new HashMap<>();
                for (String key : data.getConfigurationSection(root + ".nodes").getKeys(false))
                    levels.put(key, Math.max(0, data.getInt(root + ".nodes." + key)));
                nodeLevels.put(uuid, levels);
            }
            Set<Integer> tiers = new HashSet<>();
            for (int tier = 1; tier <= 5; tier++) if (data.getBoolean(root + ".tiers." + tier, tier == 1)) tiers.add(tier);
            unlockedTiers.put(uuid, tiers);
            exploredChunks.put(uuid, new HashSet<>(data.getStringList(root + ".explored")));
            if (data.isConfigurationSection(root + ".rate")) {
                for (String action : data.getConfigurationSection(root + ".rate").getKeys(false)) {
                    ArrayDeque<Long> times = new ArrayDeque<>();
                    String encoded = data.getString(root + ".rate." + action, "");
                    for (String value : encoded.split(",")) try { if (!value.isBlank()) times.add(Long.parseLong(value)); } catch (NumberFormatException ignored) {}
                    awardWindows.put(id + "|" + action, times);
                }
            }
        }
    }
    public void save() {
        if (data == null) return;
        Set<UUID> ids = new HashSet<>(); ids.addAll(balance.keySet()); ids.addAll(earned.keySet());
        for (UUID id : ids) {
            String root = "players." + id;
            if (!data.isConfigurationSection(root)) data.set(root, null);
            data.set(root + ".balance", balance.getOrDefault(id, 0));
            data.set(root + ".earned", earned.getOrDefault(id, 0));
            Map<String,Integer> levels = nodeLevels.getOrDefault(id, Map.of());
            data.set(root + ".nodes", null);
            levels.forEach((key,value) -> data.set(root + ".nodes." + key, value));
            Set<Integer> tiers = unlockedTiers.getOrDefault(id, Set.of(1));
            for (int tier = 1; tier <= 5; tier++) data.set(root + ".tiers." + tier, tiers.contains(tier));
            data.set(root + ".explored", new ArrayList<>(exploredChunks.getOrDefault(id, Set.of())));
        }
        for (Map.Entry<String,ArrayDeque<Long>> entry : awardWindows.entrySet()) {
            String[] key = entry.getKey().split("\\|",2);
            if (key.length == 2) data.set("players." + key[0] + ".rate." + key[1],
                    String.join(",", entry.getValue().stream().map(String::valueOf).toList()));
        }
        try { data.save(file); } catch (IOException e) { plugin.getLogger().log(Level.SEVERE, "Не удалось сохранить mastery.yml", e); }
    }

    public int getBalance(Player player) { return balance.getOrDefault(player.getUniqueId(), 0); }
    public int getEarned(Player player) { return earned.getOrDefault(player.getUniqueId(), 0); }
    public boolean isTierUnlocked(Player player, int tier) { return tier == 1 || unlockedTiers.getOrDefault(player.getUniqueId(), Set.of(1)).contains(tier); }
    public boolean canUnlockTier(Player player, int tier) {
        return tier >= 2 && tier <= 5 && !isTierUnlocked(player,tier)
                && isTierUnlocked(player,tier-1) && getEarned(player) >= SkillCatalog.earnedRequirement(tier)
                && getBalance(player) >= SkillCatalog.unlockFee(tier);
    }
    public boolean unlockTier(Player player, int tier) {
        if (!canUnlockTier(player,tier)) return false;
        balance.put(player.getUniqueId(),getBalance(player)-SkillCatalog.unlockFee(tier));
        unlockedTiers.computeIfAbsent(player.getUniqueId(),k->new HashSet<>(Set.of(1))).add(tier);
        save(); return true;
    }
    public int getNodeLevel(Player player, String id) { return nodeLevels.getOrDefault(player.getUniqueId(),Map.of()).getOrDefault(id,0); }
    public int getNodeCost(Player player, SkillCatalog.Ability node) {
        int level=getNodeLevel(player,node.id());
        return level==0 ? node.unlockCost() : node.upgradeCost(level);
    }
    public boolean canBuyNode(Player player, SkillCatalog.Ability node) {
        int level=getNodeLevel(player,node.id());
        return isTierUnlocked(player,node.tier()) && level < node.maxLevel() && getBalance(player)>=getNodeCost(player,node);
    }
    public boolean buyNode(Player player, SkillCatalog.Ability node) {
        if (!canBuyNode(player,node)) return false;
        int level=getNodeLevel(player,node.id());
        balance.put(player.getUniqueId(),getBalance(player)-getNodeCost(player,node));
        nodeLevels.computeIfAbsent(player.getUniqueId(),k->new HashMap<>()).put(node.id(),level+1);
        save(); plugin.getClassManager().applyBonuses(player); return true;
    }
    public int getPowerLevels(Player player) { return getLevels(player,SkillCatalog.Kind.POWER); }
    public int getUtilityLevels(Player player) { return getLevels(player,SkillCatalog.Kind.UTILITY); }
    private int getLevels(Player player, SkillCatalog.Kind kind) {
        PlayerClass pc=plugin.getClassManager().getClass(player); if(pc==null)return 0;
        int total=0;
        for(int tier=1;tier<=5;tier++) for(SkillCatalog.Ability node:SkillCatalog.forClass(pc,tier))
            if(node.kind()==kind) total+=getNodeLevel(player,node.id());
        return total;
    }

    /** Returns true only when the action earned mastery; rolling caps survive restarts. */
    public boolean award(Player player,String action,String uniqueTarget) {
        if (plugin.getClassManager().getClass(player)==null) return false;
        int points=plugin.getConfig().getInt("mastery.gain."+action,0); if(points<=0)return false;
        long now=System.currentTimeMillis();
        String playerId=player.getUniqueId().toString();
        String targetKey=uniqueTarget==null?null:playerId+"|"+action+"|"+uniqueTarget;
        if ("explorer-chunk".equals(action) && uniqueTarget!=null) {
            Set<String> seen=exploredChunks.computeIfAbsent(player.getUniqueId(),k->new HashSet<>());
            if(seen.contains(uniqueTarget))return false;
        }
        long targetCooldown=switch(action){case "warrior-player"->30*60_000L;case "hunter-hit"->10*60_000L;default->0L;};
        if(targetKey!=null&&targetCooldown>0&&now-targetTimes.getOrDefault(targetKey,0L)<targetCooldown)return false;
        long cooldown=switch(action){case "alchemist-potion"->120_000L;case "blacksmith-repair"->30_000L;default->0L;};
        String timeKey=playerId+"|action|"+action;
        if(now-actionTimes.getOrDefault(timeKey,0L)<cooldown)return false;
        int cap=switch(action){case "warrior-mob","hunter-hit"->10;case "warrior-player"->6;case "alchemist-potion"->4;case "explorer-chunk"->8;case "blacksmith-repair"->6;default->10;};
        String windowKey=playerId+"|"+action;
        ArrayDeque<Long> times=awardWindows.computeIfAbsent(windowKey,k->new ArrayDeque<>());
        while(!times.isEmpty()&&now-times.peekFirst()>WINDOW)times.removeFirst();
        if(times.size()>=cap)return false;
        times.addLast(now); actionTimes.put(timeKey,now);
        if(targetKey!=null&&targetCooldown>0)targetTimes.put(targetKey,now);
        if("explorer-chunk".equals(action)&&uniqueTarget!=null)exploredChunks.computeIfAbsent(player.getUniqueId(),k->new HashSet<>()).add(uniqueTarget);
        balance.merge(player.getUniqueId(),points,Integer::sum); earned.merge(player.getUniqueId(),points,Integer::sum);
        save(); return true;
    }
    public boolean activate(Player player,SkillCatalog.Ability ability) {
        int level=getNodeLevel(player,ability.id()); if(!ability.active()||level<=0)return false;
        String key=player.getUniqueId()+"|"+ability.id(); long now=System.currentTimeMillis();
        long cooldown=(long)((60L+30L*ability.tier())*1000.0*(level==2?0.9:1.0));
        long ready=activeCooldowns.getOrDefault(key,0L);
        if(now<ready){player.sendActionBar("§7Перезарядка: §f"+Math.max(1,(ready-now+999)/1000)+" сек.");return false;}
        int seconds=8+(level-1)*2; PlayerClass pc=plugin.getClassManager().getClass(player);
        if(pc==PlayerClass.HUNTER&&(ability.tier()==1||ability.tier()==5)){
            LivingEntity target=lookTarget(player,20);
            if(target==null){player.sendActionBar("§7Нет цели перед тобой.");return false;}
            target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING,20*(5+seconds/4),0,true,false,true));
        } else if(pc==PlayerClass.HUNTER&&ability.tier()==3){
            LivingEntity target=lookTarget(player,16);
            if(target==null){player.sendActionBar("§7Нет цели перед тобой.");return false;}
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,20*(3+level),0,true,true,true));
        } else if(pc==PlayerClass.ALCHEMIST&&ability.tier()==2){ clearNegativeEffects(player); }
        else if(pc==PlayerClass.ALCHEMIST&&ability.tier()==5){
            clearNegativeEffects(player); player.setHealth(Math.min(player.getMaxHealth(),player.getHealth()+4+level*2));
        } else if(pc==PlayerClass.ALCHEMIST&&ability.tier()==3){
            for(Entity entity:player.getNearbyEntities(5,3,5)) if(entity instanceof Player ally)
                ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,20*seconds,0,true,false,true));
        } else if(pc==PlayerClass.BLACKSMITH&&(ability.tier()==1||ability.tier()==3||ability.tier()==5)){
            repairHeldItem(player, ability.tier()==5?1.0:ability.tier()==3?0.4+level*0.1:0.2+level*0.1);
        } else {
            PotionEffectType effect=activeEffect(pc,ability.tier());
            int amplifier=(pc==PlayerClass.WARRIOR&&ability.tier()==1||pc==PlayerClass.WARRIOR&&ability.tier()==5)?0:0;
            player.addPotionEffect(new PotionEffect(effect,20*seconds,amplifier,true,false,true));
            if(pc==PlayerClass.WARRIOR&&ability.tier()==5)player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE,20*seconds,0,true,false,true));
            if(pc==PlayerClass.HUNTER&&ability.tier()==5)player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,20*seconds,0,true,false,true));
            if(pc==PlayerClass.EXPLORER&&ability.tier()==5)player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING,20*seconds,0,true,false,true));
            if(pc==PlayerClass.WARRIOR&&ability.tier()==1){
                for(Entity entity:player.getNearbyEntities(6,3,6))if(entity instanceof Player ally)
                    ally.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH,20*seconds,0,true,false,true));
            }
        }
        activeCooldowns.put(key,now+(long)cooldown);
        player.sendActionBar("§aСпособность применена §7• §f"+ability.name());
        return true;
    }
    private PotionEffectType activeEffect(PlayerClass pc,int tier){
        return switch(pc){
            case WARRIOR -> switch(tier){case 1,5->PotionEffectType.STRENGTH;case 2->PotionEffectType.RESISTANCE;case 3->PotionEffectType.REGENERATION;default->PotionEffectType.SPEED;};
            case HUNTER -> switch(tier){case 2,5->PotionEffectType.SPEED;case 3->PotionEffectType.JUMP_BOOST;case 4->PotionEffectType.NIGHT_VISION;default->PotionEffectType.SPEED;};
            case ALCHEMIST -> switch(tier){case 1,3,5->PotionEffectType.REGENERATION;case 2->PotionEffectType.FIRE_RESISTANCE;default->PotionEffectType.STRENGTH;};
            case EXPLORER -> switch(tier){case 1,5->PotionEffectType.SPEED;case 2->PotionEffectType.SLOW_FALLING;case 3->PotionEffectType.NIGHT_VISION;default->PotionEffectType.JUMP_BOOST;};
            case BLACKSMITH -> switch(tier){case 2,5->PotionEffectType.RESISTANCE;case 4->PotionEffectType.STRENGTH;default->PotionEffectType.HASTE;};
        };
    }
    private LivingEntity lookTarget(Player player,int range){
        Vector origin=player.getEyeLocation().toVector(), direction=player.getEyeLocation().getDirection().normalize();
        LivingEntity best=null; double bestDistance=range+1;
        for(Entity entity:player.getNearbyEntities(range,range,range)) if(entity instanceof LivingEntity living&&entity!=player){
            Vector delta=living.getEyeLocation().toVector().subtract(origin);double distance=delta.length();
            if(distance<bestDistance&&distance>0&&direction.dot(delta.normalize())>0.965){best=living;bestDistance=distance;}
        }
        return best;
    }
    private void clearNegativeEffects(Player player){
        for(PotionEffectType type:List.of(PotionEffectType.POISON,PotionEffectType.WEAKNESS,PotionEffectType.SLOWNESS,
                PotionEffectType.MINING_FATIGUE,PotionEffectType.WITHER,PotionEffectType.BLINDNESS,PotionEffectType.NAUSEA,PotionEffectType.HUNGER))
            player.removePotionEffect(type);
    }
    private void repairHeldItem(Player player,double fraction){
        ItemStack item=player.getInventory().getItemInMainHand();if(item.getType().getMaxDurability()<=0||!(item.getItemMeta() instanceof Damageable damageable))return;
        int current=damageable.getDamage();if(current<=0)return;damageable.setDamage(Math.max(0,current-(int)Math.ceil(item.getType().getMaxDurability()*fraction)));item.setItemMeta(damageable);
    }
}