package com.orion;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;

/** Zombies: spawn on the surface, chase the player, jump one block, bite. */
public final class ZombieManager {
    private static final class Zombie {
        float x;
        float y;
        float vy;
        int health = 30;
        float attackCooldown;
        float hitCooldown;
    }

    private final World world;
    private final CharacterModel player;
    private final ArrayList<Zombie> zombies = new ArrayList<>();
    private float spawnTimer = 5f;

    public ZombieManager(World world, CharacterModel player) {
        this.world = world;
        this.player = player;
    }

private boolean collides(float x, float y) {
    int x0 = (int) Math.floor(x / World.TILE);
    int x1 = (int) Math.floor((x + 27f) / World.TILE);
    int y0 = (int) Math.floor(y / World.TILE);
    int y1 = (int) Math.floor((y + 57f) / World.TILE);
    for (int ty = y0; ty <= y1; ty++) {
        for (int tx = x0; tx <= x1; tx++) {
            if (tx < 0 || tx >= world.tilesX || ty < 0 || ty >= world.tilesY) {
                return true;
            }
            int id = world.tiles[tx + ty * world.tilesX].getBlockId();
            if (id != 0 && Block.BLOCKS[id] != null && Block.BLOCKS[id].hard) {
                return true;
            }
        }
    }
    return false;
}

public void update(float dt, boolean mouseDown, float mouseTileX, float mouseTileY) {
    spawnTimer -= dt;
    if (spawnTimer <= 0f) {
        spawnTimer = 20f;
        if (zombies.size() < 3) {
            spawn();
        }
    }
    for (int i = zombies.size() - 1; i >= 0; i--) {
        Zombie z = zombies.get(i);
        z.attackCooldown -= dt;
        z.hitCooldown -= dt;
        float dx = player.center.x - (z.x + 14f);
        float dir = dx > 4f ? 1f : dx < -4f ? -1f : 0f;
        boolean grounded = collides(z.x, z.y + 1f);
        if (Math.abs(dx) < 500f && dir != 0f) {
            float step = dir * 55f * dt;
            if (!collides(z.x + step, z.y)) {
                z.x += step;
            } else if (grounded && !collides(z.x, z.y - World.TILE)) {
                // Jump onto the block instead of teleporting up.
                z.vy = -340f;
            }
        }
        z.vy = Math.min(z.vy + 900f * dt, 500f);
        float dy = z.vy * dt;
        if (!collides(z.x, z.y + dy)) {
            z.y += dy;
        } else {
            if (dy > 0f && collides(z.x, z.y)) {
                z.y = (float) Math.floor((z.y + 58f) / World.TILE) * World.TILE - 58f;
                if (collides(z.x, z.y)) {
                    z.y -= World.TILE;
                }
            }
            z.vy = 0f;
        }
        if (Math.abs(dx) < 36f && Math.abs(player.center.y - (z.y + 29f)) < 50f
            && z.attackCooldown <= 0f) {
            z.attackCooldown = 1f;
            player.damage(5);
        }
        if (mouseDown && z.hitCooldown <= 0f) {
            float mx = mouseTileX;
            float my = mouseTileY;
            if (mx > z.x - 6f && mx < z.x + 34f && my > z.y && my < z.y + 58f) {
                z.hitCooldown = 0.35f;
                z.health -= 10;
                float knock = dir == 0f ? 10f : -dir * 14f;
                if (!collides(z.x + knock, z.y)) {
                    z.x += knock;
                }
                if (z.health <= 0) {
                    zombies.remove(i);
                }
            }
        }
    }
}

public void spawnAt(int tx, int row) {
    Zombie z = new Zombie();
    z.x = tx * World.TILE;
    z.y = row * World.TILE;
    zombies.add(z);
}

private void spawn() {
    int playerTx = (int) (player.center.x / World.TILE);
    int tx = Math.max(2, Math.min(world.tilesX - 3,
        playerTx + (Random.nextInt(0, 1) == 0 ? -1 : 1) * Random.nextInt(12, 20)));
    for (int row = 20; row < world.tilesY - 2; row++) {
        if (world.tiles[tx + row * world.tilesX].getBlockId() != 0
            && world.tiles[tx + (row - 1) * world.tilesX].getBlockId() == 0
            && world.tiles[tx + (row - 2) * world.tilesX].getBlockId() == 0) {
            Zombie z = new Zombie();
            z.x = tx * World.TILE;
            z.y = (row - 2) * World.TILE;
            zombies.add(z);
            return;
        }
    }
}

public void draw(SpriteBatch batch, AtlasRegistry atlas, float borderY) {
    for (Zombie z : zombies) {
        boolean moving = Math.abs(player.center.x - (z.x + 14f)) < 500f;
        int frame = moving ? (int) ((System.currentTimeMillis() / 140) % 6) : (int) ((System.currentTimeMillis() / 220) % 6);
        AtlasRegistry.Region region = atlas.get("earth_mobs/zombie_" + (moving ? "move_" : "idle_") + frame);
        if (region == null) {
            continue;
        }
        // Native proportions: idle and move frames are trimmed to
        // different sizes, stretching both to one box made the idle
        // zombie look bigger. Scale the whole 50x64 frame uniformly.
        float scale = 72f / 64f;
        float w = region.baseWidth * scale;
        float h = region.baseHeight * scale;
        float frameLeft = z.x + 14f - 25f * scale;
        float spriteX = frameLeft + (-region.frameX) * scale;
        float drawY = borderY - (z.y + 58f);
        boolean flip = player.center.x < z.x + 14f;
        batch.setColor(Color.WHITE);
        if (flip) {
            float centerX = z.x + 14f;
            batch.draw(region.texture, centerX + (centerX - spriteX), drawY, -w, h);
        } else {
            batch.draw(region.texture, spriteX, drawY, w, h);
        }
    }
    batch.setColor(Color.WHITE);
}
}
