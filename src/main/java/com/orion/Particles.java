package com.orion;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Small block-colored particles shown while a block is being hit, destroyed or placed
 * (visual stand-in for the original BLOCK_HIT effect). Coordinates use the original
 * world space where y grows downward.
 */
public final class Particles {
    private static final int MAX = 256;
    private static final float GRAVITY = 0.38f;

    private static final class Particle {
        TextureRegion region;
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float maxLife;
        float size;
        boolean active;
    }

    private final Particle[] pool = new Particle[MAX];
    private int cursor;

    public Particles() {
        for (int i = 0; i < MAX; i++) {
            pool[i] = new Particle();
        }
    }

    public void burst(AtlasRegistry.Region tile, float cx, float cy, int count, float speed) {
        if (tile == null) {
            return;
        }
        Texture texture = tile.texture.getTexture();
        int texW = texture.getWidth();
        int texH = texture.getHeight();
        int baseX = MathUtils.round(tile.texture.getU() * texW);
        int baseY = MathUtils.round(tile.texture.getV() * texH);
        int tileW = tile.baseWidth;
        int tileH = tile.baseHeight;
        for (int i = 0; i < count; i++) {
            int size = MathUtils.random(3, 6);
            int px = baseX + MathUtils.random(0, Math.max(0, tileW - size));
            int py = baseY + MathUtils.random(0, Math.max(0, tileH - size));
            Particle p = pool[cursor];
            cursor = (cursor + 1) % MAX;
            p.region = new TextureRegion(texture, px, py, size, size);
            p.size = size;
            p.x = cx + MathUtils.random(-10f, 10f);
            p.y = cy + MathUtils.random(-10f, 10f);
            p.vx = MathUtils.random(-speed, speed);
            p.vy = MathUtils.random(-speed * 1.2f, -speed * 0.2f);
            p.maxLife = MathUtils.random(0.35f, 0.75f);
            p.life = p.maxLife;
            p.active = true;
        }
    }

    public void update(float dt) {
        float step = Math.min(dt, 0.05f) * 60f;
        for (Particle p : pool) {
            if (!p.active) {
                continue;
            }
            p.life -= dt;
            if (p.life <= 0f) {
                p.active = false;
                continue;
            }
            p.vy += GRAVITY * step;
            p.vx *= 0.985f;
            p.x += p.vx * step;
            p.y += p.vy * step;
        }
    }

    public void render(SpriteBatch batch, float borderY) {
        for (Particle p : pool) {
            if (!p.active) {
                continue;
            }
            float alpha = Math.min(1f, p.life / (p.maxLife * 0.5f));
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(p.region, p.x, borderY - p.y - p.size, p.size, p.size);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }
}
