package org.jerrymain.skyBlock.gui;

import org.jerrymain.skyBlock.SkyBlock;
import org.jerrymain.skyBlock.quest.Quest;
import org.jerrymain.skyBlock.quest.QuestManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;

public class ChallengeGuiListener implements Listener {

    private final SkyBlock plugin;

    public ChallengeGuiListener(SkyBlock plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();

        // ── 主菜单点击 ─────────────────────────────────────────────────────────
        if (title.equals(ChallengeMainGui.TITLE)) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null) return;

            Quest.Category cat = ChallengeMainGui.getCategoryAtSlot(event.getRawSlot());
            if (cat != null) {
                ChallengeCategoryGui.open(player, plugin, cat);
            }
            return;
        }

        // ── 分类页点击 ─────────────────────────────────────────────────────────
        for (Quest.Category cat : Quest.Category.values()) {
            if (!title.equals(ChallengeCategoryGui.title(cat))) continue;
            event.setCancelled(true);
            if (event.getCurrentItem() == null) return;

            int slot = event.getRawSlot();

            // 返回按钮
            if (slot == ChallengeCategoryGui.getBackSlot()) {
                ChallengeMainGui.open(player, plugin);
                return;
            }

            // 任务图标区域（slot 0~15）
            if (slot >= ChallengeCategoryGui.getMaxQuests()) return;

            QuestManager qm = plugin.getQuestManager();
            List<Quest> quests = qm.getQuestsByCategory(cat);
            if (slot >= quests.size()) return;

            Quest quest = quests.get(slot);
            boolean claimed   = qm.isClaimed(player.getUniqueId(), quest.getId());
            boolean completed = qm.isCompleted(player.getUniqueId(), quest.getId());

            if (claimed) {
                player.sendMessage("§7你已经领取过 §f" + quest.getDisplayName() + " §7的奖励了。");
                return;
            }

            if (completed) {
                // 待领奖 → 领奖
                boolean success = qm.claimReward(player, quest.getId());
                if (success) {
                    player.sendMessage("§a§l奖励已领取！§r §e" + quest.getDisplayName());
                    if (quest.getRewardExp() > 0)
                        player.sendMessage("  §7获得经验值 §f+" + quest.getRewardExp());
                    for (var item : quest.getRewardItems()) {
                        String n = item.getType().name().replace("_", " ").toLowerCase();
                        n = Character.toUpperCase(n.charAt(0)) + n.substring(1);
                        player.sendMessage("  §7获得 §f" + n + " x" + item.getAmount());
                    }
                    // 刷新格子
                    ChallengeCategoryGui.refreshSlot(event.getInventory(), slot, quest, player, qm);
                }
                return;
            }

            // 未完成 → 尝试结算
            if (quest.getType() == Quest.Type.KILL_MOB) {
                // 击杀类由监听器自动累加，GUI 仅提示进度
                int cur = qm.getProgress(player.getUniqueId(), quest.getId());
                player.sendMessage("§7击杀进度：§f" + cur + "§7/§f" + quest.getTarget()
                        + " §7（继续击杀 §f" + quest.getTargetMaterial() + " §7即可完成）");
            } else {
                // SUBMIT_ITEM / FISH：检查背包并消耗物品
                boolean ok = qm.evaluate(player, quest.getId());
                if (ok) {
                    player.sendMessage("§a提交成功！§e" + quest.getDisplayName() + " §a挑战完成！");
                    player.sendMessage("§7点击任务图标领取奖励。");
                    ChallengeCategoryGui.refreshSlot(event.getInventory(), slot, quest, player, qm);
                } else {
                    player.sendMessage("§c背包中物品不足，无法提交！");
                }
            }
            return;
        }
    }
}