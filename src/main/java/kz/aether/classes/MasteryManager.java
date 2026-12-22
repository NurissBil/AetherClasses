package kz.aether.classes;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Очки мастерства открывают пять сезонов, каждый из десяти внутренних уровней. */
public final class MasteryManager {
 private static final int[] DEFAULTS={0,100,300,600,1000};
 private final AetherClassesPlugin plugin;
 private final Map<UUID,Integer> points=new HashMap<>();
 private File file; private YamlConfiguration data;
 public MasteryManager(AetherClassesPlugin plugin){this.plugin=plugin;}
 public void load(){file=new File(plugin.getDataFolder(),"mastery.yml");data=YamlConfiguration.loadConfiguration(file);points.clear();
  if(data.isConfigurationSection("players")) for(String id:data.getConfigurationSection("players").getKeys(false)) try{points.put(UUID.fromString(id),Math.max(0,data.getInt("players."+id)));}catch(IllegalArgumentException ignored){} }
 public void save(){if(data==null)return;points.forEach((id,n)->data.set("players."+id,n));try{data.save(file);}catch(IOException e){plugin.getLogger().log(Level.SEVERE,"Не удалось сохранить mastery.yml",e);}}
 public int getPoints(Player p){return points.getOrDefault(p.getUniqueId(),0);}
 public int getSeason(Player p){int n=getPoints(p),s=1;int[]t=thresholds();for(int i=1;i<t.length;i++)if(n>=t[i])s=i+1;return Math.min(5,s);}
 public int getLevel(Player p){int s=getSeason(p),n=getPoints(p);int[]t=thresholds();int start=t[s-1],end=s<5?t[s]:t[4]+1000;if(s==5&&n>=end)return 10;return Math.min(10,Math.max(1,1+(int)((long)(n-start)*10/Math.max(1,end-start))));}
 public double getPower(Player p){return Math.min(4.9,getSeason(p)-1+(getLevel(p)-1)/10.0);}\n public int pointsToNextLevel(Player p){int s=getSeason(p),level=getLevel(p);if(s==5&&level==10)return 0;int[]t=thresholds();int start=t[s-1],end=s<5?t[s]:t[4]+1000;int target=start+(int)Math.ceil((double)level*(end-start)/10.0);return Math.max(0,target-getPoints(p));}
 public void award(Player p,String action){if(plugin.getClassManager().getClass(p)==null)return;int dot=action.indexOf(46);if(dot<0)return;String path="mastery.points."+action.substring(0,dot)+"."+action.substring(dot+1);int amount=plugin.getConfig().getInt(path,0);if(amount<=0)return;int old=getSeason(p);points.merge(p.getUniqueId(),amount,Integer::sum);int now=getSeason(p);p.sendActionBar("§b+"+amount+" мастерства §7• §fСезон "+now+" / ур. "+getLevel(p));if(now>old)p.sendMessage("§6Открыт сезон "+now+"! Бонусы класса усилены.");save();plugin.getClassManager().applyBonuses(p);}
 private int[]thresholds(){var l=plugin.getConfig().getIntegerList("mastery.season-thresholds");if(l.size()!=5||l.get(0)!=0)return DEFAULTS;return l.stream().mapToInt(Integer::intValue).toArray();}
}