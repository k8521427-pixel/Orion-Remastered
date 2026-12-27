package com.orion;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Surface animals from the original atlases: marmots (surinot), hares and
 * boars, with idle/move/dig/standup animations. They wander on the surface,
 * hares and marmots flee from the player, boars mostly dig and graze.
 */
public final class AnimalManager {
    private enum Kind { MARMOT, HARE, BOAR }

    private static final class Animal {
        Kind kind;
        float x;
        float y;
        int dir = 1;
        float stateTimer;
        boolean moving;
        boolean special;
        float vy;
        int health;
        float hitCooldown;
        float panicTimer;
        float attackCooldown;
    }

    private final World world;
    private final CharacterModel player;
    private final java.util.ArrayList<Animal> animals = new java.util.ArrayList<>();
    private float spawnTimer = 2f;

    public AnimalManager(World world, CharacterModel player) {
        this.world = world;
        this.player = player;
    }

    private int surfaceRow(int tx) {
        for (int row = 10; row < world.tilesY - 2; row++) {
            Tile t = world.tiles[tx + row * world.tilesX];
            Block b = t.getBlockId() == 0 ? null : Block.BLOCKS[t.getBlockId()];
            if (b != null && b.hard) {
                return row;
            }
        }
        return -1;
    }

    private void spawn(Kind kind) {
        int playerTx = (int) (player.center.x / World.TILE);
        int tx = Math.max(2, Math.min(world.tilesX - 3,
            playerTx + (Random.nextInt(0, 1) == 0 ? -1 : 1) * Random.nextInt(10, 22)));
        int row = surfaceRow(tx);
        if (row < 0) {
            return;
        }
        Animal a = new Animal();
        a.kind = kind;
        a.x = tx * World.TILE;
        a.y = (row - 1) * World.TILE;
        a.dir = Random.nextInt(0, 1) == 0 ? -1 : 1;
        a.stateTimer = 2f + Random.nextInt(0, 3);
        a.health = switch (kind) {
            case HARE -> 10;
            case MARMOT -> 15;
            case BOAR -> 30;
        };
        animals.add(a);
    }

    public void update(float dt, boolean mouseDown, float mouseX, float mouseY) {
        spawnTimer -= dt;
        if (spawnTimer <= 0f) {
            spawnTimer = 6f;
            for (Kind kind : Kind.values()) {
                long count = animals.stream().filter(a -> a.kind == kind).count();
                if (count < 2) {
                    spawn(kind);
                }
            }
        }
        for (int i = animals.size() - 1; i >= 0; i--) {
            Animal a = animals.get(i);
            float dx = player.center.x - a.x;
            if (Math.abs(dx) > 1400f) {
                animals.remove(i);
                continue;
            }
            a.stateTimer -= dt;
            boolean flee = a.kind != Kind.BOAR && Math.abs(dx) < 220f;
            if (flee) {
                a.moving = true;
                a.special = false;
                a.dir = dx > 0 ? -1 : 1;
            } else if (a.stateTimer <= 0f) {
                a.stateTimer = 2f + Random.nextInt(0, 4);
                a.moving = Random.nextInt(0, 1) == 0;
                a.special = !a.moving && Random.nextInt(0, 2) == 0;
                if (Random.nextInt(0, 1) == 0) {
                    a.dir = -a.dir;
                }
            }
            a.hitCooldown -= dt;
            a.panicTimer -= dt;
            if (mouseDown && a.hitCooldown <= 0f
                && mouseX > a.x - 10f && mouseX < a.x + 42f
                && mouseY > a.y - 20f && mouseY < a.y + World.TILE) {
                a.hitCooldown = 0.35f;
                a.health -= 10;
                a.panicTimer = 3f;
                a.dir = a.kind == Kind.BOAR ? (dx > 0 ? 1 : -1) : (dx > 0 ? -1 : 1);
                if (!collides(a.x + a.dir * 12f, a.y)) {
                    a.x += a.dir * 12f;
                }
                a.vy = -180f;
                if (a.health <= 0) {
                    animals.remove(i);
                    continue;
                }
            }
            boolean panic = a.panicTimer > 0f;
            if (panic) {
                a.moving = true;
                a.special = false;
                if (a.kind == Kind.BOAR) {
                    // Angry boar charges the player and hits for damage.
                    a.dir = dx > 0 ? 1 : -1;
                    a.attackCooldown -= dt;
                    if (Math.abs(dx) < 44f && a.attackCooldown <= 0f) {
                        a.attackCooldown = 1f;
                        player.damage(8);
                    }
                }
            }
            // Real AABB physics: no snapping to the surface, so a stuck
            // animal is never teleported on top of blocks. It jumps when
            // the way is blocked and turns around when it cannot jump.
            boolean grounded = collides(a.x, a.y + 1f);
            if (a.moving) {
                float speed = switch (a.kind) {
                    case HARE -> (flee || panic) ? 160f : 70f;
                    case MARMOT -> (flee || panic) ? 120f : 45f;
                    case BOAR -> panic ? 110f : 40f;
                };
                float step = a.dir * speed * dt;
                if (!collides(a.x + step, a.y)) {
                    a.x += step;
                } else if (grounded && !collides(a.x, a.y - World.TILE)) {
                    a.vy = a.kind == Kind.HARE ? -480f : -416f;
                } else if (grounded) {
                    a.dir = -a.dir;
                }
            }
            a.vy = Math.min(a.vy + 900f * dt, 520f);
            float dy = a.vy * dt;
            if (!collides(a.x, a.y + dy)) {
                a.y += dy;
            } else {
                if (dy > 0f) {
                    // Land exactly on the block top, never inside it.
                    float bottom = a.y + 30f;
                    a.y = (float) Math.floor(bottom / World.TILE) * World.TILE - 30f;
                    if (collides(a.x, a.y)) {
                        a.y -= World.TILE;
                    }
                }
                a.vy = 0f;
            }
        }
    }

    private boolean collides(float x, float y) {
        int x0 = (int) Math.floor(x / World.TILE);
        int x1 = (int) Math.floor((x + 27f) / World.TILE);
        int y0 = (int) Math.floor(y / World.TILE);
        int y1 = (int) Math.floor((y + 29f) / World.TILE);
        for (int ty = y0; ty <= y1; ty++) {
            for (int tx = x0; tx <= x1; tx++) {
                if (tx < 0 || tx >= world.tilesX || ty < 0 || ty >= world.tilesY) {
                    return true;
                }
                Tile t = world.tiles[tx + ty * world.tilesX];
                if (t.getBlockId() != 0) {
                    Block b = Block.BLOCKS[t.getBlockId()];
                    if (b != null && b.hard) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void draw(SpriteBatch batch, AtlasRegistry atlas, float borderY) {
        long now = System.currentTimeMillis();
        for (Animal a : animals) {
            String name;
            float frameH;
            float scale;
            int frame;
            switch (a.kind) {
                case HARE -> {
                    frame = a.moving ? (int) ((now / 110) % 6) : (int) ((now / 240) % 6);
                    name = "earth_mobs/hare_" + (a.moving ? "move_" : "idle_") + frame;
                    frameH = 30f;
                    scale = 1.3f;
                }
                case BOAR -> {
                    if (a.moving) {
                        frame = (int) ((now / 150) % 7);
                        name = "earth_mobs/boar_move_" + frame;
                    } else if (a.special) {
                        frame = (int) ((now / 180) % 14);
                        name = "earth_mobs/boar_dig_" + frame;
                    } else {
                        frame = (int) ((now / 260) % 6);
                        name = "earth_mobs/boar_idle_" + frame;
                    }
                    frameH = 60f;
                    scale = 1.15f;
                }
                default -> {
                    if (a.moving) {
                        frame = (int) ((now / 130) % 9);
                        name = "general_mobs/surinot_move_" + frame;
                    } else if (a.special) {
                        frame = (int) ((now / 300) % 6);
                        name = "general_mobs/surinot_standup_" + frame;
                    } else {
                        frame = (int) ((now / 280) % 5);
                        name = "general_mobs/surinot_idle_" + frame;
                    }
                    frameH = 60f;
                    scale = 0.95f;
                }
            }
            AtlasRegistry.Region region = atlas.get(name);
            if (region == null) {
                continue;
            }
            float w = region.baseWidth * scale;
            float h = region.baseHeight * scale;
            float frameLeft = a.x + 16f - region.frameWidth * scale / 2f;
            float spriteX = frameLeft + (-region.frameX) * scale;
            float drawY = borderY - (a.y + World.TILE) + (frameH * scale - h) * 0f;
            drawY = borderY - (a.y + World.TILE);
            batch.setColor(Color.WHITE);
            if (a.dir < 0) {
                float centerX = a.x + 16f;
                batch.draw(region.texture, centerX + (centerX - spriteX), drawY, -w, h);
            } else {
                batch.draw(region.texture, spriteX, drawY, w, h);
            }
        }
        batch.setColor(Color.WHITE);
    }
}
