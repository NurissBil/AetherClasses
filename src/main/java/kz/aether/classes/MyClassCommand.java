package kz.aether.classes;

import kz.aether.classes.gui.ClassSelectGui;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /myclass — игрок смотрит свою текущую специализацию и её бонус.
 */
public final class MyClassCommand implements CommandExecutor {

    private final ClassManager manager;

    public MyClassCommand(ClassManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Эта команда только для игроков.");
            return true;
        }

        PlayerClass pc = manager.getClass(player);
        if (pc == null) {
            player.sendMessage(ChatColor.YELLOW + "У тебя ещё нет класса.");
            ClassSelectGui.open(player);
            return true;
        }

        player.sendMessage(ChatColor.GOLD + "Твоя специализация: " + pc.getDisplayName());
        for (String line : pc.getLore()) {
            player.sendMessage(line);
        }
        return true;
    }
}
