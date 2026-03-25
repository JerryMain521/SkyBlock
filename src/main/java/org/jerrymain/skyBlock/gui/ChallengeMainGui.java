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

/**
 * 主菜单：2行（18格），每个类别一个图标
 * 布局：
 * [ ] [伐木] [建筑] [战斗] [钓鱼] [农业] [ ] [ ] [ ]
 * [ ] [ ]    [ ]    [ ]    [ ]    [ ]    [ ] [ ] [ ]
 */
public class ChallengeMainGui {

    public static final String TITLE = "§6§l空岛挑战";

    private static final Quest.Category[] CATEGORIES = Quest.Category.values();
    // 每个分类图标放在第1行的 slot 1~5
    private static final int[] CATEGORY_SLOTS = {2, 3, 4, 5, 6};

    public static void open(Player player, SkyBlock plugin) {
        Inventory inv = Bukkit.createInventory(null, 18, TITLE);
        QuestManager qm = plugin.getQuestManager();

        // 填充背景玻璃
        ItemStack glass = makeItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 18; i++) inv.setItem(i, glass);

        // 放置各分类图标
        for (int i = 0; i < CATEGORIES.length && i < CATEGORY_SLOTS.length; i++) {
            Quest.Category cat = CATEGORIES[i];
            inv.setItem(CATEGORY_SLOTS[i], makeCategoryIcon(cat, player, qm));
        }

        player.openInventory(inv);
    }

    private static ItemStack makeCategoryIcon(Quest.Category cat, Player player, QuestManager qm) {
        Material mat;
        try {
            mat = Material.valueOf(cat.getIconMaterial());
        } catch (Exception e) {
            mat = Material.CHEST;
        }

        List<Quest> catQuests = qm.getQuestsByCategory(cat);
        long total    = catQuests.size();
        long claimed  = catQuests.stream().filter(q -> qm.isClaimed(player.getUniqueId(), q.getId())).count();
        long done     = catQuests.stream().filter(q -> qm.isCompleted(player.getUniqueId(), q.getId())
                                                       && !qm.isClaimed(player.getUniqueId(), q.getId())).count();

        List<String> lore = new ArrayList<>();
        lore.add("§7进度：§f" + claimed + "§7/§f" + total + " §7已完成");
        if (done > 0) lore.add("§e▶ 有 " + done + " 个挑战待领奖！");
        lore.add("");
        lore.add("§7点击进入");

        ItemStack item = makeItem(mat, (done > 0 ? "§e" : "§f") + "§l" + cat.getDisplayName(), lore);

        // 有待领奖时添加附魔光效
        if (done > 0) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    public static ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(name);
        if (lore != null) meta.setLore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);
        item.setItemMeta(meta);
        return item;
    }

    public static Quest.Category getCategoryAtSlot(int slot) {
        for (int i = 0; i < CATEGORY_SLOTS.length; i++) {
            if (CATEGORY_SLOTS[i] == slot && i < CATEGORIES.length) return CATEGORIES[i];
        }
        return null;
    }
}
