package com.orion;

import java.util.ArrayList;
import java.util.List;

public class WorldGenerator {
    public final World world;
    private final List<GeneratorItem> generatorItems = new ArrayList<>();

    public WorldGenerator(World world) {
        this.world = world;
        world.generator = this;
    }

    public void init() {
    }

    public void generate() {
        for (GeneratorItem item : generatorItems) {
            for (int i = 0; i < item.generationTotal; i++) {
                item.generator.generate();
            }
        }
    }

    protected void addItem(Generator generator) {
        addItem(generator, 1);
    }

    protected void addItem(Generator generator, int generationTotal) {
        GeneratorItem item = new GeneratorItem();
        item.generator = generator;
        item.generationTotal = generationTotal;
        generatorItems.add(item);
    }

    public void setWallIfEmpty(int x, int y, Wall wall) {
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getWallId() == 0) {
            world.setWall(x, y, wall);
        }
    }

    public void setBlockIfEmpty(int x, int y, Block block, int data) {
        Tile tile = world.tiles[x + y * world.tilesX];
        Block existing = Block.BLOCKS[tile.getBlockId()];
        if (existing == null || existing.unstable) {
            world.setBlock(x, y, block, data);
        }
    }

    public void setBlockIfEmpty(int x, int y, Block block) {
        setBlockIfEmpty(x, y, block, 0);
    }

    public void removeBlock(int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        int blockId = tile.getBlockId();
        if (blockId != 0) {
            world.removeBlock(x, y, Block.BLOCKS[blockId]);
        }
    }

    public void removeBlocks(int x, int y, int w, int h) {
        for (int i = x; i < x + w; i++) {
            for (int j = y; j < y + h; j++) {
                removeBlock(i, j);
            }
        }
    }

    public void removeWalls(int x, int y, int w, int h) {
        for (int i = x; i < x + w; i++) {
            for (int j = y; j < y + h; j++) {
                world.tiles[i + j * world.tilesX].setWallId(0);
            }
        }
    }

    public void fillRegion_Wall(int x, int y, int w, int h, Wall wall) {
        for (int i = x; i < x + w; i++) {
            for (int j = y; j < y + h; j++) {
                world.setWall(i, j, wall);
            }
        }
    }

    public void fillRegion_Block(int x, int y, int w, int h, Block block, int data) {
        for (int i = x; i < x + w; i++) {
            for (int j = y; j < y + h; j++) {
                world.setBlock(i, j, block, data);
            }
        }
    }

    public void fillRegion_Block(int x, int y, int w, int h, Block block) {
        fillRegion_Block(x, y, w, h, block, 0);
    }

    /** Port of WorldGenerator.fillRegion_Items: weighted random block pick per tile. */
    public void fillRegion_Items(int x, int y, int w, int h, Block[] blocks, double[] probabilities) {
        for (int i = x; i < x + w; i++) {
            for (int j = y; j < y + h; j++) {
                for (int k = 0; k < blocks.length; k++) {
                    if (Random.probability() < probabilities[k]) {
                        world.setBlock(i, j, blocks[k]);
                        break;
                    }
                }
            }
        }
    }

    public boolean hasConstructionTile(int x, int y) {
        if (x < 0 || x >= world.tilesX || y < 0 || y >= world.tilesY) {
            return true;
        }
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getWallId() == Wall.PLANKED.id || tile.getWallId() == Wall.STONE_BRICK.id) {
            return true;
        }
        int blockId = tile.getBlockId();
        return blockId == Block.WOOD.id || blockId == Block.BRICK.id || blockId == Block.CHEST.id
            || blockId == Block.CRYSTAL_LIFE.id || blockId == Block.CRYSTAL_LIFE_FOUNDATION.id;
    }

    private static final class GeneratorItem {
        Generator generator;
        int generationCount;
        int generationTotal;
    }
}
