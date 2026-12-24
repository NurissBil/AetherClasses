package kz.aether.classes;

import kz.aether.classes.gui.ClassSelectGui;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.List;

public final class ClassCommand implements CommandExecutor, TabCompleter {
    private final AetherClassesPlugin plugin;
    private final ClassManager classes;
    public ClassCommand(AetherClassesPlugin plugin, ClassManager classes) { this.plugin=plugin; this.classes=classes; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length==0 || args[0].equalsIgnoreCase("choose")) {
            if (!(sender instanceof Player player)) { sender.sendMessage("Эта команда доступна игроку."); return true; }
            if (classes.hasClass(player)) { sender.sendMessage(ChatColor.YELLOW+"Класс уже выбран. Древо мастерства: /myclass"); return true; }
            ClassSelectGui.open(player); return true;
        }
        switch (args[0].toLowerCase()) {
            case "reload" -> {
                if (!sender.hasPermission("aether.class.admin")) { sender.sendMessage(ChatColor.RED+"Нет прав."); return true; }
                plugin.reloadSettings();
                sender.sendMessage(ChatColor.GREEN+"Настройки AetherClasses перезагружены.");
            }
            case "reset" -> {
                if (!sender.hasPermission("aether.class.admin")) { sender.sendMessage(ChatColor.RED+"Нет прав."); return true; }
                if (args.length<2) { sender.sendMessage(ChatColor.RED+"Использование: /class reset <игрок>"); return true; }
                Player target=Bukkit.getPlayerExact(args[1]);
                if (target!=null) {
                    if(target.getOpenInventory().getTopInventory().getHolder() instanceof MasteryGui.MenuHolder
                            || target.getOpenInventory().getTopInventory().getHolder() instanceof kz.aether.classes.gui.ClassSelectHolder) target.closeInventory();
                    classes.clearClass(target);
                    plugin.getMasteryManager().resetPlayer(target);
                    sender.sendMessage(ChatColor.GREEN+"Класс и весь прогресс "+target.getName()+" сброшены.");
                    target.sendMessage(ChatColor.YELLOW+"Администратор сбросил твой класс и весь прогресс. Чтобы выбрать класс снова, напиши /class choose.");
                } else {
                    var offline=Bukkit.getOfflinePlayer(args[1]);
                    if (!offline.hasPlayedBefore()) { sender.sendMessage(ChatColor.RED+"Игрок не найден."); return true; }
                    classes.clearClass(offline.getUniqueId());
                    plugin.getMasteryManager().resetPlayer(offline.getUniqueId());
                    sender.sendMessage(ChatColor.GREEN+"Класс и весь прогресс "+offline.getName()+" сброшены.");
                }
            }
            case "gui" -> {
                if (!sender.hasPermission("aether.class.admin")) { sender.sendMessage(ChatColor.RED+"Нет прав."); return true; }
                if (args.length<2) { sender.sendMessage(ChatColor.RED+"Использование: /class gui <игрок>"); return true; }
                Player target=Bukkit.getPlayerExact(args[1]);
                if (target==null) { sender.sendMessage(ChatColor.RED+"Игрок не найден или не в сети."); return true; }
                ClassSelectGui.open(target); sender.sendMessage(ChatColor.GREEN+"Меню открыто игроку "+target.getName()+".");
            }
            default -> sender.sendMessage(ChatColor.YELLOW+"/class choose, /myclass, /class reset <игрок>, /class reload");
        }
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> values=new ArrayList<>();
        if(args.length==1) values.addAll(List.of("choose","gui","reset","reload"));
        if(args.length==2 && (args[0].equalsIgnoreCase("gui")||args[0].equalsIgnoreCase("reset")))
            Bukkit.getOnlinePlayers().forEach(p->values.add(p.getName()));
        String prefix=args[args.length-1].toLowerCase();
        return values.stream().filter(v->v.toLowerCase().startsWith(prefix)).toList();
    }
}