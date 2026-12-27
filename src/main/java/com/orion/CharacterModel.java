package com.orion;

/**
 * Port of the original Orion character: CharacterEntity + ControlCharacterEntity + CreatureEntity physics.
 * Coordinates match the original: y grows downward, tile row = y / 32 (same as World.tiles).
 */
public final class CharacterModel {
    public static final int WIDTH = 28;
    public static final int HEIGHT = 60;
    public static final int TEXTURE_X = -11;
    public static final int TEXTURE_Y = -20;
    public static final int TEXTURE_W = 50;
    public static final int TEXTURE_H = 80;

    public static final float MOVE_SPEED = 1.4f;
    public static final float GRAVITY = 0.5f;
    public static final float JUMP_ACCELERATION = 2f;
    public static final float JUMP_POWER = jumpPower(4);
    public static final float NOCLIP_SPEED = 4f;
    private static final float FRAME_MS = 1000f / 60f;

    public final Vec2 position = new Vec2();
    public final Vec2 prevPosition = new Vec2();
    public final Vec2 renderPosition = new Vec2();
    public final Vec2 velocity = new Vec2();
    public final Vec2 prevVelocity = new Vec2();
    public final Vec2 center = new Vec2();

    public int direction = 1;
    public boolean onGround;
    public boolean onLadder;
    public boolean onPlate;
    public boolean underliquid;
    public boolean gravity = true;
    public boolean canUseLadders = true;
    public boolean noclip;
    public boolean alive = true;

    public int health = 100;
    public int maxHealth = 100;
    public int oxygen = 20;
    public int maxOxygen = 20;

    public int bodyFrame;
    public int handFrame;
    public int animPosition = 2;
    public boolean handBusy;

    private boolean jumping;
    private boolean jumpLimit;
    private float fallingDistance;
    private float timerBodyAnim;
    private float frameRateBodyAnim;
    private float timerBreathing;
    private float delayRegeneration;
    private float timerRegeneration;
    private float timerStepSound;
    private float stepSoundDelay;
    private float prevStepVelocityX;
    private static final float STEP_SOUND_SPEED = 260f;
    private static final float DELAY_REGENERATION = 20000f;
    private static final float TIME_REGENERATION = 2000f;

    public boolean stepEvent;
    public boolean landEvent;
    public int splashEvent;
    public int damageEvent;

    private float accumulator;

    public CharacterModel(float x, float y) {
        position.set(x, y);
        prevPosition.set(x, y);
        renderPosition.set(Math.round(x), Math.round(y));
        center.set(x + WIDTH * 0.5f, y + HEIGHT * 0.5f);
    }

    private static float jumpPower(int height) {
        float power = 6.2f;
        float modifier = 0.4f;
        for (int i = 1; i < height; i++) {
            power += 6.2f * modifier;
            modifier *= 0.82f;
        }
        return power;
    }

    public void update(World world, float deltaSeconds, boolean left, boolean right, boolean up, boolean down, boolean jump) {
        stepEvent = false;
        landEvent = false;
        splashEvent = 0;
        damageEvent = 0;
        accumulator += Math.min(deltaSeconds, 0.25f);
        while (accumulator >= 1f / 60f) {
            accumulator -= 1f / 60f;
            step(world, left, right, up, down, jump);
        }
    }

    public void damage(int amount) {
        if (amount <= 0 || !alive) {
            return;
        }
        health = Math.max(0, health - amount);
        delayRegeneration = DELAY_REGENERATION;
        damageEvent = amount;
        if (health <= 0) {
            alive = false;
        }
    }

    public void respawn(float x, float y) {
        health = maxHealth;
        oxygen = maxOxygen;
        alive = true;
        position.set(x, y);
        prevPosition.set(x, y);
        renderPosition.set(Math.round(x), Math.round(y));
        velocity.set(0, 0);
        prevVelocity.set(0, 0);
        center.set(x + WIDTH * 0.5f, y + HEIGHT * 0.5f);
        fallingDistance = 0;
        delayRegeneration = 0;
        timerRegeneration = 0;
        timerStepSound = 0;
        stepSoundDelay = 0;
        prevStepVelocityX = 0;
    }

    private void step(World world, boolean left, boolean right, boolean up, boolean down, boolean jump) {
        if (noclip) {
            stepNoclip(world, left, right, up, down);
            return;
        }
        if (up && onLadder) {
            velocity.y -= MOVE_SPEED * 1.6f;
        }
        if (down) {
            if (onLadder) {
                velocity.y += MOVE_SPEED * 1.6f;
            }
        }
        if (left) {
            direction = -1;
            velocity.x -= MOVE_SPEED;
        } else if (right) {
            direction = 1;
            velocity.x += MOVE_SPEED;
        }
        if (jump && !onLadder) {
            if (underliquid) {
                velocity.y -= 1.5f;
            } else if (!jumpLimit) {
                if (jumping && velocity.y < 0) {
                    velocity.y -= JUMP_ACCELERATION;
                } else if (onGround) {
                    jumping = true;
                    velocity.y -= JUMP_ACCELERATION;
                }
                if (velocity.y < -JUMP_POWER) {
                    velocity.y = -JUMP_POWER;
                    jumping = false;
                    jumpLimit = true;
                }
            }
        } else {
            jumping = false;
            jumpLimit = false;
        }
        updateCharacter(world, FRAME_MS);
    }

    private void stepNoclip(World world, boolean left, boolean right, boolean up, boolean down) {
        prevVelocity.x = velocity.x;
        prevVelocity.y = velocity.y;
        if (left) {
            direction = -1;
        } else if (right) {
            direction = 1;
        }
        velocity.x = (right ? 1 : 0) - (left ? 1 : 0);
        velocity.y = (down ? 1 : 0) - (up ? 1 : 0);
        velocity.x *= NOCLIP_SPEED;
        velocity.y *= NOCLIP_SPEED;
        prevPosition.x = position.x;
        prevPosition.y = position.y;
        float nextX = position.x + velocity.x;
        float nextY = position.y + velocity.y;
        if (nextX < 0) {
            nextX = 0;
        }
        if (nextX > world.borderX - WIDTH) {
            nextX = world.borderX - WIDTH;
        }
        if (nextY < 0) {
            nextY = 0;
        }
        if (nextY > world.borderY - HEIGHT) {
            nextY = world.borderY - HEIGHT;
        }
        position.x = nextX;
        position.y = nextY;
        renderPosition.x = Math.round(position.x);
        renderPosition.y = Math.round(position.y);
        center.x = position.x + WIDTH * 0.5f;
        center.y = position.y + HEIGHT * 0.5f;
        onGround = false;
        onLadder = false;
        underliquid = false;
        fallingDistance = 0;
        jumping = false;
        jumpLimit = false;
        updateAnimation(FRAME_MS);
    }

    private void updateCharacter(World world, float ms) {
        updatePhysics(world, ms);
        updateAnimation(ms);
    }

    private void updatePhysics(World world, float ms) {
        prevVelocity.x = velocity.x;
        prevVelocity.y = velocity.y;
        if (canUseLadders) {
            onLadder = Collision.ladderCollision(world, position, WIDTH, HEIGHT);
        }
        if (gravity) {
            if (!onPlate) {
                onGround = Collision.bottomCollision(world, position, WIDTH, HEIGHT);
            }
            if (!onGround && !onLadder) {
                velocity.y += GRAVITY;
            }
            if ((onGround || onLadder) && fallingDistance != 0) {
                if (alive) {
                    float tiles = fallingDistance / 32f;
                    if (tiles >= 10f) {
                        damage((int) (tiles * 1.5f));
                    }
                    if (fallingDistance >= 6f) {
                        landEvent = true;
                    }
                }
                fallingDistance = 0;
            }
        }
        boolean wasUnderliquid = underliquid;
        underliquid = Collision.liquidCollision(world, position, WIDTH, HEIGHT);
        if (wasUnderliquid && !underliquid && velocity.y < 0) {
            velocity.y -= HEIGHT * 0.15f;
        }
        if (!wasUnderliquid && underliquid) {
            Tile tile = tileUnderFeet(world);
            splashEvent = tile != null && tile.getLiquidId() == 2 ? 2 : 1;
        }
        if (underliquid) {
            fallingDistance = 0;
            if (oxygen == 0) {
                timerBreathing += ms;
                while (timerBreathing >= 1000) {
                    timerBreathing -= 1000;
                }
            } else {
                timerBreathing += ms;
                while (timerBreathing >= 1000) {
                    timerBreathing -= 1000;
                    oxygen--;
                }
            }
            velocity.x *= 0.4f;
            velocity.y *= gravity && !onLadder ? 0.6f : 0.4f;
        } else {
            oxygen = maxOxygen;
            timerBreathing = 0;
            velocity.x *= 0.6f;
            velocity.y *= gravity && !onLadder ? 0.95f : 0.6f;
        }
        Collision.tileCollision(world, position, velocity, WIDTH, HEIGHT);
        prevPosition.x = position.x;
        prevPosition.y = position.y;
        position.x += velocity.x;
        position.y += velocity.y;
        renderPosition.x = Math.round(position.x);
        renderPosition.y = Math.round(position.y);
        center.x = position.x + WIDTH * 0.5f;
        center.y = position.y + HEIGHT * 0.5f;
        if (gravity && !onLadder) {
            if (velocity.y > 0) {
                fallingDistance += velocity.y;
            }
        }
        if (alive) {
            if (delayRegeneration <= 0f) {
                timerRegeneration += ms;
                while (timerRegeneration >= TIME_REGENERATION) {
                    timerRegeneration -= TIME_REGENERATION;
                    if (health < maxHealth) {
                        health++;
                    }
                }
            } else {
                delayRegeneration = Math.max(0f, delayRegeneration - ms);
            }
        }
        stepSoundDelay = Math.max(0f, stepSoundDelay - ms);
        if (onGround && velocity.x != 0) {
            boolean justStarted = stepSoundDelay == 0f && prevStepVelocityX == 0f;
            updateStepSound(ms, justStarted);
        }
        prevStepVelocityX = velocity.x;
    }

    private Tile tileUnderFeet(World world) {
        int tx = (int) (center.x / World.TILE);
        int ty = (int) ((position.y + HEIGHT - 1f) / World.TILE);
        if (tx < 0 || tx >= world.tilesX || ty < 0 || ty >= world.tilesY) {
            return null;
        }
        return world.tiles[tx + ty * world.tilesX];
    }

    private void updateStepSound(float ms, boolean justStarted) {
        if (!onGround) {
            timerStepSound = 0f;
            return;
        }
        float interval = STEP_SOUND_SPEED;
        if (underliquid) {
            interval *= 1.6f;
        }
        if (justStarted) {
            timerStepSound = interval;
            stepSoundDelay = interval;
        } else {
            timerStepSound += ms;
        }
        if (timerStepSound < interval) {
            return;
        }
        timerStepSound = 0f;
        stepEvent = true;
    }

    private void updateAnimation(float ms) {
        if (!onGround && !onLadder) {
            bodyFrame = 19;
        } else if (velocity.x != 0) {
            float rate = 0.7f;
            if (underliquid) {
                rate *= 1.5f;
            }
            frameRateBodyAnim = rate * 10f * 80f / 14f;
            if (bodyFrame < 1 || bodyFrame > 14) {
                timerBodyAnim = 0;
                bodyFrame = 1;
            }
            timerBodyAnim += ms;
            while (timerBodyAnim >= frameRateBodyAnim) {
                timerBodyAnim -= frameRateBodyAnim;
                if (++bodyFrame > 14) {
                    bodyFrame = 1;
                }
            }
        } else {
            bodyFrame = 0;
        }
        handBusy = false;
        handFrame = bodyFrame;
        animPosition = 2;
    }
}
