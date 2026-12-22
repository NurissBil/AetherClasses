package kz.aether.classes;
import org.bukkit.plugin.java.JavaPlugin;
public final class AetherClassesPlugin extends JavaPlugin {
 private ClassManager classManager; private MasteryManager masteryManager;
 @Override public void onEnable(){saveDefaultConfig();classManager=new ClassManager(this);masteryManager=new MasteryManager(this);classManager.loadData();masteryManager.load();getServer().getPluginManager().registerEvents(new ClassListener(this,classManager),this);ClassCommand command=new ClassCommand(classManager);getCommand("class").setExecutor(command);getCommand("class").setTabCompleter(command);getCommand("myclass").setExecutor(new MyClassCommand(classManager,masteryManager));getServer().getOnlinePlayers().forEach(classManager::applyBonuses);getLogger().info("AetherClasses и мастерство включены.");}
 @Override public void onDisable(){if(classManager!=null)classManager.saveData();if(masteryManager!=null)masteryManager.save();}
 public ClassManager getClassManager(){return classManager;} public MasteryManager getMasteryManager(){return masteryManager;}
}