package com.orion;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Port of orion.worlds.entities.ItemEntity: a dropped block lying in the world as an item.
 * Pops out of the broken tile, falls with gravity, then flies to the player and goes into
 * the inventory when the player is close enough. Coordinates match World tiles (y grows down).
 */
public final class ItemEntity {
    public static final int TILE_ACCELERATION_TYPE = 1;

    private static final float GRAVITY = 0.5f;
    private static final float VERTICAL_FRICTION = 0.95f;
    private static final float HORIZONTAL_FRICTION = 0.8f;
    private static final float LIQUID_FRICTION = 0.6f;
    private static final float FLY_ACCELERATION = 0.15f;
    private static final int RADIUS_ACTIVITY = 48;

    public static final int SIZE = World.TILE;

    public final Block block;
    public String itemTexture;
    public String itemName;
    public float pickupDelay;
    public final int width = SIZE;
    public final int height = SIZE;
    public final Vec2 position = new Vec2();
    public final Vec2 velocity = new Vec2();
    public final Vec2 center = new Vec2();
    public boolean active = true;
    public boolean needFlyToPlayer;
    public boolean underliquid;
    public boolean pickedUp;
    public int splashEvent;

    public ItemEntity(float x, float y, Block block, int accelerationType) {
        this.block = block;
        position.set(x, y);
        if (accelerationType == TILE_ACCELERATION_TYPE) {
            velocity.y = -6f;
            position.x += World.TILE * 0.5f - width * 0.5f;
            position.y += World.TILE - height;
        }
        center.set(position.x + width * 0.5f, position.y + height * 0.5f);
    }

    public void update(World world, CharacterModel player, Inventory inventory) {
        pickedUp = false;
        if (pickupDelay > 0f) {
            pickupDelay -= 1f / 60f;
        }
        splashEvent = 0;
        if (!active) {
            return;
        }
        if (needFlyToPlayer) {
            position.x += (player.center.x - position.x) * FLY_ACCELERATION;
            position.y += (player.center.y - position.y) * FLY_ACCELERATION;
            center.set(position.x + width * 0.5f, position.y + height * 0.5f);
            if (position.x + width > player.position.x && position.x < player.position.x + CharacterModel.WIDTH
                && position.y + height > player.position.y && position.y < player.position.y + CharacterModel.HEIGHT) {
                active = false;
            }
            return;
        }
        velocity.y += GRAVITY;
        boolean wasUnderliquid = underliquid;
        underliquid = Collision.liquidCollision(world, position, width, height);
        if (wasUnderliquid != underliquid && Collision.liquidId != -1) {
            splashEvent = Collision.liquidId;
        }
        if (Collision.magmaCollision(world, position, width, height)) {
            active = false;
            return;
        }
        if (underliquid) {
            velocity.x *= LIQUID_FRICTION;
            velocity.y *= LIQUID_FRICTION;
        } else {
            velocity.x *= HORIZONTAL_FRICTION;
            velocity.y *= VERTICAL_FRICTION;
        }
        Collision.tileCollision(world, position, velocity, width, height);
        if (Collision.bottom && velocity.y >= 1f) {
            velocity.y = -velocity.y;
        }
        position.x += velocity.x;
        position.y += velocity.y;
        center.set(position.x + width * 0.5f, position.y + height * 0.5f);
        if (velocity.x == 0f && ((velocity.y >= 0f && velocity.y <= 0.1f) || underliquid)
            && position.x - RADIUS_ACTIVITY <= player.position.x + CharacterModel.WIDTH
            && position.x + width + RADIUS_ACTIVITY >= player.position.x
            && position.y - RADIUS_ACTIVITY <= player.position.y + CharacterModel.HEIGHT
            && position.y + height + RADIUS_ACTIVITY >= player.position.y
            && pickupDelay <= 0f
            && (block != null ? inventory.canAdd(block) : inventory.canAddItem(itemTexture))) {
            needFlyToPlayer = true;
            if (block != null ? inventory.add(block) : inventory.addItem(itemTexture, itemName)) {
                pickedUp = true;
            }
        }
    }

    public void render(SpriteBatch batch, AtlasRegistry atlas, float borderY) {
        AtlasRegistry.Region region = block != null
            ? atlas.get("tiles/block_" + block.id)
            : atlas.get("items/" + itemTexture);
        if (region == null) {
            return;
        }
        float iconSize = 14f;
        float drawX = position.x + (width - iconSize) * 0.5f;
        // Bottom-aligned: the dropped block lies on the ground, not above it.
        float drawY = borderY - position.y - height;
        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(AtlasRegistry.variant(region, 0), drawX, drawY, iconSize, iconSize);
    }
}
