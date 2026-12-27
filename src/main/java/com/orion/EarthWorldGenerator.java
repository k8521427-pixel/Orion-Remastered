package com.orion;

public final class EarthWorldGenerator extends WorldGenerator {
    public EarthWorldGenerator(World world) {
        super(world);
    }

    @Override
    public void init() {
        addItem(new SurfaceGenerator(world));
        addItem(new LakesGenerator(world));
        addItem(new CavesGenerator(world));
        addItem(new TreesGenerator(world));
        addItem(new GrassGenerator(world));
        addItem(new MinesGenerator(world), 36);
        addItem(new SandsAndClaysGenerator(world));
        addItem(new OresGenerator(world));
    }
}
