package org.jerrymain.skyBlock.command;

import org.jerrymain.skyBlock.SkyBlock;
import org.jerrymain.skyBlock.gui.ChallengeMainGui;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public class ChallengeCommand implements CommandExecutor, TabCompleter {

    private final SkyBlock plugin;

    public ChallengeCommand(SkyBlock plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c该指令只能由玩家使用。");
            return true;
        }
        ChallengeMainGui.open(player, plugin);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
