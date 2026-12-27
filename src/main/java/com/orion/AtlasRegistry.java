package com.orion;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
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
        public final TextureRegion[][] grid;

        Region(TextureRegion texture, int frameX, int frameY, int frameWidth, int frameHeight, int baseWidth, int baseHeight, TextureRegion[] cells, TextureRegion[][] grid) {
            this.texture = texture;
            this.frameX = frameX;
            this.frameY = frameY;
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
            this.baseWidth = baseWidth;
            this.baseHeight = baseHeight;
            this.cells = cells;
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

    public AtlasRegistry(String convertedRoot) {
        JsonReader reader = new JsonReader();
        for (String atlasName : ATLASES) {
            FileHandle file = Gdx.files.internal(convertedRoot + "/atlases/" + atlasName + ".json");
            if (!file.exists()) continue;
            JsonValue root = reader.parse(file);
            String image = root.getString("image");
            Texture texture = new Texture(Gdx.files.internal(convertedRoot + "/atlases/" + image));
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
                int textureY = y;
                int sourceWidth = (name.startsWith("block_") || name.startsWith("wall_"))
                    && h == 32 && fw > 32 && w >= 32 ? 32 : w;
                TextureRegion[] cells = null;
                if (sourceWidth == 32 && fw > 32) {
                    int count = Math.min(4, 1 + (fw - 32) / 33);
                    cells = new TextureRegion[4];
                    for (int i = 0; i < 4; i++) {
                        int cellX = x + (i % count) * 33;
                        int visibleOffset = Math.max(0, -fx - (i % count) * 33);
                        int cellWidth = Math.min(32 - visibleOffset, w - Math.max(0, (i % count) * 33 + fx));
                        cells[i] = sub(texture, cellX + visibleOffset, textureY,
                            Math.max(1, cellWidth), h);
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
                            grid[r][c] = sub(texture, x + c * 33, textureY + r * 33, 32, 32);
                        }
                    }
                }
                regions.put(name, new Region(sub(texture, x, textureY, sourceWidth, h), fx, fy, fw, fh, sourceWidth, h, cells, grid));
                regions.put(file.nameWithoutExtension() + "/" + name, regions.get(name));
            }
        }
    }

    public Region get(String name) {
        return regions.get(name);
    }

    /** Half-texel inset keeps bilinear filtering from picking up neighbouring atlas cells. */
    private static TextureRegion sub(Texture texture, int x, int y, int w, int h) {
        float tw = texture.getWidth();
        float th = texture.getHeight();
        return new TextureRegion(texture, (x + 0.5f) / tw, (y + 0.5f) / th, (x + w - 0.5f) / tw, (y + h - 0.5f) / th);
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
