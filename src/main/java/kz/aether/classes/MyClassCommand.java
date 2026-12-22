package kz.aether.classes;
import kz.aether.classes.gui.ClassSelectGui;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
/** /myclass opens the themed mastery screen. */
public final class MyClassCommand implements CommandExecutor {
 private final ClassManager manager; private final MasteryManager mastery;
 public MyClassCommand(ClassManager manager,MasteryManager mastery){this.manager=manager;this.mastery=mastery;}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[]args){
  if(!(sender instanceof Player p)){sender.sendMessage(ChatColor.RED+"Эта команда только для игроков.");return true;}
  if(manager.getClass(p)==null){p.sendMessage(ChatColor.YELLOW+"У тебя ещё нет класса.");ClassSelectGui.open(p);return true;}
  MasteryGui.open(p,manager,mastery);return true;
 }
}
