package org.jerrymain.skyBlock.quest;

import org.jerrymain.skyBlock.SkyBlock;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.*;

public class QuestManager {

    private final SkyBlock plugin;
    private final Map<String, Quest> quests = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Integer>> playerProgress = new HashMap<>();
    private final Map<UUID, Set<String>> claimedRewards = new HashMap<>();

    public QuestManager(SkyBlock plugin) {
        this.plugin = plugin;
        loadQuestsFromConfig();
    }

    private void loadQuestsFromConfig() {
        File questFile = new File(plugin.getDataFolder(), "quests.yml");
        if (!questFile.exists()) plugin.saveResource("quests.yml", false);

        var config = YamlConfiguration.loadConfiguration(questFile);
        var section = config.getConfigurationSection("quests");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            String name    = section.getString(id + ".name", id);
            String desc    = section.getString(id + ".description", "");
            String typeStr = section.getString(id + ".type", "SUBMIT_ITEM");
            String catStr  = section.getString(id + ".category", "LOGGING");
            int    target  = section.getInt(id + ".target", 1);
            String mat     = section.getString(id + ".material", null);
            int    exp     = section.getInt(id + ".reward.exp", 0);

            List<ItemStack> rewardItems = new ArrayList<>();
            var rewardList = section.getMapList(id + ".reward.items");
            for (var entry : rewardList) {
                try {
                    String matName = (String) entry.get("material");
                    int amount = entry.containsKey("amount") ? (int) entry.get("amount") : 1;
                    rewardItems.add(new ItemStack(Material.valueOf(matName.toUpperCase()), amount));
                } catch (Exception e) {
                    plugin.getLogger().warning("任务 " + id + " 奖励物品解析失败: " + e.getMessage());
                }
            }

            try {
                Quest.Type     type     = Quest.Type.valueOf(typeStr.toUpperCase());
                Quest.Category category = Quest.Category.valueOf(catStr.toUpperCase());
                quests.put(id, new Quest(id, name, desc, type, category, target, mat, exp, rewardItems));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("任务配置错误，跳过: " + id + " (" + e.getMessage() + ")");
            }
        }
        plugin.getLogger().info("已加载 " + quests.size() + " 个挑战任务");
    }

    public void loadPlayer(UUID uuid) {
        playerProgress.put(uuid, plugin.getDatabaseManager().loadQuestProgress(uuid));
        claimedRewards.put(uuid, plugin.getDatabaseManager().loadClaimedRewards(uuid));
    }

    public void unloadPlayer(UUID uuid) {
        playerProgress.remove(uuid);
        claimedRewards.remove(uuid);
    }

    /** 手动增加进度（用于监听事件） */
    public void increment(Player player, String questId, int amount) {
        Quest quest = quests.get(questId);
        if (quest == null) return;
        UUID uuid = player.getUniqueId();
        var progress = playerProgress.computeIfAbsent(uuid, k -> new HashMap<>());
        int current = progress.getOrDefault(questId, 0);
        if (current >= quest.getTarget()) return;
        int updated = Math.min(current + amount, quest.getTarget());
        progress.put(questId, updated);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin,
                () -> plugin.getDatabaseManager().saveQuestProgress(uuid, questId, updated));
        if (updated >= quest.getTarget()) {
            player.sendMessage("§6§l挑战完成！§r §e" + quest.getDisplayName());
            player.sendMessage("§7输入 §f/challenge §7打开挑战面板领取奖励！");
        }
    }

    /**
     * 通用手动结算入口：玩家在 GUI 点击任务图标时调用。
     * <p>
     * - SUBMIT_ITEM / FISH：检查背包是否有足够物品，足够则消耗并完成。
     * - KILL_MOB          ：由监听器被动累加，此处不支持手动结算，返回 false。
     * </p>
     *
     * @return true 表示本次结算成功完成了任务；false 表示条件不满足或类型不支持
     */
    public boolean evaluate(Player player, String questId) {
        Quest quest = quests.get(questId);
        if (quest == null) return false;
        UUID uuid = player.getUniqueId();
        if (isClaimed(uuid, questId)) return false;

        int current = getProgress(uuid, questId);
        if (current >= quest.getTarget()) return true; // 已完成，等待领奖

        switch (quest.getType()) {
            case SUBMIT_ITEM, FISH -> {
                if (quest.getTargetMaterial() == null) return false;
                Material mat;
                try {
                    mat = Material.valueOf(quest.getTargetMaterial().toUpperCase());
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("任务 " + questId + " 的 material 配置无效: " + quest.getTargetMaterial());
                    return false;
                }
                int needed = quest.getTarget() - current;
                int has = countItem(player, mat);
                if (has < needed) return false;
                removeItem(player, mat, needed);
                int updated = quest.getTarget();
                playerProgress.computeIfAbsent(uuid, k -> new HashMap<>()).put(questId, updated);
                plugin.getServer().getScheduler().runTaskAsynchronously(plugin,
                        () -> plugin.getDatabaseManager().saveQuestProgress(uuid, questId, updated));
                return true;
            }
            default -> {
                // KILL_MOB 由监听器处理，不支持手动结算
                return false;
            }
        }
    }

    /** 领取奖励 */
    public boolean claimReward(Player player, String questId) {
        Quest quest = quests.get(questId);
        if (quest == null) return false;
        UUID uuid = player.getUniqueId();
        if (!isCompleted(uuid, questId) || isClaimed(uuid, questId)) return false;

        if (quest.getRewardExp() > 0) player.giveExp(quest.getRewardExp());
        for (ItemStack item : quest.getRewardItems()) {
            player.getInventory().addItem(item).values()
                    .forEach(drop -> player.getWorld().dropItemNaturally(player.getLocation(), drop));
        }
        claimedRewards.computeIfAbsent(uuid, k -> new HashSet<>()).add(questId);
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin,
                () -> plugin.getDatabaseManager().saveClaimedReward(uuid, questId));
        return true;
    }

    // ── 查询工具 ──────────────────────────────────────────────────────────────

    public int getProgress(UUID uuid, String questId) {
        return playerProgress.getOrDefault(uuid, Map.of()).getOrDefault(questId, 0);
    }

    public boolean isCompleted(UUID uuid, String questId) {
        Quest quest = quests.get(questId);
        return quest != null && getProgress(uuid, questId) >= quest.getTarget();
    }

    public boolean isClaimed(UUID uuid, String questId) {
        return claimedRewards.getOrDefault(uuid, Set.of()).contains(questId);
    }

    public Map<String, Quest> getQuests() { return quests; }

    public List<Quest> getQuestsByCategory(Quest.Category category) {
        return quests.values().stream()
                .filter(q -> q.getCategory() == category)
                .toList();
    }

    // ── 物品工具 ──────────────────────────────────────────────────────────────

    private int countItem(Player player, Material mat) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == mat) count += item.getAmount();
        }
        return count;
    }

    private void removeItem(Player player, Material mat, int amount) {
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() != mat) continue;
            if (item.getAmount() <= remaining) {
                remaining -= item.getAmount();
                contents[i] = null;
            } else {
                item.setAmount(item.getAmount() - remaining);
                remaining = 0;
            }
        }
        player.getInventory().setContents(contents);
    }
}