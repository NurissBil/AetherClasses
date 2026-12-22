package kz.aether.classes;
import kz.aether.classes.gui.ClassSelectGui;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
/** /myclass показывает класс и сезон; /myclass progress показывает подробности. */
public final class MyClassCommand implements CommandExecutor {
 private final ClassManager manager; private final MasteryManager mastery;
 public MyClassCommand(ClassManager manager,MasteryManager mastery){this.manager=manager;this.mastery=mastery;}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[]args){if(!(sender instanceof Player p)){sender.sendMessage(ChatColor.RED+"Эта команда только для игроков.");return true;}PlayerClass pc=manager.getClass(p);if(pc==null){p.sendMessage(ChatColor.YELLOW+"У тебя ещё нет класса.");ClassSelectGui.open(p);return true;}int season=mastery.getSeason(p),level=mastery.getLevel(p);p.sendMessage(ChatColor.GOLD+"Класс: "+pc.getDisplayName()+" §8| §6Сезон "+season+" §7уровень "+level+"/10");for(String line:pc.getLore())p.sendMessage(line);p.sendMessage(ChatColor.AQUA+"Мастерство: "+mastery.getPoints(p)+" очков §7(до следующего уровня: "+mastery.pointsToNextLevel(p)+")");p.sendMessage(ChatColor.GRAY+"Мастерство растёт за действия твоей специализации. /myclass progress — прогресс.");if(args.length>0&&args[0].equalsIgnoreCase("progress"))p.sendMessage(ChatColor.YELLOW+"Пороги сезонов: 0 / 100 / 300 / 600 / 1000 очков. С каждым сезоном пассивный бонус усиливается.");return true;}
}