package com.orion;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.ArrayList;
import java.util.List;

/**
 * Port of the original EarthWorld.renderBackground + EarthWorld.updateGameTime + Stars:
 * day/night cycle with 4-corner sky colors, night sky, twinkling stars, shooting star,
 * sun, moon, planet, 3 parallax background layers (Background.as) and drifting clouds (Cloud.as).
 */
public final class EarthSky {
    private static final int WHITE = 16777215;
    private static final float BACKGROUND_TILE_WIDTH = 800f;
    private static final float SKY_W = 800f;
    private static final float SKY_H = 530f;
    private static final float DAY_LENGTH = 1440000f;
    private static final float DEG_TO_RAD = 0.017453292519943295f;
    private static final int GRADIENT_H = 64;

    private static final float[][] CONSTELLATIONS = {{396f, 100f}, {44f, 60f}};

    private static final class Layer {
        final TextureRegion texture;
        final float parallax;
        final float absoluteY;

        Layer(TextureRegion texture, float parallax, float absoluteY) {
            this.texture = texture;
            this.parallax = parallax;
            this.absoluteY = absoluteY;
        }
    }

    private static final class CloudItem {
        final TextureRegion[] textures;
        final float minY;
        final float maxY;
        final float minSpeed;
        final float maxSpeed;
        final float minScale;
        final float maxScale;
        final float alpha;
        final float parallax;
        TextureRegion texture;
        float scale;
        float speed;
        float absX;
        float absY;
        float localX;
        float localY;
        float scaleX = 1f;
        float scaleY = 1f;

        CloudItem(TextureRegion[] textures, int minTileY, int maxTileY, float minSpeed, float maxSpeed,
                  float minScale, float maxScale, float alpha, float parallax) {
            this.textures = textures;
            this.minY = minTileY * 32f;
            this.maxY = maxTileY * 32f;
            this.minSpeed = minSpeed;
            this.maxSpeed = maxSpeed;
            this.minScale = minScale;
            this.maxScale = maxScale;
            this.alpha = alpha;
            this.parallax = parallax;
        }

        void reset(float screenX, float screenY, float viewW) {
            init(2, screenX, screenY, viewW);
        }

        private void init(int type, float screenX, float screenY, float viewW) {
            texture = textures[Random.nextInt(0, textures.length - 1)];
            scale = (float) Random.nextNumber(minScale, maxScale);
            speed = (float) Random.nextNumber(minSpeed, maxSpeed);
            float realWidth = texture.getRegionWidth() * scale * scaleX;
            float startX;
            if (type == 0) {
                startX = -realWidth;
            } else if (type == 1) {
                startX = viewW;
            } else {
                startX = Random.nextInt((int) (-realWidth + 10f), (int) (viewW - 10f));
            }
            localX = -100f;
            localY = -100f;
            absX = startX + screenX * parallax;
            absY = (float) Random.nextNumber(minY * scaleY, maxY * scaleY - texture.getRegionHeight() * scale * scaleY);
        }

        void update(float screenX, float screenY, float viewW, float frameFactor) {
            absX += speed * frameFactor;
            localX = absX - screenX * parallax;
            localY = absY - screenY * parallax;
            if (localX > viewW) {
                init(0, screenX, screenY, viewW);
            } else if (localX + texture.getRegionWidth() * scale * scaleX < 0f) {
                init(1, screenX, screenY, viewW);
            }
        }
    }

    private static final class Star {
        TextureRegion texture;
        float x;
        float y;
        int color = WHITE;
        float twinkle = 1f;
        float twinkleSpeed = 0.01f;
        boolean mixing;
        int mixingColorId;
        float mixingProgress;
    }

    // day/night state (EarthWorld.updateGameTime)
    public float gameTime = 480000f;
    public boolean gameTimeEnabled = true;
    private int skyLeftTopColor = 2581938;
    private int skyRightTopColor = 2581938;
    private int skyLeftBottomColor = WHITE;
    private int skyRightBottomColor = WHITE;
    private float skyLeftTopAlpha = 1f;
    private float skyRightTopAlpha = 1f;
    private float skyLeftBottomAlpha = 1f;
    private float skyRightBottomAlpha = 1f;
    private float nightSkyAlpha;
    private float starsAlpha;
    private float planetDayAlpha = 1f;
    private float planetNightLT;
    private float planetNightLB;
    private float planetNightRT;
    private float planetNightRB;
    private float sunScale = 1f;
    private int sunColor = WHITE;
    private float moonScale = 1f;
    private int moonColor = WHITE;
    private float sunX;
    private float sunY;
    private float moonX;
    private float moonY;

    private final TextureRegion nightSky;
    private final TextureRegion sun;
    private final TextureRegion moon;
    private final TextureRegion planetDay;
    private final TextureRegion planetNight;
    private final TextureRegion[] starTextures = new TextureRegion[8];
    private final List<Star> stars = new ArrayList<>();
    private final Star meteor = new Star();
    private boolean meteorFalling;
    private float meteorDestX;
    private float meteorDestY;
    private final Texture gradient;
    private final Pixmap gradientPixmap;
    private final Layer[] layers;
    private final CloudItem[] backClouds = new CloudItem[10];
    private final CloudItem[] frontClouds = new CloudItem[10];
    private boolean initialized;

    public EarthSky(AtlasRegistry atlas) {
        nightSky = atlas.get("earth_sky/night_sky").texture;
        sun = atlas.get("earth_sky/sun").texture;
        moon = atlas.get("earth_sky/moon").texture;
        planetDay = atlas.get("earth_sky/planet_day").texture;
        planetNight = atlas.get("earth_sky/planet_night").texture;
        for (int i = 0; i < 8; i++) {
            starTextures[i] = atlas.get("earth_sky/star_" + i).texture;
        }
        createEarthStars();
        gradientPixmap = new Pixmap(2, GRADIENT_H, Pixmap.Format.RGBA8888);
        gradient = new Texture(gradientPixmap);
        gradient.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        layers = new Layer[]{
            new Layer(atlas.get("earth_sky/background_0").texture, 0.16f, 12 * 32f),
            new Layer(atlas.get("earth_sky/background_1").texture, 0.2f, 15 * 32f),
            new Layer(atlas.get("earth_sky/background_2").texture, 0.24f, 18 * 32f)
        };
        TextureRegion[] cloudTextures = {
            atlas.get("earth_sky/cloud_0").texture,
            atlas.get("earth_sky/cloud_1").texture,
            atlas.get("earth_sky/cloud_2").texture,
            atlas.get("earth_sky/cloud_3").texture
        };
        for (int i = 0; i < backClouds.length; i++) {
            backClouds[i] = new CloudItem(cloudTextures, 9, 15, 0.14f, 0.18f, 0.4f, 0.6f, 0.4f, 0.1f);
        }
        for (int i = 0; i < frontClouds.length; i++) {
            frontClouds[i] = new CloudItem(cloudTextures, 8, 17, 0.24f, 0.32f, 0.8f, 1f, 0.7f, 0.2f);
        }
    }

    private void createEarthStars() {
        meteor.texture = starTextures[0];
        meteor.color = WHITE;
        addStar(starTextures[2], 280, 240, 0, 0.06f, -1);
        addStar(starTextures[0], 360, 312, WHITE, 0.01f, -1);
        addStar(starTextures[7], 470, 270, WHITE, 0.01f, -1);
        addStar(starTextures[6], 260, 300, WHITE, 0.01f, -1);
        addStar(starTextures[2], 750, 310, 10433821, 0.01f, -1);
        addStar(starTextures[7], 730, 100, 14125113, 0.02f, -1);
        addStar(starTextures[7], 390, 30, 14125113, 0.01f, -1);
        addStar(starTextures[2], 590, 50, WHITE, 0.01f, -1);
        addStar(starTextures[0], 300, 60, WHITE, 0.01f, -1);
        addStar(starTextures[0], 340, 200, WHITE, 0.01f, -1);
        addStar(starTextures[6], 60, 45, WHITE, 0.01f, -1);
        addStar(starTextures[7], 40, 300, WHITE, 0.01f, -1);
        addStar(starTextures[0], 260, 160, WHITE, 0.01f, -1);
        addStar(starTextures[0], 640, 340, WHITE, 0.01f, -1);
        addStar(starTextures[7], 160, 350, 10433821, 0.01f, -1);
        addStar(starTextures[3], 0, 30, WHITE, 0.01f, 0);
        addStar(starTextures[3], 21, 16, WHITE, 0.01f, 0);
        addStar(starTextures[3], 42, 0, WHITE, 0.01f, 0);
        addStar(starTextures[1], 31, 123, WHITE, 0.01f, 1);
        addStar(starTextures[1], 38, 128, WHITE, 0.01f, 1);
        addStar(starTextures[3], 13, 135, WHITE, 0.01f, 1);
        addStar(starTextures[1], -2, 152, WHITE, 0.01f, 1);
        addStar(starTextures[3], 16, 168, WHITE, 0.01f, 1);
        addStar(starTextures[1], 58, 172, WHITE, 0.01f, 1);
        addStar(starTextures[1], 84, 164, WHITE, 0.01f, 1);
        addStar(starTextures[2], 88, 130, WHITE, 0.01f, 1);
        addStar(starTextures[3], 82, 100, WHITE, 0.01f, 1);
        addStar(starTextures[7], 104, 64, WHITE, 0.01f, 1);
        addStar(starTextures[5], 106, 44, 10433821, 0.02f, 1);
        addStar(starTextures[3], 122, 36, WHITE, 0.01f, 1);
        addStar(starTextures[2], 160, 46, WHITE, 0.01f, 1);
        addStar(starTextures[6], 152, 14, WHITE, 0.01f, 1);
        addStar(starTextures[2], 142, -4, WHITE, 0.01f, 1);
    }

    private void addStar(TextureRegion texture, float x, float y, int color, float speed, int constellation) {
        Star star = new Star();
        star.texture = texture;
        star.x = x;
        star.y = y;
        if (constellation >= 0) {
            star.x += CONSTELLATIONS[constellation][0];
            star.y += CONSTELLATIONS[constellation][1];
        }
        if (color == 0) {
            star.mixing = true;
        } else {
            star.color = color;
        }
        star.twinkle = (float) Random.nextNumber(0.5, 1);
        star.twinkleSpeed = speed;
        stars.add(star);
    }

    private void updateStars() {
        for (Star star : stars) {
            star.twinkle += star.twinkleSpeed;
            if (star.twinkle > 1f) {
                star.twinkle = 1f;
                star.twinkleSpeed = -star.twinkleSpeed;
            } else if (star.twinkle < 0.5f) {
                star.twinkle = 0.5f;
                star.twinkleSpeed = -star.twinkleSpeed;
            }
            if (star.mixing) {
                star.mixingProgress += 0.05f;
                if (star.mixingProgress >= 1f) {
                    star.mixingProgress = 0f;
                    if (++star.mixingColorId > 3) {
                        star.mixingColorId = 0;
                    }
                }
                if (star.mixingColorId == 0) {
                    star.color = interpolateColor(16777215, 10433821, star.mixingProgress);
                } else if (star.mixingColorId == 1) {
                    star.color = interpolateColor(10433821, 2588462, star.mixingProgress);
                } else if (star.mixingColorId == 2) {
                    star.color = interpolateColor(2588462, 14125113, star.mixingProgress);
                } else {
                    star.color = interpolateColor(14125113, 16777215, star.mixingProgress);
                }
            }
        }
        if (meteorFalling) {
            float dx = meteorDestX - meteor.x;
            float dy = meteorDestY - meteor.y;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len <= 16f) {
                meteorFalling = false;
                meteor.x = meteorDestX;
                meteor.y = meteorDestY;
            } else {
                meteor.x += dx / len * 16f;
                meteor.y += dy / len * 16f;
            }
        } else if (Random.probability() < 0.005) {
            meteorFalling = true;
            meteor.x = Random.nextInt(100, 700);
            meteor.y = 0f;
            meteorDestX = Random.nextInt(100, 700);
            meteorDestY = 640f;
        }
    }

    private void updateGameTime(float deltaMs) {
        if (!gameTimeEnabled) {
            deltaMs = 0f;
        }
        gameTime += deltaMs;
        if (gameTime >= DAY_LENGTH) {
            gameTime = 0f;
        }
        if (gameTime > 300000f && gameTime <= 330000f) {
            float t = (gameTime - 300000f) / 30000f;
            planetDayAlpha = 0f;
            planetNightLT = 1 - 0.1f * t;
            planetNightLB = 1 - 0.3f * t;
            planetNightRT = 1 - 0.3f * t;
            planetNightRB = 1 - 0.7f * t;
            nightSkyAlpha = 1f;
            starsAlpha = 1 - t * 0.8f;
            skyLeftTopColor = 2581938;
            skyLeftTopAlpha = 0f;
            skyRightTopColor = 2581938;
            skyRightTopAlpha = 0f;
            skyLeftBottomColor = 15688476;
            skyLeftBottomAlpha = t;
            skyRightBottomColor = WHITE;
            skyRightBottomAlpha = 0f;
        }
        if (gameTime > 330000f && gameTime <= 480000f) {
            float t = (gameTime - 330000f) / 150000f;
            sunScale = 1 + 2.5f * (1 - t);
            sunColor = interpolateColor(16776960, WHITE, t);
            planetDayAlpha = t;
            planetNightLT = 0.9f - 0.9f * t;
            planetNightLB = 0.7f - 0.7f * t;
            planetNightRT = 0.7f - 0.7f * t;
            planetNightRB = 0.3f - 0.3f * t;
            nightSkyAlpha = 1 - t;
            starsAlpha = 0.2f - t * 0.2f;
            skyLeftTopColor = 2581938;
            skyLeftTopAlpha = t;
            skyRightTopColor = 2581938;
            skyRightTopAlpha = t;
            skyLeftBottomColor = interpolateColor(15688476, WHITE, t);
            skyLeftBottomAlpha = 1f;
            skyRightBottomColor = WHITE;
            skyRightBottomAlpha = t;
        }
        if (gameTime > 480000f && gameTime <= 1140000f) {
            sunScale = 1f;
            sunColor = WHITE;
            planetDayAlpha = 1f;
            planetNightLT = 0f;
            planetNightLB = 0f;
            planetNightRT = 0f;
            planetNightRB = 0f;
            nightSkyAlpha = 0f;
            starsAlpha = 0f;
            skyLeftTopColor = 2581938;
            skyLeftTopAlpha = 1f;
            skyRightTopColor = 2581938;
            skyRightTopAlpha = 1f;
            skyLeftBottomColor = WHITE;
            skyLeftBottomAlpha = 1f;
            skyRightBottomColor = WHITE;
            skyRightBottomAlpha = 1f;
        }
        if (gameTime > 330000f && gameTime <= 1320000f) {
            float angle = (1 - (gameTime - 198000f) / (1416000f - 198000f)) * 180f;
            float halfW = sun.getRegionWidth() * sunScale * 0.5f;
            float halfH = sun.getRegionHeight() * sunScale * 0.5f;
            sunX = 400 + (float) Math.cos(-angle * DEG_TO_RAD) * (400 + halfW);
            sunY = 530 + halfH + (float) Math.sin(-angle * DEG_TO_RAD) * 530;
        }
        if (gameTime > 1140000f && gameTime <= 1320000f) {
            float t = (gameTime - 1140000f) / 180000f;
            sunScale = 1 + 2.5f * t;
        }
        if (gameTime > 1140000f && gameTime <= 1236000f) {
            float t = (gameTime - 1140000f) / 96000f;
            sunColor = interpolateColor(WHITE, 16717088, t);
        }
        if (gameTime > 1140000f && gameTime <= 1200000f) {
            float t = (gameTime - 1140000f) / 60000f;
            planetDayAlpha = 1 - t;
            planetNightLT = 0.1f * t;
            planetNightLB = 0.3f * t;
            planetNightRT = 0.3f * t;
            planetNightRB = 0.7f * t;
            nightSkyAlpha = 0.5f * t;
            starsAlpha = 0.1f * t;
            skyLeftTopColor = interpolateColor(2581938, 19071, t);
            skyLeftTopAlpha = 1 - t * 0.5f;
            skyRightTopColor = interpolateColor(2581938, 19071, t);
            skyRightTopAlpha = 1 - t * 0.5f;
            skyLeftBottomColor = WHITE;
            skyLeftBottomAlpha = 1 - t * 0.5f;
            skyRightBottomColor = interpolateColor(WHITE, 16597768, t);
            skyRightBottomAlpha = 1f;
        }
        if (gameTime > 1200000f && gameTime <= 1320000f) {
            float t = (gameTime - 1200000f) / 120000f;
            planetDayAlpha = 0f;
            planetNightLT = 0.1f + t * 0.9f;
            planetNightLB = 0.3f + t * 0.7f;
            planetNightRT = 0.3f + t * 0.7f;
            planetNightRB = 0.7f + t * 0.3f;
            nightSkyAlpha = 0.5f + t * 0.5f;
            starsAlpha = 0.1f + t * 0.9f;
            skyLeftTopColor = 19071;
            skyLeftTopAlpha = 0.5f - t * 0.5f;
            skyRightTopColor = 19071;
            skyRightTopAlpha = 0.5f - t * 0.5f;
            skyLeftBottomColor = WHITE;
            skyLeftBottomAlpha = 0.5f - t * 0.5f;
            skyRightBottomColor = 16597768;
            skyRightBottomAlpha = 1 - t;
        }
        if (gameTime > 1320000f || (gameTime >= 0f && gameTime <= 300000f)) {
            nightSkyAlpha = 1f;
            starsAlpha = 1f;
            planetDayAlpha = 0f;
            planetNightLT = 1f;
            planetNightLB = 1f;
            planetNightRT = 1f;
            planetNightRB = 1f;
            skyLeftTopAlpha = 0f;
            skyRightTopAlpha = 0f;
            skyLeftBottomAlpha = 0f;
            skyRightBottomAlpha = 0f;
        }
        if (gameTime >= 0f && gameTime <= 300000f) {
            if (gameTime < 120000f) {
                float t = gameTime / 120000f;
                moonScale = 2 - t;
                moonColor = interpolateColor(16599344, WHITE, t);
            } else {
                moonScale = 1f;
                moonColor = WHITE;
            }
            float angle = (1 - gameTime / 300000f) * 180f;
            float halfW = moon.getRegionWidth() * moonScale * 0.5f;
            float halfH = moon.getRegionHeight() * moonScale * 0.5f;
            moonX = 400 + (float) Math.cos(-angle * DEG_TO_RAD) * (400 + halfW);
            moonY = 530 + halfH + (float) Math.sin(-angle * DEG_TO_RAD) * 530;
        }
    }

    public void render(SpriteBatch batch, float cameraX, float cameraY, float viewW, float viewH, float borderY, float deltaSeconds) {
        updateGameTime(deltaSeconds * 1000f);
        float screenX = cameraX - viewW / 2f;
        float screenY = borderY - (cameraY + viewH / 2f);
        float viewLeft = cameraX - viewW / 2f;
        float viewBottom = cameraY - viewH / 2f;
        float viewTop = cameraY + viewH / 2f;
        float sx = viewW / SKY_W;
        float sy = viewH / SKY_H;
        for (CloudItem cloud : backClouds) {
            cloud.scaleX = sx;
            cloud.scaleY = sy;
        }
        for (CloudItem cloud : frontClouds) {
            cloud.scaleX = sx;
            cloud.scaleY = sy;
        }
        if (!initialized) {
            for (CloudItem cloud : backClouds) cloud.reset(screenX, screenY, viewW);
            for (CloudItem cloud : frontClouds) cloud.reset(screenX, screenY, viewW);
            initialized = true;
        }
        float frameFactor = deltaSeconds * 60f;

        if (nightSkyAlpha > 0f) {
            batch.setColor(1f, 1f, 1f, Math.min(1f, nightSkyAlpha));
            batch.draw(nightSky, viewLeft, viewBottom, viewW, viewH);
        }
        if (starsAlpha > 0f) {
            updateStars();
            for (Star star : stars) {
                drawStar(batch, star, star.twinkle * starsAlpha, viewLeft, viewTop, sx, sy);
            }
            if (meteorFalling) {
                drawStar(batch, meteor, starsAlpha, viewLeft, viewTop, sx, sy);
            }
        }

        updateGradient();
        batch.setColor(Color.WHITE);
        batch.draw(gradient, viewLeft, viewBottom, viewW, viewH);

        if (gameTime > 330000f && gameTime <= 1320000f) {
            float w = sun.getRegionWidth() * sunScale * sx;
            float h = sun.getRegionHeight() * sunScale * sy;
            setTint(batch, sunColor, 1f);
            batch.draw(sun, viewLeft + sunX * sx - w / 2f, viewTop - sunY * sy - h / 2f, w, h);
        }

        float pw = planetDay.getRegionWidth() * sx;
        float ph = planetDay.getRegionHeight() * sy;
        float px = viewLeft + 500f * sx;
        float py = viewTop - (100f + planetDay.getRegionHeight()) * sy;
        if (planetDayAlpha > 0f) {
            batch.setColor(1f, 1f, 1f, Math.min(1f, planetDayAlpha));
            batch.draw(planetDay, px, py, pw, ph);
        }
        float planetNightAlpha = (planetNightLT + planetNightLB + planetNightRT + planetNightRB) * 0.25f;
        if (planetNightAlpha > 0f) {
            batch.setColor(1f, 1f, 1f, Math.min(1f, planetNightAlpha));
            batch.draw(planetNight, px, py, pw, ph);
        }

        if (gameTime <= 300000f) {
            float w = moon.getRegionWidth() * moonScale * sx;
            float h = moon.getRegionHeight() * moonScale * sy;
            setTint(batch, moonColor, 1f);
            batch.draw(moon, viewLeft + moonX * sx - w / 2f, viewTop - moonY * sy - h / 2f, w, h);
        }

        for (CloudItem cloud : backClouds) {
            cloud.update(screenX, screenY, viewW, frameFactor);
            drawCloud(batch, cloud, viewLeft, viewTop);
        }

        batch.setColor(Color.WHITE);
        for (Layer layer : layers) {
            float scrolled = screenX * layer.parallax;
            float tile = scrolled / BACKGROUND_TILE_WIDTH;
            float x = (tile - (float) Math.floor(tile)) * -BACKGROUND_TILE_WIDTH;
            float layerY = layer.absoluteY - screenY * layer.parallax;
            float h = layer.texture.getRegionHeight() * sy;
            float w = layer.texture.getRegionWidth() * sx;
            float y = viewTop - layerY * sy - h;
            float step = BACKGROUND_TILE_WIDTH * sx;
            for (float tx = x * sx; tx < viewW; tx += step) {
                batch.draw(layer.texture, viewLeft + tx, y, w, h);
            }
        }

        for (CloudItem cloud : frontClouds) {
            cloud.update(screenX, screenY, viewW, frameFactor);
            drawCloud(batch, cloud, viewLeft, viewTop);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawStar(SpriteBatch batch, Star star, float alpha, float viewLeft, float viewTop, float sx, float sy) {
        float w = star.texture.getRegionWidth() * sx;
        float h = star.texture.getRegionHeight() * sy;
        setTint(batch, star.color, Math.min(1f, alpha));
        batch.draw(star.texture, viewLeft + star.x * sx, viewTop - (star.y + star.texture.getRegionHeight()) * sy, w, h);
    }

    private void updateGradient() {
        boolean allZero = skyLeftTopAlpha <= 0f && skyRightTopAlpha <= 0f && skyLeftBottomAlpha <= 0f && skyRightBottomAlpha <= 0f;
        if (allZero) {
            return;
        }
        for (int y = 0; y < GRADIENT_H; y++) {
            float t = y / (float) (GRADIENT_H - 1);
            int left = interpolateColor(skyLeftTopColor, skyLeftBottomColor, t);
            int right = interpolateColor(skyRightTopColor, skyRightBottomColor, t);
            float la = skyLeftTopAlpha + (skyLeftBottomAlpha - skyLeftTopAlpha) * t;
            float ra = skyRightTopAlpha + (skyRightBottomAlpha - skyRightTopAlpha) * t;
            gradientPixmap.setColor((left >> 16 & 0xFF) / 255f, (left >> 8 & 0xFF) / 255f, (left & 0xFF) / 255f, Math.max(0f, Math.min(1f, la)));
            gradientPixmap.drawPixel(0, y);
            gradientPixmap.setColor((right >> 16 & 0xFF) / 255f, (right >> 8 & 0xFF) / 255f, (right & 0xFF) / 255f, Math.max(0f, Math.min(1f, ra)));
            gradientPixmap.drawPixel(1, y);
        }
        gradient.draw(gradientPixmap, 0, 0);
    }

    private static void setTint(SpriteBatch batch, int rgb, float alpha) {
        batch.setColor((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
    }

    private void drawCloud(SpriteBatch batch, CloudItem cloud, float viewLeft, float viewTop) {
        float w = cloud.texture.getRegionWidth() * cloud.scale * cloud.scaleX;
        float h = cloud.texture.getRegionHeight() * cloud.scale * cloud.scaleY;
        batch.setColor(1f, 1f, 1f, cloud.alpha);
        batch.draw(cloud.texture, viewLeft + cloud.localX, viewTop - cloud.localY - h, w, h);
    }

    public void dispose() {
        gradient.dispose();
        gradientPixmap.dispose();
    }

    private static int interpolateColor(int from, int to, float t) {
        int r = (int) ((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * t);
        int g = (int) ((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return r << 16 | g << 8 | b;
    }
}
