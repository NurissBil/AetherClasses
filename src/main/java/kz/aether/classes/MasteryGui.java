package kz.aether.classes;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.ArrayList;
import java.util.List;

public final class MasteryGui {
    private static final String TITLE=ChatColor.DARK_AQUA+"✦ "+ChatColor.AQUA+"ДРЕВО МАСТЕРСТВА"+ChatColor.DARK_AQUA+" ✦";
    private static final int[] STEP_SLOTS={20,22,24,30,32};
    private static final int[] ABILITY_SLOTS={20,22,24};
    private MasteryGui(){}

    public static void open(Player player,ClassManager classes,MasteryManager mastery){openHome(player,classes,mastery);}
    private static void openHome(Player player,ClassManager classes,MasteryManager mastery){
        PlayerClass pc=classes.getClass(player);if(pc==null)return;
        MenuHolder holder=new MenuHolder(0);Inventory inv=Bukkit.createInventory(holder,54,TITLE);holder.inventory=inv;paint(inv,mastery);
        inv.setItem(4,item(pc.getIcon(),ChatColor.AQUA+"ТВОЙ ПУТЬ",
                List.of(ChatColor.WHITE+ChatColor.stripColor(pc.getDisplayName()),ChatColor.GRAY+"Очки мастерства: "+mastery.getBalance(player),
                        ChatColor.DARK_GRAY+"Заработано всего: "+mastery.getEarned(player))));
        for(int tier=1;tier<=5;tier++){
            boolean unlocked=mastery.isTierUnlocked(player,tier);
            boolean available=mastery.getEarned(player)>=SkillCatalog.earnedRequirement(mastery.plugin(),tier);
            List<String> lore=new ArrayList<>();
            lore.add(unlocked?ChatColor.GREEN+"Открыта":available?ChatColor.YELLOW+"Можно открыть":"§8Закрыта");
            lore.add("");
            lore.add(ChatColor.GRAY+"Способности: 2 пассивные, 1 активная");
            lore.add(ChatColor.GRAY+"Нужно заработать всего: "+SkillCatalog.earnedRequirement(mastery.plugin(),tier));
            if(tier>1)lore.add(ChatColor.GRAY+"Цена открытия: "+SkillCatalog.unlockFee(mastery.plugin(),tier)+" очков");
            if(!unlocked)lore.add(ChatColor.DARK_GRAY+"Нажми, чтобы посмотреть требования");
            int model=(pc.ordinal()+1)*100+tier;
            ItemStack stepIcon=item(Material.AMETHYST_SHARD,
                    (unlocked?ChatColor.GREEN+"◆ ":ChatColor.DARK_GRAY+"◇ ")+ChatColor.WHITE+"Ступень "+tier+" · "+SkillCatalog.tierName(mastery.plugin(),tier),lore);
            if(mastery.plugin().getConfig().getBoolean("ui.use-resource-pack",false)){
                ItemMeta meta=stepIcon.getItemMeta();
                if(meta!=null){meta.setItemModel(new NamespacedKey("aetherclasses","class_"+pc.ordinal()+"_step_"+tier));stepIcon.setItemMeta(meta);}
            }
            inv.setItem(STEP_SLOTS[tier-1],stepIcon);
        }
        inv.setItem(49,item(Material.EXPERIENCE_BOTTLE,ChatColor.GOLD+"Как получать мастерство",
                List.of(ChatColor.GRAY+"Воин: естественные мобы и игроки",
                        ChatColor.GRAY+"Охотник: точные попадания",
                        ChatColor.GRAY+"Алхимик: выпитые зелья",
                        ChatColor.GRAY+"Исследователь: новые чанки",
                        ChatColor.GRAY+"Кузнец: ремонт на наковальне",
                        ChatColor.DARK_GRAY+"Фермы ограничены лимитами и повторами.")));
        player.openInventory(inv);
    }
    private static void openStep(Player player,int tier,ClassManager classes,MasteryManager mastery){
        PlayerClass pc=classes.getClass(player);if(pc==null)return;
        MenuHolder holder=new MenuHolder(tier);Inventory inv=Bukkit.createInventory(holder,54,TITLE);holder.inventory=inv;paint(inv,mastery);
        boolean unlocked=mastery.isTierUnlocked(player,tier);
        inv.setItem(4,item(pc.getIcon(),ChatColor.AQUA+"СТУПЕНЬ "+tier+" · "+SkillCatalog.tierName(mastery.plugin(),tier).toUpperCase(),
                List.of(ChatColor.GRAY+"Очки: "+mastery.getBalance(player),
                        ChatColor.DARK_GRAY+"Всего заработано: "+mastery.getEarned(player),
                        ChatColor.GRAY+"Открой способности и улучшай их.")));
        List<SkillCatalog.Ability> abilities=SkillCatalog.forClass(mastery.plugin(),pc,tier);
        for(int i=0;i<abilities.size();i++){
            SkillCatalog.Ability ability=abilities.get(i);int level=mastery.getNodeLevel(player,ability.id());
            boolean active=ability.active();List<String> lore=new ArrayList<>();
            lore.add((active?ChatColor.LIGHT_PURPLE+"АКТИВНАЯ":ChatColor.AQUA+"ПАССИВНАЯ"));
            lore.add(ChatColor.GRAY+ability.description());
            if(active){
                lore.add(ChatColor.LIGHT_PURPLE+(ability.sneak()?"Shift + ПКМ":"ПКМ")+" с предметом: "+triggerName(ability.triggerItem()));
                lore.add(ChatColor.GRAY+"Базовая перезарядка: "+ability.cooldownSeconds()+" сек.");
            }
            lore.add("");
            if(!unlocked) lore.add(ChatColor.DARK_GRAY+"Сначала открой эту ступень.");
            else if(level==0){lore.add(ChatColor.YELLOW+"Не открыта");lore.add(ChatColor.GRAY+"Открыть: "+ability.unlockCost()+" очков");}
            else {
                lore.add(ChatColor.GREEN+"Уровень "+level+"/"+ability.maxLevel());
                if(level<ability.maxLevel())lore.add(ChatColor.GRAY+"Следующее улучшение: "+ability.upgradeCost(level)+" очков");
                else lore.add(ChatColor.GOLD+"Максимальный уровень");
                if(active){
                    lore.add(ChatColor.DARK_GRAY+"ЛКМ по значку — улучшить");
                } else lore.add(ChatColor.DARK_GRAY+"ЛКМ — улучшить");
            }
            Material icon=active?Material.ENDER_EYE:(i==0?pc.getIcon():Material.SHIELD);
            inv.setItem(ABILITY_SLOTS[i],item(icon,(level>0?ChatColor.GREEN:ChatColor.WHITE)+ability.name(),lore));
        }
        inv.setItem(45,item(Material.ARROW,ChatColor.YELLOW+"← Назад к ступеням",
                List.of(ChatColor.GRAY+"Вернуться в главное меню.")));
        if(!unlocked){
            boolean can=mastery.canUnlockTier(player,tier);
            inv.setItem(49,item(can?Material.LIME_DYE:Material.GRAY_DYE,
                    can?ChatColor.GREEN+"Открыть ступень":ChatColor.GRAY+"Ступень пока закрыта",
                    List.of(ChatColor.GRAY+"Нужно заработать: "+SkillCatalog.earnedRequirement(mastery.plugin(),tier),
                            ChatColor.GRAY+"Цена: "+SkillCatalog.unlockFee(mastery.plugin(),tier)+" очков",
                            ChatColor.GRAY+"У тебя заработано: "+mastery.getEarned(player),
                            ChatColor.GRAY+"Баланс: "+mastery.getBalance(player),
                            can?ChatColor.GREEN+"Нажми, чтобы открыть.":ChatColor.DARK_GRAY+"Продолжай выполнять дела класса.")));
        }else inv.setItem(49,item(Material.BOOK,ChatColor.GOLD+"Развитие ступени",
                List.of(ChatColor.GRAY+"Трать очки на способности.",
                        ChatColor.GRAY+"Пассивные навыки улучшаются до 5 раз.",
                        ChatColor.GRAY+"Активные — до 2 уровней.",
                        ChatColor.DARK_GRAY+"Цена растёт после каждой покупки.")));
        player.openInventory(inv);
    }
    public static void handleClick(Player player,MenuHolder holder,int slot,ClickType click,
                                   ClassManager classes,MasteryManager mastery){
        if(classes.getClass(player)==null){player.closeInventory();return;}
        if(holder.stage==0){
            for(int tier=1;tier<=5;tier++)if(slot==STEP_SLOTS[tier-1]){
                if(tier==1||mastery.isTierUnlocked(player,tier)){openStep(player,tier,classes,mastery);return;}
                openStep(player,tier,classes,mastery);
                return;
            }
            return;
        }
        if(slot==45){openHome(player,classes,mastery);return;}
        int tier=holder.stage;
        if(slot==49&&!mastery.isTierUnlocked(player,tier)){
            if(click!=ClickType.LEFT)return;
            if(mastery.unlockTier(player,tier))player.sendActionBar(ChatColor.GREEN+"Ступень открыта");
            openStep(player,tier,classes,mastery);return;
        }
        for(int i=0;i<ABILITY_SLOTS.length;i++)if(slot==ABILITY_SLOTS[i]){
            SkillCatalog.Ability ability=SkillCatalog.forClass(mastery.plugin(),classes.getClass(player),tier).get(i);
            if(!mastery.isTierUnlocked(player,tier))return;
            if(click!=ClickType.LEFT)return;
            if(mastery.buyNode(player,ability))player.sendActionBar(ChatColor.GREEN+"Навык улучшен");
            openStep(player,tier,classes,mastery);return;
        }
    }
    private static String triggerName(String material){
        return switch(material){
            case "IRON_SWORD" -> "железный меч"; case "SHIELD" -> "щит";
            case "IRON_AXE" -> "железный топор"; case "BLAZE_ROD" -> "стержень ифрита";
            case "NETHERITE_SWORD" -> "незеритовый меч"; case "BOW" -> "лук";
            case "SPYGLASS" -> "подзорная труба"; case "CROSSBOW" -> "арбалет";
            case "FEATHER" -> "перо"; case "COMPASS" -> "компас";
            case "POTION" -> "зелье"; case "GLASS_BOTTLE" -> "бутылочка";
            case "BLAZE_POWDER" -> "огненный порошок"; case "HONEY_BOTTLE" -> "бутылочка мёда";
            case "DRAGON_BREATH" -> "дыхание дракона"; case "ENDER_PEARL" -> "жемчуг Края";
            case "ELYTRA" -> "элитры"; case "ANVIL" -> "наковальня";
            case "IRON_INGOT" -> "железный слиток"; case "NETHERITE_UPGRADE_SMITHING_TEMPLATE" -> "шаблон кузнеца";
            case "FLINT_AND_STEEL" -> "огниво"; case "NETHERITE_INGOT" -> "незеритовый слиток";
            default -> material.replace('_',' ').toLowerCase();
        };
    }
    private static void paint(Inventory inv,MasteryManager mastery){
        for(int slot=0;slot<54;slot++){
            ItemStack tile=item(Material.BLACK_CONCRETE," ");
            if(mastery.plugin().getConfig().getBoolean("ui.use-resource-pack",false)){
                ItemMeta meta=tile.getItemMeta();
                if(meta!=null){meta.setItemModel(new NamespacedKey("aetherclasses","mastery_tile_"+slot));tile.setItemMeta(meta);}
            }
            inv.setItem(slot,tile);
        }
        for(int slot:new int[]{10,16,28,34})inv.setItem(slot,item(Material.AMETHYST_SHARD,ChatColor.LIGHT_PURPLE+"✧"));
    }
    private static ItemStack customItem(Material material,int model,String name,List<String> lore){
        ItemStack stack=item(material,name,lore);ItemMeta meta=stack.getItemMeta();if(meta!=null){meta.setItemModel(new NamespacedKey("aetherclasses","class_"+(model/100-1)+"_season_"+(model%100)));stack.setItemMeta(meta);}return stack;
    }
    private static ItemStack item(Material material,String name){return item(material,name,List.of());}
    private static ItemStack item(Material material,String name,List<String> lore){
        ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();
        if(meta!=null){meta.setDisplayName(name);meta.setLore(lore);stack.setItemMeta(meta);}return stack;
    }
    public static final class MenuHolder implements InventoryHolder{
        private final int stage;private Inventory inventory;
        public MenuHolder(int stage){this.stage=stage;}
        public int stage(){return stage;}
        @Override public Inventory getInventory(){return inventory;}
    }
}
