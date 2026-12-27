package com.orion;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

public final class DesktopLauncher {
    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Orion Remastered");
        // Automatic upscaling: fit the 1440x960 (3:2) view to the desktop and let FitViewport
        // scale it to any window size; the atlas uses linear filtering so upscaled pixels stay smooth.
        Graphics.DisplayMode display = Lwjgl3ApplicationConfiguration.getDisplayMode();
        int winH = Math.min(Math.round(display.height * 0.92f), Math.round(display.width / 1.5f));
        int winW = Math.round(winH * 1.5f);
        config.setWindowedMode(winW, winH);
        config.setResizable(true);
        config.useVsync(true);
        new Lwjgl3Application(new OrionGame(), config);
    }
}
