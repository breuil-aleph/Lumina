package audio;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.File;

public final class SoundManager {
    private static boolean enabled = true;
    private static Clip bgmClip;
    private static Clip ambientClip;
    private static String currentBgmPath = "";
    private static String desiredBgmPath = "res/audio/bgm_menu.wav";
    private static boolean ambientDesired = false;

    // Nhạc Intro & Menu nhỏ lại (dB âm) để êm dịu hơn
    private static final float MENU_BGM_GAIN_DB = -2.0f;
    private static final float GAME_BGM_GAIN_DB = -7.0f;
    private static final float AMBIENT_GAIN_DB  = 1.5f;

    private SoundManager() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
        if (!enabled) {
            stopBgm();
            stopAmbientLeaves();
        } else {
            playBgmTrack(desiredBgmPath);
            if (ambientDesired) {
                playAmbientLeaves();
            }
        }
    }

    public static void playMenuBgm() {
        String path = new File("res/audio/bgm_menu.wav").exists()
                ? "res/audio/bgm_menu.wav"
                : "res/audio/bgm.wav";
        playBgmTrack(path);
    }

    public static void playGameBgm() {
        String path = new File("res/audio/bgm_game.wav").exists()
                ? "res/audio/bgm_game.wav"
                : "res/audio/bgm.wav";
        playBgmTrack(path);
    }

    public static void playBgm() {
        playMenuBgm();
    }

    private static void playBgmTrack(String path) {
        desiredBgmPath = path;
        if (!enabled) return;
        try {
            if (bgmClip != null && bgmClip.isRunning() && path.equals(currentBgmPath)) {
                return;
            }
            stopBgm();

            File f = new File(path);
            if (!f.exists()) return;
            AudioInputStream ais = AudioSystem.getAudioInputStream(f);
            bgmClip = AudioSystem.getClip();
            bgmClip.open(ais);

            boolean isMenuOrIntro = path.endsWith("bgm_menu.wav") || path.endsWith("bgm.wav");
            applyGain(bgmClip, isMenuOrIntro ? MENU_BGM_GAIN_DB : GAME_BGM_GAIN_DB);

            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            currentBgmPath = path;
        } catch (Exception ignored) {}
    }

    public static void stopBgm() {
        try {
            if (bgmClip != null) {
                bgmClip.stop();
                bgmClip.close();
                bgmClip = null;
                currentBgmPath = "";
            }
        } catch (Exception ignored) {}
    }

    public static void playAmbientLeaves() {
        ambientDesired = true;
        if (!enabled) return;
        try {
            if (ambientClip != null && ambientClip.isRunning()) return;
            stopAmbientLeaves();

            File f = new File("res/audio/amb_leaves.wav");
            if (!f.exists()) return;

            AudioInputStream ais = AudioSystem.getAudioInputStream(f);
            ambientClip = AudioSystem.getClip();
            ambientClip.open(ais);
            applyGain(ambientClip, AMBIENT_GAIN_DB);
            ambientClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception ignored) {}
    }

    public static void stopAmbientLeaves() {
        try {
            if (ambientClip != null) {
                ambientClip.stop();
                ambientClip.close();
                ambientClip = null;
            }
        } catch (Exception ignored) {}
    }

    public static void setAmbientDesired(boolean active) {
        ambientDesired = active;
        if (active) {
            playAmbientLeaves();
        } else {
            stopAmbientLeaves();
        }
    }

    public static void playClick() {
        playSfx("res/audio/sfx_click.wav", 7.0f);
    }

    public static void playPlantSeed() {
        if (new File("res/audio/sfx_plant.wav").exists()) {
            playSfx("res/audio/sfx_plant.wav", 4.5f);
        } else {
            playSfx("res/audio/sfx_click.wav", 7.5f);
        }
    }

    public static void playPlantUpgrade() {
        if (new File("res/audio/sfx_upgrade.wav").exists()) {
            playSfx("res/audio/sfx_upgrade.wav", 5.5f);
        } else {
            playSfx("res/audio/sfx_boom.wav", -2.0f);
        }
    }

    public static void playPlantDig() {
        if (new File("res/audio/sfx_dig.wav").exists()) {
            playSfx("res/audio/sfx_dig.wav", 4.0f);
        } else {
            playSfx("res/audio/sfx_click.wav", 5.5f);
        }
    }

    public static void playBoom() {
        playSfx("res/audio/sfx_boom.wav", 2.0f);
    }

    public static void playGachaRoll() {
        if (new File("res/audio/sfx_gacha_roll.wav").exists()) {
            playSfx("res/audio/sfx_gacha_roll.wav", 2.0f);
        } else {
            playClick();
        }
    }

    public static void playGachaWin() {
        if (new File("res/audio/sfx_gacha_win.wav").exists()) {
            playSfx("res/audio/sfx_gacha_win.wav", 2.0f);
        } else {
            playClick();
        }
    }

    private static void playSfx(String path) {
        playSfx(path, 0.0f);
    }

    private static void playSfx(String path, float gainDb) {
        if (!enabled) return;
        try {
            File f = new File(path);
            if (!f.exists()) return;
            AudioInputStream ais = AudioSystem.getAudioInputStream(f);
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            applyGain(clip, gainDb);
            clip.start();
        } catch (Exception ignored) {}
    }

    private static void applyGain(Clip clip, float gainDb) {
        if (clip == null || gainDb == 0.0f) return;
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), gainDb));
            gain.setValue(clamped);
        }
    }
}