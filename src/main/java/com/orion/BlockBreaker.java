package com.orion;

/**
 * Port of the original Controller block destruction: tryDestroyBlock + updateDestroyBlock.
 */
public final class BlockBreaker {
    public static final int ACTION_NONE = 0;
    public static final int ACTION_DESTROY_BLOCK = 8;
    public static final int ACTION_JUST_DESTROYED = 9;
    private static final int HAND_FRAME_MS = 10;
    private static final int HAND_BEG_FRAME = 15;
    private static final int HAND_END_FRAME = 18;

    public int action;
    private int destructionPositionX = -1;
    private int destructionPositionY = -1;
    private Tile destructionTile;
    private Block destructionBlock;
    private double destroyCount;
    private double destroy;
    private boolean swingBusy;
    private int swingTimer;
    private int swingFrame;
    private int swingFrameMs = HAND_FRAME_MS;
    public String handItem;
    public boolean eventHit;
    public boolean eventDestroyed;
    public boolean eventDropped;
    public Block eventBlock;
    public int eventTx;
    public int eventRow;

    public BlockBreaker() {
    }

    public void reset() {
        action = ACTION_NONE;
        swingBusy = false;
        swingTimer = 0;
        swingFrame = 0;
    }

    public boolean isDestroying() {
        return action == ACTION_DESTROY_BLOCK;
    }

    public int targetX() {
        return destructionPositionX;
    }

    public int targetRow() {
        return destructionPositionY;
    }

    /** Hand swing animation frames 15..18 while mining. */
    public boolean isSwinging() {
        return swingBusy;
    }

    public int swingFrame() {
        return swingFrame;
    }

    public float progress() {
        if (action != ACTION_DESTROY_BLOCK || destructionBlock == null || destructionBlock.strength <= 0) {
            return 0f;
        }
        return (float) Math.min(1.0, destroyCount / destructionBlock.strength);
    }

    public void tryDestroyBlock(World world, int tx, int row) {
        eventHit = false;
        eventDestroyed = false;
        eventDropped = false;
        Tile tile = world.tiles[tx + row * world.tilesX];
        if (tile.getBlockId() == 0) {
            return;
        }
        Block block = Block.BLOCKS[tile.getBlockId()];
        action = ACTION_DESTROY_BLOCK;
        destroyCount = 0;
        destructionTile = tile;
        destructionPositionX = tx;
        destructionPositionY = row;
        destructionBlock = block;
        eventBlock = block;
        eventTx = tx;
        eventRow = row;
        // Port of Controller.tryDestroyBlock: a MiningItem in hand supplies destroy and destroySpeed.
        Tools.Tool tool = handItem == null ? null : Tools.get(handItem);
        swingFrameMs = tool != null && tool.destroySpeed > 0 ? tool.destroySpeed : HAND_FRAME_MS;
        destroy = 0;
        if (tool != null) {
            destroy = tool.getBaseDestroy(block.material);
        }
        if (destroy == 0) {
            destroy = canMiningByHand(block.material) ? 1 : 0.6;
        }
        if (isOre(block) && destroy <= 1) {
            destroy = 0;
        }
        if (!canDestroyBlock(block)) {
            destroy = 0;
        }
    }

    public boolean updateDestroyBlock(World world, int tx, int row) {
        eventHit = false;
        eventDestroyed = false;
        eventDropped = false;
        // Original: Controller.updateItemInHand only runs when player.handBusy is false, and
        // updateDestroyBlock calls handAnimation() which keeps handBusy true while the hand
        // swing (frames 15..18, 10 ms per frame) plays. Progress is added once per swing.
        if (swingBusy) {
            if (destructionPositionX != tx || destructionPositionY != row
                || destructionTile == null || destructionTile.getBlockId() != destructionBlock.id) {
                action = ACTION_JUST_DESTROYED;
                swingBusy = false;
                return false;
            }
            advanceSwing();
            return false;
        }
        if (destructionPositionX != tx || destructionPositionY != row
            || destructionTile == null || destructionTile.getBlockId() != destructionBlock.id) {
            action = ACTION_JUST_DESTROYED;
            return false;
        }
        if (destructionBlock.strength == Float.MAX_VALUE) {
            return false;
        }
        double delta = destroy - destructionBlock.strength;
        if (delta < 0) {
            delta = -delta;
            delta = 1 - delta / 10;
        } else if (delta > 0) {
            delta += 1 + delta / 10;
        } else {
            delta = 1;
        }
        destroyCount += destroy * delta * 0.35;
        if (destroyCount >= destructionBlock.strength) {
            boolean drop = true;
            if (isOre(destructionBlock) && destroy <= 1) {
                drop = false;
            }
            eventDropped = world.removeBlockWithDrop(tx, row, drop);
            action = ACTION_JUST_DESTROYED;
            eventDestroyed = true;
            eventBlock = destructionBlock;
            eventTx = tx;
            eventRow = row;
            startSwing();
            return true;
        }
        eventHit = true;
        eventBlock = destructionBlock;
        eventTx = tx;
        eventRow = row;
        startSwing();
        return false;
    }

    private void startSwing() {
        swingBusy = true;
        swingTimer = 0;
        swingFrame = HAND_BEG_FRAME;
    }

    /** Port of CharacterEntity.update hand animation advancing by one 16 ms fixed step. */
    private void advanceSwing() {
        swingTimer += 16;
        while (swingTimer >= swingFrameMs) {
            swingTimer -= swingFrameMs;
            if (swingFrame + 1 > HAND_END_FRAME) {
                swingBusy = false;
                break;
            }
            swingFrame++;
        }
    }

    private static boolean canMiningByHand(int material) {
        return material == 3 || material == 4 || material == 5 || material == 6 || material == 7
            || material == 8 || material == 9 || material == 15 || material == 16;
    }

    private static boolean isOre(Block block) {
        return block == Block.COAL_ORE || block == Block.IRON_ORE || block == Block.GOLD_ORE
            || block == Block.DIAMOND_ORE || block == Block.FIRE_IRON_ORE;
    }

    private static boolean canDestroyBlock(Block block) {
        return block.strength != Float.MAX_VALUE;
    }
}
