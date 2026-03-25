package org.jerrymain.skyBlock.gui;

import org.jerrymain.skyBlock.SkyBlock;
import org.jerrymain.skyBlock.quest.Quest;
import org.jerrymain.skyBlock.quest.QuestManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 分类页：3行（27格）
 * 第1~2行：任务图标（最多16个）
 * 第3行：返回按钮在最左，空余用玻璃填充
 */
public class ChallengeCategoryGui {

    public static String title(Quest.Category cat) {
        return "§6§l空岛挑战 §8- §f" + cat.getDisplayName();
    }

    private static final int BACK_SLOT  = 18;
    private static final int MAX_QUESTS = 16;

    public static void open(Player player, SkyBlock plugin, Quest.Category category) {
        Inventory inv = Bukkit.createInventory(null, 27, title(category));
        QuestManager qm = plugin.getQuestManager();

        // 背景玻璃
        ItemStack glass = ChallengeMainGui.makeItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 27; i++) inv.setItem(i, glass);

        // 任务图标（前两行，slot 0-15）
        List<Quest> quests = qm.getQuestsByCategory(category);
        for (int i = 0; i < quests.size() && i < MAX_QUESTS; i++) {
            inv.setItem(i, makeQuestIcon(quests.get(i), player, qm));
        }

        // 返回按钮
        inv.setItem(BACK_SLOT, ChallengeMainGui.makeItem(
                Material.ARROW, "§f◀ 返回主菜单", List.of("§7点击返回")));

        player.openInventory(inv);
    }

    /** 刷新某个格子（提交或领奖后调用） */
    public static void refreshSlot(Inventory inv, int slot, Quest quest, Player player, QuestManager qm) {
        inv.setItem(slot, makeQuestIcon(quest, player, qm));
    }

    private static ItemStack makeQuestIcon(Quest quest, Player player, QuestManager qm) {
        UUID uuid = player.getUniqueId();
        boolean claimed   = qm.isClaimed(uuid, quest.getId());
        boolean completed = qm.isCompleted(uuid, quest.getId());
        int progress      = qm.getProgress(uuid, quest.getId());
        int target        = quest.getTarget();

        // 图标材质
        Material icon;
        if (claimed) {
            icon = Material.LIME_DYE;
        } else if (completed) {
            icon = Material.YELLOW_DYE;
        } else if (quest.getTargetMaterial() != null) {
            try { icon = Material.valueOf(quest.getTargetMaterial()); }
            catch (Exception e) { icon = Material.PAPER; }
        } else {
            icon = Material.PAPER;
        }

        String titleColor = claimed ? "§a" : completed ? "§e" : "§f";

        List<String> lore = new ArrayList<>();
        lore.add("§7" + quest.getDescription());
        lore.add("");

        // 提交物品类型显示需要什么
        if (quest.getType() == Quest.Type.SUBMIT_ITEM && quest.getTargetMaterial() != null) {
            lore.add("§7需要提交：§f" + formatMat(quest.getTargetMaterial()) + " §8x" + target);
        }

        // 进度条
        lore.add("§7进度：" + buildBar(progress, target, 12) + " §f" + progress + "§7/§f" + target);
        lore.add("");

        // 奖励预览
        lore.add("§6奖励：");
        if (quest.getRewardExp() > 0)
            lore.add("  §7经验值 §f+" + quest.getRewardExp());
        for (ItemStack item : quest.getRewardItems())
            lore.add("  §7" + formatMat(item.getType().name()) + " §fx" + item.getAmount());
        lore.add("");

        // 操作提示
        if (claimed) {
            lore.add("§a✔ 已领取奖励");
        } else if (completed) {
            lore.add("§e§l★ 点击领取奖励！");
        } else if (quest.getType() == Quest.Type.SUBMIT_ITEM) {
            int has    = countItem(player, quest.getTargetMaterial());
            int needed = target - progress;
            if (has >= needed) {
                lore.add("§a§l▶ 背包充足，点击提交！");
                lore.add("§7（背包中有 " + has + " 个）");
            } else {
                lore.add("§c✘ 背包物品不足");
                lore.add("§7还需 §f" + needed + " §7个，背包有 §f" + has + " §7个");
            }
        } else {
            lore.add("§7在世界中完成操作即可自动计入");
        }

        ItemStack item = ChallengeMainGui.makeItem(icon, titleColor + "§l" + quest.getDisplayName(), lore);

        // 待领奖光效
        if (completed && !claimed) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private static int countItem(Player player, String materialName) {
        if (materialName == null) return 0;
        try {
            Material mat = Material.valueOf(materialName);
            int count = 0;
            for (ItemStack i : player.getInventory().getContents())
                if (i != null && i.getType() == mat) count += i.getAmount();
            return count;
        } catch (Exception e) { return 0; }
    }

    private static String buildBar(int current, int target, int length) {
        int filled = target == 0 ? length : (int) ((double) current / target * length);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) sb.append(i < filled ? "§a|" : "§7|");
        return sb.toString();
    }

    private static String formatMat(String name) {
        String s = name.replace("_", " ").toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static int getBackSlot() { return BACK_SLOT; }
    public static int getMaxQuests() { return MAX_QUESTS; }
}
