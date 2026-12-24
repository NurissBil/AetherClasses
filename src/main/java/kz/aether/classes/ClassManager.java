package kz.aether.classes;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Хранит выбор класса каждого игрока и накладывает/снимает
 * пассивные бонусы (атрибуты), связанные с классом.
 */
public final class ClassManager {

    private final AetherClassesPlugin plugin;
    private final Map<UUID, PlayerClass> playerClasses = new HashMap<>();
    private final java.util.Set<UUID> resetPlayers = new java.util.HashSet<>();

    public boolean wasReset(Player player) { return resetPlayers.contains(player.getUniqueId()); }
    private final NamespacedKey attackKey;
    private final NamespacedKey speedKey;
    private File dataFile;
    private YamlConfiguration dataConfig;

    public ClassManager(AetherClassesPlugin plugin) {
        this.plugin = plugin;
        this.attackKey = new NamespacedKey(plugin, "class_attack_bonus");
        this.speedKey = new NamespacedKey(plugin, "class_speed_bonus");
    }

    public PlayerClass getClass(Player player) {
        return playerClasses.get(player.getUniqueId());
    }

    public boolean hasClass(Player player) {
        return playerClasses.containsKey(player.getUniqueId());
    }

    public void setClass(Player player, PlayerClass playerClass) {
        resetPlayers.remove(player.getUniqueId());
        playerClasses.put(player.getUniqueId(), playerClass);
        applyBonuses(player);
        saveData();
    }

    public void clearClass(Player player) {
        clearClass(player.getUniqueId());
        applyBonuses(player);
    }

    public void clearClass(UUID id) {
        playerClasses.remove(id);
        resetPlayers.add(id);
        saveData();
    }

    /** Снимает старые модификаторы и накладывает актуальные для текущего класса игрока. */
    public void applyBonuses(Player player) {
        removeModifier(player, Attribute.ATTACK_DAMAGE, attackKey);
        removeModifier(player, Attribute.MOVEMENT_SPEED, speedKey);

        PlayerClass pc = getClass(player);
        if (pc == null) {
            return;
        }

        switch (pc) {
            case WARRIOR -> addModifier(player, Attribute.ATTACK_DAMAGE, attackKey, plugin.getConfig().getDouble("skills.effects.warrior.attack-base",0.10) + plugin.getConfig().getDouble("skills.effects.warrior.attack-per-rank",0.005) * plugin.getMasteryManager().getPowerLevels(player),
                    AttributeModifier.Operation.ADD_SCALAR);
            case EXPLORER -> addModifier(player, Attribute.MOVEMENT_SPEED, speedKey, plugin.getConfig().getDouble("skills.effects.explorer.speed-base",0.08) + plugin.getConfig().getDouble("skills.effects.explorer.speed-per-rank",0.002) * plugin.getMasteryManager().getPowerLevels(player),
                    AttributeModifier.Operation.ADD_SCALAR);
            default -> {
                // Охотник, Алхимик и Кузнец реализованы через события,
                // а не через атрибуты — см. ClassListener.
            }
        }
    }

    private void addModifier(Player player, Attribute attribute, NamespacedKey key,
                              double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (instance.getModifier(key) != null) {
            return;
        }
        instance.addModifier(new AttributeModifier(key, amount, operation));
    }

    private void removeModifier(Player player, Attribute attribute, NamespacedKey key) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (instance.getModifier(key) != null) {
            instance.removeModifier(key);
        }
    }

    // --- Хранение в data.yml ---

    public void loadData() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Не удалось создать data.yml", e);
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        playerClasses.clear();
        resetPlayers.clear();
        for(String id:dataConfig.getStringList("reset-players")) {
            try { resetPlayers.add(UUID.fromString(id)); } catch(IllegalArgumentException ignored) {}
        }
        if (dataConfig.isConfigurationSection("players")) {
            for (String uuidStr : dataConfig.getConfigurationSection("players").getKeys(false)) {
                String classId = dataConfig.getString("players." + uuidStr);
                PlayerClass pc = PlayerClass.byId(classId);
                if (pc != null) {
                    try {
                        playerClasses.put(UUID.fromString(uuidStr), pc);
                    } catch (IllegalArgumentException ignored) {
                        // повреждённая запись
                    }
                }
            }
        }
    }

    public void saveData() {
        if (dataConfig == null) {
            return;
        }
        dataConfig.set("players", null);
        dataConfig.set("reset-players", resetPlayers.stream().map(UUID::toString).toList());
        for (Map.Entry<UUID, PlayerClass> entry : playerClasses.entrySet()) {
            dataConfig.set("players." + entry.getKey(), entry.getValue().getId());
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Не удалось сохранить data.yml", e);
        }
    }
}
