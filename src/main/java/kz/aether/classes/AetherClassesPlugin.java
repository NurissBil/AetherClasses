package kz.aether.classes;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class AetherClassesPlugin extends JavaPlugin {
    private ClassManager classManager;
    private MasteryManager masteryManager;

    @Override public void onEnable() {
        saveDefaultConfig();
        mergeMissingDefaults();
        classManager=new ClassManager(this);
        masteryManager=new MasteryManager(this);
        classManager.loadData();
        masteryManager.load();
        getServer().getPluginManager().registerEvents(new ClassListener(this,classManager),this);
        ClassCommand command=new ClassCommand(this,classManager);
        getCommand("class").setExecutor(command);
        getCommand("class").setTabCompleter(command);
        getCommand("myclass").setExecutor(new MyClassCommand(classManager,masteryManager));
        getServer().getOnlinePlayers().forEach(classManager::applyBonuses);
        getLogger().info("AetherClasses и мастерство включены.");
    }

    private void mergeMissingDefaults() {
        try (var stream=getResource("config.yml")) {
            if (stream==null) return;
            YamlConfiguration defaults=YamlConfiguration.loadConfiguration(new InputStreamReader(stream,StandardCharsets.UTF_8));
            for (String key:defaults.getKeys(true)) if (!defaults.isConfigurationSection(key) && !getConfig().contains(key))
                getConfig().set(key,defaults.get(key));
            saveConfig();
        } catch (Exception ex) { getLogger().warning("Не удалось добавить новые параметры config.yml: "+ex.getMessage()); }
    }

    public void reloadSettings() {
        reloadConfig();
        mergeMissingDefaults();
        getServer().getOnlinePlayers().forEach(classManager::applyBonuses);
    }
    @Override public void onDisable() {
        if(classManager!=null) classManager.saveData();
        if(masteryManager!=null) masteryManager.save();
    }
    public ClassManager getClassManager(){return classManager;}
    public MasteryManager getMasteryManager(){return masteryManager;}
}