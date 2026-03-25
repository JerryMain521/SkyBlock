package org.jerrymain.skyBlock.island;

import org.jerrymain.skyBlock.SkyBlock;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;

import java.io.*;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class SchemParser {

    private final SkyBlock plugin;

    public SchemParser(SkyBlock plugin) {
        this.plugin = plugin;
    }

    public void paste(File schemFile, Location origin) {
        if (!schemFile.exists()) {
            plugin.getLogger().warning("Schematic 文件不存在: " + schemFile.getName());
            return;
        }
        try {
            NBTData nbt = readNBT(schemFile);
            Map<Integer, BlockData> palette = buildPalette(nbt.palette);
            int index = 0;
            for (int y = 0; y < nbt.height; y++) {
                for (int z = 0; z < nbt.length; z++) {
                    for (int x = 0; x < nbt.width; x++) {
                        int paletteIndex = nbt.blockData[index++];
                        BlockData bd = palette.get(paletteIndex);
                        if (bd == null || bd.getMaterial() == Material.AIR) continue;
                        Location target = origin.clone().add(
                                x - nbt.width  / 2.0,
                                y,
                                z - nbt.length / 2.0
                        );
                        target.getBlock().setBlockData(bd, false);
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().severe("解析 Schematic 失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private NBTData readNBT(File file) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new java.util.zip.GZIPInputStream(new FileInputStream(file)))) {
            NBTData data = new NBTData();
            parseCompoundTag(in, data);
            return data;
        }
    }

    private void parseCompoundTag(DataInputStream in, NBTData data) throws IOException {
        while (true) {
            byte type = in.readByte();
            if (type == 0) break;
            short nameLen = in.readShort();
            byte[] nameBytes = new byte[nameLen];
            in.readFully(nameBytes);
            String name = new String(nameBytes);
            switch (name) {
                case "Width"     -> data.width     = in.readShort() & 0xFFFF;
                case "Height"    -> data.height    = in.readShort() & 0xFFFF;
                case "Length"    -> data.length    = in.readShort() & 0xFFFF;
                case "Palette"   -> data.palette   = readPaletteTag(in);
                case "BlockData" -> data.blockData = readVarIntArray(in);
                default          -> skipTag(in, type);
            }
        }
    }

    private Map<String, Integer> readPaletteTag(DataInputStream in) throws IOException {
        Map<String, Integer> palette = new HashMap<>();
        while (true) {
            byte type = in.readByte();
            if (type == 0) break;
            short nameLen = in.readShort();
            byte[] nameBytes = new byte[nameLen];
            in.readFully(nameBytes);
            palette.put(new String(nameBytes), in.readInt());
        }
        return palette;
    }

    private int[] readVarIntArray(DataInputStream in) throws IOException {
        int arrayLen = in.readInt();
        byte[] raw = new byte[arrayLen];
        in.readFully(raw);
        int[] result = new int[arrayLen];
        int resultIndex = 0, i = 0;
        while (i < raw.length) {
            int value = 0, shift = 0;
            byte b;
            do { b = raw[i++]; value |= (b & 0x7F) << shift; shift += 7; }
            while ((b & 0x80) != 0 && i < raw.length);
            result[resultIndex++] = value;
        }
        return Arrays.copyOf(result, resultIndex);
    }

    private void skipTag(DataInputStream in, byte type) throws IOException {
        switch (type) {
            case 1  -> in.readByte();
            case 2  -> in.readShort();
            case 3  -> in.readInt();
            case 4  -> in.readLong();
            case 5  -> in.readFloat();
            case 6  -> in.readDouble();
            case 7  -> { int len = in.readInt(); in.skipBytes(len); }
            case 8  -> { short len = in.readShort(); in.skipBytes(len); }
            case 9  -> { byte et = in.readByte(); int c = in.readInt(); for (int i=0;i<c;i++) skipTag(in,et); }
            case 10 -> { while(true){byte t=in.readByte();if(t==0)break;short l=in.readShort();in.skipBytes(l);skipTag(in,t);} }
            case 11 -> { int len = in.readInt(); in.skipBytes(len * 4); }
            case 12 -> { int len = in.readInt(); in.skipBytes(len * 8); }
        }
    }

    private Map<Integer, BlockData> buildPalette(Map<String, Integer> rawPalette) {
        Map<Integer, BlockData> result = new HashMap<>();
        for (var entry : rawPalette.entrySet()) {
            try {
                result.put(entry.getValue(), org.bukkit.Bukkit.createBlockData(entry.getKey()));
            } catch (Exception e) {
                plugin.getLogger().warning("无法解析方块: " + entry.getKey());
                result.put(entry.getValue(), Material.AIR.createBlockData());
            }
        }
        return result;
    }

    private static class NBTData {
        int width, height, length;
        Map<String, Integer> palette;
        int[] blockData;
    }
}
