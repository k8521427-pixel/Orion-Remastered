package com.orion;

/** Headless regression tests: run with java -cp classes:deps com.orion.OrionTests */
public final class OrionTests {
    private static int failures;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        Block.staticInit();
        // Stone must be a pickaxe material so mining is fast with a pickaxe.
        check("stone pickaxe material", Block.STONE.material == 2);
        check("turf does not fall type", Block.GRASS != Block.SAND && Block.CLAY.id != Block.SAND.id);

        World world = new World();
        boolean pond = false;
        for (int x = 0; x < world.tilesX && !pond; x++) {
            for (int y = 35; y <= 60; y++) {
                if (world.tiles[x + y * world.tilesX].getLiquidId() == Liquids.WATER_ID) {
                    pond = true;
                    break;
                }
            }
        }
        check("surface pond exists", pond);

        // U-tube: water poured in the left arm must rise in the right arm.
        World u = new World();
        u.reset();
        for (int y = 40; y <= 46; y++) {
            for (int x = 99; x <= 105; x++) {
                u.tiles[x + y * u.tilesX].setBlockId(Block.STONE.id);
            }
        }
        for (int y = 40; y <= 45; y++) {
            u.tiles[100 + y * u.tilesX].setBlockId(0);
            u.tiles[104 + y * u.tilesX].setBlockId(0);
        }
        for (int x = 100; x <= 104; x++) {
            u.tiles[x + 45 * u.tilesX].setBlockId(0);
        }
        for (int y = 40; y <= 45; y++) {
            u.setLiquid(100, y, Liquids.WATER_ID);
        }
        for (int pass = 0; pass < 300; pass++) {
            for (int y = 46; y >= 38; y--) {
                for (int x = 98; x <= 106; x++) {
                    Tile t = u.tiles[x + y * u.tilesX];
                    if (t.getLiquidId() != 0) {
                        u.liquids.updateLiquid(x, y, t);
                    }
                }
            }
        }
        u.liquids.equalizeArea(102, 43, 10);
        int rightLevel = 0;
        for (int y = 40; y <= 45; y++) {
            if (u.tiles[104 + y * u.tilesX].getLiquidId() != 0) rightLevel++;
        }
        check("u-tube right arm fills (" + rightLevel + ")", rightLevel >= 2);

        System.out.println(failures == 0 ? "ALL TESTS PASSED" : failures + " TESTS FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
