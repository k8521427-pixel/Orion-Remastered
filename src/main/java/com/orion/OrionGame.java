package com.orion;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

public final class OrionGame extends ApplicationAdapter {
    private static final float VIEW_W = 1440f;
    private static final float VIEW_H = 960f;

    // Character appearance from the body-part textures (male/female body,
    // legs, hand, 5 heads, hair styles x 5 colours), edited in the
    // CHARACTER menu and saved between launches.
    private String genderPrefix = "female_";
    private int headIndex;
    private int hairIndex;
    private int hairColorIndex;
    private boolean characterEditor;

    private static final float REACH = 5f * World.TILE;

    // Original InventoryPanelUI layout on game_inventory_background.png (639x495)
    private static final float PANEL_W = 639f;
    private static final float PANEL_H = 495f;
    private static final int SLOT = 32;
    private static final int SLOT_STEP = 34;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 310;
    private static final int HOTBAR_Y = 452;
    private static final int ITEM_ICON = 26;
    private static final int ITEM_ICON_OFFSET = 3;
    private static final float PREVIEW_X = 75f;
    private static final float PREVIEW_TOP = 90f;
    private static final float PREVIEW_W = 164f;
    private static final float PREVIEW_SCALE = 2f;

    // Original TopPanelUI / FastPanelUI layout on panel_top.png (800x51)
    private static final float TOP_PANEL_W = 800f;
    private static final float TOP_PANEL_H = 51f;
    private static final float FAST_X = 221f;
    private static final float FAST_Y = 22f;
    private static final int FAST_SLOT_X = 3;
    private static final int FAST_SLOT_Y = 3;
    private static final int FAST_SLOT_STEP = 40;
    private static final float TOP_SELECTED_W = 38f;

    // Original PlayerInfoUI widget (203x52): TopPanelUI is full-width and adds it at x=0, so it
    // stays at the left edge of the screen while panel_top.png is centered.
    // UI.drawImage(.., flipH=true) mirrors the frame and HP background horizontally, putting the
    // square outline around the skin icon on the left and the bar frame to the right.
    private static final float INFO_OFFSET_X = 8f;
    private static final float INFO_W = 203f;
    private static final float INFO_H = 52f;
    private static final float INFO_HP_X = 51f;
    private static final float INFO_HP_Y = 25f;
    private static final float INFO_HP_W = 146f;
    private static final float INFO_HP_H = 14f;
    private static final float INFO_ICON_X = 4f;
    private static final float INFO_ICON_Y = 4f;
    private static final float INFO_ICON_W = 34f;
    private static final float INFO_ICON_H = 44f;
    private static final float INFO_ICON_SCALE = 1.2f;
    private static final float INFO_OXY_X = 29f;
    private static final float INFO_OXY_Y = 44f;
    private static final float INFO_OXY_BAR_X = 33f;
    private static final float INFO_OXY_BAR_Y = 54f;
    private static final float INFO_OXY_BAR_W = 145f;
    private static final float INFO_OXY_BAR_H = 8f;

    private SpriteBatch batch;
    private OrthographicCamera camera;
    private OrthographicCamera hudCamera;
    private Viewport viewport;
    private AtlasRegistry atlas;
    private EarthSky sky;
    private World world;
    private CharacterModel player;
    private Inventory inventory;
    private BlockBreaker breaker;
    private Texture pixel;
    private Texture inventoryBackground;
    private Texture itemBackground;
    private Texture panelTop;
    private Texture panelTopTile;
    private Texture panelTopSelected;
    private Texture avatarBgBlue;
    private Texture avatarHpBackground;
    private Texture avatarHpBar;
    private Texture avatarInfoFrame;
    private Texture avatarOxyBar;
    private Texture avatarOxyFrame;
    private Texture craftingBackground;
    private final Texture[] tabCategories = new Texture[7];
    private Texture tabRepair;
    private final Texture[] craftingItems = new Texture[3];
    private Texture ingredientBackground;
    private Texture craftButtonGreen;
    private Texture craftButtonRed;
    private Texture inventoryExit;
    private Texture scrollUp;
    private Texture scrollDown;
    private Texture scrollTop;
    private Texture scrollMiddle;
    private Texture scrollBottom;
    private Texture scrollTile;
    private Texture brownBeg;
    private Texture brownEnd;
    private Texture brownTile;
    private BitmapFont font;
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private final Vector3 mouse = new Vector3();
    private int targetTx = -1;
    private int targetRow = -1;
    private boolean targetInReach;
    private boolean inventoryOpen;
    private final Inventory.Slot heldSlot = new Inventory.Slot();
    private final java.util.HashMap<Long, Inventory.Slot[]> chests = new java.util.HashMap<>();
    private Inventory.Slot[] openChest;
    private boolean adminOpen;
    private int craftCategory = 5;
    private int craftScroll;
    private int craftSelect;
    private int craftUtility;
    private final java.util.ArrayList<Crafting.Recipe> craftList = new java.util.ArrayList<>();
    private int adminTab;
    private int adminScroll;
    private final java.util.ArrayList<Block> adminBlocks = new java.util.ArrayList<>();
    private final java.util.ArrayList<String> adminItems = new java.util.ArrayList<>();
    private float tilesTimer;
    private final java.util.ArrayList<FallingBlock> fallingBlocks = new java.util.ArrayList<>();

    private ZombieManager zombieManager;
    private float autosaveTimer = 30f;

    /** Sand/clay in mid-fall: drawn at pixel height, lands as a tile. */
    private static final class FallingBlock {
        int tx;
        float y;
        float vy;
        int blockId;
        int data;
    }
    private GameAudio audio;
    private Particles particles;
    private Lighting lighting;
    private float fixedAccumulator;
    private boolean helpVisible = true;
    private boolean inMenu = true;
    private AutoTest autoTest;
    private boolean paused;
    private float hitSoundCooldown;
    private long swingStartMs = -1000L;
    private float damageFlash;
    private float inputLock;
    private float entityAccumulator;
    private float spawnPosX;
    private float spawnPosY;
    private static final float MENU_BTN_W = 340f;
    private static final float MENU_BTN_H = 54f;
    private static final float PLAY_Y = 584f;
    private static final float CREATE_Y = 512f;
    private static final float JOIN_Y = 440f;
    private static final float CHARACTER_Y = 368f;
    private static final float SOUND_Y = 296f;
    private static final float EXIT_Y = 224f;
    private Multiplayer net;
    private String netStatus = "";
    private boolean joinTyping;
    private String joinCodeInput = "";
    private boolean chatTyping;
    private String chatInput = "";
    private final java.util.ArrayList<String> chatLog = new java.util.ArrayList<>();
    private static final float PAUSE_RESUME_Y = 500f;
    private static final float PAUSE_SOUND_Y = 428f;
    private static final float PAUSE_MENU_Y = 356f;
    private static final float PAUSE_EXIT_Y = 284f;

    @Override
    public void create() {
        batch = new SpriteBatch();
        camera = new OrthographicCamera(VIEW_W, VIEW_H);
        viewport = new FitViewport(VIEW_W, VIEW_H, camera);
        hudCamera = new OrthographicCamera(VIEW_W, VIEW_H);
        hudCamera.position.set(VIEW_W / 2f, VIEW_H / 2f, 0);
        hudCamera.update();
        atlas = new AtlasRegistry("converted");
        System.out.println("ORION atlas regions=" + atlas.size());
        adminBlocks.clear();
        for (int id = 1; id < Block.BLOCKS.length; id++) {
            if (Block.BLOCKS[id] != null) {
                adminBlocks.add(Block.BLOCKS[id]);
            }
        }
        adminItems.clear();
        for (String baseName : atlas.baseNames()) {
            if (baseName.startsWith("torch_anim_") || baseName.startsWith("item_light_")) {
                continue;
            }
            if (atlas.get("items/" + baseName) != null) {
                adminItems.add(baseName);
            }
        }
        adminItems.sort((a, b) -> Integer.compare(adminItemSortKey(a), adminItemSortKey(b)));
        sky = new EarthSky(atlas);
        audio = new GameAudio();
        particles = new Particles();
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        pixel = new Texture(pixmap);
        pixmap.dispose();
        FreeTypeFontGenerator fontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/arial.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter fontParameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        fontParameter.size = 26;
        fontParameter.color = Color.WHITE;
        fontParameter.minFilter = Texture.TextureFilter.Linear;
        fontParameter.magFilter = Texture.TextureFilter.Linear;
        fontParameter.kerning = false;
        font = fontGenerator.generateFont(fontParameter);
        fontGenerator.dispose();
        font.setColor(Color.WHITE);
        inventoryBackground = new Texture(Gdx.files.internal("converted/ui/game_inventory_background.png"));
        inventoryBackground.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        itemBackground = new Texture(Gdx.files.internal("converted/ui/item_background.png"));
        itemBackground.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        panelTop = new Texture(Gdx.files.internal("converted/ui/panel_top.png"));
        panelTop.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        panelTopTile = new Texture(Gdx.files.internal("converted/ui/panel_top_tile.png"));
        panelTopTile.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        panelTopSelected = new Texture(Gdx.files.internal("converted/ui/panel_top_selected_item.png"));
        panelTopSelected.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        avatarBgBlue = new Texture(Gdx.files.internal("converted/ui/avatar_background_blue.png"));
        avatarBgBlue.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        avatarHpBackground = new Texture(Gdx.files.internal("converted/ui/avatar_hp_background.png"));
        avatarHpBackground.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        avatarHpBar = new Texture(Gdx.files.internal("converted/ui/avatar_hp_bar.png"));
        avatarHpBar.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        avatarInfoFrame = new Texture(Gdx.files.internal("converted/ui/avatar_info_frame_iron.png"));
        avatarInfoFrame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        avatarOxyBar = new Texture(Gdx.files.internal("converted/ui/avatar_oxygen_bar.png"));
        avatarOxyBar.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        avatarOxyFrame = new Texture(Gdx.files.internal("converted/ui/avatar_oxygen_frame.png"));
        avatarOxyFrame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        craftingBackground = uiTexture("crafting_background.png");
        for (int i = 0; i < 6; i++) {
            tabCategories[i] = uiTexture("tab_item_category_" + i + ".png");
        }
        tabCategories[6] = uiTexture("tab_item_category_6.png");
        tabRepair = uiTexture("tab_craft_repair.png");
        for (int i = 0; i < 3; i++) {
            craftingItems[i] = uiTexture("crafting_item_" + i + ".png");
        }
        ingredientBackground = uiTexture("ingredient_background.png");
        craftButtonGreen = uiTexture("button_game_inventory_green_big.png");
        craftButtonRed = uiTexture("button_game_inventory_red_big.png");
        inventoryExit = uiTexture("button_game_inventory_exit.png");
        scrollUp = uiTexture("game_scroll_button_up.png");
        scrollDown = uiTexture("game_scroll_button_down.png");
        scrollTop = uiTexture("game_scroll_bar_top.png");
        scrollMiddle = uiTexture("game_scroll_bar_middle.png");
        scrollBottom = uiTexture("game_scroll_bar_bottom.png");
        scrollTile = uiTexture("game_scroll_bar_tile.png");
        brownBeg = uiTexture("brown_scrol_bar_beg.png");
        brownEnd = uiTexture("brown_scrol_bar_end.png");
        brownTile = uiTexture("brown_scrol_bar_tile.png");
        loadAppearance();
        inventory = new Inventory();
        breaker = new BlockBreaker();
        world = new World();
        lighting = new Lighting(world);
        computeSpawn();
        player = new CharacterModel(spawnPosX, spawnPosY);
        zombieManager = new ZombieManager(world, player);
        if (System.getProperty("orion.newWorld") == null) {
            WorldSave.load(world, player, inventory);
        }
        System.out.println("ORION world tiles=" + world.tilesX + "x" + world.tilesY
            + " position=" + spawnPosX + "," + spawnPosY);
        String playerName = System.getProperty("orion.name",
            System.getProperty("user.name", "Player"));
        if (playerName == null || playerName.isBlank() || playerName.equals("root")) {
            playerName = "Player";
        }
        net = new Multiplayer(playerName, new Multiplayer.Listener() {
            @Override public void onStatus(String status) { netStatus = status; }
            @Override public void onChat(String fromName, String text) { addChat(fromName + ": " + text); }
            @Override public void onPlayerJoined(String name) { addChat(name + " joined the room"); }
            @Override public void onPlayerLeft(String name) { addChat(name + " left the room"); }
            @Override public void onWorldReceived() {
                computeSpawn();
                player.respawn(spawnPosX, spawnPosY);
                addChat("World loaded from host");
            }
        });
        syncAppearance();
        String autoHost = System.getProperty("orion.host");
        String autoJoin = System.getProperty("orion.join");
        if (autoHost != null) {
            String code = System.getProperty("orion.room", Multiplayer.generateRoomCode());
            net.connect(code, true);
            inMenu = false;
            System.out.println("ORION net autohost room=" + code);
        } else if (autoJoin != null) {
            net.connect(autoJoin, false);
            inMenu = false;
            System.out.println("ORION net autojoin room=" + autoJoin);
        }
        if (System.getProperty("orion.autotest") != null) {
            autoTest = new AutoTest(world, player, zombieManager, this::addChat);
            inMenu = false;
            System.out.println("ORION autotest on");
        }
        int waterTiles = 0;
        for (Tile tile : world.tiles) {
            if (tile.getLiquidId() == 1) {
                waterTiles++;
            }
        }
        System.out.println("ORION water tiles=" + waterTiles);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyTyped(char character) {
                if (joinTyping) {
                    if (character == '\b') {
                        if (!joinCodeInput.isEmpty()) {
                            joinCodeInput = joinCodeInput.substring(0, joinCodeInput.length() - 1);
                        }
                    } else if (Character.isLetterOrDigit(character) && joinCodeInput.length() < 6) {
                        joinCodeInput += Character.toUpperCase(character);
                    }
                    return true;
                }
                if (chatTyping) {
                    if (character == '\b') {
                        if (!chatInput.isEmpty()) {
                            chatInput = chatInput.substring(0, chatInput.length() - 1);
                        }
                    } else if (character >= ' ' && chatInput.length() < 90) {
                        chatInput += character;
                    }
                    return true;
                }
                return false;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (inventoryOpen) {
                    float lx = virtualX() - panelX();
                    if (lx >= CRAFT_X && lx < CRAFT_X + CRAFT_PANEL_W) {
                        craftScroll -= (int) Math.signum(amountY);
                        clampCraftScroll();
                    }
                    return true;
                }
                if (adminOpen) {
                    adminScroll -= (int) Math.signum(amountY);
                    clampAdminScroll();
                    return true;
                }
                if (!inventoryOpen) {
                    inventory.selectByScroll((int) amountY);
                }
                return true;
            }
        });
        Gdx.gl.glClearColor(0.42f, 0.68f, 0.92f, 1f);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f);
        update(dt);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        float borderY = World.HEIGHT * World.TILE;
        float focusX = player.center.x;
        float focusY = borderY - player.center.y;
        camera.position.set(focusX, focusY, 0);
        camera.position.x = MathUtils.clamp(camera.position.x, VIEW_W / 2f, World.WIDTH * World.TILE - VIEW_W / 2f);
        camera.position.y = MathUtils.clamp(camera.position.y, VIEW_H / 2f, borderY - VIEW_H / 2f);
        // Snap to whole pixels so the 32px tile grid lands on exact screen
        // pixels; a fractional camera left seams between blocks.
        camera.position.x = Math.round(camera.position.x);
        camera.position.y = Math.round(camera.position.y);
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        sky.render(batch, camera.position.x, camera.position.y, VIEW_W, VIEW_H, borderY, dt);
        int minX = Math.max(0, (int) ((camera.position.x - VIEW_W / 2f) / World.TILE));
        int maxX = Math.min(World.WIDTH, (int) ((camera.position.x + VIEW_W / 2f) / World.TILE) + 1);
        int minY = Math.max(0, (int) ((camera.position.y - VIEW_H / 2f) / World.TILE));
        int maxY = Math.min(World.HEIGHT, (int) ((camera.position.y + VIEW_H / 2f) / World.TILE) + 1);
        lighting.updateNaturalLight(sky.gameTime);
        lighting.compute(minX, maxX, World.HEIGHT - maxY, World.HEIGHT - minY);
        for (int ty = minY; ty < maxY; ty++) {
            int row = World.HEIGHT - 1 - ty;
            for (int tx = minX; tx < maxX; tx++) {
                Tile tile = world.tiles[tx + row * world.tilesX];
                int light = lighting.getLight(tx, row);
                float lr = ((light >> 16) & 0xFF) / 255f;
                float lg = ((light >> 8) & 0xFF) / 255f;
                float lb = (light & 0xFF) / 255f;
                batch.setColor(lr, lg, lb, 1f);
                int wallId = tile.getWallId();
                if (wallId != 0) {
                    AtlasRegistry.Region wall = atlas.get("tiles/wall_" + wallId);
                    if (wall != null) {
                        batch.draw(AtlasRegistry.variant(wall, tile.getWallTextureIndex()),
                            tx * World.TILE, ty * World.TILE, World.TILE + 1f, World.TILE + 1f);
                    }
                }
                int blockId = tile.getBlockId();
                if (blockId != 0) {
                    AtlasRegistry.Region region = atlas.get("tiles/block_" + blockId);
                    if (region != null) {
                        int data = tile.getBlockData();
                        float drawX = tx * World.TILE;
                        float drawY = ty * World.TILE;
                        float breakScale = 1f;
                        if (breaker.isDestroying() && breaker.targetX() == tx
                            && breaker.targetRow() == row) {
                            float progress = breaker.progress();
                            float shake = progress * 2.2f;
                            long t = System.currentTimeMillis();
                            drawX += (float) Math.sin(t * 0.09) * shake;
                            drawY += (float) Math.cos(t * 0.11) * shake * 0.6f;
                            breakScale = 1f - 0.2f * progress;
                            drawX += World.TILE * (1f - breakScale) / 2f;
                            drawY += World.TILE * (1f - breakScale) / 2f;
                            float dim = 1f - 0.35f * progress;
                            batch.setColor(lr * dim, lg * dim, lb * dim, 1f);
                        }
                        if (blockId == Block.CHEST.id) {
                            // Two parts, one block each: left half draws the
                            // left part of the texture, right half the right.
                            TextureRegion full = region.texture;
                            int halfW = full.getRegionWidth() / 2;
                            TextureRegion half = new TextureRegion(full.getTexture(),
                                full.getRegionX() + ((data & 1) == 0 ? 0 : halfW),
                                full.getRegionY(), halfW, full.getRegionHeight());
                            batch.draw(half, drawX, drawY,
                                World.TILE * breakScale, World.TILE * breakScale);
                        } else if (blockId == Block.TREE.id && region.grid != null) {
                            batch.draw(region.grid[data & 3][(data >> 6) & 3], drawX, drawY, World.TILE, World.TILE);
                        } else if (blockId == Block.STALACTITE.id && region.grid != null) {
                            batch.draw(region.grid[data & 1][(data >> 6) & 3], drawX, drawY, World.TILE, World.TILE);
                        } else if ((blockId == Block.TORCH.id || blockId == Block.SMALL_TORCH.id) && region.grid != null) {
                            batch.draw(region.grid[0][(data >> 6) & 3], drawX, drawY, World.TILE, World.TILE);
                        } else {
                            int variantIndex = (data >> 6) & 3;
                            TextureRegion variant = AtlasRegistry.variant(region, variantIndex);
                            Block drawnBlock = Block.BLOCKS[blockId];
                            boolean hardBlock = drawnBlock != null && drawnBlock.hard;
                            float cellWidth = hardBlock ? World.TILE + 1f
                                : region.cellWidths != null ? region.cellWidths[variantIndex] : World.TILE;
                            float drawWidth = cellWidth * breakScale;
                            float drawHeight = (hardBlock ? World.TILE + 1f : World.TILE) * breakScale;
                            float offsetX = region.cellOffsets != null ? region.cellOffsets[variantIndex] : 0f;
                            batch.draw(variant, drawX + offsetX * breakScale, drawY, drawWidth, drawHeight);
                        }
                    }
                }
            }
        }
        batch.setColor(Color.WHITE);
        drawFallingBlocks();
        for (ItemEntity item : world.itemEntities) {
            item.render(batch, atlas, borderY);
        }
        particles.render(batch, borderY);
        drawTargetOverlay(borderY);
        drawRemotePlayers(borderY);
        zombieManager.draw(batch, atlas, borderY);
        drawPlayer();
        // Liquids are drawn last, in front of the characters: a player in
        // water is behind the water, not on top of it.
        for (int ty = minY; ty < maxY; ty++) {
            int row = World.HEIGHT - 1 - ty;
            for (int tx = minX; tx < maxX; tx++) {
                Tile tile = world.tiles[tx + row * world.tilesX];
                if (tile.getLiquidId() != 0) {
                    int light = lighting.getLight(tx, row);
                    drawLiquid(tx, ty, row, tile,
                        ((light >> 16) & 0xFF) / 255f,
                        ((light >> 8) & 0xFF) / 255f,
                        (light & 0xFF) / 255f);
                }
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        if (!inMenu) {
            drawTopPanel();
            if (inventoryOpen) {
                drawInventoryPanel();
            }
            drawHud();
            if (adminOpen) {
                drawAdminMenu();
            }
        }
        if (inMenu && characterEditor) {
            drawCharacterEditor();
        } else if (inMenu) {
            drawMainMenu();
        } else if (paused) {
            drawPauseMenu();
        }
        batch.end();
    }

    private void drawTargetOverlay(float borderY) {
        if (targetTx < 0 || inventoryOpen || adminOpen || !cursorInWorld()) {
            return;
        }
        if (!targetInReach && !breaker.isDestroying()) {
            return;
        }
        float bx = targetTx * World.TILE;
        float by = borderY - (targetRow * World.TILE + World.TILE);
        batch.setColor(1f, 1f, 1f, 0.55f);
        batch.draw(pixel, bx, by, World.TILE, 2);
        batch.draw(pixel, bx, by + World.TILE - 2, World.TILE, 2);
        batch.draw(pixel, bx, by, 2, World.TILE);
        batch.draw(pixel, bx + World.TILE - 2, by, 2, World.TILE);
        // Breaking is shown on the block itself: it shakes, shrinks and
        // darkens, with crumb particles on each hit.
        batch.setColor(Color.WHITE);
    }


    /**
     * Block-breaking animation: cracks spread from the centre in stages,
     * with a random pattern per block generated by Perlin noise seeded by
     * the block position, so every block cracks differently but the pattern
     * stays stable while you mine it.
     */
    private void drawCracks(float bx, float by, float progress) {
        if (progress <= 0.02f) {
            return;
        }
        int stage = Math.min(5, 1 + (int) (progress * 5f));
        float cx = bx + World.TILE / 2f;
        float cy = by + World.TILE / 2f;
        int seed = breaker.targetX() * 374761393 + breaker.targetRow() * 668265263;
        batch.setColor(0f, 0f, 0f, 0.35f + 0.5f * progress);
        int branches = 2 + stage;
        for (int i = 0; i < branches; i++) {
            float angle = i * 360f / branches + perlin(seed, i * 1.7f) * 70f;
            float length = Math.min(21f, (7f + stage * 2.8f) * (0.65f + 0.55f * Math.abs(perlin(seed + 7, i * 2.3f))));
            drawCrackBranch(seed + i * 131, cx, cy, angle, length, 2f);
            if (stage >= 3) {
                float rad = (float) Math.toRadians(angle);
                float mx = cx + (float) Math.cos(rad) * length * 0.55f;
                float my = cy + (float) Math.sin(rad) * length * 0.55f;
                drawCrackBranch(seed + i * 197 + 3, mx, my,
                    angle + 40f + perlin(seed, i * 3.1f) * 50f, length * 0.45f, 1.4f);
                drawCrackBranch(seed + i * 251 + 5, mx, my,
                    angle - 40f + perlin(seed + 11, i * 2.9f) * 50f, length * 0.38f, 1.4f);
            }
        }
        if (stage >= 4) {
            batch.setColor(0f, 0f, 0f, 0.12f + 0.2f * progress);
            batch.draw(pixel, bx, by, World.TILE, World.TILE);
        }
    }

    /** One jagged crack: segments whose direction wanders with Perlin noise. */
    private void drawCrackBranch(int seed, float x, float y, float angleDeg, float length, float thickness) {
        int segments = 4;
        float segLen = length / segments;
        float px = x;
        float py = y;
        for (int seg = 0; seg < segments; seg++) {
            float angle = angleDeg + perlin(seed, seg * 0.9f) * 55f;
            drawCrackLine(px, py, angle, segLen * 1.15f, thickness);
            float rad = (float) Math.toRadians(angle);
            px += (float) Math.cos(rad) * segLen;
            py += (float) Math.sin(rad) * segLen;
        }
    }

    /** 1D Perlin (gradient) noise in [-1, 1], deterministic per seed. */
    private static float perlin(int seed, float x) {
        int x0 = (int) Math.floor(x);
        float t = x - x0;
        float fade = t * t * t * (t * (t * 6f - 15f) + 10f);
        float g0 = gradient(seed, x0) * t;
        float g1 = gradient(seed, x0 + 1) * (t - 1f);
        return (g0 + fade * (g1 - g0)) * 2f;
    }

    private static float gradient(int seed, int lattice) {
        int hash = seed + lattice * 374761393;
        hash = (hash ^ (hash >> 13)) * 1274126177;
        hash ^= hash >> 16;
        return (hash & 1) == 0 ? 1f : -1f;
    }

    private TextureRegion pixelRegion;

    private void drawCrackLine(float x, float y, float angleDeg, float length, float thickness) {
        if (pixelRegion == null) {
            pixelRegion = new TextureRegion(pixel);
        }
        batch.draw(pixelRegion, x, y - thickness / 2f, 0f, thickness / 2f,
            length, thickness, 1f, 1f, angleDeg);
    }

    private void drawPlayer() {
        float borderY = World.HEIGHT * World.TILE;
        float frameLeft = player.renderPosition.x + CharacterModel.TEXTURE_X;
        float frameTopHud = borderY - (player.renderPosition.y + CharacterModel.TEXTURE_Y);
        boolean flip = player.direction == -1;
        int tileX0 = Math.max(0, (int) (player.position.x / World.TILE));
        int tileX1 = Math.min(World.WIDTH - 1,
            (int) ((player.position.x + CharacterModel.WIDTH - 1) / World.TILE));
        int tileY0 = Math.max(0, (int) (player.position.y / World.TILE));
        int tileY1 = Math.min(World.HEIGHT - 1,
            (int) ((player.position.y + CharacterModel.HEIGHT - 1) / World.TILE));
        int tileLight = lighting.getLight((tileX0 + tileX1) / 2,
            World.HEIGHT - 1 - (tileY0 + tileY1) / 2);
        int lightR = (tileLight >> 16) & 0xFF;
        int lightG = (tileLight >> 8) & 0xFF;
        int lightB = tileLight & 0xFF;
        batch.setColor(lightR / 255f, lightG / 255f, lightB / 255f, 1f);
        drawLayer(genderPrefix + "body_" + player.bodyFrame, frameLeft, frameTopHud, 1f, flip);
        drawLayer(genderPrefix + "legs_" + player.bodyFrame, frameLeft, frameTopHud, 1f, flip);
        drawLayer(genderPrefix + "head_" + headIndex + "_" + player.bodyFrame, frameLeft, frameTopHud, 1f, flip);
        drawLayer(genderPrefix + "hair_" + hairIndex + "_" + hairColorIndex + "_" + player.bodyFrame, frameLeft, frameTopHud, 1f, flip);
        drawHeldItem(borderY);
        int handFrame = player.handFrame;
        if (breaker.isDestroying()) {
            // Continuous smooth swing: 480 ms cycle, frames ping-pong
            // 15-16-17-18-17-16 instead of restarting on every hit.
            int[] swingFrames = {15, 16, 17, 18, 17, 16};
            int step = (int) ((System.currentTimeMillis() % 480) / 80);
            handFrame = swingFrames[step];
        }
        drawLayer(genderPrefix + "hand_" + handFrame, frameLeft, frameTopHud, 1f, flip);
        batch.setColor(Color.WHITE);
    }

    private void drawRemotePlayers(float borderY) {
        if (net == null) {
            return;
        }
        for (Multiplayer.RemotePlayer rp : net.remotePlayers.values()) {
            float frameLeft = rp.x + CharacterModel.TEXTURE_X;
            float frameTopHud = borderY - (rp.y + CharacterModel.TEXTURE_Y);
            boolean flip = rp.direction == -1;
            batch.setColor(Color.WHITE);
            drawLayer(rp.genderPrefix + "body_" + rp.bodyFrame, frameLeft, frameTopHud, 1f, flip);
            drawLayer(rp.genderPrefix + "legs_" + rp.bodyFrame, frameLeft, frameTopHud, 1f, flip);
            drawLayer(rp.genderPrefix + "head_" + rp.headIndex + "_" + rp.handFrame, frameLeft, frameTopHud, 1f, flip);
            drawLayer(rp.genderPrefix + "hair_" + rp.hairIndex + "_" + rp.hairColorIndex + "_" + rp.handFrame,
                frameLeft, frameTopHud, 1f, flip);
            drawLayer(rp.genderPrefix + "hand_" + rp.handFrame, frameLeft, frameTopHud, 1f, flip);
            font.getData().setScale(0.58f);
            glyphLayout.setText(font, rp.name);
            float nameX = rp.x + CharacterModel.WIDTH / 2f - glyphLayout.width / 2f;
            float nameY = borderY - rp.y + 24f;
            font.setColor(0f, 0f, 0f, 0.8f);
            font.draw(batch, rp.name, nameX + 1f, nameY - 1f);
            font.setColor(1f, 1f, 1f, 1f);
            font.draw(batch, rp.name, nameX, nameY);
            font.getData().setScale(1f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawHeldItem(float borderY) {
        TextureRegion icon = slotIcon(inventory.slots[inventory.selected]);
        if (icon == null) {
            return;
        }
        float handX = player.renderPosition.x + (player.direction == 1 ? CharacterModel.WIDTH - 4f : -8f);
        float handTop = player.renderPosition.y + 36f;
        drawIconFit(icon, handX, borderY - handTop - 12f, 12f, 12f);
    }

    private void drawLiquid(int tx, int ty, int row, Tile tile, float lr, float lg, float lb) {
        int liquidId = tile.getLiquidId();
        int state = tile.getLiquidState();
        if (state == Liquids.SOURCE_STATE || state == Liquids.FALLING_STATE) {
            state = Liquids.SOURCE_STATE;
        }
        float x = tx * World.TILE;
        float y = ty * World.TILE;
        float h = Math.min(World.TILE, (state + 1) * 4f);
        if (liquidId == Liquids.WATER_ID) {
            batch.setColor(0.25f * lr, 0.55f * lg, 0.95f * lb, 0.32f);
            batch.draw(pixel, x, y, World.TILE, h);
            AtlasRegistry.Region region = world.liquids.getTexture(atlas, tx, row, tile);
            if (region != null) {
                float rh = Math.min(region.baseHeight, World.TILE);
                batch.setColor(lr, lg, lb, 0.55f);
                batch.draw(region.texture, x, y + h - rh, World.TILE, rh);
            }
        } else if (liquidId == Liquids.MAGMA_ID) {
            batch.setColor(lr, 0.42f * lg, 0.06f * lb, 0.85f);
            batch.draw(pixel, x, y, World.TILE, h);
        }
    }

    private void drawLayer(String name, float frameLeft, float frameTopHud, float scale, boolean flipH) {
        AtlasRegistry.Region region = atlas.get("player/" + name);
        if (region == null) {
            return;
        }
        int w = region.baseWidth;
        int h = region.baseHeight;
        float subX = flipH ? region.frameWidth + region.frameX - w : -region.frameX;
        float topInFrame = -region.frameY;
        float drawX = frameLeft + subX * scale;
        float drawY = frameTopHud - (topInFrame + h) * scale;
        if (flipH) {
            TextureRegion flipped = new TextureRegion(region.texture);
            flipped.flip(true, false);
            batch.draw(flipped, drawX, drawY, w * scale, h * scale);
        } else {
            batch.draw(region.texture, drawX, drawY, w * scale, h * scale);
        }
    }

    private static float panelX() {
        return (VIEW_W - PANEL_W) / 2f;
    }

    private static float panelY() {
        return (VIEW_H - PANEL_H) / 2f;
    }

    private void drawTopPanel() {
        float px = (VIEW_W - TOP_PANEL_W) / 2f;
        float py = VIEW_H - TOP_PANEL_H;
        batch.setColor(Color.WHITE);
        batch.draw(panelTop, px, py, TOP_PANEL_W, TOP_PANEL_H);
        if (px > 0f) {
            batch.draw(panelTopTile, 0f, py, px, TOP_PANEL_H);
            batch.draw(panelTopTile, px + TOP_PANEL_W, py, VIEW_W - px - TOP_PANEL_W, TOP_PANEL_H);
        }
        float fastX = px + FAST_X;
        float selectedX = fastX + FAST_SLOT_STEP * inventory.selected;
        batch.draw(panelTopSelected, selectedX, VIEW_H - FAST_Y - TOP_SELECTED_W, TOP_SELECTED_W, TOP_SELECTED_W);
        for (int i = 0; i < Inventory.HOTBAR_SIZE; i++) {
            float sx = fastX + FAST_SLOT_X + FAST_SLOT_STEP * i;
            float sy = VIEW_H - (FAST_Y + FAST_SLOT_Y) - SLOT;
            drawItemSlot(i, sx, sy);
        }
        drawPlayerInfo(INFO_OFFSET_X);
    }

    private void drawPlayerInfo(float px) {
        float top = VIEW_H;
        batch.setColor(Color.WHITE);
        batch.draw(avatarHpBackground, px + INFO_HP_X, top - INFO_HP_Y - INFO_HP_H, INFO_HP_W, INFO_HP_H,
            0, 0, avatarHpBackground.getWidth(), avatarHpBackground.getHeight(), true, false);
        float ratio = player.maxHealth > 0 ? Math.max(0f, Math.min(1f, (float) player.health / player.maxHealth)) : 0f;
        int barW = Math.round(INFO_HP_W * ratio);
        if (barW > 0) {
            batch.draw(avatarHpBar, px + INFO_HP_X, top - INFO_HP_Y - INFO_HP_H, barW, INFO_HP_H,
                0, 0, barW, (int) INFO_HP_H, false, false);
        }
        float iconX = px + INFO_ICON_X;
        float iconY = top - INFO_ICON_Y - INFO_ICON_H;
        batch.draw(avatarBgBlue, iconX, iconY, INFO_ICON_W, INFO_ICON_H);
        scissorOn(iconX, iconY, INFO_ICON_W, INFO_ICON_H);
        float frameLeft = iconX - 17f;
        float frameTopHud = top + 11f;
        drawLayer(genderPrefix + "legs_0", frameLeft, frameTopHud, INFO_ICON_SCALE, false);
        drawLayer(genderPrefix + "body_0", frameLeft, frameTopHud, INFO_ICON_SCALE, false);
        drawLayer(genderPrefix + "head_" + headIndex + "_0", frameLeft, frameTopHud, INFO_ICON_SCALE, false);
        drawLayer(genderPrefix + "hair_" + hairIndex + "_" + hairColorIndex + "_0", frameLeft, frameTopHud, INFO_ICON_SCALE, false);
        drawLayer(genderPrefix + "hand_0", frameLeft, frameTopHud, INFO_ICON_SCALE, false);
        scissorOff();
        batch.setColor(Color.WHITE);
        batch.draw(avatarInfoFrame, px, top - INFO_H, INFO_W, INFO_H,
            0, 0, avatarInfoFrame.getWidth(), avatarInfoFrame.getHeight(), true, false);
        if (player.oxygen < player.maxOxygen) {
            float oxRatio = Math.max(0f, Math.min(1f, (float) player.oxygen / player.maxOxygen));
            int oxW = Math.round(INFO_OXY_BAR_W * oxRatio);
            if (oxW > 0) {
                batch.draw(avatarOxyBar, px + INFO_OXY_BAR_X, top - INFO_OXY_BAR_Y - INFO_OXY_BAR_H, oxW, INFO_OXY_BAR_H,
                    0, 0, oxW, (int) INFO_OXY_BAR_H, false, false);
            }
            batch.draw(avatarOxyFrame, px + INFO_OXY_X, top - INFO_OXY_Y - 21f, 157f, 21f);
        }
        if (hit(virtualX(), virtualY(), px, top - INFO_H, INFO_W, INFO_H)) {
            font.getData().setScale(0.7f);
            font.setColor(1f, 1f, 1f, 1f);
            String text = Math.max(0, player.health) + "/" + player.maxHealth;
            glyphLayout.setText(font, text);
            font.draw(batch, glyphLayout, px + INFO_HP_X + (INFO_OXY_BAR_W - glyphLayout.width) / 2f, top - 24f - 11f);
            font.getData().setScale(1f);
        }
    }

    private void scissorOn(float x, float y, float w, float h) {
        batch.flush();
        float sx = viewport.getScreenWidth() / VIEW_W;
        float sy = viewport.getScreenHeight() / VIEW_H;
        float left = viewport.getScreenX() + x * sx;
        float top = viewport.getScreenY() + (VIEW_H - (y + h)) * sy;
        float bottom = Gdx.graphics.getHeight() - top - h * sy;
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
        Gdx.gl.glScissor(Math.round(left), Math.round(bottom), Math.round(w * sx), Math.round(h * sy));
    }

    private void scissorOff() {
        batch.flush();
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
    }

    private static float slotX(int index) {
        return GRID_X + SLOT_STEP * (index % Inventory.HOTBAR_SIZE);
    }

    private static float slotY(int index) {
        if (index < Inventory.HOTBAR_SIZE) {
            return HOTBAR_Y;
        }
        return GRID_Y + SLOT_STEP * (index / Inventory.HOTBAR_SIZE - 1);
    }

    private void drawInventoryPanel() {
        float px = panelX();
        float py = panelY();
        batch.setColor(Color.WHITE);
        batch.draw(inventoryBackground, px, py, PANEL_W, PANEL_H);
        drawInventoryPreview(px, py);
        for (int i = 0; i < Inventory.SIZE; i++) {
            drawInventorySlot(i, px, py);
        }
        drawInventoryCaptions(px, py);
        drawInventoryCloseButton(px, py);
        drawCraftingPanel(px, py);
        if (openChest != null) {
            drawChestPanel();
        }
        if (!heldSlot.isEmpty()) {
            TextureRegion icon = slotIcon(heldSlot);
            drawIconFit(icon, virtualX() - 16f, virtualY() - 16f, 32f, 32f);
            if (heldSlot.count > 1) {
                font.getData().setScale(0.55f);
                font.draw(batch, Integer.toString(heldSlot.count),
                    virtualX() + 6f, virtualY() - 8f);
                font.getData().setScale(1f);
            }
        }
    }

    private void drawInventoryCaptions(float px, float py) {
        font.getData().setScale(0.55f);
        drawCaption("Inventory", px + 76f, py + PANEL_H - 21f, 168f);
        drawCaption(titleCase(Crafting.CATEGORY_NAMES[craftCategory]), px + 396f, py + PANEL_H - 21f, 168f);
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
    }

    private static String titleCase(String name) {
        if (name == null || name.isEmpty()) {
            return "";
        }
        return name.charAt(0) + name.substring(1).toLowerCase();
    }

    private void drawBold(String text, float x, float y) {
        font.draw(batch, text, x, y);
        font.draw(batch, text, x + 0.6f, y);
    }

    private void drawCaption(String text, float x, float baseline, float width) {
        glyphLayout.setText(font, text);
        float tx = x + (width - glyphLayout.width) / 2f;
        font.setColor(0f, 0f, 0f, 0.8f);
        font.draw(batch, text, tx + 1.5f, baseline - 1.5f);
        font.setColor(1f, 0.851f, 0.608f, 1f);
        font.draw(batch, text, tx, baseline);
    }

    private void drawInventoryCloseButton(float px, float py) {
        float x = px + 610f;
        float y = py + PANEL_H - 4f - 28f;
        int frame = hit(virtualX(), virtualY(), x, y, 29f, 28f) ? 1 : 0;
        batch.setColor(Color.WHITE);
        batch.draw(inventoryExit, x, y, 29f, 28f, 0, frame * 29, 29, 28, false, false);
    }

    private void drawInventoryPreview(float px, float py) {
        float frameLeft = px + PREVIEW_X + (PREVIEW_W - 50f * PREVIEW_SCALE) / 2f;
        float frameTopHud = py + PANEL_H - PREVIEW_TOP;
        drawLayer(genderPrefix + "body_0", frameLeft, frameTopHud, PREVIEW_SCALE, false);
        drawLayer(genderPrefix + "legs_0", frameLeft, frameTopHud, PREVIEW_SCALE, false);
        drawLayer(genderPrefix + "head_" + headIndex + "_0", frameLeft, frameTopHud, PREVIEW_SCALE, false);
        drawLayer(genderPrefix + "hair_" + hairIndex + "_" + hairColorIndex + "_0", frameLeft, frameTopHud, PREVIEW_SCALE, false);
        drawLayer(genderPrefix + "hand_0", frameLeft, frameTopHud, PREVIEW_SCALE, false);
    }

    private void drawInventorySlot(int index, float px, float py) {
        drawItemSlot(index, px + slotX(index), py + PANEL_H - slotY(index) - SLOT);
    }

    private TextureRegion slotIcon(Inventory.Slot slot) {
        if (slot == null || slot.isEmpty()) {
            return null;
        }
        return iconFor(slot.block, slot.itemTexture);
    }

    /** Draws an icon scaled to fit the box without stretching (keeps the original aspect ratio). */
    private void drawIconFit(TextureRegion icon, float x, float y, float boxW, float boxH) {
        if (icon == null) {
            return;
        }
        float w = icon.getRegionWidth();
        float h = icon.getRegionHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }
        float scale = Math.min(boxW / w, boxH / h);
        float dw = w * scale;
        float dh = h * scale;
        batch.draw(icon, x + (boxW - dw) / 2f, y + (boxH - dh) / 2f, dw, dh);
    }

    private TextureRegion iconFor(Block block, String itemTexture) {
        AtlasRegistry.Region region = block != null
            ? atlas.get("tiles/block_" + block.id)
            : (itemTexture != null ? atlas.get("items/" + itemTexture) : null);
        if (region == null) {
            return null;
        }
        if (region.grid != null) {
            return region.grid[0][0];
        }
        if (region.cells != null) {
            return region.cells[0];
        }
        return region.texture;
    }

    private void drawItemSlot(int index, float sx, float sy) {
        Inventory.Slot slot = inventory.slots[index];
        if (slot.isEmpty()) {
            return;
        }
        batch.setColor(Color.WHITE);
        batch.draw(itemBackground, sx, sy, SLOT, SLOT);
        TextureRegion icon = slotIcon(slot);
        drawIconFit(icon, sx + ITEM_ICON_OFFSET, sy + ITEM_ICON_OFFSET, ITEM_ICON, ITEM_ICON);
        if (slot.count > 1) {
            font.getData().setScale(0.6f);
            font.setColor(1f, 1f, 1f, 1f);
            glyphLayout.setText(font, Integer.toString(slot.count));
            font.draw(batch, glyphLayout, sx + SLOT - 2 - glyphLayout.width, sy + 12);
            font.getData().setScale(1f);
        }
    }

    private float virtualX() {
        return (Gdx.input.getX() - viewport.getScreenX()) / (float) viewport.getScreenWidth() * VIEW_W;
    }

    private float virtualY() {
        return (1f - (Gdx.input.getY() - viewport.getScreenY()) / (float) viewport.getScreenHeight()) * VIEW_H;
    }

    private boolean cursorInWorld() {
        int x = Gdx.input.getX();
        int y = Gdx.input.getY();
        boolean inside = x >= viewport.getScreenX() && x < viewport.getScreenX() + viewport.getScreenWidth()
            && y >= viewport.getScreenY() && y < viewport.getScreenY() + viewport.getScreenHeight();
        return inside && virtualY() < VIEW_H - TOP_PANEL_H;
    }

    private int topSlotAt(float vx, float vy) {
        float px = (VIEW_W - TOP_PANEL_W) / 2f;
        float fastX = px + FAST_X;
        float yFromTop = VIEW_H - vy;
        float slotTop = FAST_Y + FAST_SLOT_Y;
        if (yFromTop < slotTop || yFromTop >= slotTop + SLOT) {
            return -1;
        }
        for (int i = 0; i < Inventory.HOTBAR_SIZE; i++) {
            float sx = fastX + FAST_SLOT_X + FAST_SLOT_STEP * i;
            if (vx >= sx && vx < sx + SLOT) {
                return i;
            }
        }
        return -1;
    }

    private int slotAt(float vx, float vy) {
        if (!inventoryOpen) {
            return -1;
        }
        float px = vx - panelX();
        float py = panelY() + PANEL_H - vy;
        for (int i = 0; i < Inventory.SIZE; i++) {
            float sx = slotX(i);
            float sy = slotY(i);
            if (px >= sx && px < sx + SLOT && py >= sy && py < sy + SLOT) {
                return i;
            }
        }
        return -1;
    }

    private boolean computeTarget() {
        mouse.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(mouse);
        int tx = (int) Math.floor(mouse.x / World.TILE);
        int ty = (int) Math.floor(mouse.y / World.TILE);
        int row = World.HEIGHT - 1 - ty;
        if (tx < 0 || tx >= world.tilesX || row < 0 || row >= world.tilesY) {
            targetTx = -1;
            targetRow = -1;
            targetInReach = false;
            return false;
        }
        targetTx = tx;
        targetRow = row;
        float dx = tx * World.TILE + World.TILE / 2f - player.center.x;
        float dy = row * World.TILE + World.TILE / 2f - player.center.y;
        targetInReach = dx * dx + dy * dy <= REACH * REACH;
        return true;
    }

    private void updateMining() {
        if (inventoryOpen || inputLock > 0f) {
            breaker.reset();
            return;
        }
        boolean mouseDown = Gdx.input.isButtonPressed(Input.Buttons.LEFT);
        if (mouseDown && cursorInWorld() && computeTarget()) {
            breaker.handItem = inventory.slots[inventory.selected].itemTexture;
            if (breaker.action == BlockBreaker.ACTION_NONE || breaker.action == BlockBreaker.ACTION_JUST_DESTROYED) {
                breaker.tryDestroyBlock(world, targetTx, targetRow);
            }
            if (breaker.action == BlockBreaker.ACTION_DESTROY_BLOCK) {
                breaker.updateDestroyBlock(world, targetTx, targetRow);
            }
            handleBreakEvents();
        } else {
            breaker.reset();
        }
    }

    private void handleBreakEvents() {
        if (breaker.eventBlock == null) {
            return;
        }
        float cx = breaker.eventTx * World.TILE + World.TILE / 2f;
        float cy = breaker.eventRow * World.TILE + World.TILE / 2f;
        AtlasRegistry.Region region = atlas.get("tiles/block_" + breaker.eventBlock.id);
        if (breaker.eventHit || breaker.eventDestroyed) {
            swingStartMs = System.currentTimeMillis();
        }
        if (breaker.eventDestroyed) {
            if (breaker.eventBlock == Block.CHEST) {
                for (int dx = -1; dx <= 1; dx += 2) {
                    int nx = breaker.eventTx + dx;
                    if (nx >= 0 && nx < world.tilesX) {
                        Tile partner = world.tiles[nx + breaker.eventRow * world.tilesX];
                        if (partner.getBlockId() == Block.CHEST.id) {
                            partner.setBlockId(0);
                            partner.setBlockData(0);
                            world.blocksChanged = true;
                        }
                    }
                }
            }
            audio.playBlockDestroy(breaker.eventBlock.material);
            particles.burst(region, cx, cy, 10, 2.2f);
            hitSoundCooldown = 0f;
        } else if (breaker.eventHit && hitSoundCooldown <= 0f) {
            audio.playBlockHit(breaker.eventBlock.material);
            hitSoundCooldown = 0.22f;
            particles.burst(region, cx, cy, 3, 1.4f);
        }
    }

    private boolean intersectsPlayer(int tx, int row) {
        float tileLeft = tx * World.TILE;
        float tileTop = row * World.TILE;
        return player.position.x + CharacterModel.WIDTH > tileLeft
            && player.position.x < tileLeft + World.TILE
            && player.position.y + CharacterModel.HEIGHT > tileTop
            && player.position.y < tileTop + World.TILE;
    }

    private boolean hasSupport(int tx, int row) {
        Tile tile = world.tiles[tx + row * world.tilesX];
        if (tile.getWallId() != 0) {
            return true;
        }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            int nx = tx + dir[0];
            int ny = row + dir[1];
            if (nx < 0 || nx >= world.tilesX || ny < 0 || ny >= world.tilesY) {
                continue;
            }
            Tile neighbor = world.tiles[nx + ny * world.tilesX];
            if (neighbor.getBlockId() != 0) {
                return true;
            }
        }
        return false;
    }

    private void updatePlacing() {
        if (inventoryOpen || inputLock > 0f || !Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT) || !cursorInWorld() || !computeTarget()) {
            return;
        }
        if (!targetInReach) {
            return;
        }
        Tile targetTile = world.tiles[targetTx + targetRow * world.tilesX];
        if (targetTile.getBlockId() == Block.CHEST.id) {
            int leftX = (targetTile.getBlockData() & 1) == 0 ? targetTx : targetTx - 1;
            long key = ((long) leftX << 32) | (targetRow & 0xffffffffL);
            openChest = chests.computeIfAbsent(key, k -> {
                Inventory.Slot[] slots = new Inventory.Slot[27];
                for (int i = 0; i < slots.length; i++) {
                    slots[i] = new Inventory.Slot();
                }
                return slots;
            });
            inventoryOpen = true;
            audio.playClick();
            addChat("Chest opened");
            return;
        }
        Block block = inventory.selectedBlock();
        if (block == null) {
            return;
        }
        if (block == Block.STALACTITE) {
            if (targetRow + 1 >= world.tilesY || intersectsPlayer(targetTx, targetRow) || intersectsPlayer(targetTx, targetRow + 1)) {
                return;
            }
            Tile self = world.tiles[targetTx + targetRow * world.tilesX];
            Tile belowTile = world.tiles[targetTx + (targetRow + 1) * world.tilesX];
            if (self.getBlockId() != 0 || belowTile.getBlockId() != 0 || targetRow <= 0) {
                return;
            }
            Tile support = world.tiles[targetTx + (targetRow - 1) * world.tilesX];
            Block supportBlock = support.getBlockId() == 0 ? null : Block.BLOCKS[support.getBlockId()];
            if (supportBlock == null || !supportBlock.hard) {
                return;
            }
            int shape = Random.nextInt(0, 3);
            world.setBlock(targetTx, targetRow, Block.STALACTITE, shape << 6);
            world.setBlock(targetTx, targetRow + 1, Block.STALACTITE, (shape << 6) | 1);
            inventory.removeSelectedOne();
            audio.playBlockPlace();
            particles.burst(atlas.get("tiles/block_" + block.id),
                targetTx * World.TILE + World.TILE / 2f, targetRow * World.TILE + World.TILE / 2f, 4, 1.3f);
            return;
        }
        Tile tile = world.tiles[targetTx + targetRow * world.tilesX];
        if (tile.getBlockId() != 0 || intersectsPlayer(targetTx, targetRow) || !hasSupport(targetTx, targetRow)) {
            return;
        }
        if (block == Block.CHEST) {
            // A chest is two blocks wide: left half + right half (data bit 0).
            if (targetTx + 1 >= world.tilesX
                || world.tiles[targetTx + 1 + targetRow * world.tilesX].getBlockId() != 0
                || intersectsPlayer(targetTx + 1, targetRow)) {
                return;
            }
            world.setBlock(targetTx, targetRow, block, 0);
            world.setBlock(targetTx + 1, targetRow, block, 1);
        } else {
            world.setBlock(targetTx, targetRow, block, 0);
        }
        inventory.removeSelectedOne();
        audio.playBlockPlace();
        particles.burst(atlas.get("tiles/block_" + block.id),
            targetTx * World.TILE + World.TILE / 2f, targetRow * World.TILE + World.TILE / 2f, 4, 1.3f);
    }

    private void computeSpawn() {
        int spawnX = Math.max(0, Math.min(World.WIDTH - 1, world.spawnPlayerX));
        int surfaceRow = World.HEIGHT - 1;
        for (int row = 0; row < World.HEIGHT; row++) {
            Block block = Block.BLOCKS[world.tiles[spawnX + row * world.tilesX].getBlockId()];
            if (block != null && block.hard) {
                surfaceRow = row;
                break;
            }
        }
        spawnPosX = spawnX * World.TILE + (World.TILE - CharacterModel.WIDTH) / 2f;
        spawnPosY = surfaceRow * World.TILE - CharacterModel.HEIGHT;
    }

    private void addChat(String line) {
        chatLog.add(line);
        while (chatLog.size() > 8) {
            chatLog.remove(0);
        }
        System.out.println("ORION chat " + line);
    }

    private void update(float dt) {
        if (autoTest != null && !autoTest.finished()) {
            autoTest.update(dt);
        }
        if (net != null) {
            net.update(world, player, dt);
        }
        hitSoundCooldown = Math.max(0f, hitSoundCooldown - dt);
        damageFlash = Math.max(0f, damageFlash - dt);
        inputLock = Math.max(0f, inputLock - dt);
        particles.update(dt);
        if (inMenu) {
            if (joinTyping) {
                if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) && joinCodeInput.length() == 6) {
                    joinTyping = false;
                    net.connect(joinCodeInput, false);
                    inMenu = false;
                    inputLock = 0.25f;
                    audio.playClick();
                    addChat("Joining room " + joinCodeInput + "...");
                } else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                    joinTyping = false;
                }
                return;
            }
            if (characterEditor) {
                handleCharacterEditorInput();
                return;
            }
            handleMainMenuInput();
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                inMenu = false;
                inputLock = 0.25f;
                audio.playClick();
                System.out.println("ORION menu=play");
            }
            return;
        }
        if (chatTyping) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                if (!chatInput.isBlank()) {
                    net.sendChat(chatInput);
                    addChat(net.playerName + ": " + chatInput);
                }
                chatInput = "";
                chatTyping = false;
                inputLock = 0.15f;
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                chatInput = "";
                chatTyping = false;
                inputLock = 0.15f;
            }
            return;
        }
        if (net != null && net.connected && !net.worldReady) {
            // Guest is still downloading the host world; wait instead of playing in own world.
            return;
        }
        if (paused) {
            handlePauseInput();
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                paused = false;
                inputLock = 0.25f;
                audio.playClick();
            }
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            adminOpen = !adminOpen;
            adminScroll = 0;
            inventoryOpen = false;
            breaker.reset();
            audio.playClick();
            System.out.println("ORION admin=" + adminOpen);
        }
        if (adminOpen) {
            handleAdminInput();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.C)) {
            toggleInventory();
        }
        boolean left = Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT);
        boolean right = Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT);
        boolean up = Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP);
        boolean down = Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN);
        boolean jump = Gdx.input.isKeyPressed(Input.Keys.SPACE);
        player.update(world, dt, left, right, up, down, jump);
        handlePlayerEvents();
        updateItemEntities(dt);
        updateWorldSimulation(dt);
        zombieManager.update(dt,
            Gdx.input.isButtonPressed(Input.Buttons.LEFT) && cursorInWorld(),
            targetTx * World.TILE + World.TILE / 2f,
            targetRow * World.TILE + World.TILE / 2f);
        autosaveTimer -= dt;
        if (autosaveTimer <= 0f) {
            autosaveTimer = 30f;
            if (!net.connected || net.host) {
                WorldSave.save(world, player, inventory);
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT_BRACKET)) {
            sky.gameTime -= 120000f;
            if (sky.gameTime < 0f) {
                sky.gameTime += 1440000f;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT_BRACKET)) {
            sky.gameTime += 120000f;
            if (sky.gameTime >= 1440000f) {
                sky.gameTime -= 1440000f;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            helpVisible = !helpVisible;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.T) && net != null && net.connected) {
            chatTyping = true;
            chatInput = "";
            breaker.reset();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            System.out.println("ORION muted=" + audio.toggleMute());
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            player.noclip = !player.noclip;
            player.velocity.set(0, 0);
            System.out.println("ORION noclip=" + player.noclip);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) {
            lighting.enabled = !lighting.enabled;
            System.out.println("ORION lighting=" + lighting.enabled);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            toggleInventory();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.Q) && !inventoryOpen) {
            dropSelectedItem();
        }
        for (int i = 0; i < Inventory.HOTBAR_SIZE; i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                if (inventory.selected != i) {
                    inventory.selected = i;
                    audio.playClick();
                }
            }
        }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            float vx = virtualX();
            float vy = virtualY();
            if (inventoryOpen && openChest != null && handleChestClick(vx, vy)) {
                // consumed by the chest window
            } else if (inventoryOpen && handleInventoryClick(vx, vy)) {
                // consumed by the inventory window / crafting panel
            } else {
                int slot = slotAt(vx, vy);
                if (slot >= 0) {
                    if (inventoryOpen) {
                        // Click once to pick the stack up, it follows the
                        // cursor, click again to put it down / swap / merge.
                        clickSlotWithHeld(slot);
                        rebuildCraftList();
                    } else if (slot < Inventory.HOTBAR_SIZE) {
                        inventory.selected = slot;
                    }
                    audio.playClick();
                } else {
                    int topSlot = topSlotAt(vx, vy);
                    if (topSlot >= 0) {
                        inventory.selected = topSlot;
                        audio.playClick();
                    }
                }
            }
        }
        fixedAccumulator += dt;
        if (fixedAccumulator > 0.083f) {
            fixedAccumulator = 0.083f;
        }
        while (fixedAccumulator >= 0.016f) {
            fixedAccumulator -= 0.016f;
            updateMining();
        }
        updatePlacing();
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (inventoryOpen) {
                inventoryOpen = false;
                openChest = null;
                breaker.reset();
                audio.playClick();
            } else {
                paused = true;
                inputLock = 0.1f;
                breaker.reset();
                audio.playClick();
            }
        }
    }

    private static final float CHEST_SLOT = 40f;

    private float chestPanelX() {
        return (VIEW_W - 9 * CHEST_SLOT) / 2f;
    }

    private float chestPanelY() {
        return VIEW_H - 3 * CHEST_SLOT - 70f;
    }

    private void drawChestPanel() {
        float px = chestPanelX();
        float py = chestPanelY();
        batch.setColor(0f, 0f, 0f, 0.75f);
        batch.draw(pixel, px - 10f, py - 10f, 9 * CHEST_SLOT + 20f, 3 * CHEST_SLOT + 50f);
        batch.setColor(Color.WHITE);
        font.getData().setScale(0.6f);
        font.draw(batch, "Chest", px, py + 3 * CHEST_SLOT + 32f);
        font.getData().setScale(1f);
        for (int i = 0; i < openChest.length; i++) {
            float sx = px + (i % 9) * CHEST_SLOT;
            float sy = py + (2 - i / 9) * CHEST_SLOT;
            batch.setColor(1f, 1f, 1f, 0.25f);
            batch.draw(pixel, sx + 1f, sy + 1f, CHEST_SLOT - 2f, CHEST_SLOT - 2f);
            batch.setColor(Color.WHITE);
            TextureRegion icon = slotIcon(openChest[i]);
            drawIconFit(icon, sx + 4f, sy + 4f, CHEST_SLOT - 8f, CHEST_SLOT - 8f);
            if (openChest[i].count > 1) {
                font.getData().setScale(0.5f);
                font.draw(batch, Integer.toString(openChest[i].count), sx + 24f, sy + 14f);
                font.getData().setScale(1f);
            }
        }
    }

    private boolean handleChestClick(float vx, float vy) {
        float px = chestPanelX();
        float py = chestPanelY();
        for (int i = 0; i < openChest.length; i++) {
            float sx = px + (i % 9) * CHEST_SLOT;
            float sy = py + (2 - i / 9) * CHEST_SLOT;
            if (vx >= sx && vx < sx + CHEST_SLOT && vy >= sy && vy < sy + CHEST_SLOT) {
                clickSlotObjectWithHeld(openChest[i]);
                audio.playClick();
                return true;
            }
        }
        return false;
    }

    private void clickSlotObjectWithHeld(Inventory.Slot slot) {
        if (heldSlot.isEmpty()) {
            copySlot(slot, heldSlot);
            slot.block = null;
            slot.itemTexture = null;
            slot.itemName = null;
            slot.count = 0;
            return;
        }
        if (slot.isEmpty()) {
            copySlot(heldSlot, slot);
            clearHeld();
            return;
        }
        boolean same = slot.block == heldSlot.block
            && java.util.Objects.equals(slot.itemTexture, heldSlot.itemTexture);
        if (same) {
            int move = Math.min(Inventory.MAX_STACK - slot.count, heldSlot.count);
            slot.count += move;
            heldSlot.count -= move;
            if (heldSlot.count <= 0) {
                clearHeld();
            }
            return;
        }
        Inventory.Slot tmp = new Inventory.Slot();
        copySlot(slot, tmp);
        copySlot(heldSlot, slot);
        copySlot(tmp, heldSlot);
    }

    private void clickSlotWithHeld(int index) {
        Inventory.Slot slot = inventory.slots[index];
        if (heldSlot.isEmpty()) {
            copySlot(slot, heldSlot);
            slot.block = null;
            slot.itemTexture = null;
            slot.itemName = null;
            slot.count = 0;
            return;
        }
        if (slot.isEmpty()) {
            copySlot(heldSlot, slot);
            clearHeld();
            return;
        }
        boolean same = slot.block == heldSlot.block
            && java.util.Objects.equals(slot.itemTexture, heldSlot.itemTexture);
        if (same) {
            int move = Math.min(Inventory.MAX_STACK - slot.count, heldSlot.count);
            slot.count += move;
            heldSlot.count -= move;
            if (heldSlot.count <= 0) {
                clearHeld();
            }
            return;
        }
        Inventory.Slot tmp = new Inventory.Slot();
        copySlot(slot, tmp);
        copySlot(heldSlot, slot);
        copySlot(tmp, heldSlot);
    }

    private static void copySlot(Inventory.Slot from, Inventory.Slot to) {
        to.block = from.block;
        to.itemTexture = from.itemTexture;
        to.itemName = from.itemName;
        to.count = from.count;
    }

    private void clearHeld() {
        heldSlot.block = null;
        heldSlot.itemTexture = null;
        heldSlot.itemName = null;
        heldSlot.count = 0;
    }

    /** Q throws one item from the selected hotbar slot in front of the player. */
    private void dropSelectedItem() {
        Inventory.Slot slot = inventory.slots[inventory.selected];
        if (slot.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(
            player.center.x + player.direction * 24f, player.center.y - 16f,
            slot.block, 0);
        item.itemTexture = slot.itemTexture;
        item.itemName = slot.itemName;
        item.velocity.x = player.direction * 3f;
        item.velocity.y = -3f;
        item.pickupDelay = 1.2f;
        world.itemEntities.add(item);
        slot.count--;
        if (slot.count <= 0) {
            slot.block = null;
            slot.itemTexture = null;
            slot.itemName = null;
            slot.count = 0;
        }
        audio.playClick();
    }

    private void updateItemEntities(float dt) {
        entityAccumulator += Math.min(dt, 0.25f);
        while (entityAccumulator >= 1f / 60f) {
            entityAccumulator -= 1f / 60f;
            for (int i = world.itemEntities.size() - 1; i >= 0; i--) {
                ItemEntity item = world.itemEntities.get(i);
                item.update(world, player, inventory);
                if (item.pickedUp) {
                    audio.playTakeItem();
                    if (inventoryOpen) {
                        rebuildCraftList();
                    }
                }
                if (item.splashEvent != 0) {
                    audio.playSplash(item.splashEvent);
                }
                if (!item.active) {
                    world.itemEntities.remove(i);
                }
            }
        }
    }

    /**
     * Sand and clay crumble smoothly: an unsupported tile becomes a falling
     * block that accelerates downward pixel by pixel (slowly through water)
     * and settles back into a tile when it lands, instead of teleporting
     * one tile per tick. Turf does not fall.
     */
    private void updateFallingBlocks(float dt) {
        int gx0 = Math.max(0, (int) ((player.center.x - VIEW_W / 2f) / World.TILE) - 20);
        int gx1 = Math.min(World.WIDTH, (int) ((player.center.x + VIEW_W / 2f) / World.TILE) + 20);
        // Player y grows downward (tile row = y / TILE); the falling entity
        // itself is drawn bottom-up, so convert row -> ty when spawning.
        int row0 = Math.max(0, (int) ((player.center.y - VIEW_H / 2f) / World.TILE) - 20);
        int row1 = Math.min(World.HEIGHT - 1, (int) ((player.center.y + VIEW_H / 2f) / World.TILE) + 20);
        for (int row = row1; row >= row0; row--) {
            int ty = World.HEIGHT - 1 - row;
            for (int tx = gx0; tx < gx1; tx++) {
                Tile tile = world.tiles[tx + row * world.tilesX];
                int id = tile.getBlockId();
                Block block = id == 0 ? null : Block.BLOCKS[id];
                boolean falls = id == Block.SAND.id || id == Block.CLAY.id
                    || (block != null && block.unstable);
                if (!falls) {
                    continue;
                }
                Tile below = world.tiles[tx + (row + 1) * world.tilesX];
                if (below.getBlockId() != 0) {
                    continue;
                }
                FallingBlock falling = new FallingBlock();
                falling.tx = tx;
                falling.y = ty * World.TILE;
                falling.blockId = id;
                falling.data = tile.getBlockData();
                fallingBlocks.add(falling);
                tile.setBlockId(0);
                tile.setBlockData(0);
                world.blocksChanged = true;
            }
        }
        for (int i = fallingBlocks.size() - 1; i >= 0; i--) {
            FallingBlock falling = fallingBlocks.get(i);
            int ty = (int) Math.floor(falling.y / World.TILE);
            int row = World.HEIGHT - 1 - ty;
            boolean inWater = row >= 0 && row < world.tilesY
                && world.tiles[falling.tx + row * world.tilesX].getLiquidId() == Liquids.WATER_ID;
            // Clay is heavier than sand and falls faster.
            boolean clay = falling.blockId == Block.CLAY.id;
            float gravity = clay ? 1500f : 900f;
            float maxSpeed = inWater ? (clay ? 140f : 90f) : (clay ? 620f : 420f);
            falling.vy = Math.min(falling.vy + gravity * dt, maxSpeed);
            falling.y -= falling.vy * dt;
            int underTy = (int) Math.floor((falling.y - 0.01f) / World.TILE);
            int underRow = World.HEIGHT - 1 - underTy;
            boolean supported = underTy < 0 || (underRow >= 0 && underRow < world.tilesY
                && world.tiles[falling.tx + underRow * world.tilesX].getBlockId() != 0);
            if (supported) {
                int placeTy = Math.max(0, underTy + 1);
                while (placeTy < World.HEIGHT
                    && world.tiles[falling.tx + (World.HEIGHT - 1 - placeTy) * world.tilesX].getBlockId() != 0) {
                    placeTy++;
                }
                if (placeTy < World.HEIGHT) {
                    Tile target = world.tiles[falling.tx + (World.HEIGHT - 1 - placeTy) * world.tilesX];
                    target.setBlockId(falling.blockId);
                    target.setBlockData(falling.data);
                    target.setLiquidId(0);
                    world.blocksChanged = true;
                }
                fallingBlocks.remove(i);
            }
        }
    }

    private void drawFallingBlocks() {
        for (FallingBlock falling : fallingBlocks) {
            AtlasRegistry.Region region = atlas.get("tiles/block_" + falling.blockId);
            if (region == null) {
                continue;
            }
            int ty = (int) Math.floor(falling.y / World.TILE);
            int light = lighting.getLight(falling.tx, World.HEIGHT - 1 - ty);
            batch.setColor(((light >> 16) & 0xFF) / 255f, ((light >> 8) & 0xFF) / 255f,
                (light & 0xFF) / 255f, 1f);
            batch.draw(AtlasRegistry.variant(region, (falling.data >> 6) & 3),
                falling.tx * World.TILE, falling.y, World.TILE, World.TILE);
        }
        batch.setColor(Color.WHITE);
    }

    private void updateWorldSimulation(float dt) {
        world.updateFallingTrees();
        updateFallingBlocks(dt);
        // Liquids run every 100 ms: at the original 1000 ms cadence water
        // drained painfully slowly (one step per two seconds).
        tilesTimer += dt * 1000f;
        while (tilesTimer >= 100f) {
            tilesTimer -= 100f;
            float focusX = player.center.x;
            float focusY = World.HEIGHT * World.TILE - player.center.y;
            int minTileX = (int) ((focusX - VIEW_W / 2f) / World.TILE) - 20;
            int maxTileX = (int) ((focusX + VIEW_W / 2f) / World.TILE) + 20;
            int minBottomTileY = (int) ((focusY - VIEW_H / 2f) / World.TILE) - 20;
            int maxBottomTileY = (int) ((focusY + VIEW_H / 2f) / World.TILE) + 20;
            int minRow = World.HEIGHT - 1 - maxBottomTileY;
            int maxRow = World.HEIGHT - 1 - minBottomTileY;
            world.updateLiquids(minTileX, maxTileX, minRow, maxRow);
        }
    }

    private void handlePlayerEvents() {
        Tile tile = tileUnderPlayer();
        int blockMaterial = 0;
        int liquidId = 0;
        if (tile != null) {
            liquidId = tile.getLiquidId();
            Block block = tile.getBlockId() == 0 ? null : Block.BLOCKS[tile.getBlockId()];
            if (block == null && Collision.bottomTileCollided != null) {
                block = Block.BLOCKS[Collision.bottomTileCollided.getBlockId()];
            }
            if (block != null) {
                blockMaterial = block.material;
            }
        }
        if (player.stepEvent) {
            audio.playStep(blockMaterial, liquidId);
        }
        if (player.landEvent) {
            audio.playLand(blockMaterial, liquidId);
            if (tile != null && tile.getBlockId() != 0) {
                particles.burst(atlas.get("tiles/block_" + tile.getBlockId()),
                    player.center.x, player.position.y + CharacterModel.HEIGHT, 5, 1.6f);
            }
        }
        if (player.splashEvent != 0) {
            audio.playSplash(player.splashEvent);
        }
        if (player.damageEvent > 0) {
            damageFlash = 0.35f;
            System.out.println("ORION damage=" + player.damageEvent + " health=" + player.health);
        }
        if (!player.alive) {
            player.respawn(spawnPosX, spawnPosY);
            System.out.println("ORION respawn");
        }
    }

    private Tile tileUnderPlayer() {
        int tx = (int) (player.center.x / World.TILE);
        int ty = (int) ((player.position.y + CharacterModel.HEIGHT - 1f) / World.TILE);
        if (tx < 0 || tx >= world.tilesX || ty < 0 || ty >= world.tilesY) {
            return null;
        }
        return world.tiles[tx + ty * world.tilesX];
    }

    private static final float ADMIN_W = 900f;
    private static final float ADMIN_H = 620f;
    private static final int ADMIN_COLS = 8;
    private static final int ADMIN_ROWS = 4;
    private static final float ADMIN_CELL = 100f;
    private static final float ADMIN_ICON = 48f;

    private int adminEntryCount() {
        return adminTab == 0 ? adminBlocks.size() : adminItems.size();
    }

    private int adminMaxScroll() {
        int rows = (adminEntryCount() + ADMIN_COLS - 1) / ADMIN_COLS;
        return Math.max(0, rows - ADMIN_ROWS);
    }

    private void clampAdminScroll() {
        adminScroll = Math.max(0, Math.min(adminMaxScroll(), adminScroll));
    }

    private static float adminX() {
        return (VIEW_W - ADMIN_W) / 2f;
    }

    private static float adminY() {
        return (VIEW_H - ADMIN_H) / 2f;
    }

    private static int adminItemSortKey(String name) {
        if (name.startsWith("item_")) {
            try {
                return Integer.parseInt(name.substring(5));
            } catch (NumberFormatException e) {
                return 100000;
            }
        }
        return 200000 + Math.abs(name.hashCode() % 10000);
    }

    private void giveAdminEntry(int index) {
        if (adminTab == 0) {
            if (index < 0 || index >= adminBlocks.size()) {
                return;
            }
            Block block = adminBlocks.get(index);
            int count = inventory.addStack(block, Inventory.MAX_STACK);
            System.out.println("ORION admin give " + block.name + " +" + count);
        } else {
            if (index < 0 || index >= adminItems.size()) {
                return;
            }
            String name = adminItems.get(index);
            int count = inventory.addItemStack(name, name.replace('_', ' '), Inventory.MAX_STACK);
            System.out.println("ORION admin give " + name + " +" + count);
        }
        audio.playClick();
    }

    private void giveAllAdmin() {
        int total = 0;
        if (adminTab == 0) {
            for (Block block : adminBlocks) {
                int count = inventory.addStack(block, Inventory.MAX_STACK);
                total += count;
                if (count < Inventory.MAX_STACK) {
                    break;
                }
            }
        } else {
            for (String name : adminItems) {
                int count = inventory.addItemStack(name, name.replace('_', ' '), Inventory.MAX_STACK);
                total += count;
                if (count < Inventory.MAX_STACK) {
                    break;
                }
            }
        }
        System.out.println("ORION admin giveAll=" + total);
        audio.playClick();
    }

    private void handleAdminInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            adminOpen = false;
            audio.playClick();
            System.out.println("ORION admin=false");
            return;
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }
        float vx = virtualX();
        float vy = virtualY();
        float px = adminX();
        float py = adminY();
        if (hit(vx, vy, px + 20f, py + ADMIN_H - 66f, 140f, 30f)) {
            adminTab = 0;
            adminScroll = 0;
            audio.playClick();
            return;
        }
        if (hit(vx, vy, px + 170f, py + ADMIN_H - 66f, 140f, 30f)) {
            adminTab = 1;
            adminScroll = 0;
            audio.playClick();
            return;
        }
        if (hit(vx, vy, px + ADMIN_W - 330f, py + ADMIN_H - 48f, 150f, 36f)) {
            giveAllAdmin();
            return;
        }
        if (hit(vx, vy, px + ADMIN_W - 170f, py + ADMIN_H - 48f, 150f, 36f)) {
            adminOpen = false;
            audio.playClick();
            System.out.println("ORION admin=false");
            return;
        }
        float gridTop = py + ADMIN_H - 110f;
        for (int row = 0; row < ADMIN_ROWS; row++) {
            for (int col = 0; col < ADMIN_COLS; col++) {
                int entry = (adminScroll + row) * ADMIN_COLS + col;
                float cx = px + 40f + col * ADMIN_CELL;
                float cy = gridTop - (row + 1) * ADMIN_CELL;
                if (hit(vx, vy, cx, cy, ADMIN_CELL - 6f, ADMIN_CELL - 6f) && entry < adminEntryCount()) {
                    giveAdminEntry(entry);
                    return;
                }
            }
        }
    }

    // Original CraftingPanelUI layout inside game_inventory_background.png (639x495), offsets in
    // dialog-local top-left coordinates; the crafting panel is placed at (327, 34).
    private static final float CRAFT_X = 327f;
    private static final float CRAFT_Y = 34f;
    private static final float CRAFT_PANEL_W = 303f;
    private static final float CRAFT_PANEL_H = 452f;
    private static final int CRAFT_ROWS = 7;
    private static final float CRAFT_TAB_STEP = 42f;
    private static final float CRAFT_TAB_SIZE = 41f;
    private static final float CRAFT_REPAIR_X = 257f;
    private static final float CRAFT_LIST_X = -5f;
    private static final float CRAFT_LIST_Y = 53f;
    private static final float CRAFT_ROW_W = 281f;
    private static final float CRAFT_ROW_H = 46f;
    private static final float CRAFT_ROW_STEP = 42f;
    private static final float CRAFT_SCROLL_X = 279f;
    private static final float CRAFT_SCROLL_Y = 48f;
    private static final float CRAFT_SCROLL_LEN = 288f;
    private static final float CRAFT_VIEWER_X = 16f;
    private static final float CRAFT_VIEWER_Y = 370f;
    private static final float CRAFT_NAME_X = 50f;
    private static final float CRAFT_NAME_Y = 366f;
    private static final float CRAFT_ING_X = 16f;
    private static final float CRAFT_ING_Y = 405f;
    private static final float CRAFT_BTN_X = 162f;
    private static final float CRAFT_BTN_Y = 372f;
    private static final float CRAFT_BTN_W = 122f;
    private static final float CRAFT_BTN_H = 59f;

    private void toggleInventory() {
        if (inventoryOpen) {
            inventoryOpen = false;
            breaker.reset();
            audio.playClick();
        } else {
            openInventory();
        }
    }

    private void openInventory() {
        inventoryOpen = true;
        craftUtility = computeCraftUtility();
        craftCategory = defaultCategoryForUtility(craftUtility);
        craftScroll = 0;
        craftSelect = 0;
        rebuildCraftList();
        breaker.reset();
        audio.playOpen();
    }

    private static int defaultCategoryForUtility(int utility) {
        switch (utility) {
            case 1: return 1;
            case 2: return 2;
            case 4: return 6;
            default: return 5;
        }
    }

    private int computeCraftUtility() {
        int cx = (int) (player.center.x / World.TILE);
        int cy = World.HEIGHT - 1 - (int) (player.center.y / World.TILE);
        int best = 0;
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int y = cy - 5; y <= cy + 5; y++) {
                if (x < 0 || x >= world.tilesX || y < 0 || y >= world.tilesY) {
                    continue;
                }
                int id = world.tiles[x + y * world.tilesX].getBlockId();
                if (id == 0) {
                    continue;
                }
                int utility = stationUtility(id);
                if (utility > best) {
                    best = utility;
                }
            }
        }
        return best;
    }

    private static int stationUtility(int blockId) {
        if (blockId == Block.WORKBENCH.id) {
            return 1;
        }
        if (blockId == Block.ANVIL.id) {
            return 2;
        }
        if (blockId == Block.ALCHEMICAL_TABLE.id) {
            return 3;
        }
        if (blockId == Block.WORKSHOP.id) {
            return 4;
        }
        return 0;
    }

    private boolean isRecipeAvailable(Crafting.Recipe recipe) {
        return recipe.requiredUtility == 0 || recipe.requiredUtility == craftUtility;
    }

    private boolean tabVisible(int category) {
        if (craftUtility == 4) {
            return category == 6;
        }
        return category >= 0 && category < 6;
    }

    private float tabX(int category) {
        if (craftUtility == 4) {
            return category == 6 ? 0f : -1000f;
        }
        return CRAFT_TAB_STEP * category;
    }

    /** Port of CraftingPanelUI.generateRecipeList + sortRecipeList. */
    private void rebuildCraftList() {
        java.util.ArrayList<Crafting.Recipe> sorted = new java.util.ArrayList<>();
        for (Crafting.Recipe recipe : Crafting.RECIPES) {
            if (recipe.category != craftCategory) {
                continue;
            }
            if (isRecipeAvailable(recipe) && Crafting.canCraft(inventory, recipe)) {
                sorted.add(0, recipe);
            } else {
                sorted.add(recipe);
            }
        }
        craftList.clear();
        craftList.addAll(sorted);
        clampCraftScroll();
        if (craftSelect >= craftList.size()) {
            craftSelect = Math.max(0, craftList.size() - 1);
        }
    }

    private void clampCraftScroll() {
        int max = Math.max(0, craftList.size() - CRAFT_ROWS);
        craftScroll = Math.max(0, Math.min(max, craftScroll));
    }

    private void drawCraftingPanel(float px, float py) {
        float left = px + CRAFT_X;
        batch.setColor(Color.WHITE);
        batch.draw(craftingBackground, left, py + PANEL_H - CRAFT_Y - CRAFT_PANEL_H, CRAFT_PANEL_W, CRAFT_PANEL_H);
        float vx = virtualX();
        float vy = virtualY();
        drawCraftingTabs(left, py, vx, vy);
        float listLeft = left + CRAFT_LIST_X;
        for (int row = 0; row < CRAFT_ROWS; row++) {
            int index = craftScroll + row;
            if (index >= craftList.size()) {
                break;
            }
            Crafting.Recipe recipe = craftList.get(index);
            float topY = CRAFT_Y + CRAFT_LIST_Y + CRAFT_ROW_STEP * row;
            float gy = py + PANEL_H - topY - CRAFT_ROW_H;
            boolean available = isRecipeAvailable(recipe);
            boolean craftable = available && Crafting.canCraft(inventory, recipe);
            boolean selected = index == craftSelect;
            int state;
            if (craftable && selected) {
                state = 1;
            } else if (!craftable && !selected) {
                state = 2;
            } else if (!craftable && selected) {
                state = 3;
            } else {
                state = 0;
            }
            batch.setColor(Color.WHITE);
            batch.draw(craftingItems[row % 3], listLeft, gy, CRAFT_ROW_W, CRAFT_ROW_H,
                0, 47 * state, 281, 46, false, false);
            drawItemViewer(listLeft + 11f, gy + CRAFT_ROW_H - 6f - 32f, recipe.productBlock, recipe.productTexture, recipe.productCount);
            font.getData().setScale(0.4f);
            font.setColor(0.243f, 0.118f, 0.059f, 1f);
            drawWrappedBold(recipe.name.replace('_', ' '), listLeft + 52f, gy + CRAFT_ROW_H - 9f, 120f, 11f, 2);
            for (int k = 0; k < recipe.ingredients.length && k < 3; k++) {
                Crafting.Ingredient ingredient = recipe.ingredients[k];
                float ix = listLeft + 227f - 43f * k;
                float iy = gy + CRAFT_ROW_H - 7f - 30f;
                drawIngredient(ix, iy, ingredient);
            }
        }
        drawCraftingScrollbar(left, py, vx, vy);
        drawCraftingSelected(left, py, vx, vy);
    }

    private void drawCraftingTabs(float left, float py, float vx, float vy) {
        float gy = py + PANEL_H - (CRAFT_Y + 4f) - CRAFT_TAB_SIZE;
        for (int i = 0; i < 7; i++) {
            if (!tabVisible(i)) {
                continue;
            }
            float tx = left + tabX(i);
            int frame = craftCategory == i ? 2 : (hit(vx, vy, tx, gy, CRAFT_TAB_SIZE, CRAFT_TAB_SIZE) ? 1 : 0);
            batch.setColor(Color.WHITE);
            batch.draw(tabCategories[i], tx, gy, CRAFT_TAB_SIZE, CRAFT_TAB_SIZE, 0, frame * 42, 41, 41, false, false);
        }
        if (craftUtility != 4) {
            float rx = left + CRAFT_REPAIR_X;
            int frame = hit(vx, vy, rx, gy, CRAFT_TAB_SIZE, CRAFT_TAB_SIZE) ? 1 : 0;
            batch.setColor(Color.WHITE);
            batch.draw(tabRepair, rx, gy, CRAFT_TAB_SIZE, CRAFT_TAB_SIZE, 0, frame * 42, 41, 41, false, false);
        }
    }

    private void drawCraftingScrollbar(float left, float py, float vx, float vy) {
        // Port of BrownScrollBarUI / VScrollBarUI / ScrollBarHandleUI inside CraftingPanelUI.
        float barX = left + CRAFT_SCROLL_X;
        float top = CRAFT_Y + CRAFT_SCROLL_Y;
        float gap = CRAFT_SCROLL_LEN - 18f;
        float barH = gap + 32f;
        float upY = py + PANEL_H - top - 18f;
        float downY = py + PANEL_H - (top + CRAFT_SCROLL_LEN) - 18f;
        // track strip (brown_scrol_bar_beg 16x4, tile 16x1, end 16x4) drawn at background offset (1, 2)
        float stripX = barX + 1f;
        float stripTop = top + 2f;
        float stripH = barH;
        batch.setColor(Color.WHITE);
        batch.draw(brownBeg, stripX, py + PANEL_H - stripTop - 4f, 16f, 4f);
        int tileH = (int) (stripH - 8f);
        for (int i = 0; i < tileH; i++) {
            batch.draw(brownTile, stripX, py + PANEL_H - (stripTop + 4f) - i - 1f, 16f, 1f);
        }
        batch.draw(brownEnd, stripX, py + PANEL_H - (stripTop + 4f + tileH) - 4f, 16f, 4f);
        // up / down buttons (3 frames of 18x18 separated by 1px)
        int upFrame = hit(vx, vy, barX, upY, 18f, 18f) ? 1 : 0;
        batch.draw(scrollUp, barX, upY, 18f, 18f, 0, upFrame * 19, 18, 18, false, false);
        int downFrame = hit(vx, vy, barX, downY, 18f, 18f) ? 1 : 0;
        batch.draw(scrollDown, barX, downY, 18f, 18f, 0, downFrame * 19, 18, 18, false, false);
        // handle: minHeight = 7 + 15 + 7 = 29; height grows with thumbPercent (0.4) of the free track
        int total = craftList.size();
        int pages = Math.max(1, (total + CRAFT_ROWS - 1) / CRAFT_ROWS);
        float trackH = stripH;
        float free = trackH - 29f - (pages - 1);
        if (free < 0f) {
            free = 0f;
        }
        free = Math.round(free * 0.4f);
        float handleH = 29f + free;
        float handleSpan = trackH - handleH;
        float handleY = 0f;
        int maxScroll = Math.max(0, total - CRAFT_ROWS);
        if (maxScroll > 0 && handleSpan > 0f) {
            handleY = handleSpan * craftScroll / (float) maxScroll;
        }
        handleY = Math.round(handleY);
        float hx = barX - 1f;
        float hTop = stripTop + handleY;
        int frame = 0;
        if (total <= CRAFT_ROWS) {
            frame = 3;
        } else if (craftScroll > 0 || pages > 1) {
            frame = 0;
        }
        boolean hover = hit(vx, vy, hx, py + PANEL_H - hTop - handleH, 18f, handleH);
        if (frame != 3 && hover) {
            frame = 1;
        }
        int begH = 7;
        int midH = 15;
        int endH = 7;
        float inner = handleH - begH - midH - endH;
        float firstTiles = inner * 0.5f;
        float secondTiles = inner - firstTiles;
        float yTop = py + PANEL_H - hTop;
        batch.setColor(Color.WHITE);
        batch.draw(scrollTop, hx, yTop - begH, 18f, begH, 0, frame * 8, 18, 7, false, false);
        for (float t = 0f; t + 3f <= firstTiles; t += 3f) {
            batch.draw(scrollTile, hx, yTop - begH - t - 3f, 18f, 3f);
        }
        float midY = yTop - begH - firstTiles - midH;
        batch.draw(scrollMiddle, hx, midY, 18f, midH, 0, frame * 16, 18, 15, false, false);
        float endY = midY - secondTiles - endH;
        for (float t = 0f; t + 3f <= secondTiles; t += 3f) {
            batch.draw(scrollTile, hx, midY - t - 3f, 18f, 3f);
        }
        batch.draw(scrollBottom, hx, endY, 18f, endH, 0, frame * 8, 18, 7, false, false);
        batch.setColor(Color.WHITE);
    }

    private void drawCraftingSelected(float left, float py, float vx, float vy) {
        if (craftSelect < 0 || craftSelect >= craftList.size()) {
            return;
        }
        Crafting.Recipe recipe = craftList.get(craftSelect);
        boolean available = isRecipeAvailable(recipe);
        boolean can = available && Crafting.canCraft(inventory, recipe);
        drawItemViewer(left + CRAFT_VIEWER_X, py + PANEL_H - (CRAFT_Y + CRAFT_VIEWER_Y) - 32f,
            recipe.productBlock, recipe.productTexture, recipe.productCount);
        font.getData().setScale(0.42f);
        font.setColor(0.922f, 0.737f, 0.518f, 1f);
        String displayName = recipe.name.replace('_', ' ');
        float nameTopGl = py + PANEL_H - (CRAFT_Y + CRAFT_NAME_Y) - 36f;
        drawWrappedBold(displayName, left + CRAFT_NAME_X, nameTopGl + 12f, 110f, 11f, 2);
        for (int i = 0; i < recipe.ingredients.length && i < 3; i++) {
            Crafting.Ingredient ingredient = recipe.ingredients[i];
            drawIngredient(left + CRAFT_ING_X + 41f * i, py + PANEL_H - (CRAFT_Y + CRAFT_ING_Y) - 30f, ingredient);
        }
        float bx = left + CRAFT_BTN_X;
        float by = py + PANEL_H - (CRAFT_Y + CRAFT_BTN_Y) - CRAFT_BTN_H;
        boolean hover = hit(vx, vy, bx, by, CRAFT_BTN_W, CRAFT_BTN_H);
        String label;
        boolean big = false;
        if (!available) {
            label = Crafting.requiredUtilityLabel(recipe.requiredUtility);
        } else if (!can) {
            label = "NOT ENOUGH RESOURCES";
        } else {
            label = "CREATE";
            big = true;
        }
        drawCraftButton(bx, by, can, hover, label, big);
    }

    private void drawCraftButton(float gx, float gy, boolean enabled, boolean hover, String text, boolean big) {
        int frame = !enabled ? 3 : (hover ? 1 : 0);
        batch.setColor(Color.WHITE);
        batch.draw(craftButtonGreen, gx, gy, CRAFT_BTN_W, CRAFT_BTN_H, 0, frame * 60, 122, 59, false, false);
        font.setColor(1f, 1f, 1f, enabled ? 1f : 0.85f);
        if (big) {
            font.getData().setScale(0.72f);
            glyphLayout.setText(font, text);
            float tx = gx + (CRAFT_BTN_W - glyphLayout.width) / 2f;
            float ty = gy + CRAFT_BTN_H / 2f + glyphLayout.height / 2f;
            font.setColor(0f, 0f, 0f, 0.8f);
            drawBold(text, tx + 1.5f, ty - 1.5f);
            font.setColor(1f, 1f, 1f, 1f);
            drawBold(text, tx, ty);
        } else {
            font.getData().setScale(0.38f);
            String[] words = text.split(" ");
            java.util.ArrayList<String> lines = new java.util.ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                glyphLayout.setText(font, candidate);
                if (glyphLayout.width > CRAFT_BTN_W - 14f && line.length() > 0) {
                    lines.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            if (line.length() > 0) {
                lines.add(line.toString());
            }
            if (lines.size() > 2) {
                lines = new java.util.ArrayList<>(lines.subList(0, 2));
            }
            float total = lines.size() * 11f;
            float y = gy + CRAFT_BTN_H / 2f + total / 2f - 9f;
            for (String l : lines) {
                glyphLayout.setText(font, l);
                float tx = gx + (CRAFT_BTN_W - glyphLayout.width) / 2f;
                font.setColor(0f, 0f, 0f, 0.8f);
                drawBold(l, tx + 1.5f, y - 1.5f);
                font.setColor(1f, 1f, 1f, enabled ? 1f : 0.9f);
                drawBold(l, tx, y);
                y -= 11f;
            }
        }
    }

    private void drawItemViewer(float gx, float gy, Block block, String itemTexture, int count) {
        batch.setColor(Color.WHITE);
        batch.draw(itemBackground, gx, gy, 32f, 32f);
        TextureRegion icon = iconFor(block, itemTexture);
        drawIconFit(icon, gx + 3f, gy + 3f, 26f, 26f);
        if (count > 1) {
            font.getData().setScale(0.42f);
            String text = Integer.toString(count);
            glyphLayout.setText(font, text);
            float tx = gx + 32f - glyphLayout.width - 1f;
            float ty = gy + 9f;
            font.setColor(0f, 0f, 0f, 0.85f);
            drawBold(text, tx + 1f, ty - 1f);
            font.setColor(1f, 1f, 1f, 1f);
            drawBold(text, tx, ty);
        }
    }

    private void drawIngredient(float gx, float gy, Crafting.Ingredient ingredient) {
        batch.setColor(Color.WHITE);
        batch.draw(ingredientBackground, gx, gy, 42f, 30f);
        TextureRegion icon = iconFor(ingredient.block, ingredient.itemTexture);
        drawIconFit(icon, gx + 2f, gy + 3f, 24f, 24f);
        int have = Crafting.count(inventory, ingredient);
        boolean enough = have >= ingredient.count;
        font.getData().setScale(0.44f);
        if (enough) {
            font.setColor(0.443f, 0.776f, 0.231f, 1f);
        } else {
            font.setColor(1f, 0.373f, 0.027f, 1f);
        }
        String text = Integer.toString(ingredient.count);
        glyphLayout.setText(font, text);
        font.draw(batch, text, gx + 23f + (18f - glyphLayout.width) / 2f, gy + 30f - 9f);
    }

    private void drawWrappedBold(String text, float x, float baseline, float maxWidth, float lineStep, int maxLines) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        float y = baseline;
        int lines = 0;
        for (int i = 0; i < words.length; i++) {
            String candidate = line.length() == 0 ? words[i] : line + " " + words[i];
            glyphLayout.setText(font, candidate);
            if (glyphLayout.width > maxWidth && line.length() > 0) {
                drawBold(line.toString(), x, y);
                lines++;
                y -= lineStep;
                line = new StringBuilder(words[i]);
                if (lines >= maxLines) {
                    return;
                }
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0 && lines < maxLines) {
            drawBold(line.toString(), x, y);
        }
    }

    private void drawWrapped(String text, float x, float baseline, float maxWidth, float lineStep, int maxLines) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        float y = baseline;
        int lines = 0;
        for (int i = 0; i < words.length; i++) {
            String candidate = line.length() == 0 ? words[i] : line + " " + words[i];
            glyphLayout.setText(font, candidate);
            if (glyphLayout.width > maxWidth && line.length() > 0) {
                font.draw(batch, line.toString(), x, y);
                lines++;
                y -= lineStep;
                line = new StringBuilder(words[i]);
                if (lines >= maxLines) {
                    return;
                }
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0 && lines < maxLines) {
            font.draw(batch, line.toString(), x, y);
        }
    }

    /** Returns true when the click was consumed by the inventory window or its crafting panel. */
    private boolean handleInventoryClick(float vx, float vy) {
        float px = panelX();
        float py = panelY();
        if (!hit(vx, vy, px, py, PANEL_W, PANEL_H)) {
            return false;
        }
        if (hit(vx, vy, px + 610f, py + PANEL_H - 4f - 28f, 29f, 28f)) {
            inventoryOpen = false;
            breaker.reset();
            audio.playClick();
            return true;
        }
        float left = px + CRAFT_X;
        float tabY = py + PANEL_H - (CRAFT_Y + 4f) - CRAFT_TAB_SIZE;
        for (int i = 0; i < 7; i++) {
            if (!tabVisible(i)) {
                continue;
            }
            if (hit(vx, vy, left + tabX(i), tabY, CRAFT_TAB_SIZE, CRAFT_TAB_SIZE)) {
                if (craftCategory != i) {
                    craftCategory = i;
                    craftScroll = 0;
                    craftSelect = 0;
                    rebuildCraftList();
                }
                audio.playClick();
                return true;
            }
        }
        if (craftUtility != 4 && hit(vx, vy, left + CRAFT_REPAIR_X, tabY, CRAFT_TAB_SIZE, CRAFT_TAB_SIZE)) {
            audio.playClick();
            return true;
        }
        float listLeft = left + CRAFT_LIST_X;
        for (int row = 0; row < CRAFT_ROWS; row++) {
            int index = craftScroll + row;
            if (index >= craftList.size()) {
                break;
            }
            float topY = CRAFT_Y + CRAFT_LIST_Y + CRAFT_ROW_STEP * row;
            float ry = py + PANEL_H - topY - CRAFT_ROW_H;
            if (hit(vx, vy, listLeft, ry, CRAFT_ROW_W, CRAFT_ROW_H)) {
                craftSelect = index;
                audio.playClick();
                return true;
            }
        }
        float bx = left + CRAFT_BTN_X;
        float by = py + PANEL_H - (CRAFT_Y + CRAFT_BTN_Y) - CRAFT_BTN_H;
        if (hit(vx, vy, bx, by, CRAFT_BTN_W, CRAFT_BTN_H)) {
            if (craftSelect >= 0 && craftSelect < craftList.size()) {
                Crafting.Recipe recipe = craftList.get(craftSelect);
                if (isRecipeAvailable(recipe) && Crafting.craft(inventory, recipe)) {
                    audio.playClick();
                    System.out.println("ORION crafted " + recipe.name + " x" + recipe.productCount);
                    rebuildCraftList();
                } else {
                    System.out.println("ORION craft missing " + recipe.name);
                }
            }
            return true;
        }
        float lx = vx - px;
        float ly = py + PANEL_H - vy;
        if (lx >= CRAFT_X && lx < CRAFT_X + CRAFT_PANEL_W && ly >= CRAFT_Y && ly < CRAFT_Y + CRAFT_PANEL_H) {
            return true;
        }
        return false;
    }

    private static Texture uiTexture(String name) {
        Texture texture = new Texture(Gdx.files.internal("converted/ui/" + name));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private void drawAdminMenu() {
        batch.setColor(0f, 0f, 0f, 0.78f);
        batch.draw(pixel, 0f, 0f, VIEW_W, VIEW_H);
        float px = adminX();
        float py = adminY();
        batch.setColor(0.12f, 0.11f, 0.1f, 0.97f);
        batch.draw(pixel, px, py, ADMIN_W, ADMIN_H);
        batch.setColor(0.55f, 0.45f, 0.25f, 1f);
        batch.draw(pixel, px, py + ADMIN_H - 4f, ADMIN_W, 4f);
        batch.draw(pixel, px, py, ADMIN_W, 4f);
        batch.setColor(Color.WHITE);
        font.getData().setScale(0.8f);
        font.setColor(1f, 0.85f, 0.4f, 1f);
        font.draw(batch, "ADMIN MENU", px + 24f, py + ADMIN_H - 10f);
        font.getData().setScale(0.58f);
        font.setColor(adminTab == 0 ? 1f : 0.6f, adminTab == 0 ? 1f : 0.6f, 1f, 1f);
        font.draw(batch, "BLOCKS (" + adminBlocks.size() + ")", px + 24f, py + ADMIN_H - 46f);
        font.setColor(adminTab == 1 ? 1f : 0.6f, adminTab == 1 ? 1f : 0.6f, 1f, 1f);
        font.draw(batch, "ITEMS (" + adminItems.size() + ")", px + 190f, py + ADMIN_H - 46f);
        font.setColor(1f, 0.9f, 0.6f, 1f);
        font.draw(batch, "GIVE ALL", px + ADMIN_W - 320f, py + ADMIN_H - 14f);
        font.draw(batch, "CLOSE", px + ADMIN_W - 160f, py + ADMIN_H - 14f);
        float gridTop = py + ADMIN_H - 110f;
        for (int row = 0; row < ADMIN_ROWS; row++) {
            for (int col = 0; col < ADMIN_COLS; col++) {
                int entry = (adminScroll + row) * ADMIN_COLS + col;
                float cx = px + 40f + col * ADMIN_CELL;
                float cy = gridTop - (row + 1) * ADMIN_CELL;
                float cw = ADMIN_CELL - 6f;
                boolean exists = entry < adminEntryCount();
                batch.setColor(exists ? 0.22f : 0.15f, exists ? 0.2f : 0.14f, exists ? 0.18f : 0.13f, 1f);
                batch.draw(pixel, cx, cy, cw, cw);
                if (!exists) {
                    continue;
                }
                TextureRegion icon;
                String label;
                if (adminTab == 0) {
                    Block block = adminBlocks.get(entry);
                    icon = iconFor(block, null);
                    label = block.name.replace('_', ' ');
                } else {
                    String name = adminItems.get(entry);
                    icon = iconFor(null, name);
                    label = name.replace('_', ' ');
                }
                if (icon != null) {
                    batch.setColor(Color.WHITE);
                    drawIconFit(icon, cx + (cw - ADMIN_ICON) / 2f, cy + cw - ADMIN_ICON - 4f, ADMIN_ICON, ADMIN_ICON);
                }
                font.getData().setScale(0.52f);
                font.setColor(1f, 1f, 1f, 1f);
                if (label.length() > 12) {
                    label = label.substring(0, 12);
                }
                glyphLayout.setText(font, label);
                font.draw(batch, label, cx + (cw - glyphLayout.width) / 2f, cy + 18f);
            }
        }
        font.getData().setScale(0.55f);
        font.setColor(0.9f, 0.9f, 0.9f, 1f);
        font.draw(batch, "Page " + (adminScroll + 1) + "/" + (adminMaxScroll() + 1)
            + "   Click = give 64   Wheel = scroll   F5/Esc = close", px + 24f, py + 24f);
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
    }

    private void drawHud() {
        if (damageFlash > 0f) {
            batch.setColor(0.9f, 0.05f, 0.05f, damageFlash);
            batch.draw(pixel, 0f, 0f, VIEW_W, VIEW_H);
            batch.setColor(Color.WHITE);
        }
        float barX = 12f;
        float barY = VIEW_H - TOP_PANEL_H - 18f;
        Inventory.Slot selSlot = inventory.slots[inventory.selected];
        String label;
        if (selSlot.count > 0 && selSlot.block != null) {
            label = selSlot.block.name.replace('_', ' ') + " x" + selSlot.count;
        } else if (selSlot.count > 0 && selSlot.itemTexture != null) {
            label = selSlot.itemName + " x" + selSlot.count;
        } else {
            label = "Empty";
        }
        font.getData().setScale(0.62f);
        font.setColor(Color.WHITE);
        glyphLayout.setText(font, label);
        font.draw(batch, label, (VIEW_W - glyphLayout.width) / 2f, VIEW_H - TOP_PANEL_H - 6f);
        if (player.noclip) {
            font.setColor(1f, 0.9f, 0.3f, 1f);
            font.draw(batch, "NOCLIP (F3)", barX, barY - 10f);
        }
        if (net != null && (net.connected || net.roomCode != null)) {
            font.getData().setScale(0.62f);
            font.setColor(0.75f, 1f, 0.75f, 0.95f);
            String room = "Room " + net.roomCode + (net.host ? " (host)" : "")
                + "  players: " + (net.remotePlayers.size() + 1) + "  T - chat";
            glyphLayout.setText(font, room);
            font.draw(batch, room, VIEW_W - glyphLayout.width - 14f, VIEW_H - TOP_PANEL_H - 28f);
            if (!net.worldReady) {
                font.getData().setScale(0.9f);
                font.setColor(1f, 0.92f, 0.75f, 1f);
                String wait = netStatus.isEmpty() ? "Connecting to room..." : netStatus;
                glyphLayout.setText(font, wait);
                font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, VIEW_H / 2f);
            }
        }
        if (!chatLog.isEmpty() || chatTyping) {
            font.getData().setScale(0.56f);
            float chatY = 150f + (chatLog.size() - 1) * 20f;
            for (String line : chatLog) {
                font.setColor(0f, 0f, 0f, 0.65f);
                font.draw(batch, line, 13f, chatY - 1f);
                font.setColor(1f, 1f, 1f, 0.95f);
                font.draw(batch, line, 12f, chatY);
                chatY -= 20f;
            }
            if (chatTyping) {
                batch.setColor(0f, 0f, 0f, 0.65f);
                batch.draw(pixel, 10f, 106f, 760f, 30f);
                batch.setColor(Color.WHITE);
                font.setColor(1f, 0.92f, 0.75f, 1f);
                font.draw(batch, "Chat: " + chatInput + "_", 16f, 128f);
            }
        }
        if (helpVisible) {
            font.getData().setScale(0.56f);
            font.setColor(1f, 1f, 1f, 0.9f);
            font.draw(batch, "LMB - mine   RMB - place   E - inventory & craft   F3 - noclip   F4 - lighting   F5 - admin", 12f, 86f);
            font.draw(batch, "A/D - move   W/S - ladder   Space - jump   1-9 / wheel - select", 12f, 66f);
            if (audio.muted) {
                font.setColor(1f, 0.45f, 0.45f, 0.9f);
                font.draw(batch, "M - sound: OFF   F1 - hide help", 12f, 46f);
            } else {
                font.setColor(1f, 1f, 1f, 0.9f);
                font.draw(batch, "M - sound: ON   F1 - hide help", 12f, 46f);
            }
        }
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
    }

    private static boolean hit(float vx, float vy, float x, float y, float w, float h) {
        return vx >= x && vx < x + w && vy >= y && vy < y + h;
    }

    private void handleMainMenuInput() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }
        float vx = virtualX();
        float vy = virtualY();
        float x = (VIEW_W - MENU_BTN_W) / 2f;
        if (hit(vx, vy, x, PLAY_Y, MENU_BTN_W, MENU_BTN_H)) {
            inMenu = false;
            inputLock = 0.25f;
            audio.playClick();
            System.out.println("ORION menu=play");
        } else if (hit(vx, vy, x, CREATE_Y, MENU_BTN_W, MENU_BTN_H)) {
            String code = Multiplayer.generateRoomCode();
            net.connect(code, true);
            inMenu = false;
            inputLock = 0.25f;
            audio.playClick();
            addChat("Room created: " + code + " - tell this code to a friend");
            System.out.println("ORION net create room=" + code);
        } else if (hit(vx, vy, x, JOIN_Y, MENU_BTN_W, MENU_BTN_H)) {
            joinTyping = true;
            joinCodeInput = "";
            audio.playClick();
        } else if (hit(vx, vy, x, CHARACTER_Y, MENU_BTN_W, MENU_BTN_H)) {
            characterEditor = true;
            audio.playClick();
        } else if (hit(vx, vy, x, SOUND_Y, MENU_BTN_W, MENU_BTN_H)) {
            System.out.println("ORION muted=" + audio.toggleMute());
        } else if (hit(vx, vy, x, EXIT_Y, MENU_BTN_W, MENU_BTN_H)) {
            Gdx.app.exit();
        }
    }

    private void handlePauseInput() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }
        float vx = virtualX();
        float vy = virtualY();
        float x = (VIEW_W - MENU_BTN_W) / 2f;
        if (hit(vx, vy, x, PAUSE_RESUME_Y, MENU_BTN_W, MENU_BTN_H)) {
            paused = false;
            inputLock = 0.25f;
            audio.playClick();
        } else if (hit(vx, vy, x, PAUSE_SOUND_Y, MENU_BTN_W, MENU_BTN_H)) {
            System.out.println("ORION muted=" + audio.toggleMute());
        } else if (hit(vx, vy, x, PAUSE_MENU_Y, MENU_BTN_W, MENU_BTN_H)) {
            paused = false;
            inMenu = true;
            audio.playClick();
        } else if (hit(vx, vy, x, PAUSE_EXIT_Y, MENU_BTN_W, MENU_BTN_H)) {
            Gdx.app.exit();
        }
    }

    private void drawMenuButton(float x, float y, float w, float h, String text, boolean hover) {
        batch.setColor(0.85f, 0.65f, 0.25f, 0.95f);
        batch.draw(pixel, x - 3f, y - 3f, w + 6f, h + 6f);
        if (hover) {
            batch.setColor(0.36f, 0.28f, 0.2f, 0.98f);
        } else {
            batch.setColor(0.22f, 0.17f, 0.13f, 0.95f);
        }
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
        font.getData().setScale(0.95f);
        font.setColor(1f, 0.92f, 0.75f, 1f);
        glyphLayout.setText(font, text);
        font.draw(batch, glyphLayout, x + (w - glyphLayout.width) / 2f, y + h / 2f + glyphLayout.height / 2f);
    }


    private java.io.File appearanceFile() {
        return new java.io.File(System.getProperty("user.home"), ".orion-remastered.properties");
    }

    private void loadAppearance() {
        try (java.io.FileInputStream in = new java.io.FileInputStream(appearanceFile())) {
            java.util.Properties props = new java.util.Properties();
            props.load(in);
            genderPrefix = "male_".equals(props.getProperty("gender")) ? "male_" : "female_";
            headIndex = clampIndex(Integer.parseInt(props.getProperty("head", "0")), 5);
            hairIndex = clampIndex(Integer.parseInt(props.getProperty("hair", "0")), 5);
            hairColorIndex = clampIndex(Integer.parseInt(props.getProperty("hairColor", "0")), 5);
            fixHairIndex();
        } catch (Exception e) { System.out.println("ORION appearance: " + e);
            // First launch or unreadable file: keep defaults.
        }
    }

    private void syncAppearance() {
        if (net != null) {
            net.appearance = genderPrefix + "|" + headIndex + "|" + hairIndex + "|" + hairColorIndex;
        }
    }

    private void saveAppearance() {
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(appearanceFile())) {
            java.util.Properties props = new java.util.Properties();
            props.setProperty("gender", genderPrefix);
            props.setProperty("head", Integer.toString(headIndex));
            props.setProperty("hair", Integer.toString(hairIndex));
            props.setProperty("hairColor", Integer.toString(hairColorIndex));
            props.store(out, "Orion Remastered character");
        } catch (Exception e) { System.out.println("ORION appearance: " + e);
            // Appearance just will not persist.
        }
    }

    private static int clampIndex(int value, int count) {
        return Math.max(0, Math.min(count - 1, value));
    }

    /** Male hair styles are numbered 1..4, female 0..4. */
    private void fixHairIndex() {
        if (genderPrefix.equals("male_") && hairIndex == 0) {
            hairIndex = 1;
        }
    }

    private int hairStyleCount() {
        return genderPrefix.equals("male_") ? 4 : 5;
    }

    private void cycleAppearance(int row, int dir) {
        switch (row) {
            case 0:
                genderPrefix = genderPrefix.equals("male_") ? "female_" : "male_";
                fixHairIndex();
                break;
            case 1:
                headIndex = (headIndex + dir + 5) % 5;
                break;
            case 2: {
                int min = genderPrefix.equals("male_") ? 1 : 0;
                int count = hairStyleCount();
                hairIndex = min + ((hairIndex - min + dir) % count + count) % count;
                break;
            }
            default:
                hairColorIndex = (hairColorIndex + dir + 5) % 5;
                break;
        }
        saveAppearance();
        syncAppearance();
        audio.playClick();
    }

    private static final float EDITOR_ROW_Y = 560f;
    private static final float EDITOR_ROW_STEP = 84f;

    private void handleCharacterEditorInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            characterEditor = false;
            audio.playClick();
            return;
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }
        float vx = virtualX();
        float vy = virtualY();
        for (int row = 0; row < 4; row++) {
            float y = EDITOR_ROW_Y - row * EDITOR_ROW_STEP;
            if (hit(vx, vy, 760f, y, 64f, 54f)) {
                cycleAppearance(row, -1);
                return;
            }
            if (hit(vx, vy, 1080f, y, 64f, 54f)) {
                cycleAppearance(row, 1);
                return;
            }
        }
        if (hit(vx, vy, (VIEW_W - MENU_BTN_W) / 2f, 150f, MENU_BTN_W, MENU_BTN_H)) {
            characterEditor = false;
            audio.playClick();
        }
    }

    private void drawCharacterEditor() {
        batch.setColor(0f, 0f, 0f, 0.65f);
        batch.draw(pixel, 0f, 0f, VIEW_W, VIEW_H);
        batch.setColor(Color.WHITE);
        font.getData().setScale(1.6f);
        font.setColor(1f, 0.85f, 0.4f, 1f);
        glyphLayout.setText(font, "CHARACTER");
        font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 830f);
        // Big preview from the same body-part layers as in game.
        float scale = 5f;
        float frameLeft = 300f;
        float frameTopHud = 760f;
        int walkFrame = 1 + (int) ((System.currentTimeMillis() / 90) % 14);
        drawLayer(genderPrefix + "body_" + walkFrame, frameLeft, frameTopHud, scale, false);
        drawLayer(genderPrefix + "legs_" + walkFrame, frameLeft, frameTopHud, scale, false);
        drawLayer(genderPrefix + "head_" + headIndex + "_" + walkFrame, frameLeft, frameTopHud, scale, false);
        drawLayer(genderPrefix + "hair_" + hairIndex + "_" + hairColorIndex + "_" + walkFrame,
            frameLeft, frameTopHud, scale, false);
        drawLayer(genderPrefix + "hand_" + walkFrame, frameLeft, frameTopHud, scale, false);
        String[] labels = {"Gender", "Head", "Hair", "Hair colour"};
        String[] values = {
            genderPrefix.equals("male_") ? "Male" : "Female",
            Integer.toString(headIndex + 1) + " / 5",
            Integer.toString(hairIndex + (genderPrefix.equals("male_") ? 0 : 1))
                + " / " + hairStyleCount(),
            Integer.toString(hairColorIndex + 1) + " / 5"
        };
        float vx = virtualX();
        float vy = virtualY();
        for (int row = 0; row < 4; row++) {
            float y = EDITOR_ROW_Y - row * EDITOR_ROW_STEP;
            font.getData().setScale(0.9f);
            font.setColor(1f, 1f, 1f, 0.9f);
            font.draw(batch, labels[row], 620f, y + 36f);
            drawMenuButton(760f, y, 64f, 54f, "<", hit(vx, vy, 760f, y, 64f, 54f));
            drawMenuButton(1080f, y, 64f, 54f, ">", hit(vx, vy, 1080f, y, 64f, 54f));
            font.getData().setScale(0.95f);
            font.setColor(1f, 0.92f, 0.75f, 1f);
            glyphLayout.setText(font, values[row]);
            font.draw(batch, glyphLayout, 952f - glyphLayout.width / 2f, y + 36f);
        }
        drawMenuButton((VIEW_W - MENU_BTN_W) / 2f, 150f, MENU_BTN_W, MENU_BTN_H, "BACK",
            hit(vx, vy, (VIEW_W - MENU_BTN_W) / 2f, 150f, MENU_BTN_W, MENU_BTN_H));
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
    }

    private void drawMainMenu() {
        batch.setColor(0f, 0f, 0f, 0.55f);
        batch.draw(pixel, 0f, 0f, VIEW_W, VIEW_H);
        batch.setColor(Color.WHITE);
        font.getData().setScale(2.2f);
        font.setColor(1f, 0.85f, 0.4f, 1f);
        glyphLayout.setText(font, "ORION");
        font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 700f);
        font.getData().setScale(0.9f);
        font.setColor(1f, 1f, 1f, 0.85f);
        glyphLayout.setText(font, "Java Port - Earth");
        font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 655f);
        float x = (VIEW_W - MENU_BTN_W) / 2f;
        float vx = virtualX();
        float vy = virtualY();
        drawMenuButton(x, PLAY_Y, MENU_BTN_W, MENU_BTN_H, "PLAY", hit(vx, vy, x, PLAY_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, CREATE_Y, MENU_BTN_W, MENU_BTN_H, "CREATE ROOM", hit(vx, vy, x, CREATE_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, JOIN_Y, MENU_BTN_W, MENU_BTN_H, "JOIN ROOM", hit(vx, vy, x, JOIN_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, CHARACTER_Y, MENU_BTN_W, MENU_BTN_H, "CHARACTER", hit(vx, vy, x, CHARACTER_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, SOUND_Y, MENU_BTN_W, MENU_BTN_H, audio.muted ? "SOUND: OFF" : "SOUND: ON", hit(vx, vy, x, SOUND_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, EXIT_Y, MENU_BTN_W, MENU_BTN_H, "EXIT", hit(vx, vy, x, EXIT_Y, MENU_BTN_W, MENU_BTN_H));
        font.getData().setScale(0.7f);
        font.setColor(1f, 1f, 1f, 0.7f);
        glyphLayout.setText(font, "Enter / Space - play   M - mute   Esc - pause in game");
        font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 180f);
        if (joinTyping) {
            batch.setColor(0f, 0f, 0f, 0.75f);
            batch.draw(pixel, (VIEW_W - 520f) / 2f, 596f, 520f, 84f);
            batch.setColor(Color.WHITE);
            font.getData().setScale(0.85f);
            font.setColor(1f, 0.92f, 0.75f, 1f);
            String prompt = "Room code: " + joinCodeInput + "_";
            glyphLayout.setText(font, prompt);
            font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 648f);
            font.getData().setScale(0.62f);
            font.setColor(1f, 1f, 1f, 0.8f);
            glyphLayout.setText(font, "Type 6 letters, Enter - join, Esc - cancel");
            font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 620f);
        } else if (!netStatus.isEmpty()) {
            font.getData().setScale(0.66f);
            font.setColor(0.75f, 1f, 0.75f, 0.95f);
            glyphLayout.setText(font, netStatus);
            font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 150f);
        }
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
    }

    private void drawPauseMenu() {
        batch.setColor(0f, 0f, 0f, 0.6f);
        batch.draw(pixel, 0f, 0f, VIEW_W, VIEW_H);
        batch.setColor(Color.WHITE);
        font.getData().setScale(1.8f);
        font.setColor(1f, 0.85f, 0.4f, 1f);
        glyphLayout.setText(font, "PAUSED");
        font.draw(batch, glyphLayout, (VIEW_W - glyphLayout.width) / 2f, 690f);
        float x = (VIEW_W - MENU_BTN_W) / 2f;
        float vx = virtualX();
        float vy = virtualY();
        drawMenuButton(x, PAUSE_RESUME_Y, MENU_BTN_W, MENU_BTN_H, "RESUME", hit(vx, vy, x, PAUSE_RESUME_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, PAUSE_SOUND_Y, MENU_BTN_W, MENU_BTN_H, audio.muted ? "SOUND: OFF" : "SOUND: ON", hit(vx, vy, x, PAUSE_SOUND_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, PAUSE_MENU_Y, MENU_BTN_W, MENU_BTN_H, "MAIN MENU", hit(vx, vy, x, PAUSE_MENU_Y, MENU_BTN_W, MENU_BTN_H));
        drawMenuButton(x, PAUSE_EXIT_Y, MENU_BTN_W, MENU_BTN_H, "EXIT GAME", hit(vx, vy, x, PAUSE_EXIT_Y, MENU_BTN_W, MENU_BTN_H));
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
    }

    @Override
    public void dispose() {
        if (net != null) {
            net.disconnect(true);
        }
        audio.dispose();
        sky.dispose();
        atlas.dispose();
        inventoryBackground.dispose();
        itemBackground.dispose();
        panelTop.dispose();
        panelTopTile.dispose();
        panelTopSelected.dispose();
        avatarBgBlue.dispose();
        avatarHpBackground.dispose();
        avatarHpBar.dispose();
        avatarInfoFrame.dispose();
        avatarOxyBar.dispose();
        avatarOxyFrame.dispose();
        craftingBackground.dispose();
        for (Texture texture : tabCategories) {
            if (texture != null) {
                texture.dispose();
            }
        }
        tabRepair.dispose();
        for (Texture texture : craftingItems) {
            if (texture != null) {
                texture.dispose();
            }
        }
        ingredientBackground.dispose();
        craftButtonGreen.dispose();
        craftButtonRed.dispose();
        inventoryExit.dispose();
        scrollUp.dispose();
        scrollDown.dispose();
        scrollTop.dispose();
        scrollMiddle.dispose();
        scrollBottom.dispose();
        scrollTile.dispose();
        brownBeg.dispose();
        brownEnd.dispose();
        brownTile.dispose();
        font.dispose();
        pixel.dispose();
        batch.dispose();
    }
}
