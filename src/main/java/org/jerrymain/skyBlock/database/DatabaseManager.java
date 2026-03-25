package org.jerrymain.skyBlock.database;

import org.jerrymain.skyBlock.SkyBlock;
import org.jerrymain.skyBlock.island.Island;

import java.io.File;
import java.sql.*;
import java.util.*;

public class DatabaseManager {

    private final SkyBlock plugin;
    private Connection connection;

    public DatabaseManager(SkyBlock plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            File dbFile = new File(plugin.getDataFolder(), "data.db");
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL");
            }
            createTables();
            createQuestTable();
            createClaimedRewardsTable();
            plugin.getLogger().info("SQLite 数据库连接成功：" + dbFile.getPath());
        } catch (Exception e) {
            plugin.getLogger().severe("数据库初始化失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createTables() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS islands (
                    owner_uuid  TEXT    NOT NULL PRIMARY KEY,
                    world_name  TEXT    NOT NULL,
                    center_x    INTEGER NOT NULL,
                    center_y    INTEGER NOT NULL,
                    center_z    INTEGER NOT NULL,
                    created_at  INTEGER NOT NULL
                )""");
        }
    }

    // ── 岛屿 ─────────────────────────────────────────────────────────────────

    public synchronized void saveIsland(Island island) {
        String sql = "INSERT OR REPLACE INTO islands (owner_uuid,world_name,center_x,center_y,center_z,created_at) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, island.getOwnerUUID().toString());
            ps.setString(2, island.getWorldName());
            ps.setInt   (3, island.getCenterX());
            ps.setInt   (4, island.getCenterY());
            ps.setInt   (5, island.getCenterZ());
            ps.setLong  (6, island.getCreatedAt());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("保存岛屿失败：" + e.getMessage());
        }
    }

    public synchronized List<Island> loadAllIslands() {
        List<Island> list = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM islands")) {
            while (rs.next()) {
                list.add(new Island(
                        UUID.fromString(rs.getString("owner_uuid")),
                        rs.getString("world_name"),
                        rs.getInt("center_x"),
                        rs.getInt("center_y"),
                        rs.getInt("center_z"),
                        rs.getLong("created_at")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("加载岛屿数据失败：" + e.getMessage());
        }
        return list;
    }

    public synchronized void deleteIsland(UUID ownerUUID) {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM islands WHERE owner_uuid=?")) {
            ps.setString(1, ownerUUID.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("删除岛屿失败：" + e.getMessage());
        }
    }

    // ── 任务进度 ──────────────────────────────────────────────────────────────

    public synchronized void createQuestTable() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS quest_progress (
                    player_uuid TEXT    NOT NULL,
                    quest_id    TEXT    NOT NULL,
                    progress    INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY (player_uuid, quest_id)
                )""");
        }
    }

    public synchronized void saveQuestProgress(UUID uuid, String questId, int progress) {
        String sql = "INSERT OR REPLACE INTO quest_progress (player_uuid,quest_id,progress) VALUES (?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, questId);
            ps.setInt   (3, progress);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("保存任务进度失败：" + e.getMessage());
        }
    }

    public synchronized Map<String, Integer> loadQuestProgress(UUID uuid) {
        Map<String, Integer> map = new HashMap<>();
        String sql = "SELECT quest_id, progress FROM quest_progress WHERE player_uuid=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) map.put(rs.getString("quest_id"), rs.getInt("progress"));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("加载任务进度失败：" + e.getMessage());
        }
        return map;
    }

    // ── 已领取奖励 ────────────────────────────────────────────────────────────

    public synchronized void createClaimedRewardsTable() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS claimed_rewards (
                    player_uuid TEXT NOT NULL,
                    quest_id    TEXT NOT NULL,
                    PRIMARY KEY (player_uuid, quest_id)
                )""");
        }
    }

    public synchronized void saveClaimedReward(UUID uuid, String questId) {
        String sql = "INSERT OR IGNORE INTO claimed_rewards (player_uuid,quest_id) VALUES (?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, questId);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("保存领奖记录失败：" + e.getMessage());
        }
    }

    public synchronized Set<String> loadClaimedRewards(UUID uuid) {
        Set<String> set = new HashSet<>();
        String sql = "SELECT quest_id FROM claimed_rewards WHERE player_uuid=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) set.add(rs.getString("quest_id"));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("加载领奖记录失败：" + e.getMessage());
        }
        return set;
    }

    // ── 连接管理 ──────────────────────────────────────────────────────────────

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException e) {
            plugin.getLogger().severe("关闭数据库连接失败：" + e.getMessage());
        }
    }
}
