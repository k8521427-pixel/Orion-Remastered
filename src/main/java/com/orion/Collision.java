package com.orion;

public final class Collision {
    public static boolean top;
    public static boolean bottom;
    public static boolean left;
    public static boolean right;
    public static int liquidId;
    public static Tile tileCollided;
    public static Tile bottomTileCollided;

    private Collision() {
    }

    public static void tileCollision(World world, Vec2 position, Vec2 velocity, int entityWidth, int entityHeight) {
        Tile tile;
        Block block;
        int tileX;
        int tileY;
        top = false;
        bottom = false;
        left = false;
        right = false;
        tileCollided = null;
        velocity.x = velocity.x > -0.1f && velocity.x < 0.1f ? 0 : velocity.x;
        velocity.y = velocity.y > -0.1f && velocity.y < 0.1f ? 0 : velocity.y;
        float vx = velocity.x;
        float vy = velocity.y;
        float nextX = position.x + velocity.x;
        float nextY = position.y + velocity.y;
        if (nextX < 0) {
            left = true;
            vx = -position.x;
        }
        if (nextX + entityWidth > world.borderX) {
            right = true;
            vx = world.borderX - (position.x + entityWidth);
        }
        if (nextY < 0) {
            top = true;
            vy = -position.y;
        }
        if (nextY + entityHeight > world.borderY) {
            bottom = true;
            vy = world.borderY - (position.y + entityHeight);
        }
        int sideColumn = -1;
        int sideRow = -1;
        int hitColumn = -1;
        int hitRow = -1;
        int minX = (int) (position.x / 32 - 1);
        int maxX = (int) ((position.x + entityWidth) / 32 + 2);
        int minY = (int) (position.y / 32 - 1);
        int maxY = (int) ((position.y + entityHeight) / 32 + 2);
        if (minX < 0) {
            minX = 0;
        }
        if (maxX > world.tilesX) {
            maxX = world.tilesX;
        }
        if (minY < 0) {
            minY = 0;
        }
        if (maxY > world.tilesY) {
            maxY = world.tilesY;
        }
        for (int cx = minX; cx < maxX; cx++) {
            for (int cy = minY; cy < maxY; cy++) {
                tile = world.tiles[cx + cy * world.tilesX];
                if (tile.getBlockId() == 0) {
                    continue;
                }
                block = Block.BLOCKS[tile.getBlockId()];
                if (block == null || !block.hard) {
                    continue;
                }
                tileX = cx * 32;
                tileY = cy * 32;
                if (nextX + entityWidth <= tileX || nextX >= tileX + 32
                    || nextY + entityHeight <= tileY || nextY >= tileY + 32) {
                    continue;
                }
                if (position.y + entityHeight <= tileY) {
                    bottom = true;
                    tileCollided = tile;
                    hitColumn = cx;
                    hitRow = cy;
                    if (hitColumn != sideColumn) {
                        vy = tileY - (position.y + entityHeight);
                    }
                } else if (position.x + entityWidth <= tileX) {
                    right = true;
                    tileCollided = tile;
                    sideColumn = cx;
                    sideRow = cy;
                    if (sideRow != hitRow) {
                        vx = tileX - (position.x + entityWidth);
                    }
                    if (hitColumn == sideColumn) {
                        vy = velocity.y;
                    }
                } else if (position.x >= tileX + 32) {
                    left = true;
                    tileCollided = tile;
                    sideColumn = cx;
                    sideRow = cy;
                    if (sideRow != hitRow) {
                        vx = tileX + 32 - position.x;
                    }
                    if (hitColumn == sideColumn) {
                        vy = velocity.y;
                    }
                } else if (position.y >= tileY + 32) {
                    top = true;
                    tileCollided = tile;
                    hitColumn = cx;
                    hitRow = cy;
                    vy = tileY + 32 - position.y;
                    if (hitRow == sideRow) {
                        vx = velocity.x;
                    }
                }
            }
        }
        velocity.x = vx;
        velocity.y = vy;
    }

    public static boolean bottomCollision(World world, Vec2 position, int entityWidth, int entityHeight) {
        bottomTileCollided = null;
        int minX = (int) (position.x / 32);
        int maxX = (int) Math.ceil((position.x + entityWidth) / 32);
        int row = (int) ((position.y + entityHeight) / 32);
        if (minX < 0) {
            minX = 0;
        }
        if (maxX > world.tilesX) {
            maxX = world.tilesX;
        }
        if (row + 1 > world.tilesY) {
            return true;
        }
        for (int cx = minX; cx < maxX; cx++) {
            Tile tile = world.tiles[cx + row * world.tilesX];
            if (tile.getBlockId() != 0) {
                Block block = Block.BLOCKS[tile.getBlockId()];
                if (block != null && block.hard) {
                    bottomTileCollided = tile;
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean liquidCollision(World world, Vec2 position, int entityWidth, int entityHeight) {
        int minX = (int) (position.x / 32);
        int maxX = (int) Math.ceil((position.x + entityWidth) / 32);
        int minY = (int) (position.y / 32);
        int maxY = (int) Math.ceil((position.y + entityHeight) / 32);
        if (minX < 0) {
            minX = 0;
        }
        if (maxX > world.tilesX) {
            maxX = world.tilesX;
        }
        if (minY < 0) {
            minY = 0;
        }
        if (maxY > world.tilesY) {
            maxY = world.tilesY;
        }
        liquidId = -1;
        for (int cx = minX; cx < maxX; cx++) {
            for (int cy = minY; cy < maxY; cy++) {
                Tile tile = world.tiles[cx + cy * world.tilesX];
                if (tile.getLiquidId() != 0) {
                    liquidId = tile.getLiquidId();
                }
                if (tile.getLiquidId() == 0 || tile.getLiquidState() < 2) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean magmaCollision(World world, Vec2 position, int entityWidth, int entityHeight) {
        int minX = (int) (position.x / 32);
        int maxX = (int) Math.ceil((position.x + entityWidth) / 32);
        int minY = (int) (position.y / 32);
        int maxY = (int) Math.ceil((position.y + entityHeight) / 32);
        if (minX < 0) {
            minX = 0;
        }
        if (maxX > world.tilesX) {
            maxX = world.tilesX;
        }
        if (minY < 0) {
            minY = 0;
        }
        if (maxY > world.tilesY) {
            maxY = world.tilesY;
        }
        for (int cx = minX; cx < maxX; cx++) {
            for (int cy = minY; cy < maxY; cy++) {
                Tile tile = world.tiles[cx + cy * world.tilesX];
                if (tile.getLiquidId() == 2) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean ladderCollision(World world, Vec2 position, int entityWidth, int entityHeight) {
        int minX = (int) (position.x / 32);
        int maxX = (int) Math.ceil((position.x + entityWidth) / 32);
        int minY = (int) (position.y / 32);
        int maxY = (int) Math.ceil((position.y + entityHeight) / 32);
        if (minX < 0) {
            minX = 0;
        }
        if (maxX > world.tilesX) {
            maxX = world.tilesX;
        }
        if (minY < 0) {
            minY = 0;
        }
        if (maxY > world.tilesY) {
            maxY = world.tilesY;
        }
        for (int cx = minX; cx < maxX; cx++) {
            for (int cy = minY; cy < maxY; cy++) {
                Tile tile = world.tiles[cx + cy * world.tilesX];
                Block block = Block.BLOCKS[tile.getBlockId()];
                if (block != null && block.name.contains("LADDER")) {
                    int tileX = cx * 32;
                    if (position.x - tileX >= -8 && position.x + entityWidth - (tileX + 32) <= 8) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
