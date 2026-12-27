package com.orion;

public class Generator {
    public World world;
    public WorldGenerator generator;

    public Generator(World world) {
        this.world = world;
        this.generator = world.generator;
    }

    public void reset() {
    }

    public void generate() {
    }
}
