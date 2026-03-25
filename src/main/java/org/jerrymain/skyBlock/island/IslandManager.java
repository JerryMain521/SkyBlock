package org.jerrymain.skyBlock.island;

import org.jerrymain.skyBlock.SkyBlock;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IslandManager {

    private final SkyBlock plugin;
    private final World skyBlockWorld;
    private final Map<UUID, Island> islandMap = new HashMap<>();
    private int islandCount = 0;

    private final int islandSpacing;
    private final int rowSize;
    private final int islandHeight;

    public IslandManager(SkyBlock plugin, World skyBlockWorld) {
        this.plugin        = plugin;
        this.skyBlockWorld = skyBlockWorld;
        this.islandSpacing = plugin.getConfig().getInt("island.spacing", 500);
        this.rowSize       = plugin.getConfig().getInt("island.row-size", 100);
        this.islandHeight  = plugin.getConfig().getInt("island.height", 64);
    }

    public void loadIslandsFromDatabase() {
        var islands = plugin.getDatabaseManager().loadAllIslands();
        for (Island island : islands) {
            islandMap.put(island.getOwnerUUID(), island);
        }
        islandCount = islands.size();
        plugin.getLogger().info("已加载 " + islandCount + " 座岛屿");
    }

    public Island createIsland(UUID ownerUUID) {
        if (islandMap.containsKey(ownerUUID)) return null;

        Location center = allocateNextLocation();

        // 优先尝试加载 schem 文件，不存在则用内置默认岛屿
        String schemName = plugin.getConfig().getString("island.default-schematic", "default.schem");
        File schemFile = new File(plugin.getDataFolder(), "schematics/" + schemName);
        if (schemFile.exists()) {
            new SchemParser(plugin).paste(schemFile, center);
        } else {
            plugin.getLogger().info("未找到 schem 文件，使用内置默认岛屿生成");
            generateDefaultIsland(center, ownerUUID);
        }

        Island island = new Island(
                ownerUUID,
                skyBlockWorld.getName(),
                center.getBlockX(),
                center.getBlockY(),
                center.getBlockZ()
        );

        islandMap.put(ownerUUID, island);
        islandCount++;
        plugin.getDatabaseManager().saveIsland(island);
        plugin.getLogger().info("已为 " + ownerUUID + " 创建岛屿：" + island);
        return island;
    }

    /**
     * 内置默认空岛生成器：
     * 一块 7x1 草地平台 + 泥土层 + 一棵橡树 + 岩浆桶 + 水桶
     *
     *        树干/树叶（Y+1~Y+5）
     *   [草地平台] (Y=0, -3~+3 范围)
     *   [泥土层]   (Y=-1)
     *   岩浆(Y=0, X-4) 水(Y=0, X+4)
     */
    private void generateDefaultIsland(Location center, UUID ownerUUID) {
        World w = center.getWorld();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        // -- Layer 1 --
        w.getBlockAt(cx, cy, cz).setType(Material.BEDROCK, false);

        // -- Layer 2 --
        w.getBlockAt(cx, cy+1, cz).setType(Material.SAND, false);
        w.getBlockAt(cx-1, cy+1, cz).setType(Material.DIRT, false);
        w.getBlockAt(cx+1, cy+1, cz).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+1, cz-1).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+1, cz+1).setType(Material.DIRT, false);

        // -- Layer 3 --
        for (int x = -1; x<= 1; x++) {
            for (int z = -1; z<= 1; z++) {
                w.getBlockAt(cx+x, cy+2, cz+z).setType(Material.DIRT, false);
            }
        }
        w.getBlockAt(cx+2, cy+2, cz).setType(Material.DIRT, false);
        w.getBlockAt(cx-2, cy+2, cz).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+2, cz+2).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+2, cz-2).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+2, cz).setType(Material.SAND, false);

        // -- Layer 4 --
        for (int x = -2; x<= 2; x++) {
            for (int z = -2; z<= 2; z++) {
                w.getBlockAt(cx+x, cy+3, cz+z).setType(Material.DIRT, false);
            }
        }
        w.getBlockAt(cx+3, cy+3, cz).setType(Material.DIRT, false);
        w.getBlockAt(cx-3, cy+3, cz).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+3, cz+3).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+3, cz-3).setType(Material.DIRT, false);
        w.getBlockAt(cx, cy+3, cz).setType(Material.SAND, false);

        // -- Layer 5 --
        for (int x = -3; x<= 3; x++) {
            for (int z = -3; z<= 3; z++) {
                w.getBlockAt(cx+x, cy+4, cz+z).setType(Material.GRASS_BLOCK, false);
            }
        }
        w.getBlockAt(cx+3, cy+4, cz+3).setType(Material.AIR, false);
        w.getBlockAt(cx-3, cy+4, cz+3).setType(Material.AIR, false);
        w.getBlockAt(cx+3, cy+4, cz-3).setType(Material.AIR, false);
        w.getBlockAt(cx-3, cy+4, cz-3).setType(Material.AIR, false);

        // ── 树干（高度 +1 ~ +4）────────────────────────────
        for (int y = 5; y <= 9; y++) {
            w.getBlockAt(cx, cy + y, cz).setType(Material.OAK_LOG, false);
        }

        // ── 树叶（以 cy+5 为顶，3 层球形）──────────────────
        int[][] leafOffsets = {
                // -- Layer 1 --
                {-1,7,-1},{-1,7,0},{-1,7,1},{0,7,1},{1,7,1},{1,7,0},{1,7,-1},{0,7,-1},
                {-2,7,-1},{-2,7,0},{-2,7,1},{2,7,-1},{2,7,0},{2,7,1},
                {-1,7,-2},{0,7,-2},{1,7,-2},{-1,7,2},{0,7,2},{1,7,2},

                // -- Layer 2 --
                {-1,8,-1},{-1,8,0},{-1,8,1},{0,8,1},{1,8,1},{1,8,0},{1,8,-1},{0,8,-1},
                {-2,8,-1},{-2,8,0},{-2,8,1},{2,8,-1},{2,8,0},{2,8,1},
                {-1,8,-2},{0,8,-2},{1,8,-2},{-1,8,2},{0,8,2},{1,8,2},

                // -- Layer 3 --
                {-1,9,0},{1,9,0},{0,9,1},{0,9,-1},

                // -- Layer 4 --
                {-1,10,0},{1,10,0},{0,10,1},{0,10,-1},{0,10,0}
        };
        for (int[] o : leafOffsets) {
            Block leaf = w.getBlockAt(cx + o[0], cy + o[1], cz + o[2]);
            if (leaf.getType() == Material.AIR) {
                leaf.setType(Material.OAK_LEAVES, false);
                // 防止树叶自然消失
                if (leaf.getBlockData() instanceof Leaves ld) {
                    ld.setPersistent(true);
                    leaf.setBlockData(ld, false);
                }
            }
        }

        // ── 宝箱（平台中央旁边，放一些初始物品）──────────
        Block chestBlock = w.getBlockAt(cx, cy + 5, cz - 1);
        chestBlock.setType(Material.CHEST, false);
        if (chestBlock.getState() instanceof org.bukkit.block.Chest chest) {
            var inv = chest.getInventory();
            inv.setItem(0,  new org.bukkit.inventory.ItemStack(Material.LEATHER_HELMET, 1));
            inv.setItem(1,  new org.bukkit.inventory.ItemStack(Material.LEATHER_CHESTPLATE, 1));
            inv.setItem(2,  new org.bukkit.inventory.ItemStack(Material.LEATHER_LEGGINGS, 1));
            inv.setItem(3,  new org.bukkit.inventory.ItemStack(Material.LEATHER_BOOTS, 1));
            inv.setItem(4,  new org.bukkit.inventory.ItemStack(Material.MELON_SLICE, 1));
            inv.setItem(5,  new org.bukkit.inventory.ItemStack(Material.CARROT, 1));
            inv.setItem(6,  new org.bukkit.inventory.ItemStack(Material.POTATO, 1));
            inv.setItem(7,  new org.bukkit.inventory.ItemStack(Material.WHEAT, 1));
            inv.setItem(8,  new org.bukkit.inventory.ItemStack(Material.BONE, 1));
            inv.setItem(9,  new org.bukkit.inventory.ItemStack(Material.WHEAT_SEEDS, 1));
            inv.setItem(10,  new org.bukkit.inventory.ItemStack(Material.PUMPKIN_SEEDS, 1));
            inv.setItem(11,  new org.bukkit.inventory.ItemStack(Material.LAVA_BUCKET, 1));
            inv.setItem(12,  new org.bukkit.inventory.ItemStack(Material.ICE, 2));
            inv.setItem(13,  new org.bukkit.inventory.ItemStack(Material.TORCH, 1));
        }

        Block signBlock = w.getBlockAt(cx, cy + 5, cz - 3);
        signBlock.setType(Material.OAK_SIGN, false);
        if (signBlock.getBlockData() instanceof org.bukkit.block.data.type.Sign signData) {
            signData.setRotation(org.bukkit.block.BlockFace.SOUTH);
            signBlock.setBlockData(signData, false);
        }
// 必须在 setBlockData 之后重新获取 state
        if (signBlock.getState() instanceof org.bukkit.block.Sign sign) {
            org.bukkit.entity.Player onlinePlayer = plugin.getServer().getPlayer(ownerUUID);
            String playerName = onlinePlayer != null ? onlinePlayer.getName() : "未知玩家";
            var side = sign.getSide(org.bukkit.block.sign.Side.FRONT);
            side.setLine(0, "§6§l== SkyBlock ==");
            side.setLine(1, "§f" + playerName);
            side.setLine(2, "§7Welcome Back!");
            side.setLine(3, "");
            side.setGlowingText(true);  // 也可以在 SignSide 上单独设置
            sign.update(true, false); // 强制更新，不进行物理检测
        }

    }


    public Island getIsland(UUID ownerUUID)  { return islandMap.get(ownerUUID); }
    public boolean hasIsland(UUID ownerUUID) { return islandMap.containsKey(ownerUUID); }

    public void deleteIsland(UUID ownerUUID) {
        islandMap.remove(ownerUUID);
        plugin.getDatabaseManager().deleteIsland(ownerUUID);
        plugin.getLogger().info("已删除玩家 " + ownerUUID + " 的岛屿");
    }

    private Location allocateNextLocation() {
        int n = islandCount;

        // 第 0 座岛屿放在世界中心
        if (n == 0) {
            return new Location(skyBlockWorld, 0, islandHeight, 0);
        }

        // 计算当前属于第几圈（layer >= 1）
        // 第 layer 圈的起始编号 = (2*layer - 1)^2
        int layer = (int) Math.ceil((Math.sqrt(n) - 1) / 2.0);
        int layerStart = (2 * layer - 1) * (2 * layer - 1);
        int side = 2 * layer; // 每条边（不含角）的步数
        int pos = n - layerStart; // 在本圈中的偏移

        int gx, gz;
        if (pos < side) {
            // 下边：从 (-layer, -layer) 向右走
            gx = -layer + pos;
            gz = -layer;
        } else if (pos < 2 * side) {
            // 右边：从 (layer, -layer) 向下走
            gx = layer;
            gz = -layer + (pos - side);
        } else if (pos < 3 * side) {
            // 上边：从 (layer, layer) 向左走
            gx = layer - (pos - 2 * side);
            gz = layer;
        } else {
            // 左边：从 (-layer, layer) 向上走
            gx = -layer;
            gz = layer - (pos - 3 * side);
        }

        return new Location(skyBlockWorld, gx * islandSpacing, islandHeight, gz * islandSpacing);
    }
}