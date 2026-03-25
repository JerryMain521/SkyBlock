package org.jerrymain.skyBlock.island;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.time.Instant;
import java.util.UUID;

public class Island {

    private final UUID ownerUUID;
    private final String worldName;
    private final int centerX;
    private final int centerY;
    private final int centerZ;
    private final long createdAt;

    public Island(UUID ownerUUID, String worldName, int centerX, int centerY, int centerZ) {
        this.ownerUUID = ownerUUID;
        this.worldName = worldName;
        this.centerX   = centerX;
        this.centerY   = centerY;
        this.centerZ   = centerZ;
        this.createdAt = Instant.now().getEpochSecond();
    }

    public Island(UUID ownerUUID, String worldName, int centerX, int centerY, int centerZ, long createdAt) {
        this.ownerUUID = ownerUUID;
        this.worldName = worldName;
        this.centerX   = centerX;
        this.centerY   = centerY;
        this.centerZ   = centerZ;
        this.createdAt = createdAt;
    }

    public Location getCenter() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, centerX + 0.5, centerY, centerZ + 0.5);
    }

    public Location getSpawnLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world, centerX + 0.5 , centerY + 5, centerZ - 1.5, 180f, 0f);
    }

    public UUID getOwnerUUID()  { return ownerUUID; }
    public String getWorldName(){ return worldName; }
    public int getCenterX()     { return centerX; }
    public int getCenterY()     { return centerY; }
    public int getCenterZ()     { return centerZ; }
    public long getCreatedAt()  { return createdAt; }

    @Override
    public String toString() {
        return "Island{owner=" + ownerUUID
                + ", world='" + worldName + "'"
                + ", center=(" + centerX + "," + centerY + "," + centerZ + ")"
                + ", createdAt=" + createdAt + '}';
    }
}
