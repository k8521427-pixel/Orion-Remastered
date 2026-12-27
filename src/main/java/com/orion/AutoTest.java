package com.orion;

/**
 * In-game auto test: five scenes under different conditions, five seconds
 * each, enabled with -Dorion.autotest=1. Scene names go to the chat log so
 * a screen recording shows what is being tested.
 */
public final class AutoTest {
    private static final float SCENE_SECONDS = 5f;
    private final World world;
    private final CharacterModel player;
    private final ZombieManager zombies;
    private final java.util.function.Consumer<String> log;
    private int scene = -1;
    private float timer;
    private boolean drained;
    private long lastMs;

    public AutoTest(World world, CharacterModel player, ZombieManager zombies,
                    java.util.function.Consumer<String> log) {
        this.world = world;
        this.player = player;
        this.zombies = zombies;
        this.log = log;
    }

    public boolean finished() {
        return scene >= 7;
    }

    public void update(float dt) {
        // Real time, not game dt: under screen recording the frame rate
        // drops and dt is capped, which stretched scenes threefold.
        long now = System.currentTimeMillis();
        if (lastMs == 0) lastMs = now;
        timer += (now - lastMs) / 1000f;
        lastMs = now;
        if (scene < 0 || timer >= SCENE_SECONDS) {
            timer = 0f;
            scene++;
            if (scene < 7) {
                setup(scene);
            } else {
                log.accept("AUTOTEST DONE");
                System.out.println("ORION autotest done");
            }
            return;
        }
        if (scene == 2 && !drained && timer >= 2.5f) {
            drained = true;
            log.accept("Scene 3: hole opened, pool drains");
            set(300, 56, 0);
            set(301, 56, 0);
        }
    }

    private void set(int x, int y, int blockId) {
        Tile t = world.tiles[x + y * world.tilesX];
        t.setBlockId(blockId);
        t.setBlockData(0);
        t.setLiquidId(0);
        t.setLiquidState(0);
    }

    private void water(int x, int y) {
        set(x, y, 0);
        world.setLiquid(x, y, Liquids.WATER_ID);
    }

    private void clearArea() {
        for (int y = 36; y <= 62; y++) {
            for (int x = 282; x <= 320; x++) {
                set(x, y, 0);
                world.tiles[x + y * world.tilesX].setWallId(0);
            }
        }
        for (int x = 282; x <= 320; x++) {
            set(x, 57, Block.STONE.id);
            set(x, 58, Block.STONE.id);
        }
    }

    private void placePlayer(int tileX, int row) {
        player.respawn(tileX * World.TILE, row * World.TILE);
    }

    private void setup(int s) {
        drained = false;
        clearArea();
        switch (s) {
            case 0 -> {
                log.accept("Scene 1/7: basin fills with water volume");
                for (int y = 50; y <= 56; y++) {
                    set(292, y, Block.STONE.id);
                    set(309, y, Block.STONE.id);
                }
                for (int y = 42; y <= 49; y++) {
                    water(294, y);
                    water(295, y);
                }
                placePlayer(286, 54);
            }
            case 1 -> {
                log.accept("Scene 2/7: U-tube, levels equalise");
                for (int y = 46; y <= 56; y++) {
                    set(293, y, Block.STONE.id);
                    set(308, y, Block.STONE.id);
                    for (int x = 297; x <= 304; x++) {
                        set(x, y, Block.STONE.id);
                    }
                }
                for (int x = 294; x <= 307; x++) {
                    set(x, 55, 0);
                    set(x, 56, 0);
                }
                for (int y = 46; y <= 54; y++) {
                    water(294, y);
                    water(295, y);
                    water(296, y);
                }
                placePlayer(286, 54);
            }
            case 2 -> {
                log.accept("Scene 3/7: waterfall into pool");
                for (int y = 50; y <= 56; y++) {
                    set(292, y, Block.STONE.id);
                    set(309, y, Block.STONE.id);
                }
                for (int y = 51; y <= 56; y++) {
                    for (int x = 293; x <= 308; x++) {
                        water(x, y);
                    }
                }
                for (int y = 40; y <= 49; y++) {
                    water(300, y);
                }
                placePlayer(286, 54);
            }
            case 3 -> {
                log.accept("Scene 4/7: water flows down a slope channel");
                for (int i = 0; i < 14; i++) {
                    set(292 + i, 48 + i / 2, Block.STONE.id);
                    set(292 + i, 49 + i / 2, Block.STONE.id);
                }
                for (int y = 52; y <= 56; y++) {
                    set(309, y, Block.STONE.id);
                }
                for (int y = 40; y <= 46; y++) {
                    water(293, y);
                    water(294, y);
                }
                placePlayer(286, 54);
            }
            case 4 -> {
                log.accept("Scene 5/7: sealed box fills under pressure");
                for (int x = 294; x <= 308; x++) {
                    set(x, 48, Block.STONE.id);
                }
                for (int y = 48; y <= 56; y++) {
                    set(294, y, Block.STONE.id);
                    set(308, y, Block.STONE.id);
                }
                set(300, 48, 0);
                for (int y = 40; y <= 47; y++) {
                    water(300, y);
                    water(301, y);
                }
                placePlayer(286, 54);
            }
            case 5 -> {
                log.accept("Scene 6/7: clay falls faster than sand, turf hangs");
                for (int i = 0; i < 4; i++) {
                    set(294 + i, 46, Block.SAND.id);
                    set(300 + i, 46, Block.CLAY.id);
                    set(306 + i, 46, Block.GRASS.id);
                }
                placePlayer(286, 54);
            }
            case 6 -> {
                log.accept("Scene 7/7: zombie walks and jumps");
                set(300, 56, Block.STONE.id);
                set(301, 55, Block.STONE.id);
                set(302, 55, Block.STONE.id);
                placePlayer(290, 54);
                zombies.spawnAt(312, 54);
            }
            default -> { }
        }
        System.out.println("ORION autotest scene " + (s + 1));
    }
}
