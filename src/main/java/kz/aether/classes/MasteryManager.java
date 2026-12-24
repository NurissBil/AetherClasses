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

    public void resetPlayer(Player player) { resetPlayer(player.getUniqueId()); }

    public void resetPlayer(UUID id) {
        balance.remove(id); earned.remove(id); nodeLevels.remove(id); unlockedTiers.remove(id); exploredChunks.remove(id);
        String prefix=id+"|"; awardWindows.keySet().removeIf(k->k.startsWith(prefix)); actionTimes.keySet().removeIf(k->k.startsWith(prefix));
        targetTimes.keySet().removeIf(k->k.startsWith(prefix)); activeCooldowns.keySet().removeIf(k->k.startsWith(id+"|"));
        if(data!=null) data.set("players."+id,null);
        save();
    }
    public AetherClassesPlugin plugin() { return plugin; }
    public int getBalance(Player player) { return balance.getOrDefault(player.getUniqueId(), 0); }
    public int getEarned(Player player) { return earned.getOrDefault(player.getUniqueId(), 0); }
    public boolean isTierUnlocked(Player player, int tier) { return tier == 1 || unlockedTiers.getOrDefault(player.getUniqueId(), Set.of(1)).contains(tier); }
    public boolean canUnlockTier(Player player, int tier) {
        return tier >= 2 && tier <= 5 && !isTierUnlocked(player,tier)
                && isTierUnlocked(player,tier-1) && getEarned(player) >= SkillCatalog.earnedRequirement(plugin,tier)
                && getBalance(player) >= SkillCatalog.unlockFee(plugin,tier);
    }
    public boolean unlockTier(Player player, int tier) {
        if (!canUnlockTier(player,tier)) return false;
        balance.put(player.getUniqueId(),getBalance(player)-SkillCatalog.unlockFee(plugin,tier));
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
        for(int tier=1;tier<=5;tier++) for(SkillCatalog.Ability node:SkillCatalog.forClass(plugin,pc,tier))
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
        long targetCooldown=plugin.getConfig().getLong("mastery.anti-farm.target-cooldown-seconds."+action,
                "warrior-player".equals(action)?1800L:"hunter-hit".equals(action)?600L:0L)*1000L;
        if(targetKey!=null&&targetCooldown>0&&now-targetTimes.getOrDefault(targetKey,0L)<targetCooldown)return false;
        long cooldown=plugin.getConfig().getLong("mastery.anti-farm.action-cooldown-seconds."+action,
                "alchemist-potion".equals(action)?120L:"blacksmith-repair".equals(action)?30L:0L)*1000L;
        String timeKey=playerId+"|action|"+action;
        if(now-actionTimes.getOrDefault(timeKey,0L)<cooldown)return false;
        int cap=plugin.getConfig().getInt("mastery.anti-farm.caps."+action,
                switch(action){case "warrior-mob","hunter-hit"->10;case "warrior-player"->6;case "alchemist-potion"->4;case "explorer-chunk"->8;case "blacksmith-repair"->6;default->10;});
        long windowMillis=plugin.getConfig().getLong("mastery.anti-farm.window-seconds",600L)*1000L;
        String windowKey=playerId+"|"+action;
        ArrayDeque<Long> times=awardWindows.computeIfAbsent(windowKey,k->new ArrayDeque<>());
        while(!times.isEmpty()&&now-times.peekFirst()>windowMillis)times.removeFirst();
        if(times.size()>=cap)return false;
        times.addLast(now); actionTimes.put(timeKey,now);
        if(targetKey!=null&&targetCooldown>0)targetTimes.put(targetKey,now);
        if("explorer-chunk".equals(action)&&uniqueTarget!=null)exploredChunks.computeIfAbsent(player.getUniqueId(),k->new HashSet<>()).add(uniqueTarget);
        balance.merge(player.getUniqueId(),points,Integer::sum); earned.merge(player.getUniqueId(),points,Integer::sum);
        save(); return true;
    }
    public boolean activate(Player player,SkillCatalog.Ability ability) {
        int level=getNodeLevel(player,ability.id());
        if(!ability.active()||level<=0)return false;
        String key=player.getUniqueId()+"|"+ability.id();long now=System.currentTimeMillis();
        long cooldown=(long)(ability.cooldownSeconds()*1000.0*(level==2?0.9:1.0));
        long ready=activeCooldowns.getOrDefault(key,0L);
        if(now<ready){player.sendActionBar("§7Перезарядка: §f"+Math.max(1,(ready-now+999)/1000)+" сек.");return false;}
        int seconds=ability.durationSeconds()+(level-1)*2;int amplifier=ability.amplifier();int radius=ability.radius();
        String effect=ability.effect();boolean applied=true;
        switch(effect){
            case "warrior_warcry"->{buff(player,PotionEffectType.STRENGTH,seconds,amplifier);nearbyBuff(player,radius,seconds,PotionEffectType.STRENGTH,amplifier);}
            case "warrior_guard"->buff(player,PotionEffectType.RESISTANCE,seconds,amplifier);
            case "warrior_counter"->{buff(player,PotionEffectType.STRENGTH,seconds,amplifier);buff(player,PotionEffectType.SPEED,seconds,0);}
            case "warrior_rally"->{buff(player,PotionEffectType.REGENERATION,seconds,amplifier);nearbyBuff(player,radius,seconds,PotionEffectType.REGENERATION,0);}
            case "warrior_berserk"->{buff(player,PotionEffectType.STRENGTH,seconds,amplifier+1);buff(player,PotionEffectType.RESISTANCE,seconds,0);}
            case "hunter_mark","hunter_snare"->{
                LivingEntity target=lookTarget(player,radius);
                if(target==null){player.sendActionBar("§7Нет цели перед тобой.");applied=false;}
                else target.addPotionEffect(new PotionEffect(effect.equals("hunter_mark")?PotionEffectType.GLOWING:PotionEffectType.SLOWNESS,
                        20*seconds,amplifier,true,true,true));
            }
            case "hunter_focus"->{buff(player,PotionEffectType.NIGHT_VISION,seconds,0);buff(player,PotionEffectType.SPEED,seconds,0);}
            case "hunter_night_sight"->buff(player,PotionEffectType.NIGHT_VISION,seconds,0);
            case "hunter_evasive"->{buff(player,PotionEffectType.INVISIBILITY,seconds,0);buff(player,PotionEffectType.SPEED,seconds,0);}
            case "alchemist_cleanse"->clearNegativeEffects(player);
            case "alchemist_regen"->buff(player,PotionEffectType.REGENERATION,seconds,amplifier);
            case "alchemist_allies"->{buff(player,PotionEffectType.REGENERATION,seconds,amplifier);nearbyBuff(player,radius,seconds,PotionEffectType.REGENERATION,amplifier);}
            case "alchemist_fire"->buff(player,PotionEffectType.FIRE_RESISTANCE,seconds,0);
            case "alchemist_life"->{clearNegativeEffects(player);player.setHealth(Math.min(player.getMaxHealth(),player.getHealth()+4+level*2));}
            case "explorer_dash"->buff(player,PotionEffectType.SPEED,seconds,amplifier);
            case "explorer_slowfall"->buff(player,PotionEffectType.SLOW_FALLING,seconds,0);
            case "explorer_nightvision"->buff(player,PotionEffectType.NIGHT_VISION,seconds,0);
            case "explorer_leap"->{buff(player,PotionEffectType.JUMP_BOOST,seconds,amplifier);buff(player,PotionEffectType.SPEED,seconds,0);}
            case "explorer_windwalk"->{buff(player,PotionEffectType.SPEED,seconds,amplifier);buff(player,PotionEffectType.SLOW_FALLING,seconds,0);}
            case "smith_repair"->applied=repairHeldItem(player,0.20+0.12*level);
            case "smith_guard"->buff(player,PotionEffectType.RESISTANCE,seconds,amplifier);
            case "smith_mend"->applied=repairHeldItem(player,0.40+0.12*level);
            case "smith_forge"->{buff(player,PotionEffectType.HASTE,seconds,amplifier);buff(player,PotionEffectType.STRENGTH,seconds,0);}
            case "smith_rebirth"->{applied=repairHeldItem(player,1.0);if(applied)buff(player,PotionEffectType.RESISTANCE,seconds,0);}
            default->{player.sendActionBar("§cНеизвестный эффект. Проверь config.yml.");applied=false;}
        }
        if(!applied)return false;
        activeCooldowns.put(key,now+cooldown);
        player.sendActionBar("§aСпособность применена §7• §f"+ability.name());
        return true;
    }
    private void buff(Player player,PotionEffectType type,int seconds,int amplifier){
        player.addPotionEffect(new PotionEffect(type,20*Math.max(1,seconds),Math.max(0,amplifier),true,false,true));
    }
    private void nearbyBuff(Player player,int radius,int seconds,PotionEffectType type,int amplifier){
        var team=player.getScoreboard().getEntryTeam(player.getName());
        if(team==null)return;
        for(Entity entity:player.getNearbyEntities(radius,Math.max(3,radius/2.0),radius))
            if(entity instanceof Player ally && team.hasEntry(ally.getName()))buff(ally,type,seconds,amplifier);
    }
    private LivingEntity lookTarget(Player player,int range){
        Vector origin=player.getEyeLocation().toVector(), direction=player.getEyeLocation().getDirection().normalize();
        LivingEntity best=null; double bestDistance=range+1;
        for(Entity entity:player.getNearbyEntities(range,range,range)) if(entity instanceof LivingEntity living&&entity!=player&&player.hasLineOfSight(living)){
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
    private boolean repairHeldItem(Player player,double fraction){
        var inventory=player.getInventory();
        ItemStack main=inventory.getItemInMainHand(), off=inventory.getItemInOffHand();
        if(repairStack(main,fraction)){inventory.setItemInMainHand(main);return true;}
        if(repairStack(off,fraction)){inventory.setItemInOffHand(off);return true;}
        ItemStack[] armor=inventory.getArmorContents();
        for(int i=0;i<armor.length;i++) if(repairStack(armor[i],fraction)){
            inventory.setArmorContents(armor);return true;
        }
        return false;
    }
    private boolean repairStack(ItemStack item,double fraction){
        if(item==null||item.getType().getMaxDurability()<=0||!(item.getItemMeta() instanceof Damageable damageable))return false;
        int current=damageable.getDamage();if(current<=0)return false;
        damageable.setDamage(Math.max(0,current-(int)Math.ceil(item.getType().getMaxDurability()*fraction)));
        item.setItemMeta(damageable);return true;
    }
}