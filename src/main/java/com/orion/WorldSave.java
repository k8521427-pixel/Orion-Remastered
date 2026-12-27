package com.orion;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Saves the world, player position/health and inventory to ~/.orion-world.save. */
public final class WorldSave {
    private static final int MAGIC = 0x4F52494F; // ORIO
    private static final int VERSION = 1;

    public static File file() {
        return new File(System.getProperty("user.home"), ".orion-world.save");
    }

    public static boolean exists() {
        return file().isFile() && file().length() > 0;
    }

    public static void save(World world, CharacterModel player, Inventory inventory) {
        File tmp = new File(file().getPath() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(
                new BufferedOutputStream(new FileOutputStream(tmp))))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(world.tilesX);
            out.writeInt(world.tilesY);
            for (Tile tile : world.tiles) {
                out.writeInt(tile.data);
                out.writeInt(tile.additionalData);
            }
            out.writeFloat(player.position.x);
            out.writeFloat(player.position.y);
            out.writeInt(player.health);
            out.writeInt(inventory.selected);
            for (Inventory.Slot slot : inventory.slots) {
                out.writeInt(slot.block == null ? 0 : slot.block.id);
                out.writeUTF(slot.itemTexture == null ? "" : slot.itemTexture);
                out.writeUTF(slot.itemName == null ? "" : slot.itemName);
                out.writeInt(slot.count);
            }
        } catch (Exception e) {
            System.out.println("ORION save failed: " + e);
            return;
        }
        if (!tmp.renameTo(file())) {
            System.out.println("ORION save rename failed");
        }
    }

    /** Loads into an already generated world. Returns true on success. */
    public static boolean load(World world, CharacterModel player, Inventory inventory) {
        if (!exists()) {
            return false;
        }
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(
                new BufferedInputStream(new FileInputStream(file()))))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION) {
                return false;
            }
            if (in.readInt() != world.tilesX || in.readInt() != world.tilesY) {
                return false;
            }
            for (Tile tile : world.tiles) {
                tile.data = in.readInt();
                tile.additionalData = in.readInt();
            }
            float px = in.readFloat();
            float py = in.readFloat();
            player.respawn(px, py);
            player.health = Math.max(1, in.readInt());
            inventory.selected = Math.max(0, Math.min(Inventory.HOTBAR_SIZE - 1, in.readInt()));
            for (Inventory.Slot slot : inventory.slots) {
                int blockId = in.readInt();
                String texture = in.readUTF();
                String name = in.readUTF();
                int count = in.readInt();
                slot.block = blockId > 0 && blockId < Block.BLOCKS.length ? Block.BLOCKS[blockId] : null;
                slot.itemTexture = texture.isEmpty() ? null : texture;
                slot.itemName = name.isEmpty() ? null : name;
                slot.count = count;
            }
            world.blocksChanged = true;
            System.out.println("ORION world loaded from save");
            return true;
        } catch (Exception e) {
            System.out.println("ORION load failed, starting new world: " + e);
            return false;
        }
    }
}
