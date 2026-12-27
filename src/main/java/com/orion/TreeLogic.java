package com.orion;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of TreeItem / TreeBlock / FallTree: chopping a trunk makes the tree above slide
 * down (FallTree), branches drop their leaves, roots come off with the trunk.
 */
public final class TreeLogic {
    private TreeLogic() {
    }

    public static boolean isRoot(int data) {
        return (data & 3) > 0;
    }

    public static boolean isTrunk(int data) {
        int value = (data >> 2) & 3;
        return value == 2 || value == 3;
    }

    public static boolean isRightTrunkBigTree(int data) {
        return ((data >> 2) & 3) == 3;
    }

    public static boolean isBranch(int data) {
        return ((data >> 2) & 3) == 1;
    }

    public static int getBranchDirection(int data) {
        return (data >> 4) & 3;
    }

    public static int getTrunkSize(int data) {
        return (data >> 4) & 3;
    }

    /** Port of TreeItem.removeItem(x, y, blockData, drop). */
    public static void removeTree(World world, int x, int y, int data, boolean drop) {
        world.removeBlock(x, y, Block.TREE);
        if (drop) {
            int count = TreeBlockDrops.count(data);
            for (int i = 0; i < count; i++) {
                // TreeBlock drops RESIN from the third item on; the port has no resin, so wood.
                world.dropTileItem(x, y, Block.WOOD);
            }
        }
        if (isTrunk(data)) {
            int trunkSize = getTrunkSize(data);
            if (trunkSize == 2) {
                int otherX;
                int supportX;
                if (isRightTrunkBigTree(data)) {
                    otherX = x - 1;
                    supportX = x - 1;
                } else {
                    otherX = x + 1;
                    supportX = x;
                }
                boolean fall = false;
                if ((!hasSupport(world, otherX, y - 1) && hasSupport(world, x, y - 1))
                    || !hasSupport(world, otherX, y)
                    || (!hasSupport(world, otherX, y + 1) && hasSupport(world, x, y + 1))) {
                    fall = !hasBigTreeSupport(world, supportX, y - 1);
                }
                if (fall) {
                    if (hasTrunk(world, otherX, y) && hasSupport(world, otherX, y - 1)) {
                        world.addFallingTree(otherX, y);
                    } else if (hasTrunk(world, x, y - 1)) {
                        world.addFallingTree(x, y - 1);
                    } else if (hasTrunk(world, otherX, y - 1)) {
                        world.addFallingTree(otherX, y - 1);
                    }
                }
            } else {
                world.addFallingTree(x, y - 1);
            }
            if (x - 1 >= 0) {
                Tile left = world.tiles[x - 1 + y * world.tilesX];
                if (left.getBlockId() == Block.TREE.id && isRoot(left.getBlockData())) {
                    // Roots are part of the bottom block: removed without their own drop.
                    removeTree(world, x - 1, y, left.getBlockData(), false);
                }
            }
            if (x + 1 < world.tilesX) {
                Tile right = world.tiles[x + 1 + y * world.tilesX];
                if (right.getBlockId() == Block.TREE.id && isRoot(right.getBlockData())) {
                    removeTree(world, x + 1, y, right.getBlockData(), false);
                }
            }
        } else if (isBranch(data)) {
            int direction = getBranchDirection(data);
            if (direction == 0) {
                removeLeaves(world, x - 1, y - 1, 3, 2);
            } else if (direction == 1) {
                removeLeaves(world, x - 1, y - 1, 2, 3);
            } else if (direction == 2) {
                removeLeaves(world, x, y - 1, 2, 3);
            }
        }
        notifyBranches(world, x, y);
    }

    private static void notifyBranches(World world, int x, int y) {
        if (y - 1 >= 0) {
            Tile up = world.tiles[x + (y - 1) * world.tilesX];
            if (up.getBlockId() == Block.TREE.id && isBranch(up.getBlockData())) {
                checkBranch(world, x, y - 1, up);
            }
        }
        if (x - 1 >= 0) {
            Tile left = world.tiles[x - 1 + y * world.tilesX];
            if (left.getBlockId() == Block.TREE.id && isBranch(left.getBlockData())) {
                checkBranch(world, x - 1, y, left);
            }
        }
        if (x + 1 < world.tilesX) {
            Tile right = world.tiles[x + 1 + y * world.tilesX];
            if (right.getBlockId() == Block.TREE.id && isBranch(right.getBlockData())) {
                checkBranch(world, x + 1, y, right);
            }
        }
    }

    public static void checkBranch(World world, int x, int y, Tile tile) {
        if (y < 0 || y >= world.tilesY) {
            return;
        }
        for (int i = x - 1; i >= x - 4; i--) {
            if (i < 0) {
                break;
            }
            Tile t = world.tiles[i + y * world.tilesX];
            if (t.getBlockId() != Block.TREE.id) {
                break;
            }
            if (isTrunk(t.getBlockData())) {
                return;
            }
        }
        for (int i = x + 1; i <= x + 4; i++) {
            if (i >= world.tilesX) {
                break;
            }
            Tile t = world.tiles[i + y * world.tilesX];
            if (t.getBlockId() != Block.TREE.id) {
                break;
            }
            if (isTrunk(t.getBlockData())) {
                return;
            }
        }
        removeTree(world, x, y, tile.getBlockData(), true);
    }

    public static void removeLeaves(World world, int x, int y, int w, int h) {
        int x0 = Math.max(0, x);
        int y0 = Math.max(0, y);
        int x1 = Math.min(world.tilesX, x + w);
        int y1 = Math.min(world.tilesY, y + h);
        for (int i = x0; i < x1; i++) {
            for (int j = y0; j < y1; j++) {
                Tile tile = world.tiles[i + j * world.tilesX];
                if (tile.getBlockId() == Block.LEAVES.id) {
                    world.removeBlockWithDrop(i, j, true);
                }
            }
        }
    }

    public static boolean hasSupport(World world, int x, int y) {
        if (x < 0 || x >= world.tilesX || y < 0 || y >= world.tilesY) {
            return false;
        }
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getBlockId() == Block.TREE.id && isTrunk(tile.getBlockData())) {
            return true;
        }
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            return block != null && block.hard;
        }
        return false;
    }

    public static boolean hasTrunk(World world, int x, int y) {
        if (x < 0 || x >= world.tilesX || y < 0 || y >= world.tilesY) {
            return false;
        }
        Tile tile = world.tiles[x + y * world.tilesX];
        return tile.getBlockId() == Block.TREE.id && isTrunk(tile.getBlockData());
    }

    private static boolean hasBigTreeSupport(World world, int x, int y) {
        int leftX = x;
        int rightX = x + 1;
        for (int row = y; row >= 1; row--) {
            Tile leftTile = world.tiles[leftX + row * world.tilesX];
            Tile rightTile = world.tiles[rightX + row * world.tilesX];
            Block leftBlock = Block.BLOCKS[leftTile.getBlockId()];
            Block rightBlock = Block.BLOCKS[rightTile.getBlockId()];
            if (leftBlock != null && leftBlock.hard
                && Block.BLOCKS[world.tiles[leftX + (row - 1) * world.tilesX].getBlockId()] == Block.TREE) {
                return true;
            }
            if (rightBlock != null && rightBlock.hard
                && Block.BLOCKS[world.tiles[rightX + (row - 1) * world.tilesX].getBlockId()] == Block.TREE) {
                return true;
            }
            if (!(leftBlock == Block.TREE || rightBlock == Block.TREE)) {
                break;
            }
        }
        return false;
    }

    /** Port of FallTree.fall: the collected part of the tree slides down one tile. */
    public static void fallTree(World world, int begX, int begY) {
        if (begX < 0 || begX >= world.tilesX || begY < 0 || begY >= world.tilesY) {
            return;
        }
        List<TreeTile> tiles = new ArrayList<>();
        tryAddTreeTile(world, begX, begY, null, tiles, begY);
        sortTreeTiles(tiles);
        for (TreeTile tt : tiles) {
            if (tt.y + 1 >= world.tilesY) {
                continue;
            }
            if (canSetTreeTile(world, tt.x, tt.y + 1)) {
                Tile below = world.tiles[tt.x + (tt.y + 1) * world.tilesX];
                tt.tile.setBlockId(0);
                tt.tile.setBlockData(0);
                below.setBlockId(tt.blockId);
                below.setBlockData(tt.blockData);
                tt.y += 1;
                tt.tile = below;
            }
        }
        for (TreeTile tt : tiles) {
            if (tt.blockId == Block.TREE.id && isBranch(tt.blockData)) {
                if (getBranchDirection(tt.blockData) == 0) {
                    checkBranch(world, tt.x, tt.y + 1, tt.tile);
                } else {
                    checkBranch(world, tt.x, tt.y, tt.tile);
                }
            }
        }
    }

    private static boolean tryAddTreeTile(World world, int x, int y, TreeTile parent, List<TreeTile> list, int begY) {
        if (x < 0 || x >= world.tilesX || y < 0 || y >= world.tilesY) {
            return false;
        }
        Tile tile = world.tiles[x + y * world.tilesX];
        int blockId = tile.getBlockId();
        boolean accept = false;
        if (parent == null) {
            accept = true;
        } else if (parent.blockId == Block.LEAVES.id && blockId == Block.LEAVES.id) {
            accept = true;
        } else if (parent.blockId == Block.TREE.id && (blockId == Block.TREE.id || blockId == Block.LEAVES.id)) {
            accept = true;
        }
        if (!accept) {
            return false;
        }
        TreeTile tt = new TreeTile(x, y, blockId, tile.getBlockData(), tile);
        list.add(tt);
        if (y + 1 < world.tilesY && y + 1 <= begY + 1 && !hasTreeTile(list, x, y + 1)) {
            tryAddTreeTile(world, x, y + 1, tt, list, begY);
        }
        if (x - 1 >= 0 && !hasTreeTile(list, x - 1, y)) {
            tryAddTreeTile(world, x - 1, y, tt, list, begY);
        }
        if (x + 1 < world.tilesX && !hasTreeTile(list, x + 1, y)) {
            tryAddTreeTile(world, x + 1, y, tt, list, begY);
        }
        if (y - 1 >= 0 && !hasTreeTile(list, x, y - 1)) {
            tryAddTreeTile(world, x, y - 1, tt, list, begY);
        }
        return true;
    }

    private static boolean hasTreeTile(List<TreeTile> list, int x, int y) {
        for (TreeTile tt : list) {
            if (tt.x == x && tt.y == y) {
                return true;
            }
        }
        return false;
    }

    private static void sortTreeTiles(List<TreeTile> list) {
        for (int i = list.size() - 1; i > 0; i--) {
            for (int j = 0; j < i; j++) {
                if (list.get(j).y < list.get(j + 1).y) {
                    TreeTile temp = list.get(j);
                    list.set(j, list.get(j + 1));
                    list.set(j + 1, temp);
                }
            }
        }
    }

    private static boolean canSetTreeTile(World world, int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block == null || !block.unstable) {
                return false;
            }
            world.removeBlockWithDrop(x, y, true);
        }
        return true;
    }

    private static final class TreeTile {
        final int x;
        int y;
        final int blockId;
        final int blockData;
        Tile tile;

        TreeTile(int x, int y, int blockId, int blockData, Tile tile) {
            this.x = x;
            this.y = y;
            this.blockId = blockId;
            this.blockData = blockData;
            this.tile = tile;
        }
    }

    /** TreeBlock.getDroppedItemCount: 30% chance of 3-4 items, otherwise 2. */
    private static final class TreeBlockDrops {
        static int count(int data) {
            if (Random.probability() < 0.3) {
                return Random.nextInt(3, 4);
            }
            return 2;
        }
    }
}
