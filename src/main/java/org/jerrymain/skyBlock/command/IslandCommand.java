package org.jerrymain.skyBlock.command;

import org.jerrymain.skyBlock.SkyBlock;
import org.jerrymain.skyBlock.island.Island;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class IslandCommand implements CommandExecutor, TabCompleter {

    private final SkyBlock plugin;

    /** 正在等待二次确认删除的玩家 UUID */
    private final Set<UUID> pendingDelete = new HashSet<>();

    public IslandCommand(SkyBlock plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c该指令只能由玩家使用。");
            return true;
        }

        // /is 无参数：有岛则传送，无岛则创建
        if (args.length == 0) {
            if (plugin.getIslandManager().hasIsland(player.getUniqueId())) {
                handleGo(player);
            } else {
                handleCreate(player);
            }
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "delete" -> handleDelete(player);
            case "help"   -> sendHelp(player);
            default       -> player.sendMessage("§c未知子命令，输入 §f/is help §c查看帮助。");
        }
        return true;
    }

    private void handleCreate(Player player) {
        var manager = plugin.getIslandManager();
        player.sendMessage("§a正在生成你的空岛，请稍候……");
        // SchemParser.paste 必须在主线程执行（操作世界方块）
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Island island = manager.createIsland(player.getUniqueId());
            if (island == null) { player.sendMessage("§c创建岛屿失败，请联系管理员。"); return; }
            var loc = island.getSpawnLocation();
            if (loc != null) player.teleport(loc);
            player.sendMessage("§a你的空岛已创建完成！祝你生存愉快 §e:)");
        });
    }

    private void handleGo(Player player) {
        Island island = plugin.getIslandManager().getIsland(player.getUniqueId());
        if (island == null) { player.sendMessage("§c你还没有空岛，输入 §f/is §c自动创建一座。"); return; }
        var loc = island.getSpawnLocation();
        if (loc == null) { player.sendMessage("§c无法找到你的岛屿位置，世界可能未加载。"); return; }
        player.teleport(loc);
        player.sendMessage("§a已传送到你的空岛！");
    }

    private void handleDelete(Player player) {
        UUID uuid = player.getUniqueId();
        var manager = plugin.getIslandManager();

        if (!manager.hasIsland(uuid)) {
            player.sendMessage("§c你还没有空岛，无需删除。");
            return;
        }

        // 二次确认：第一次提示，第二次执行
        if (!pendingDelete.contains(uuid)) {
            pendingDelete.add(uuid);
            player.sendMessage("§c§l警告：§r§c 此操作将永久删除你的空岛，无法恢复！");
            player.sendMessage("§c再次输入 §f/is delete §c确认删除。");
            // 30 秒后自动取消确认状态
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (pendingDelete.remove(uuid)) {
                    player.sendMessage("§7删除确认已超时，操作已取消。");
                }
            }, 600L); // 600 ticks = 30 秒
            return;
        }

        // 已在待确认状态，执行删除
        pendingDelete.remove(uuid);
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            manager.deleteIsland(uuid);
            player.sendMessage("§a你的空岛已删除。输入 §f/is §a可重新创建。");
        });
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6§l===== 空岛指令帮助 =====");
        player.sendMessage("§f/is         §7- 有岛则传送，无岛则创建");
        player.sendMessage("§f/is delete  §7- 删除你的空岛（需二次确认）");
        player.sendMessage("§f/is help    §7- 显示此帮助");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("delete", "help").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        return List.of();
    }
}