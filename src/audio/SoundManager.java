package audio;

import core.AssetPaths;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 * =============================================================================
 * LỚP: SoundManager (Phòng thu âm thanh: Nhạc nền BGM, Tiếng lá gió & SFX)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Điều khiển toàn bộ âm thanh của Lumina gồm nhạc nền Menu,
 *   nhạc nền khu vườn, tiếng lá xào xạc (Ambient), nút bật/tắt âm thanh toàn cục
 *   và các hiệu ứng ngắn (click, trồng cây, nâng cấp, đào, quay Gacha, nổ lớn).
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & mẫu Facade — ẩn toàn bộ API phức tạp
 *   của javax.sound.sampled (AudioInputStream, Clip, FloatControl) sau các hàm gọi
 *   1 dòng gọn gàng; đồng thời cache sẵn Clip SFX trong ConcurrentHashMap để phát
 *   lại tức thì mà không phải mở/đóng file liên tục.
 * - Thứ tự đọc tiếp theo: Bạn đã hoàn thành trọn vẹn 8 package! Mở CODE_WALKTHROUGH.md
 *   và ARCHITECTURE_UML.md để ôn lại kiến trúc & lộ trình giảng code từ A đến Z.
 * =============================================================================
 */
public final class SoundManager {
    // === HẰNG SỐ ÂM LƯỢNG (dB) & BỘ ĐỆM CLIP SFX ===

    // Nhạc Intro & Menu nhỏ lại (dB âm) để êm dịu hơn
    private static final float MENU_BGM_GAIN_DB = -2.0f;
    private static final float GAME_BGM_GAIN_DB = -7.0f;
    private static final float AMBIENT_GAIN_DB  = 1.5f;

    // Cache các SFX ngắn (click, trồng cây, nâng cấp, đào, boom, gacha) để tái sử dụng Clip, tránh mở/đóng luồng liên tục
    private static final Map<String, Clip> sfxClipCache = new ConcurrentHashMap<>();

    // === TRẠNG THÁI ÂM THANH TOÀN CỤC ===

    private static boolean enabled = true;
    private static Clip bgmClip;
    private static Clip ambientClip;
    private static String currentBgmPath = "";
    private static String desiredBgmPath = AssetPaths.BGM_MENU;
    private static boolean ambientDesired = false;
    private static int pausedBgmFrame = 0;
    private static int pausedAmbientFrame = 0;

    static {
        preloadSfx(AssetPaths.SFX_CLICK);
    }

    private SoundManager() {}

    // === BẬT / TẮT ÂM THANH TOÀN CỤC ===

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
        if (!enabled) {
            pauseBgm();
            pauseAmbientLeaves();
            stopCachedSfx();
        } else {
            playBgmTrack(desiredBgmPath);
            if (ambientDesired) {
                playAmbientLeaves();
            }
        }
    }

    // === NHẠC NỀN (BGM) & ÂM THANH MÔI TRƯỜNG (AMBIENT) ===

    public static void playMenuBgm() {
        String path = new File(AssetPaths.BGM_MENU).exists()
                ? AssetPaths.BGM_MENU
                : AssetPaths.BGM_FALLBACK;
        playBgmTrack(path);
    }

    public static void playGameBgm() {
        String path = new File(AssetPaths.BGM_GAME).exists()
                ? AssetPaths.BGM_GAME
                : AssetPaths.BGM_FALLBACK;
        playBgmTrack(path);
    }

    private static void playBgmTrack(String path) {
        desiredBgmPath = path;
        if (!enabled) return;
        try {
            // Nếu đúng bản nhạc đang mở sẵn (vừa tắt tạm dừng), tiếp tục phát từ đúng vị trí đã lưu
            if (bgmClip != null && bgmClip.isOpen() && path.equals(currentBgmPath)) {
                if (bgmClip.isRunning()) {
                    return;
                }
                int frameLen = bgmClip.getFrameLength();
                int resumeFrame = (frameLen > 0) ? Math.max(0, Math.min(pausedBgmFrame, frameLen - 1)) : 0;
                bgmClip.setFramePosition(resumeFrame);
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                return;
            }
            stopBgm();

            File f = new File(path);
            if (!f.exists()) return;
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(f)) {
                bgmClip = AudioSystem.getClip();
                bgmClip.open(ais);
            }

            boolean isMenuOrIntro = path.endsWith("bgm_menu.wav") || path.endsWith("bgm.wav");
            applyGain(bgmClip, isMenuOrIntro ? MENU_BGM_GAIN_DB : GAME_BGM_GAIN_DB);

            pausedBgmFrame = 0;
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            currentBgmPath = path;
        } catch (Exception ignored) {}
    }

    private static void pauseBgm() {
        try {
            if (bgmClip != null && bgmClip.isOpen()) {
                int frameLen = bgmClip.getFrameLength();
                if (frameLen > 0) {
                    pausedBgmFrame = (int) (bgmClip.getLongFramePosition() % frameLen);
                }
                bgmClip.stop();
            }
        } catch (Exception ignored) {}
    }

    public static void stopBgm() {
        try {
            if (bgmClip != null) {
                bgmClip.stop();
                bgmClip.close();
                bgmClip = null;
                currentBgmPath = "";
                pausedBgmFrame = 0;
            }
        } catch (Exception ignored) {}
    }

    public static void playAmbientLeaves() {
        ambientDesired = true;
        if (!enabled) return;
        try {
            // Tiếp tục tiếng lá gió từ đúng vị trí tạm dừng nếu Clip vẫn đang mở
            if (ambientClip != null && ambientClip.isOpen()) {
                if (ambientClip.isRunning()) return;
                int frameLen = ambientClip.getFrameLength();
                int resumeFrame = (frameLen > 0) ? Math.max(0, Math.min(pausedAmbientFrame, frameLen - 1)) : 0;
                ambientClip.setFramePosition(resumeFrame);
                ambientClip.loop(Clip.LOOP_CONTINUOUSLY);
                return;
            }
            stopAmbientLeaves();

            File f = new File(AssetPaths.AMB_LEAVES);
            if (!f.exists()) return;

            try (AudioInputStream ais = AudioSystem.getAudioInputStream(f)) {
                ambientClip = AudioSystem.getClip();
                ambientClip.open(ais);
            }
            applyGain(ambientClip, AMBIENT_GAIN_DB);
            pausedAmbientFrame = 0;
            ambientClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception ignored) {}
    }

    private static void pauseAmbientLeaves() {
        try {
            if (ambientClip != null && ambientClip.isOpen()) {
                int frameLen = ambientClip.getFrameLength();
                if (frameLen > 0) {
                    pausedAmbientFrame = (int) (ambientClip.getLongFramePosition() % frameLen);
                }
                ambientClip.stop();
            }
        } catch (Exception ignored) {}
    }

    public static void stopAmbientLeaves() {
        try {
            if (ambientClip != null) {
                ambientClip.stop();
                ambientClip.close();
                ambientClip = null;
                pausedAmbientFrame = 0;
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

    // === HIỆU ỨNG ÂM THANH NGẮN (SFX CÓ CACHE & FALLBACK) ===

    public static void playClick() {
        playSfx(AssetPaths.SFX_CLICK, 7.0f);
    }

    public static void playPlantSeed() {
        if (new File(AssetPaths.SFX_PLANT).exists()) {
            playSfx(AssetPaths.SFX_PLANT, 4.5f);
        } else {
            playSfx(AssetPaths.SFX_CLICK, 7.5f);
        }
    }

    public static void playPlantUpgrade() {
        if (new File(AssetPaths.SFX_UPGRADE).exists()) {
            playSfx(AssetPaths.SFX_UPGRADE, 5.5f);
        } else {
            playSfx(AssetPaths.SFX_BOOM, -2.0f);
        }
    }

    public static void playPlantDig() {
        if (new File(AssetPaths.SFX_DIG).exists()) {
            playSfx(AssetPaths.SFX_DIG, 4.0f);
        } else {
            playSfx(AssetPaths.SFX_CLICK, 5.5f);
        }
    }

    public static void playBoom() {
        playSfx(AssetPaths.SFX_BOOM, 2.0f);
    }

    public static void playGachaRoll() {
        if (new File(AssetPaths.SFX_GACHA_ROLL).exists()) {
            playSfx(AssetPaths.SFX_GACHA_ROLL, 2.0f);
        } else {
            playClick();
        }
    }

    // === BỘ ĐỆM CLIP SFX & ĐIỀU CHỈNH GAIN ===

    private static void preloadSfx(String path) {
        getOrLoadSfxClip(path);
    }

    private static Clip getOrLoadSfxClip(String path) {
        Clip cached = sfxClipCache.get(path);
        if (cached != null && cached.isOpen()) {
            return cached;
        }
        try {
            File f = new File(path);
            if (!f.exists()) return null;
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(f)) {
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                sfxClipCache.put(path, clip);
                return clip;
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void stopCachedSfx() {
        for (Clip clip : sfxClipCache.values()) {
            try {
                if (clip != null && clip.isRunning()) {
                    clip.stop();
                }
            } catch (Exception ignored) {}
        }
    }

    private static void playSfx(String path, float gainDb) {
        if (!enabled) return;
        Clip clip = getOrLoadSfxClip(path);
        if (clip == null) return;
        synchronized (clip) {
            try {
                if (clip.isRunning()) {
                    clip.stop();
                }
                clip.setFramePosition(0);
                applyGain(clip, gainDb);
                clip.start();
            } catch (Exception ignored) {}
        }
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
