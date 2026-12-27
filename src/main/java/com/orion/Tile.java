package com.orion;

public final class Tile {
    public static final int SIZE = 32;
    public static final int HALF_SIZE = 16;

    public int data;
    public int additionalData;

    public int getBlockId() {
        return data & 0x01FF;
    }

    public void setBlockId(int value) {
        data &= 0xFFFFFE00;
        data |= value & 0x01FF;
    }

    public int getBlockData() {
        return data >> 9 & 0xFF;
    }

    public void setBlockData(int value) {
        data &= 0xFFFE01FF;
        data |= (value & 0xFF) << 9;
    }

    public int getWallId() {
        return data >> 17 & 0xFF;
    }

    public void setWallId(int value) {
        data &= 0xFF01FFFF;
        data |= (value & 0xFF) << 17;
    }

    public int getWallTextureIndex() {
        return data >> 25 & 3;
    }

    public void setWallTextureIndex(int value) {
        data &= 0xF9FFFFFF;
        data |= (value & 3) << 25;
    }

    public int getLiquidId() {
        return data >> 27 & 3;
    }

    public void setLiquidId(int value) {
        data &= 0xE7FFFFFF;
        data |= (value & 3) << 27;
    }

    public int getLiquidState() {
        return additionalData & 0x0F;
    }

    public void setLiquidState(int value) {
        additionalData &= 0xFFFFFFF0;
        additionalData |= value & 0x0F;
    }

    public int getLiquidTimeCounter() {
        return additionalData >> 4 & 0x0F;
    }

    public void setLiquidTimeCounter(int value) {
        additionalData &= 0xFFFFFF0F;
        additionalData |= (value & 0x0F) << 4;
    }
}
