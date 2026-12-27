package com.orion;

/** Port of orion.worlds.Liquids: water and magma spreading with liquidState 0..8. */
public final class Liquids {
    public static final int WATER_ID = 1;
    public static final int MAGMA_ID = 2;
    public static final int BEGIN_STATE = 6;
    public static final int SOURCE_STATE = 7;
    public static final int FALLING_STATE = 8;
    public static final int WATER_SPEED = 1;
    public static final int MAGMA_SPEED = 4;

    private final World world;
    public int prevLiquidState = -1;

    public Liquids(World world) {
        this.world = world;
    }

    public boolean canPlace(int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        if (tile.getLiquidId() != 0) {
            return false;
        }
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block != null && block.hard) {
                return false;
            }
        }
        if (tile.getWallId() != 0) {
            return true;
        }
        if (x - 1 >= 0 && world.hasWallOrHardBlock(x - 1, y)) {
            return true;
        }
        if (x + 1 < world.tilesX && world.hasWallOrHardBlock(x + 1, y)) {
            return true;
        }
        if (y - 1 >= 0 && world.hasWallOrHardBlock(x, y - 1)) {
            return true;
        }
        return y + 1 < world.tilesY && world.hasWallOrHardBlock(x, y + 1);
    }

    /** Port of Liquids.getTexture(x, y, tile, false): frame drawn on top of the world. */
    public AtlasRegistry.Region getTexture(AtlasRegistry atlas, int x, int y, Tile tile) {
        String prefix = tile.getLiquidId() == MAGMA_ID ? "tiles/magma_" : "tiles/water_";
        int index;
        if (tile.getLiquidState() == SOURCE_STATE) {
            boolean liquidAbove = y - 1 >= 0 && world.tiles[x + (y - 1) * world.tilesX].getLiquidId() != 0;
            index = liquidAbove ? 8 : 7;
        } else {
            index = tile.getLiquidState();
        }
        return atlas.get(prefix + index);
    }

    /**
     * Finite liquid physics. The original port treated state-7 tiles as
     * infinite sources: a dug-out lake never drained, and stray water kept
     * multiplying instead of flowing away. Here liquidState is just the
     * amount in the tile (0..6 = 1..7 eighths, 7 = full, 8 = falling full),
     * water flows down first, then equalises sideways, and the total amount
     * is conserved, so pools really drain through a hole.
     */
    private static int amount(Tile tile) {
        int state = tile.getLiquidState();
        return state >= SOURCE_STATE ? 8 : state + 1;
    }

    private static void setAmount(Tile tile, int liquidId, int amount, boolean falling) {
        if (amount <= 0) {
            tile.setLiquidId(0);
            tile.setLiquidState(0);
            return;
        }
        tile.setLiquidId(liquidId);
        tile.setLiquidState(amount >= 8 ? (falling ? FALLING_STATE : SOURCE_STATE) : amount - 1);
    }

    private boolean canFlowInto(Tile tile) {
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block != null && block.hard) {
                return false;
            }
        }
        return true;
    }

    public void updateLiquid(int x, int y, Tile tile) {
        int liquidId = tile.getLiquidId();
        if (liquidId == 0) {
            return;
        }
        tile.setLiquidTimeCounter(liquidId == MAGMA_ID ? 3 : 0);
        int amount = amount(tile);
        // A falling tile that landed (solid or full below) is no longer
        // falling; leaving the flag on froze the whole connected body,
        // because the volume solver skipped bodies containing falling water.
        if (tile.getLiquidState() == FALLING_STATE && y + 1 < world.tilesY) {
            Tile below = world.tiles[x + (y + 1) * world.tilesX];
            boolean landed = !canFlowInto(below)
                || (below.getLiquidId() == liquidId && amount(below) >= 8);
            if (landed) {
                tile.setLiquidState(SOURCE_STATE);
            }
        }
        // Flow down.
        if (y + 1 < world.tilesY) {
            Tile below = world.tiles[x + (y + 1) * world.tilesX];
            if (below.getLiquidId() != 0 && below.getLiquidId() != liquidId) {
                liquidCollide(x, y + 1);
                return;
            }
            if (canFlowInto(below)) {
                int belowAmount = below.getLiquidId() == liquidId ? amount(below) : 0;
                int move = Math.min(amount, 8 - belowAmount);
                if (move > 0) {
                    if (below.getBlockId() != 0) {
                        world.removeBlockIfUnstable(x, y + 1);
                    }
                    setAmount(below, liquidId, belowAmount + move, belowAmount == 0);
                    amount -= move;
                    setAmount(tile, liquidId, amount, false);
                    if (amount == 0) {
                        return;
                    }
                }
            }
        }
        // Pressure: a column of full tiles above pushes water sideways and
        // up, so connected vessels fill to one level and a given volume of
        // water really fills the container it is poured into.
        int pressure = 0;
        for (int py = y - 1; py >= 0 && pressure < 4; py--) {
            Tile above = world.tiles[x + py * world.tilesX];
            if (above.getLiquidId() == liquidId && amount(above) >= 8) {
                pressure++;
            } else {
                break;
            }
        }
        // Pressure also arrives through full neighbours in the same row.
        if (amount >= 6) {
            for (int dir = -1; dir <= 1; dir += 2) {
                int nx = x + dir;
                if (nx < 0 || nx >= world.tilesX) continue;
                Tile side = world.tiles[nx + y * world.tilesX];
                if (side.getLiquidId() != liquidId || amount(side) < 8) continue;
                int sidePressure = 0;
                for (int py = y - 1; py >= 0 && sidePressure < 4; py--) {
                    Tile aboveSide = world.tiles[nx + py * world.tilesX];
                    if (aboveSide.getLiquidId() == liquidId && amount(aboveSide) >= 8) {
                        sidePressure++;
                    } else break;
                }
                pressure = Math.max(pressure, sidePressure);
            }
        }
        if (amount >= 8 && y - 1 >= 0) {
            Tile above = world.tiles[x + (y - 1) * world.tilesX];
            boolean neighbourPressured = false;
            for (int dir = -1; dir <= 1; dir += 2) {
                int nx = x + dir;
                if (nx >= 0 && nx < world.tilesX) {
                    Tile side = world.tiles[nx + y * world.tilesX];
                    Tile sideAbove = world.tiles[nx + (y - 1) * world.tilesX];
                    if (side.getLiquidId() == liquidId && amount(side) >= 8
                        && sideAbove.getLiquidId() == liquidId && amount(sideAbove) >= 8) {
                        neighbourPressured = true;
                    }
                    // Pressure travels through a full row: a neighbour whose
                    // own column is tall pushes this tile upward too.
                    if (side.getLiquidId() == liquidId && amount(side) >= 8) {
                        int sidePressure = 0;
                        for (int py = y - 1; py >= 0 && sidePressure < 4; py--) {
                            Tile aboveSide = world.tiles[nx + py * world.tilesX];
                            if (aboveSide.getLiquidId() == liquidId && amount(aboveSide) >= 8) {
                                sidePressure++;
                            } else {
                                break;
                            }
                        }
                        if (sidePressure >= 1) {
                            neighbourPressured = true;
                        }
                    }
                }
            }
            if ((pressure >= 1 || neighbourPressured) && canFlowInto(above)
                && (above.getLiquidId() == 0 || above.getLiquidId() == liquidId)) {
                int aboveAmount = above.getLiquidId() == liquidId ? amount(above) : 0;
                if (aboveAmount < 8) {
                    int move = Math.min(8 - aboveAmount, Math.max(2, pressure * 2));
                    move = Math.min(move, amount);
                    setAmount(above, liquidId, aboveAmount + move, false);
                    amount -= move;
                    setAmount(tile, liquidId, amount, false);
                    if (amount == 0) {
                        return;
                    }
                }
            }
        }
        // Equalise sideways, half the difference per side per pass.
        int firstDir = ((x + y) & 1) == 0 ? -1 : 1;
        for (int d = 0; d < 2; d++) {
            int dir = d == 0 ? firstDir : -firstDir;
            if (amount <= 0) {
                break;
            }
            int nx = x + dir;
            if (nx < 0 || nx >= world.tilesX) {
                continue;
            }
            Tile side = world.tiles[nx + y * world.tilesX];
            if (side.getLiquidId() != 0 && side.getLiquidId() != liquidId) {
                liquidCollide(nx, y);
                continue;
            }
            if (!canFlowInto(side)) {
                continue;
            }
            int sideAmount = side.getLiquidId() == liquidId ? amount(side) : 0;
            // A lone eighth on a slope flows downhill instead of staying
            // behind as a thin line on every tile it crossed.
            boolean downhill = amount == 1 && sideAmount == 0 && y + 1 < world.tilesY
                && canFlowInto(world.tiles[nx + (y + 1) * world.tilesX])
                && world.tiles[nx + (y + 1) * world.tilesX].getLiquidId() == 0;
            if (downhill) {
                setAmount(side, liquidId, 1, false);
                amount = 0;
                setAmount(tile, liquidId, 0, false);
                break;
            }
            if (pressure > 0 && amount >= 6 && sideAmount < 8) {
                if (side.getBlockId() != 0) {
                    world.removeBlockIfUnstable(nx, y);
                }
                int move = Math.min(8 - sideAmount, amount);
                setAmount(side, liquidId, sideAmount + move, false);
                amount -= move;
                setAmount(tile, liquidId, amount, false);
            } else if (sideAmount < amount) {
                if (side.getBlockId() != 0) {
                    world.removeBlockIfUnstable(nx, y);
                }
                int move = Math.max(1, (amount - sideAmount + 1) / 2);
                move = Math.min(move, amount);
                setAmount(side, liquidId, sideAmount + move, false);
                amount -= move;
                setAmount(tile, liquidId, amount, false);
            }
        }
    }

    /**
     * Volume solver: each connected body of water is redistributed so it
     * fills the lowest tiles of its container first, exactly conserving
     * the total volume. This is what makes communicating vessels level
     * out and a poured volume fill the whole given space.
     */
    public void equalizeArea(int centerX, int centerY, int radius) {
        int x0 = Math.max(0, centerX - radius);
        int x1 = Math.min(world.tilesX - 1, centerX + radius);
        int y0 = Math.max(0, centerY - radius);
        int y1 = Math.min(world.tilesY - 1, centerY + radius);
        java.util.HashSet<Integer> visited = new java.util.HashSet<>();
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        java.util.ArrayList<Integer> body = new java.util.ArrayList<>();
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int start = x + y * world.tilesX;
                Tile startTile = world.tiles[start];
                if (startTile.getLiquidId() == 0 || visited.contains(start)) {
                    continue;
                }
                int liquidId = startTile.getLiquidId();
                body.clear();
                queue.clear();
                queue.add(start);
                visited.add(start);
                boolean falling = false;
                while (!queue.isEmpty() && body.size() < 20000) {
                    int i = queue.poll();
                    body.add(i);
                    Tile t = world.tiles[i];
                    if (t.getLiquidState() == FALLING_STATE) {
                        falling = true;
                    }
                    int tx = i % world.tilesX;
                    int ty = i / world.tilesX;
                    int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] d : dirs) {
                        int nx = tx + d[0];
                        int ny = ty + d[1];
                        if (nx < x0 || nx > x1 || ny < y0 || ny > y1) continue;
                        int ni = nx + ny * world.tilesX;
                        if (!visited.contains(ni)
                            && world.tiles[ni].getLiquidId() == liquidId) {
                            visited.add(ni);
                            queue.add(ni);
                        }
                    }
                }
                if (body.size() >= 20000) {
                    continue;
                }
                // Falling tiles keep flowing cell by cell; the rest of the
                // body still equalises instead of freezing with them.
                if (falling) {
                    body.removeIf(i -> world.tiles[i].getLiquidState() == FALLING_STATE);
                    if (body.isEmpty()) {
                        continue;
                    }
                }
                // Also include empty tiles the body can spread into at its
                // own level and below, so volume can claim the full space.
                java.util.HashSet<Integer> space = new java.util.HashSet<>(body);
                for (int i : body) {
                    int tx = i % world.tilesX;
                    int ty = i / world.tilesX;
                    int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] d : dirs) {
                        int nx = tx + d[0];
                        int ny = ty + d[1];
                        if (nx < x0 || nx > x1 || ny < y0 || ny > y1) continue;
                        Tile t = world.tiles[nx + ny * world.tilesX];
                        if (t.getLiquidId() == 0 && canFlowInto(t)) {
                            // Empty air above the surface is not part of the
                            // volume: including it spread the remainder over
                            // surface tiles and left air bubbles inside.
                            // Enclosed pockets (something above) still count.
                            if (d[1] == -1 && ny - 1 >= 0) {
                                Tile aboveEmpty = world.tiles[nx + (ny - 1) * world.tilesX];
                                boolean openSides = nx - 1 >= 0 && nx + 1 < world.tilesX
                                    && world.tiles[nx - 1 + ny * world.tilesX].getLiquidId() == 0
                                    && canFlowInto(world.tiles[nx - 1 + ny * world.tilesX])
                                    && world.tiles[nx + 1 + ny * world.tilesX].getLiquidId() == 0
                                    && canFlowInto(world.tiles[nx + 1 + ny * world.tilesX]);
                                if (aboveEmpty.getLiquidId() == 0 && canFlowInto(aboveEmpty)
                                    && openSides) {
                                    continue;
                                }
                            }
                            space.add(nx + ny * world.tilesX);
                        }
                    }
                }
                int total = 0;
                for (int i : body) {
                    total += amount(world.tiles[i]);
                }
                java.util.ArrayList<Integer> sorted = new java.util.ArrayList<>(space);
                sorted.sort((a, b) -> {
                    int ay = a / world.tilesX;
                    int by = b / world.tilesX;
                    return ay != by ? by - ay : a - b;
                });
                int index = 0;
                while (index < sorted.size()) {
                    int levelY = sorted.get(index) / world.tilesX;
                    int levelEnd = index;
                    while (levelEnd < sorted.size()
                        && sorted.get(levelEnd) / world.tilesX == levelY) {
                        levelEnd++;
                    }
                    int levelCount = levelEnd - index;
                    int levelTotal = Math.min(total, levelCount * 8);
                    total -= levelTotal;
                    // Same level shares the remainder evenly: one surface.
                    for (int k = index; k < levelEnd; k++) {
                        int fill = levelTotal / levelCount
                            + ((k - index) < levelTotal % levelCount ? 1 : 0);
                        int i = sorted.get(k);
                        if (fill > 0 && world.tiles[i].getBlockId() != 0) {
                            world.removeBlockIfUnstable(i % world.tilesX, i / world.tilesX);
                        }
                        setAmount(world.tiles[i], liquidId, fill, false);
                    }
                    index = levelEnd;
                }
            }
        }
    }

    /** Settles generated liquid at world creation by flowing it downward. */
    public void updateLiquidRecursive(int x, int y, Tile tile) {
        for (int i = 0; i < 64 && tile.getLiquidId() != 0; i++) {
            int before = amount(tile);
            updateLiquid(x, y, tile);
            if (tile.getLiquidId() == 0 || amount(tile) == before) {
                break;
            }
        }
        if (y + 1 < world.tilesY) {
            Tile below = world.tiles[x + (y + 1) * world.tilesX];
            if (below.getLiquidId() == tile.getLiquidId() && below.getLiquidId() != 0
                && below.getLiquidState() == FALLING_STATE) {
                updateLiquidRecursive(x, y + 1, below);
            }
        }
    }

    private void checkSourceSpecial(int x, int y, Tile tile) {
        if (tile.getLiquidState() == FALLING_STATE) {
            if (y - 1 > 0) {
                Tile above = world.tiles[x + (y - 1) * world.tilesX];
                if (above.getLiquidId() == 0) {
                    tile.setLiquidId(0);
                }
            }
            return;
        }
        boolean leftHigher = false;
        boolean rightHigher = false;
        if (x - 1 > 0) {
            Tile left = world.tiles[x - 1 + y * world.tilesX];
            if (left.getLiquidId() != 0 && tile.getLiquidState() < left.getLiquidState()) {
                leftHigher = true;
            }
        }
        if (x + 1 < world.tilesX) {
            Tile right = world.tiles[x + 1 + y * world.tilesX];
            if (right.getLiquidId() != 0 && tile.getLiquidState() < right.getLiquidState()) {
                rightHigher = true;
            }
        }
        if (!leftHigher && !rightHigher) {
            if (tile.getLiquidState() == 0) {
                tile.setLiquidId(0);
            } else {
                tile.setLiquidState(tile.getLiquidState() - 1);
            }
        }
    }

    private void checkSource(int x, int y, Tile tile) {
        if (tile.getLiquidState() == FALLING_STATE) {
            if (y - 1 > 0) {
                Tile above = world.tiles[x + (y - 1) * world.tilesX];
                if (above.getLiquidId() == 0) {
                    tile.setLiquidId(0);
                }
            }
            return;
        }
        boolean leftHigher = false;
        boolean rightHigher = false;
        Tile left = null;
        if (x - 1 > 0) {
            left = world.tiles[x - 1 + y * world.tilesX];
            if (left.getLiquidId() != 0 && tile.getLiquidState() < left.getLiquidState()) {
                leftHigher = true;
            }
        }
        if (x + 1 < world.tilesX) {
            Tile right = world.tiles[x + 1 + y * world.tilesX];
            if (right.getLiquidId() != 0 && tile.getLiquidState() < right.getLiquidState()) {
                rightHigher = true;
            }
        }
        if (!leftHigher && !rightHigher) {
            if (tile.getLiquidState() == 0) {
                tile.setLiquidId(0);
            } else {
                tile.setLiquidState(tile.getLiquidState() - 1);
                if (left != null && left.getLiquidId() != 0 && prevLiquidState == tile.getLiquidState()) {
                    if (prevLiquidState <= 0) {
                        prevLiquidState = -1;
                    } else {
                        prevLiquidState -= 1;
                    }
                    checkSource(x - 1, y, left);
                }
            }
        }
    }

    private void checkSideLiquid(Tile tile, int x, int y, int side) {
        Tile neighbour = world.tiles[x + y * world.tilesX];
        if (neighbour.getLiquidId() != 0) {
            if (neighbour.getLiquidId() != tile.getLiquidId()) {
                liquidCollide(x, y);
            } else if (neighbour.getLiquidState() < tile.getLiquidState() - 1) {
                if (tile.getLiquidState() == FALLING_STATE) {
                    if (neighbour.getLiquidState() != BEGIN_STATE) {
                        neighbour.setLiquidState(BEGIN_STATE);
                    }
                } else {
                    tile.setLiquidState(tile.getLiquidState() - 1);
                    if (neighbour.getLiquidId() == WATER_ID) {
                        neighbour.setLiquidTimeCounter(1);
                    } else if (neighbour.getLiquidId() == MAGMA_ID) {
                        neighbour.setLiquidTimeCounter(4);
                    }
                    if (side == 0) {
                        neighbour.setLiquidTimeCounter(neighbour.getLiquidTimeCounter() - 1);
                    }
                }
            }
        } else if (!hasLiquidOrSolidBlock(neighbour)) {
            neighbour.setLiquidId(tile.getLiquidId());
            tile.setLiquidState(tile.getLiquidState() - 1);
            if (neighbour.getLiquidState() == SOURCE_STATE) {
                neighbour.setLiquidState(BEGIN_STATE);
            }
            if (neighbour.getLiquidId() == WATER_ID) {
                neighbour.setLiquidTimeCounter(1);
            } else if (neighbour.getLiquidId() == MAGMA_ID) {
                neighbour.setLiquidTimeCounter(4);
            }
            if (side == 0) {
                neighbour.setLiquidTimeCounter(neighbour.getLiquidTimeCounter() - 1);
            }
            if (neighbour.getBlockId() != 0) {
                world.removeBlockIfUnstable(x, y);
            }
        }
    }

    private void liquidCollide(int x, int y) {
        Tile tile = world.tiles[x + y * world.tilesX];
        Block block = Block.BLOCKS[tile.getBlockId()];
        if (block != null && block.strength == Float.MAX_VALUE) {
            world.removeLiquid(x, y);
            return;
        }
        if (block != null) {
            world.removeBlock(x, y, block);
        }
        if (tile.getLiquidId() == MAGMA_ID && tile.getLiquidState() == SOURCE_STATE) {
            world.setBlock(x, y, Block.OBSIDIAN);
        } else {
            world.setBlock(x, y, Block.COBBLESTONE);
        }
    }

    private boolean hasLiquidOrSolidBlock(Tile tile) {
        if (tile.getLiquidId() != 0) {
            return true;
        }
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block != null && block.hard) {
                return true;
            }
        }
        return false;
    }
}
