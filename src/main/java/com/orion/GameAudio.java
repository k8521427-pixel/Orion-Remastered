package com.orion;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * Sound effects and music ported from the original Orion Online audio set
 * (block hit/destroy, placement, footsteps by material, landing, splashes, UI).
 */
public final class GameAudio {
    private static final float EFFECT_VOLUME = 0.7f;
    private static final float MUSIC_VOLUME = 0.35f;
    private static final String SOUND_DIR = "converted/sounds/";

    public boolean muted;

    private final List<Sound> allSounds = new ArrayList<>();
    private final Sound[] hitHard = group("block_hit_hard_", 4);
    private final Sound[] hitSoft = group("block_hit_soft_", 4);
    private final Sound hitHardDest = single("block_hit_hard_dest");
    private final Sound hitSoftDest = single("block_hit_soft_dest");
    private final Sound[] place = group("block_place_", 3);
    private final Sound[] stepEarth = group("step_earth_", 3);
    private final Sound[] stepGrass = group("step_grass_", 3);
    private final Sound[] stepSand = group("step_sand_", 3);
    private final Sound[] stepStone = group("step_stone_", 3);
    private final Sound[] stepWood = group("step_wood_", 3);
    private final Sound[] stepGlass = group("step_glass_", 3);
    private final Sound[] stepMetal = group("step_metal_", 3);
    private final Sound[] stepWater = group("step_water_", 3);
    private final Sound[] stepMagma = group("step_magma_", 3);
    private final Sound[] landEarth = group("step_earth_land_", 2);
    private final Sound[] landGrass = group("step_grass_land_", 2);
    private final Sound[] landStone = group("step_stone_land_", 2);
    private final Sound[] landWood = group("step_wood_land_", 2);
    private final Sound[] landMetal = group("step_metal_land_", 2);
    private final Sound[] splashWater = new Sound[]{single("splash_water"), single("splash_water_light_0"), single("splash_water_light_1")};
    private final Sound[] splashMagma = new Sound[]{single("splash_magma"), single("splash_magma_light_0"), single("splash_magma_light_1")};
    private final Sound takeItem = single("take_item");
    private final Sound dropItem = single("drop_item");
    private final Sound click = single("button_click");
    private final Sound openDialog = single("open_dialog");
    private final Music daytimeMusic;

    public GameAudio() {
        daytimeMusic = Gdx.audio.newMusic(Gdx.files.internal("converted/music/earth_day_loop.ogg"));
        daytimeMusic.setLooping(true);
        daytimeMusic.setVolume(MUSIC_VOLUME);
        daytimeMusic.play();
    }

    private Sound single(String name) {
        Sound sound = Gdx.audio.newSound(Gdx.files.internal(SOUND_DIR + name + ".ogg"));
        allSounds.add(sound);
        return sound;
    }

    private Sound[] group(String prefix, int count) {
        Sound[] sounds = new Sound[count];
        for (int i = 0; i < count; i++) {
            sounds[i] = single(prefix + i);
        }
        return sounds;
    }

    private void play(Sound sound, float volume) {
        if (muted || sound == null) {
            return;
        }
        sound.play(EFFECT_VOLUME * volume, MathUtils.random(0.94f, 1.06f), 0f);
    }

    private void playRandom(Sound[] sounds, float volume) {
        if (muted || sounds == null || sounds.length == 0) {
            return;
        }
        play(sounds[MathUtils.random(sounds.length - 1)], volume);
    }

    /** Original playHitSound: materials 3, 15, 4, 8, 6, 5, 16 use the soft hit sample. */
    public static boolean isSoftMaterial(int material) {
        return material == 3 || material == 15 || material == 4 || material == 8 || material == 6 || material == 5 || material == 16;
    }

    public void playBlockHit(int material) {
        playRandom(isSoftMaterial(material) ? hitSoft : hitHard, 0.8f);
    }

    public void playBlockDestroy(int material) {
        play(isSoftMaterial(material) ? hitSoftDest : hitHardDest, 1f);
    }

    public void playBlockPlace() {
        playRandom(place, 0.9f);
    }

    public void playStep(int blockMaterial, int liquidId) {
        if (liquidId == 1) {
            playRandom(stepWater, 0.5f);
        } else if (liquidId == 2) {
            playRandom(stepMagma, 0.5f);
        } else {
            playRandom(stepSounds(blockMaterial), 0.5f);
        }
    }

    public void playLand(int blockMaterial, int liquidId) {
        if (liquidId == 1) {
            playRandom(splashWater, 0.9f);
        } else if (liquidId == 2) {
            playRandom(splashMagma, 0.9f);
        } else {
            playRandom(landSounds(blockMaterial), 1f);
        }
    }

    public void playSplash(int liquidId) {
        playRandom(liquidId == 2 ? splashMagma : splashWater, 1f);
    }

    public void playTakeItem() {
        play(takeItem, 0.6f);
    }

    public void playDropItem() {
        play(dropItem, 0.6f);
    }

    public void playClick() {
        play(click, 0.7f);
    }

    public void playOpen() {
        play(openDialog, 0.8f);
    }

    private Sound[] stepSounds(int material) {
        if (material == 3) return stepEarth;
        if (material == 5) return stepSand;
        if (material == 4) return stepGrass;
        if (material == 9 || material == 13) return stepGlass;
        if (material == 7) return stepWood;
        if (material == 11 || material == 12 || material == 14) return stepMetal;
        return stepStone;
    }

    private Sound[] landSounds(int material) {
        if (material == 3 || material == 5) return landEarth;
        if (material == 4) return landGrass;
        if (material == 7) return landWood;
        if (material == 11 || material == 12 || material == 14) return landMetal;
        return landStone;
    }

    public boolean toggleMute() {
        muted = !muted;
        if (muted) {
            daytimeMusic.pause();
        } else {
            daytimeMusic.play();
        }
        return muted;
    }

    public void dispose() {
        daytimeMusic.dispose();
        for (Sound sound : allSounds) {
            sound.dispose();
        }
        allSounds.clear();
    }
}
