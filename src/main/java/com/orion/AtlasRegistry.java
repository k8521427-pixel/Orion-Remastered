package com.orion;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.HashMap;
import java.util.Map;

public final class AtlasRegistry {
    public static final class Region {
        public final TextureRegion texture;
        public final int frameX;
        public final int frameY;
        public final int frameWidth;
        public final int frameHeight;
        public final int baseWidth;
        public final int baseHeight;
        public final TextureRegion[] cells;
        /** X offset inside the tile where each variant cell starts (trimmed sprites). */
        public final int[] cellOffsets;
        /** Original (unscaled) width of each variant cell. */
        public final int[] cellWidths;
        public final TextureRegion[][] grid;

        Region(TextureRegion texture, int frameX, int frameY, int frameWidth, int frameHeight, int baseWidth, int baseHeight, TextureRegion[] cells, int[] cellOffsets, int[] cellWidths, TextureRegion[][] grid) {
            this.texture = texture;
            this.frameX = frameX;
            this.frameY = frameY;
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
            this.baseWidth = baseWidth;
            this.baseHeight = baseHeight;
            this.cells = cells;
            this.cellOffsets = cellOffsets;
            this.cellWidths = cellWidths;
            this.grid = grid;
        }
    }

    /**
     * Block/wall strips hold 4 random variants of 32x32 with 1px gaps (33px pitch);
     * the original picks the variant from blockData bits 6-7 or the wall texture index.
     */
    public static TextureRegion variant(Region region, int index) {
        if (region == null) {
            return null;
        }
        if (region.cells == null) {
            return region.texture;
        }
        return region.cells[Math.abs(index) & 3];
    }

    private final Map<String, Region> regions = new HashMap<>();
    private final Map<String, Texture> textures = new HashMap<>();

    private static final String[] ATLASES = {
        "tiles", "player", "items", "npc", "earth_sky", "earth_mobs",
        "earth_unique_mobs", "general_mobs", "projectiles", "effects",
        "colliders", "fly_ship"
    };

    /** Tiles atlas is auto-upscaled by this factor at load (smooth, no pixels). */
    private static final int TILE_UPSCALE = 4;

    public AtlasRegistry(String convertedRoot) {
        JsonReader reader = new JsonReader();
        for (String atlasName : ATLASES) {
            FileHandle file = Gdx.files.internal(convertedRoot + "/atlases/" + atlasName + ".json");
            if (!file.exists()) continue;
            JsonValue root = reader.parse(file);
            String image = root.getString("image");
            boolean upscale = atlasName.equals("tiles");
            int scale = upscale ? TILE_UPSCALE : 1;
            Pixmap tilesPixmap = upscale
                ? new Pixmap(Gdx.files.internal(convertedRoot + "/atlases/" + image)) : null;
            Texture texture;
            if (upscale) {
                texture = upscaleTilesAtlas(
                    Gdx.files.internal(convertedRoot + "/atlases/" + image), root);
            } else {
                texture = new Texture(Gdx.files.internal(convertedRoot + "/atlases/" + image));
            }
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            textures.put(image, texture);
            for (JsonValue sub = root.get("regions").child; sub != null; sub = sub.next) {
                int x = sub.getInt("x");
                int y = sub.getInt("y");
                int w = sub.getInt("width");
                int h = sub.getInt("height");
                int fx = sub.has("frameX") ? sub.getInt("frameX") : 0;
                int fy = sub.has("frameY") ? sub.getInt("frameY") : 0;
                int fw = sub.has("frameWidth") ? sub.getInt("frameWidth") : w;
                int fh = sub.has("frameHeight") ? sub.getInt("frameHeight") : h;
                String name = sub.getString("name");
                int sourceWidth = (name.startsWith("block_") || name.startsWith("wall_"))
                    && h == 32 && fw > 32 && w >= 32 ? 32 : w;
                TextureRegion[] cells = null;
                int[] cellOffsets = null;
                int[] cellWidths = null;
                if (sourceWidth == 32 && fw > 32) {
                    int count = Math.min(4, 1 + (fw - 32) / 33);
                    cells = new TextureRegion[4];
                    cellOffsets = new int[4];
                    cellWidths = new int[4];
                    // Trimmed strips (flowers, tall grass) pack each variant
                    // individually, so variant boundaries sit in the empty
                    // columns between sprites, not on a fixed 33px pitch.
                    // Find those gaps in the alpha channel; a fixed pitch
                    // pulls a piece of the next flower into the cell.
                    int[] bounds = variantBounds(tilesPixmap, x, y, w, h, count, fx);
                    for (int i = 0; i < 4; i++) {
                        int start = bounds[i % count];
                        int end = bounds[(i % count) + 1];
                        cellOffsets[i] = 0;
                        cellWidths[i] = Math.max(1, end - start);
                        cells[i] = sub(texture, (x + start) * scale, y * scale,
                            Math.max(1, end - start) * scale, h * scale, scale);
                    }
                }
                TextureRegion[][] grid = null;
                if ((name.startsWith("block_") || name.startsWith("wall_")) && w > 32 && h > 32
                    && (w - 32) % 33 == 0 && (h - 32) % 33 == 0) {
                    int cols = 1 + (w - 32) / 33;
                    int rows = 1 + (h - 32) / 33;
                    grid = new TextureRegion[rows][cols];
                    for (int r = 0; r < rows; r++) {
                        for (int c = 0; c < cols; c++) {
                            grid[r][c] = sub(texture, (x + c * 33) * scale,
                                (y + r * 33) * scale, 32 * scale, 32 * scale, scale);
                        }
                    }
                }
                regions.put(name, new Region(
                    sub(texture, x * scale, y * scale, sourceWidth * scale, h * scale, scale),
                    fx, fy, fw, fh, sourceWidth, h, cells, cellOffsets, cellWidths, grid));
                regions.put(file.nameWithoutExtension() + "/" + name, regions.get(name));
            }
        }
    }

    /**
     * Auto-upscale: every block/wall cell of the tiles atlas is bilinearly
     * upscaled TILE_UPSCALE times on its own (edge pixels clamped), so the
     * game draws smooth textures instead of visible pixels and neighbouring
     * variants never bleed into each other. Layout is unchanged, just scaled.
     */
    /** Boundaries between packed variants: empty-column gaps near each pitch. */
    private static int[] variantBounds(Pixmap pixmap, int x, int y, int w, int h, int count, int fx) {
        int[] bounds = new int[count + 1];
        bounds[0] = 0;
        bounds[count] = w;
        if (pixmap == null || fx == 0) {
            for (int i = 1; i < count; i++) {
                bounds[i] = Math.min(w, i * 33);
            }
            return bounds;
        }
        boolean[] empty = new boolean[w];
        for (int cx = 0; cx < w; cx++) {
            empty[cx] = true;
            for (int cy = 0; cy < h; cy++) {
                if ((pixmap.getPixel(x + cx, y + cy) & 0xFF) != 0) {
                    empty[cx] = false;
                    break;
                }
            }
        }
        for (int i = 1; i < count; i++) {
            int expected = i * 33 + fx;
            int best = Math.max(1, Math.min(w - 1, expected));
            int bestScore = -1;
            for (int cx = Math.max(1, expected - 14); cx < Math.min(w - 1, expected + 14); cx++) {
                if (!empty[cx]) {
                    continue;
                }
                int run = 0;
                while (cx + run < w && empty[cx + run]) {
                    run++;
                }
                int score = run * 100 - Math.abs(cx - expected);
                if (score > bestScore) {
                    bestScore = score;
                    best = cx + run / 2;
                }
            }
            bounds[i] = Math.max(bounds[i - 1] + 1, Math.min(w - 1, best));
        }
        return bounds;
    }

    private static Texture upscaleTilesAtlas(FileHandle imageFile, JsonValue root) {
        // Disk cache: upscaling every launch costs ~400 ms and memory.
        java.io.File cacheDir = new java.io.File(System.getProperty("user.home"), ".orion-cache");
        java.io.File cache = new java.io.File(cacheDir, "tiles-x4.png");
        if (cache.isFile() && cache.length() > 0) {
            try {
                Texture cached = new Texture(new FileHandle(cache));
                System.out.println("ORION tiles upscale from cache");
                return cached;
            } catch (Exception e) {
                System.out.println("ORION tiles cache unreadable, rebuilding: " + e);
            }
        }
        Pixmap src = new Pixmap(imageFile);
        int scale = TILE_UPSCALE;
        Pixmap dst = new Pixmap(src.getWidth() * scale, src.getHeight() * scale,
            Pixmap.Format.RGBA8888);
        dst.setFilter(Pixmap.Filter.BiLinear);
        dst.setBlending(Pixmap.Blending.None);
        long upscaleStart = System.currentTimeMillis();
        for (JsonValue sub = root.get("regions").child; sub != null; sub = sub.next) {
            int x = sub.getInt("x");
            int y = sub.getInt("y");
            int w = sub.getInt("width");
            int h = sub.getInt("height");
            String name = sub.getString("name");
            boolean strip = (name.startsWith("block_") || name.startsWith("wall_"));
            if (strip && h == 32 && w > 32) {
                for (int cx = x; cx < x + w; cx += 33) {
                    upscaleSegment(src, dst, cx, y, Math.min(32, x + w - cx), h, scale);
                }
            } else if (strip && w > 32 && h > 32 && (w - 32) % 33 == 0 && (h - 32) % 33 == 0) {
                for (int cy = y; cy < y + h; cy += 33) {
                    for (int cx = x; cx < x + w; cx += 33) {
                        upscaleSegment(src, dst, cx, cy, 32, 32, scale);
                    }
                }
            } else {
                upscaleSegment(src, dst, x, y, w, h, scale);
            }
        }
        System.out.println("ORION tiles auto-upscale x" + scale + " in "
            + (System.currentTimeMillis() - upscaleStart) + " ms");
        try {
            cacheDir.mkdirs();
            com.badlogic.gdx.graphics.PixmapIO.writePNG(new FileHandle(cache), dst);
        } catch (Exception e) {
            System.out.println("ORION tiles cache write failed: " + e);
        }
        Texture texture = new Texture(dst);
        src.dispose();
        dst.dispose();
        return texture;
    }

    /**
     * Bilinear upscale of one segment via the native Pixmap scaler. The
     * previous per-pixel Java loop took so long on Windows that the game
     * window was reported as not responding during startup.
     */
    private static void upscaleSegment(Pixmap src, Pixmap dst, int sx, int sy, int w, int h, int scale) {
        dst.drawPixmap(src, sx, sy, w, h, sx * scale, sy * scale, w * scale, h * scale);
    }

    public Region get(String name) {
        return regions.get(name);
    }

    /**
     * Half-texel inset (half an original texel, scaled) keeps bilinear
     * filtering from picking up neighbouring atlas cells at the edges.
     */
    private static TextureRegion sub(Texture texture, int x, int y, int w, int h, int scale) {
        float tw = texture.getWidth();
        float th = texture.getHeight();
        float inset = 0.5f * scale;
        TextureRegion region = new TextureRegion(texture, (x + inset) / tw, (y + inset) / th,
            (x + w - inset) / tw, (y + h - inset) / th);
        return region;
    }

    /** Base region names (without the "atlas/" prefix), e.g. all item icons. */
    public java.util.List<String> baseNames() {
        java.util.List<String> list = new java.util.ArrayList<>();
        for (String key : regions.keySet()) {
            if (key.indexOf('/') < 0) {
                list.add(key);
            }
        }
        return list;
    }

    public int size() {
        return regions.size();
    }

    public void dispose() {
        for (Texture texture : textures.values()) {
            texture.dispose();
        }
        textures.clear();
        regions.clear();
    }
}
