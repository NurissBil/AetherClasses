package kz.aether.classes;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * Главный класс плагина "Специализации" для AETHER SMP.
 *
 * При первом входе игрок выбирает один из пяти классов (Воин, Охотник,
 * Алхимик, Исследователь, Кузнец) через GUI-меню и получает пассивный
 * бонус. Выбор фиксируется навсегда, сбросить может только админ.
 */
public final class AetherClassesPlugin extends JavaPlugin {

    private ClassManager classManager;

    @Override
    public void onEnable() {
        this.classManager = new ClassManager(this);
        this.classManager.loadData();

        getServer().getPluginManager().registerEvents(new ClassListener(this, classManager), this);

        ClassCommand classCommand = new ClassCommand(classManager);
        getCommand("class").setExecutor(classCommand);
        getCommand("class").setTabCompleter(classCommand);

        getCommand("myclass").setExecutor(new MyClassCommand(classManager));

        // Если сервер перезапускают, пока игроки уже внутри (reload),
        // переналожим бонусы тем, кто онлайн.
        getServer().getOnlinePlayers().forEach(classManager::applyBonuses);

        getLogger().info("AetherClasses включён.");
    }

    @Override
    public void onDisable() {
        if (classManager != null) {
            classManager.saveData();
        }
        getLogger().info("AetherClasses выключен, данные сохранены.");
    }

    public ClassManager getClassManager() {
        return classManager;
    }
}
