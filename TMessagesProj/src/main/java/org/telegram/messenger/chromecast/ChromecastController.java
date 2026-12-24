package org.telegram.messenger.chromecast;

import java.io.File;

/**
 * No-op ChromecastController replacing Google Cast in balGram Pure.
 */
public class ChromecastController {
    private static volatile ChromecastController instance;

    private ChromecastController() {
    }

    public static ChromecastController getInstance() {
        if (instance == null) {
            synchronized (ChromecastController.class) {
                if (instance == null) {
                    instance = new ChromecastController();
                }
            }
        }
        return instance;
    }

    public boolean isCasting() {
        return false;
    }

    public void setCurrentMediaAndCastIfNeeded(ChromecastMediaVariations newMedia) {
    }

    public String setCover(File file) {
        return null;
    }

    public boolean isPlaying(ChromecastMediaVariations media) {
        return false;
    }

    public static boolean eq(ChromecastMediaVariations a, ChromecastMediaVariations b) {
        return a == b;
    }

    public static boolean eq(ChromecastMedia a, ChromecastMedia b) {
        return a == b;
    }

    public static class RemoteMediaClientHandler {
        public void register() {
        }

        public void unregister() {
        }

        public void load(ChromecastMediaVariations media) {
        }
    }
}
