package org.jerrymain.skyBlock.quest;

import org.jerrymain.skyBlock.SkyBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class QuestListener implements Listener {

    private final QuestManager questManager;

    public QuestListener(SkyBlock plugin, QuestManager questManager) {
        this.questManager = questManager;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity().getKiller() instanceof Player player)) return;
        String entityType = event.getEntity().getType().name();
        for (var quest : questManager.getQuests().values()) {
            if (quest.getType() != Quest.Type.KILL_MOB) continue;
            if (questManager.isCompleted(player.getUniqueId(), quest.getId())) continue;
            if (quest.getTargetMaterial() == null || quest.getTargetMaterial().equalsIgnoreCase(entityType))
                questManager.increment(player, quest.getId(), 1);
        }
    }
}