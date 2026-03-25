package org.jerrymain.skyBlock;

import org.jerrymain.skyBlock.command.ChallengeCommand;
import org.jerrymain.skyBlock.command.IslandCommand;
import org.jerrymain.skyBlock.database.DatabaseManager;
import org.jerrymain.skyBlock.gui.ChallengeGuiListener;
import org.jerrymain.skyBlock.island.IslandManager;
import org.jerrymain.skyBlock.listener.PlayerJoinListener;
import org.jerrymain.skyBlock.quest.QuestListener;
import org.jerrymain.skyBlock.quest.QuestManager;
import org.jerrymain.skyBlock.world.VoidWorldGenerator;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.plugin.java.JavaPlugin;

public class SkyBlock extends JavaPlugin {

    private static SkyBlock instance;
    public static SkyBlock getInstance() { return instance; }

    private DatabaseManager databaseManager;
    private IslandManager   islandManager;
    private QuestManager    questManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        World skyBlockWorld = loadSkyBlockWorld();
        if (skyBlockWorld == null) {
            getLogger().severe("无法创建或加载 SkyBlock 世界，插件已禁用！");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        getLogger().info("空岛世界已加载：" + skyBlockWorld.getName());

        databaseManager = new DatabaseManager(this);
        databaseManager.initialize();
        getLogger().info("数据库已初始化");

        islandManager = new IslandManager(this, skyBlockWorld);
        islandManager.loadIslandsFromDatabase();
        getLogger().info("已从数据库加载岛屿数据");

        questManager = new QuestManager(this);

        registerCommands();
        registerListeners();

        getLogger().info("SkyBlock 已启动！");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) databaseManager.close();
        getLogger().info("SkyBlock 已关闭，数据库连接已释放。");
    }

    private World loadSkyBlockWorld() {
        String worldName = getConfig().getString("world.name", "SkyBlock");
        WorldCreator creator = new WorldCreator(worldName);
        creator.generator(new VoidWorldGenerator());
        creator.environment(World.Environment.NORMAL);
        creator.generateStructures(false);
        return creator.createWorld();
    }

    private void registerCommands() {
        IslandCommand islandCommand = new IslandCommand(this);
        var islandcmd = getCommand("island");
        if (islandcmd != null) { islandcmd.setExecutor(islandCommand); islandcmd.setTabCompleter(islandCommand); }
        else getLogger().warning("指令 'island' 未在 plugin.yml 中声明！");

        ChallengeCommand challengeCommand = new ChallengeCommand(this);
        var challengecmd = getCommand("challenge");
        if (challengecmd != null) { challengecmd.setExecutor(challengeCommand); challengecmd.setTabCompleter(challengeCommand); }
        else getLogger().warning("指令 'challenge' 未在 plugin.yml 中声明！");
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        Bukkit.getPluginManager().registerEvents(new QuestListener(this, questManager), this);
        Bukkit.getPluginManager().registerEvents(new ChallengeGuiListener(this), this);
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public IslandManager   getIslandManager()   { return islandManager; }
    public QuestManager    getQuestManager()    { return questManager; }
}
