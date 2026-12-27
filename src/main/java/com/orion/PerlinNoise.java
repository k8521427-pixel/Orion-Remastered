package com.orion;

public final class PerlinNoise {
    private PerlinNoise() {
    }

    public static double[] getNoise(int width, int height, int minOctave, int maxOctave, double persistence, int smoothCount) {
        double[] result = new double[width * height];
        int latticeSize = (int) (0.3333333333333333 * (3 * (maxOctave + 1) + 3 * Math.pow(2, maxOctave + 1 + 2) + Math.pow(2, 2 * (maxOctave + 1) + 2) - 4)
            - 0.3333333333333333 * (3 * minOctave + 3 * Math.pow(2, minOctave + 2) + Math.pow(2, 2 * minOctave + 2) - 4));
        double[] lattice = new double[latticeSize];
        for (int i = 0; i < lattice.length; i++) {
            lattice[i] = Math.random();
        }
        for (int octave = minOctave; octave <= maxOctave; octave++) {
            int rowSize = (int) (Math.pow(2, octave + 1) - Math.pow(2, octave) + 1);
            int base = (int) (0.3333333333333333 * (3 * octave + 3 * Math.pow(2, octave + 2) + Math.pow(2, 2 * octave + 2) - 4)
                - 0.3333333333333333 * (3 * minOctave + 3 * Math.pow(2, minOctave + 2) + Math.pow(2, 2 * minOctave + 2) - 4));
            for (int i = 0; i < rowSize; i++) {
                lattice[base + i * rowSize] = lattice[base + i * rowSize + rowSize - 1];
            }
            for (int i = 0; i < rowSize; i++) {
                lattice[base + i] = lattice[base + (rowSize - 1) * rowSize + i];
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                result[y * width + x] = 0;
                for (int octave = minOctave; octave <= maxOctave; octave++) {
                    double cell = width / Math.pow(2, octave);
                    int gx = (int) Math.floor(x / cell);
                    int gy = (int) Math.floor(y / cell);
                    int base = (int) (0.3333333333333333 * (3 * octave + 3 * Math.pow(2, octave + 2) + Math.pow(2, 2 * octave + 2) - 4)
                        - 0.3333333333333333 * (3 * minOctave + 3 * Math.pow(2, minOctave + 2) + Math.pow(2, 2 * minOctave + 2) - 4));
                    double fx = (x - gx * cell) / cell;
                    double fy = (y - gy * cell) / cell;
                    int rowSize = (int) (Math.pow(2, octave + 1) - Math.pow(2, octave) + 1);
                    double left = interpolate(lattice[base + gy * rowSize + gx], lattice[base + gy * rowSize + gx + 1], fx);
                    double right = interpolate(lattice[base + (gy + 1) * rowSize + gx], lattice[base + (gy + 1) * rowSize + gx + 1], fx);
                    result[y * width + x] += interpolate(left, right, fy) * Math.pow(persistence, octave - minOctave);
                }
            }
        }
        smooth(width, height, result, smoothCount);
        normalize(width, height, result, 0, 1);
        return result;
    }

    private static void smooth(int width, int height, double[] data, int count) {
        for (int it = 0; it < count; it++) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int xPrev = x == 0 ? width - 1 : x - 1;
                    int yPrev = y == 0 ? height - 1 : y - 1;
                    int xNext = (x + 1) % width;
                    int yNext = (y + 1) % height;
                    double corners = (data[yPrev * width + xPrev] + data[yPrev * width + xNext]
                        + data[yNext * width + xNext] + data[yNext * width + xPrev]) / 16;
                    double cross = (data[y * width + xPrev] + data[y * width + xNext]
                        + data[yPrev * width + x] + data[yNext * width + x]) / 8;
                    double center = data[y * width + x] / 4;
                    data[y * width + x] = corners + cross + center;
                }
            }
        }
    }

    private static void normalize(int width, int height, double[] data, double minOut, double maxOut) {
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                min = Math.min(min, data[y * width + x]);
                max = Math.max(max, data[y * width + x]);
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                data[y * width + x] = (data[y * width + x] - min) / (max - min) * (maxOut - minOut) + minOut;
            }
        }
    }

    private static double interpolate(double a, double b, double t) {
        double u = (1 - Math.cos(t * Math.PI)) * 0.5;
        return a * (1 - u) + b * u;
    }
}
