package kz.aether.classes;

import java.util.ArrayList;
import java.util.List;

public final class SkillCatalog {
    public enum Kind { POWER, UTILITY, ACTIVE }
    public record Ability(int tier, int slot, String id, String name, String description, Kind kind) {
        public boolean active() { return kind == Kind.ACTIVE; }
        public int maxLevel() { return active() ? 2 : 5; }
        public int unlockCost() { return active() ? 16 + (tier - 1) * 2 : (kind == Kind.POWER ? 6 : 7); }
        public int upgradeCost(int currentLevel) {
            return active() ? 12 + (tier - 1) * 2 : (kind == Kind.POWER ? 5 : 6) + Math.max(0, currentLevel - 1) * 2;
        }
    }
    private static final String[][] WARRIOR = {
        {"Тяжёлый удар","Стальная стойка","Боевой клич"},
        {"Берсерк","Крепкая броня","Перехват"},
        {"Ответный удар","Живучесть","Ударная волна"},
        {"Дуэлянт","Непоколебимый","Героический рывок"},
        {"Палач","Последний рубеж","Ярость героя"}
    };
    private static final String[][] HUNTER = {
        {"Меткий выстрел","Лёгкая тетива","Метка"},
        {"Соколиный глаз","Тихий шаг","Рывок охотника"},
        {"Охотничий инстинкт","Уклонение","Ловушка"},
        {"Смертельная точность","Запас стрел","Ночной прицел"},
        {"Мастер охоты","Ветер в спину","Знак добычи"}
    };
    private static final String[][] ALCHEMIST = {
        {"Долгое действие","Крепкий организм","Очищение"},
        {"Точная дозировка","Иммунитет","Эликсир бодрости"},
        {"Сильный состав","Бережный расход","Общее зелье"},
        {"Глубокая вытяжка","Чистая кровь","Туман алхимика"},
        {"Философский камень","Последний резерв","Эликсир жизни"}
    };
    private static final String[][] EXPLORER = {
        {"Лёгкая поступь","Мягкая посадка","Порыв ветра"},
        {"Проводник","Выносливость","Крылья странника"},
        {"Тихий след","Крепкие ноги","Чутьё пути"},
        {"Следопыт","Ночной взгляд","Рывок сквозь чащу"},
        {"Великий скиталец","Невесомость","Шаг за горизонт"}
    };
    private static final String[][] BLACKSMITH = {
        {"Точная ковка","Крепкий сплав","Закалка"},
        {"Экономный ремонт","Надёжная броня","Перековка"},
        {"Мастер наковальни","Прочный инструмент","Полевой ремонт"},
        {"Рунная сталь","Экономия материала","Очищение"},
        {"Легендарная ковка","Вечное лезвие","Второе рождение"}
    };
    private SkillCatalog() {}
    public static List<Ability> forClass(PlayerClass pc, int tier) {
        String[][] names = switch (pc) {
            case WARRIOR -> WARRIOR; case HUNTER -> HUNTER; case ALCHEMIST -> ALCHEMIST;
            case EXPLORER -> EXPLORER; case BLACKSMITH -> BLACKSMITH;
        };
        String[][] descriptions = descriptions(pc);
        List<Ability> result = new ArrayList<>();
        for (int slot = 0; slot < 3; slot++) {
            Kind kind = slot == 0 ? Kind.POWER : slot == 1 ? Kind.UTILITY : Kind.ACTIVE;
            result.add(new Ability(tier, slot, pc.getId() + ".step" + tier + ".skill" + (slot + 1),
                    names[tier - 1][slot], descriptions[tier - 1][slot], kind));
        }
        return result;
    }
    public static String tierName(int tier) {
        return switch (tier) { case 1 -> "Начало"; case 2 -> "Закалка"; case 3 -> "Мастерство"; case 4 -> "Высшая школа"; default -> "Наследие"; };
    }
    public static int earnedRequirement(int tier) { return new int[]{0, 0, 45, 115, 210, 340}[tier]; }
    public static int unlockFee(int tier) { return new int[]{0, 0, 30, 60, 100, 150}[tier]; }
    private static String[][] descriptions(PlayerClass pc) {
        String[][] out = new String[5][3];
        for (int tier = 0; tier < 5; tier++) {
            out[tier][0] = switch (pc) {
                case WARRIOR -> "Небольшое усиление урона ближнего боя.";
                case HUNTER -> "Небольшое усиление урона из лука и арбалета.";
                case ALCHEMIST -> "Немного увеличивает длительность выпитых зелий.";
                case EXPLORER -> "Немного повышает скорость передвижения.";
                case BLACKSMITH -> "Снижает цену ремонта на наковальне.";
            };
            out[tier][1] = switch (pc) {
                case WARRIOR -> "Чуть уменьшает входящий урон.";
                case HUNTER -> "Ещё немного усиливает точность и урон стрел.";
                case ALCHEMIST -> "Сокращает длительность негативных эффектов.";
                case EXPLORER -> "Снижает урон от падения.";
                case BLACKSMITH -> "Даёт шанс сохранить прочность предмета.";
            };
            out[tier][2] = switch (pc) {
                case WARRIOR -> "Активный боевой приём с перезарядкой.";
                case HUNTER -> "Активный приём следопыта с перезарядкой.";
                case ALCHEMIST -> "Активный эликсир с перезарядкой.";
                case EXPLORER -> "Активный приём странника с перезарядкой.";
                case BLACKSMITH -> "Активный приём кузнеца с перезарядкой.";
            };
        }
        return out;
    }
}