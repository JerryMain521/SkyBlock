package org.jerrymain.skyBlock.listener;

import org.jerrymain.skyBlock.SkyBlock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerJoinListener implements Listener {

    private final SkyBlock plugin;

    public PlayerJoinListener(SkyBlock plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        // 异步加载任务进度，避免数据库 I/O 阻塞主线程
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin,
                () -> plugin.getQuestManager().loadPlayer(player.getUniqueId()));

        if (!plugin.getIslandManager().hasIsland(player.getUniqueId())) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                player.sendMessage("§6§l欢迎来到空岛生存！");
                player.sendMessage("§e输入 §f/island create §e创建你的专属空岛开始冒险！");
            }, 20L);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getQuestManager().unloadPlayer(event.getPlayer().getUniqueId());
    }
}
