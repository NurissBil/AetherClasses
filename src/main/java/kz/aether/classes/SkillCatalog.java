package kz.aether.classes;

import java.util.ArrayList;
import java.util.List;

public final class SkillCatalog {
    public enum Kind { POWER, UTILITY, ACTIVE }
    public record Ability(int tier,int slot,String id,String name,String description,Kind kind,String effect,
                          String triggerItem,boolean sneak,int maxLevel,int unlockCost,int upgradeBase,
                          int upgradeStep,int cooldownSeconds,int durationSeconds,int amplifier,int radius) {
        public boolean active(){return kind==Kind.ACTIVE;}
        public int upgradeCost(int currentLevel){return upgradeBase+Math.max(0,currentLevel-1)*upgradeStep;}
    }
    private static final String[][][] NAMES={
      {{"Тяжёлый удар","Стальная стойка","Боевой клич"},{"Берсерк","Крепкая броня","Перехват"},{"Ответный удар","Живучесть","Ударная волна"},{"Дуэлянт","Непоколебимый","Героический рывок"},{"Палач","Последний рубеж","Ярость героя"}},
      {{"Меткий выстрел","Лёгкая тетива","Метка"},{"Соколиный глаз","Тихий шаг","Рывок охотника"},{"Охотничий инстинкт","Уклонение","Ловушка"},{"Смертельная точность","Запас стрел","Ночной прицел"},{"Мастер охоты","Ветер в спину","Знак добычи"}},
      {{"Долгое действие","Крепкий организм","Очищение"},{"Точная дозировка","Иммунитет","Эликсир бодрости"},{"Сильный состав","Бережный расход","Общее зелье"},{"Глубокая вытяжка","Чистая кровь","Туман алхимика"},{"Философский камень","Последний резерв","Эликсир жизни"}},
      {{"Лёгкая поступь","Мягкая посадка","Порыв ветра"},{"Проводник","Выносливость","Крылья странника"},{"Тихий след","Крепкие ноги","Чутьё пути"},{"Следопыт","Ночной взгляд","Рывок сквозь чащу"},{"Великий скиталец","Невесомость","Шаг за горизонт"}},
      {{"Точная ковка","Крепкий сплав","Закалка"},{"Экономный ремонт","Надёжная броня","Перековка"},{"Мастер наковальни","Прочный инструмент","Полевой ремонт"},{"Рунная сталь","Экономия материала","Очищение"},{"Легендарная ковка","Вечное лезвие","Второе рождение"}}
    };
    private static final String[][] ACTIVE_EFFECTS={
        {"warrior_warcry","warrior_guard","warrior_counter","warrior_rally","warrior_berserk"},
        {"hunter_mark","hunter_focus","hunter_snare","hunter_night_sight","hunter_evasive"},
        {"alchemist_cleanse","alchemist_regen","alchemist_allies","alchemist_fire","alchemist_life"},
        {"explorer_dash","explorer_slowfall","explorer_nightvision","explorer_leap","explorer_windwalk"},
        {"smith_repair","smith_guard","smith_mend","smith_forge","smith_rebirth"}
    };
    private static final String[][] TRIGGERS={
        {"IRON_SWORD","SHIELD","IRON_AXE","BLAZE_ROD","NETHERITE_SWORD"},
        {"BOW","SPYGLASS","CROSSBOW","FEATHER","COMPASS"},
        {"POTION","GLASS_BOTTLE","BLAZE_POWDER","HONEY_BOTTLE","DRAGON_BREATH"},
        {"COMPASS","FEATHER","SPYGLASS","ENDER_PEARL","ELYTRA"},
        {"ANVIL","IRON_INGOT","NETHERITE_UPGRADE_SMITHING_TEMPLATE","FLINT_AND_STEEL","NETHERITE_INGOT"}
    };
    private static final String[][] DEFAULT_DESC={
        {"Усиливает основной навык класса.","Даёт небольшой защитный или вспомогательный бонус.","Активный приём: предмет в руке + ПКМ; перезарядка указана в настройках."}
    };
    private SkillCatalog(){}
    public static List<Ability> forClass(AetherClassesPlugin plugin,PlayerClass pc,int tier){
        int ci=pc.ordinal();List<Ability> out=new ArrayList<>();
        for(int slot=0;slot<3;slot++){
            Kind kind=slot==0?Kind.POWER:slot==1?Kind.UTILITY:Kind.ACTIVE;
            String section=kind.name().toLowerCase();
            String path="skills.classes."+pc.getId()+".steps."+tier+"."+section;
            String fallbackDesc=DEFAULT_DESC[0][slot];
            int max=kind==Kind.ACTIVE?plugin.getConfig().getInt("skills.costs.active.max-level",2)
                    :plugin.getConfig().getInt("skills.costs."+section+".max-level",5);
            int unlock;
            int upgradeBase,upgradeStep;
            if(kind==Kind.ACTIVE){
                unlock=plugin.getConfig().getInt("skills.costs.active.unlock-base",16)
                        +(tier-1)*plugin.getConfig().getInt("skills.costs.active.unlock-step-per-tier",2);
                upgradeBase=plugin.getConfig().getInt("skills.costs.active.upgrade-base",12)
                        +(tier-1)*plugin.getConfig().getInt("skills.costs.active.upgrade-step-per-tier",2);
                upgradeStep=plugin.getConfig().getInt("skills.costs.active.upgrade-step",0);
            }else{
                unlock=plugin.getConfig().getInt("skills.costs."+section+".unlock-base",kind==Kind.POWER?6:7);
                upgradeBase=plugin.getConfig().getInt("skills.costs."+section+".upgrade-base",kind==Kind.POWER?5:6);
                upgradeStep=plugin.getConfig().getInt("skills.costs."+section+".upgrade-step",2);
            }
            String name=plugin.getConfig().getString(path+".name",NAMES[ci][tier-1][slot]);
            String desc=plugin.getConfig().getString(path+".description",fallbackDesc);
            String effect=plugin.getConfig().getString(path+".effect",kind==Kind.ACTIVE?ACTIVE_EFFECTS[ci][tier-1]:section);
            String trigger=kind==Kind.ACTIVE?plugin.getConfig().getString(path+".trigger-item",TRIGGERS[ci][tier-1]):"";
            boolean sneak=plugin.getConfig().getBoolean(path+".sneak",tier%2==0);
            int cooldown=plugin.getConfig().getInt(path+".cooldown-seconds",60+tier*30);
            int duration=plugin.getConfig().getInt(path+".duration-seconds",8);
            int amplifier=plugin.getConfig().getInt(path+".amplifier",0);
            int radius=plugin.getConfig().getInt(path+".radius",6);
            out.add(new Ability(tier,slot,pc.getId()+"_step"+tier+"_skill"+(slot+1),name,desc,kind,effect,trigger,sneak,max,
                    unlock,upgradeBase,upgradeStep,cooldown,duration,amplifier,radius));
        }
        return out;
    }
    public static String tierName(AetherClassesPlugin plugin,int tier){
        List<String> names=plugin.getConfig().getStringList("mastery.steps.names");
        if(names.size()>=tier)return names.get(tier-1);
        return new String[]{"Начало","Закалка","Мастерство","Высшая школа","Наследие"}[tier-1];
    }
    public static int earnedRequirement(AetherClassesPlugin plugin,int tier){
        List<Integer> values=plugin.getConfig().getIntegerList("mastery.steps.earned-requirements");
        return values.size()>=tier?values.get(tier-1):new int[]{0,45,115,210,340}[tier-1];
    }
    public static int unlockFee(AetherClassesPlugin plugin,int tier){
        List<Integer> values=plugin.getConfig().getIntegerList("mastery.steps.unlock-costs");
        return values.size()>=tier?values.get(tier-1):new int[]{0,30,60,100,150}[tier-1];
    }
}