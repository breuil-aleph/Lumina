package core;

import java.util.Random;

/*
 * =============================================================================
 * LỚP: GameSettings (Quản lý tùy chọn toàn cục & Hiệu ứng rung màn hình)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Lưu trạng thái bật/tắt Hiệu ứng rung (Screen Shake) từ
 *   mục Cài đặt ngoài Menu và cung cấp bộ phát rung dùng chung cho toàn game
 *   (nổ SSR Gacha, kích hoạt Fever x2, hồi sinh đảo 5/10/15 cây).
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & Đóng gói (Encapsulation) — tập trung
 *   trạng thái cấu hình toàn cục vào 1 lớp tiện ích final ở tầng core/, giúp
 *   MenuState, GamePanel, GachaSystem và LuminaFeaturesUI dùng chung gọn gàng.
 * - Thứ tự đọc tiếp theo: Mở state/MenuState.java và core/GamePanel.java để xem
 *   cách bật/tắt và áp dụng độ lệch rung lên khung hình.
 * =============================================================================
 */
public final class GameSettings {
    private static final Random RANDOM = new Random();

    private static volatile boolean screenShakeEnabled = true;

    private static volatile long shakeStartMs = 0L;
    private static volatile long shakeDurationMs = 0L;
    private static volatile double shakeIntensity = 0.0;

    private GameSettings() {}

    // === BẬT / TẮT HIỆU ỨNG RUNG ===

    public static boolean isScreenShakeEnabled() {
        return screenShakeEnabled;
    }

    public static void setScreenShakeEnabled(boolean enabled) {
        screenShakeEnabled = enabled;
        if (!enabled) {
            shakeDurationMs = 0L;
            shakeIntensity = 0.0;
        }
    }

    public static void toggleScreenShake() {
        setScreenShakeEnabled(!screenShakeEnabled);
    }

    // === KÍCH HOẠT & TÍNH ĐỘ LỆCH RUNG MÀN HÌNH ===

    /** Kích hoạt rung màn hình giảm dần theo thời gian (bỏ qua nếu người chơi đã tắt Hiệu ứng rung). */
    public static void triggerScreenShake(double intensityPx, long durationMs) {
        if (!screenShakeEnabled || intensityPx <= 0 || durationMs <= 0) {
            return;
        }
        shakeStartMs = System.currentTimeMillis();
        shakeDurationMs = durationMs;
        shakeIntensity = intensityPx;
    }

    public static int getShakeOffsetX() {
        return computeShakeAxis();
    }

    public static int getShakeOffsetY() {
        return computeShakeAxis();
    }

    private static int computeShakeAxis() {
        if (!screenShakeEnabled || shakeDurationMs <= 0L) {
            return 0;
        }
        long elapsed = System.currentTimeMillis() - shakeStartMs;
        if (elapsed < 0L || elapsed >= shakeDurationMs) {
            shakeDurationMs = 0L;
            return 0;
        }
        double decay = 1.0 - (elapsed / (double) shakeDurationMs);
        double amp = shakeIntensity * decay;
        return (int) Math.round((RANDOM.nextDouble() * 2.0 - 1.0) * amp);
    }
}
