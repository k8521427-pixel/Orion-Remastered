package com.orion;

/**
 * Port of orion.lighting.LightManager with a scaled-up and smoother falloff:
 * natural light radius 17, block lights radius x2, float propagation
 * (open air step 1, opaque blocks/walls/liquids step 1.5), so the darkness
 * gradient spreads far below the surface instead of cutting off after a few tiles.
 * Toggled off with F4.
 */
public final class Lighting {
    public static final float NATURAL_RADIUS = 17f;
    public static final float MAGMA_RADIUS = 18f;
    public static final int MAGMA_COLOR = 16744448;
    public static final float MAGMA_LIGHTNESS = 0.8f;
    private static final int MARGIN = 32;
    private static final float OPEN_STEP = 1f;
    private static final float SOLID_STEP = 1.5f;
    private static final float BRIGHTNESS = 1.0f;

    public boolean enabled = true;
    public int naturalColor = 0xFFFFFF;
    public float naturalLightness = 1f;

    private final World world;
    private int rectX0;
    private int rectY0;
    private int rectW;
    private int rectH;
    private int[] result = new int[0];
    private float[] natLevel = new float[0];
    private float[] blkLevel = new float[0];
    private int[] blkColor = new int[0];
    private float[] blkLightness = new float[0];
    private float[] blkRadius = new float[0];
    private int[] queue = new int[0];
    private final int[] skyTop;

    public Lighting(World world) {
        this.world = world;
        this.skyTop = new int[world.tilesX];
    }

    /** Port of the natural light part of EarthWorld.update: color and lightness by game time. */
    public void updateNaturalLight(float gameTime) {
        if (gameTime > 300000f && gameTime <= 330000f) {
            float t = (gameTime - 300000f) / 30000f;
            naturalColor = interpolateColor(16777215, 15362606, t);
            naturalLightness = 0.1f + 0.2f * t;
        } else if (gameTime > 330000f && gameTime <= 480000f) {
            float t = (gameTime - 330000f) / 150000f;
            naturalColor = interpolateColor(15362606, 16777215, t);
            naturalLightness = 0.3f + 0.7f * t;
        } else if (gameTime > 480000f && gameTime <= 1140000f) {
            naturalColor = 16777215;
            naturalLightness = 1f;
        } else if (gameTime > 1140000f && gameTime <= 1200000f) {
            float t = (gameTime - 1140000f) / 60000f;
            naturalColor = interpolateColor(16777215, 16544843, t);
            naturalLightness = 1f - 0.2f * t;
        } else if (gameTime > 1200000f && gameTime <= 1320000f) {
            float t = (gameTime - 1200000f) / 120000f;
            naturalColor = interpolateColor(16544843, 16777215, t);
            naturalLightness = 0.8f - 0.7f * t;
        } else {
            naturalColor = 16777215;
            naturalLightness = 0.1f;
        }
    }

    private static int interpolateColor(int color1, int color2, float t) {
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;
        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return r << 16 | g << 8 | b;
    }

    public int getLight(int tileX, int row) {
        if (!enabled) {
            return 0xFFFFFFFF;
        }
        int lx = tileX - rectX0;
        int ly = row - rectY0;
        if (lx < 0 || ly < 0 || lx >= rectW || ly >= rectH) {
            return 0xFFFFFFFF;
        }
        return result[lx + ly * rectW];
    }

    public void compute(int minX, int maxX, int minRow, int maxRow) {
        if (!enabled) {
            return;
        }
        int x0 = Math.max(0, minX - MARGIN);
        int y0 = Math.max(0, minRow - MARGIN);
        int x1 = Math.min(world.tilesX, maxX + MARGIN);
        int y1 = Math.min(world.tilesY, maxRow + MARGIN);
        int w = x1 - x0;
        int h = y1 - y0;
        if (w <= 0 || h <= 0) {
            rectW = 0;
            rectH = 0;
            return;
        }
        int size = w * h;
        if (result.length < size) {
            result = new int[size];
            natLevel = new float[size];
            blkLevel = new float[size];
            blkColor = new int[size];
            blkLightness = new float[size];
            blkRadius = new float[size];
            queue = new int[size * 8];
        }
        rectX0 = x0;
        rectY0 = y0;
        rectW = w;
        rectH = h;
        java.util.Arrays.fill(natLevel, 0, size, 0f);
        java.util.Arrays.fill(blkLevel, 0, size, 0f);

        for (int x = x0; x < x1; x++) {
            int top = world.tilesY;
            for (int row = 0; row < world.tilesY; row++) {
                // Water does not block the sky: a lake surface is still
                // outdoors, so daylight reaches into the water.
                Tile skyTile = world.tiles[x + row * world.tilesX];
                if (!isOpen(skyTile) && skyTile.getLiquidId() != Liquids.WATER_ID) {
                    top = row;
                    break;
                }
            }
            skyTop[x] = top;
        }

        int head = 0;
        int tail = 0;
        for (int row = y0; row < y1; row++) {
            int rowOffset = (row - y0) * w;
            for (int x = x0; x < x1; x++) {
                int i = rowOffset + x - x0;
                if (row < skyTop[x] && natLevel[i] < NATURAL_RADIUS) {
                    natLevel[i] = NATURAL_RADIUS;
                    queue = ensureQueue(queue, tail + 1);
                    queue[tail++] = i;
                }
            }
        }
        while (head < tail) {
            int i = queue[head++];
            float level = natLevel[i];
            int lx = i % w;
            int ly = i / w;
            if (lx > 0) {
                tail = spreadNatural(x0 + lx - 1, y0 + ly, i - 1, level, tail, x0, y0, w, h);
            }
            if (lx + 1 < w) {
                tail = spreadNatural(x0 + lx + 1, y0 + ly, i + 1, level, tail, x0, y0, w, h);
            }
            if (ly > 0) {
                tail = spreadNatural(x0 + lx, y0 + ly - 1, i - w, level, tail, x0, y0, w, h, 1.9f);
            }
            if (ly + 1 < h) {
                tail = spreadNatural(x0 + lx, y0 + ly + 1, i + w, level, tail, x0, y0, w, h);
            }
        }

        head = 0;
        tail = 0;
        for (int row = y0; row < y1; row++) {
            int rowOffset = (row - y0) * w;
            for (int x = x0; x < x1; x++) {
                Tile tile = world.tiles[x + row * world.tilesX];
                float radius;
                int color;
                float lightness;
                if (tile.getLiquidId() == Liquids.MAGMA_ID) {
                    radius = MAGMA_RADIUS;
                    color = MAGMA_COLOR;
                    lightness = MAGMA_LIGHTNESS;
                } else {
                    int id = tile.getBlockId();
                    int baseRadius = lightRadius(id);
                    if (baseRadius <= 0) {
                        continue;
                    }
                    radius = baseRadius * 2f;
                    color = lightColor(id);
                    lightness = lightLightness(id);
                }
                int i = rowOffset + x - x0;
                blkLevel[i] = radius;
                blkColor[i] = color;
                blkLightness[i] = lightness;
                blkRadius[i] = radius;
                queue = ensureQueue(queue, tail + 1);
                queue[tail++] = i;
            }
        }
        while (head < tail) {
            int i = queue[head++];
            float level = blkLevel[i];
            int lx = i % w;
            int ly = i / w;
            tail = spreadBlock(x0 + lx - 1, y0 + ly, i - 1, level, tail, x0, y0, w, h, i);
            tail = spreadBlock(x0 + lx + 1, y0 + ly, i + 1, level, tail, x0, y0, w, h, i);
            tail = spreadBlock(x0 + lx, y0 + ly - 1, i - w, level, tail, x0, y0, w, h, i, 1.9f);
            tail = spreadBlock(x0 + lx, y0 + ly + 1, i + w, level, tail, x0, y0, w, h, i);
        }

        for (int i = 0; i < size; i++) {
            float fr = 0f;
            float fg = 0f;
            float fb = 0f;
            if (natLevel[i] > 0f) {
                float n = natLevel[i] / NATURAL_RADIUS;
                if (n > 1f) {
                    n = 1f;
                }
                float f = naturalLightness * (float) Math.sqrt(n);
                fr += f * ((naturalColor >> 16) & 0xFF);
                fg += f * ((naturalColor >> 8) & 0xFF);
                fb += f * (naturalColor & 0xFF);
            }
            if (blkLevel[i] > 0f) {
                float b = blkLevel[i] / blkRadius[i];
                if (b > 1f) {
                    b = 1f;
                }
                float f = blkLightness[i] * b;
                fr += f * ((blkColor[i] >> 16) & 0xFF);
                fg += f * ((blkColor[i] >> 8) & 0xFF);
                fb += f * (blkColor[i] & 0xFF);
            }
            fr *= BRIGHTNESS;
            fg *= BRIGHTNESS;
            fb *= BRIGHTNESS;
            int r = fr > 255f ? 255 : (int) fr;
            int g = fg > 255f ? 255 : (int) fg;
            int b = fb > 255f ? 255 : (int) fb;
            result[i] = 0xFF000000 | r << 16 | g << 8 | b;
        }
    }

    private static int[] ensureQueue(int[] queue, int needed) {
        if (needed <= queue.length) {
            return queue;
        }
        int length = queue.length;
        while (length < needed) {
            length *= 2;
        }
        return java.util.Arrays.copyOf(queue, length);
    }

    private int spreadNatural(int x, int row, int i, float fromLevel, int tail, int x0, int y0, int w, int h) {
        return spreadNatural(x, row, i, fromLevel, tail, x0, y0, w, h, 1f);
    }

    private int spreadNatural(int x, int row, int i, float fromLevel, int tail, int x0, int y0, int w, int h,
                              float stepScale) {
        int lx = x - x0;
        int ly = row - y0;
        if (lx < 0 || ly < 0 || lx >= w || ly >= h) {
            return tail;
        }
        Tile target = world.tiles[x + row * world.tilesX];
        float step = (target.getLiquidId() == Liquids.WATER_ID ? 0.55f
            : isOpen(target) ? OPEN_STEP : SOLID_STEP) * stepScale;
        float level = fromLevel - step;
        if (level <= 0.05f || level <= natLevel[i]) {
            return tail;
        }
        natLevel[i] = level;
        queue = ensureQueue(queue, tail + 1);
        queue[tail++] = i;
        return tail;
    }

    private int spreadBlock(int x, int row, int i, float fromLevel, int tail, int x0, int y0, int w, int h, int source) {
        return spreadBlock(x, row, i, fromLevel, tail, x0, y0, w, h, source, 1f);
    }

    private int spreadBlock(int x, int row, int i, float fromLevel, int tail, int x0, int y0, int w, int h, int source,
                            float stepScale) {
        int lx = x - x0;
        int ly = row - y0;
        if (lx < 0 || ly < 0 || lx >= w || ly >= h) {
            return tail;
        }
        float level = fromLevel
            - (isOpen(world.tiles[x + row * world.tilesX]) ? OPEN_STEP : SOLID_STEP) * stepScale;
        if (level <= 0.05f || level <= blkLevel[i]) {
            return tail;
        }
        blkLevel[i] = level;
        blkColor[i] = blkColor[source];
        blkLightness[i] = blkLightness[source];
        blkRadius[i] = blkRadius[source];
        queue = ensureQueue(queue, tail + 1);
        queue[tail++] = i;
        return tail;
    }

    /** Original LightManager.fillLightsInfo openness test. */
    private boolean isOpen(Tile tile) {
        if (tile.getWallId() != 0) {
            Wall wall = Wall.WALLS[tile.getWallId()];
            if (wall != null && wall.opaque) {
                return false;
            }
        }
        if (tile.getBlockId() != 0) {
            Block block = Block.BLOCKS[tile.getBlockId()];
            if (block != null && block.opaque) {
                return false;
            }
        }
        return tile.getLiquidId() == 0 || tile.getLiquidState() < 7;
    }

    private static int lightRadius(int blockId) {
        switch (blockId) {
            case 9: return 8;
            case 13: return 12;
            case 46: return 12;
            case 53: return 12;
            case 54: return 9;
            case 67: return 14;
            case 71:
            case 72: return 10;
            case 74: return 8;
            case 77: return 12;
            case 78: return 12;
            case 80: return 6;
            case 84: return 9;
            case 88: return 6;
            case 108: return 14;
            case 122: return 12;
            case 146:
            case 147: return 14;
            default: return 0;
        }
    }

    private static int lightColor(int blockId) {
        switch (blockId) {
            case 9:
            case 13: return 16747520;
            case 71: return 7033343;
            case 72: return 54030;
            case 74: return 13631318;
            case 77: return 5029375;
            case 78: return 5035519;
            case 80:
            case 84: return 15708700;
            case 88: return 452345;
            default: return 16777215;
        }
    }

    private static float lightLightness(int blockId) {
        switch (blockId) {
            case 53:
            case 46:
            case 122:
            case 146:
            case 147: return 0.9f;
            case 54: return 0.7f;
            case 108: return 1f;
            case 67: return 0.9f;
            case 9: return 0.7f;
            case 13: return 0.8f;
            case 71:
            case 72: return 0.7f;
            case 74: return 0.7f;
            case 77: return 0.9f;
            case 78: return 0.9f;
            case 80: return 0.4f;
            case 84: return 0.7f;
            case 88: return 0.4f;
            default: return 0.9f;
        }
    }
}
