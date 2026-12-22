package kz.aether.classes;

import kz.aether.classes.gui.ClassSelectGui;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Команда /class — админ может пересадить меню выбора или сбросить
 * класс игрока (например, если выбрал не то, или при ребаланcе).
 */
public final class ClassCommand implements CommandExecutor, TabCompleter {

    private final ClassManager manager;

    public ClassCommand(ClassManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "/class gui [игрок]" + ChatColor.GRAY + " — открыть меню выбора");
            sender.sendMessage(ChatColor.YELLOW + "/class reset <игрок>" + ChatColor.GRAY + " — сбросить класс игрока");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "gui" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : asPlayer(sender);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Игрок не найден или не указан.");
                    return true;
                }
                ClassSelectGui.open(target);
                sender.sendMessage(ChatColor.GREEN + "Меню выбора открыто игроку " + target.getName());
            }
            case "reset" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Использование: /class reset <игрок>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(ChatColor.RED + "Игрок не найден или не в сети.");
                    return true;
                }
                manager.clearClass(target);
                sender.sendMessage(ChatColor.GREEN + "Класс игрока " + target.getName() + " сброшен.");
                target.sendMessage(ChatColor.YELLOW + "Твой класс сбросили. Используй /class gui, чтобы выбрать заново.");
            }
            default -> sender.sendMessage(ChatColor.RED + "Неизвестная подкоманда. /class gui | reset");
        }
        return true;
    }

    private Player asPlayer(CommandSender sender) {
        return sender instanceof Player player ? player : null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("gui", "reset"));
        } else if (args.length == 2) {
            options.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()));
        }
        String current = args.length == 0 ? "" : args[args.length - 1].toLowerCase();
        return options.stream().filter(o -> o.toLowerCase().startsWith(current)).collect(Collectors.toList());
    }
}
