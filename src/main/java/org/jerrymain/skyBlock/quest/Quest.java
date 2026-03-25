package org.jerrymain.skyBlock.quest;

import org.bukkit.inventory.ItemStack;
import java.util.ArrayList;
import java.util.List;

public class Quest {

    public enum Type { KILL_MOB, CRAFT_ITEM, FISH, SUBMIT_ITEM }

    public enum Category {
        LOGGING("伐木类",  "OAK_LOG"),
        BUILDING("建筑类", "BRICKS"),
        COMBAT("战斗类",   "IRON_SWORD"),
        FISHING("钓鱼类",  "FISHING_ROD"),
        FARMING("农业类",  "WHEAT");

        private final String displayName;
        private final String iconMaterial;

        Category(String displayName, String iconMaterial) {
            this.displayName  = displayName;
            this.iconMaterial = iconMaterial;
        }
        public String getDisplayName()  { return displayName; }
        public String getIconMaterial() { return iconMaterial; }
    }

    private final String   id;
    private final String   displayName;
    private final String   description;
    private final Type     type;
    private final Category category;
    private final int      target;
    private final String   targetMaterial;   // 提交/破坏/放置的材料
    private final int      rewardExp;
    private final List<ItemStack> rewardItems;

    public Quest(String id, String displayName, String description,
                 Type type, Category category, int target, String targetMaterial,
                 int rewardExp, List<ItemStack> rewardItems) {
        this.id             = id;
        this.displayName    = displayName;
        this.description    = description;
        this.type           = type;
        this.category       = category;
        this.target         = target;
        this.targetMaterial = targetMaterial;
        this.rewardExp      = rewardExp;
        this.rewardItems    = rewardItems != null ? rewardItems : new ArrayList<>();
    }

    public String   getId()             { return id; }
    public String   getDisplayName()    { return displayName; }
    public String   getDescription()    { return description; }
    public Type     getType()           { return type; }
    public Category getCategory()       { return category; }
    public int      getTarget()         { return target; }
    public String   getTargetMaterial() { return targetMaterial; }
    public int      getRewardExp()      { return rewardExp; }
    public List<ItemStack> getRewardItems() { return rewardItems; }
}