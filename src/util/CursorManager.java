package util;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: CursorManager (Quản lý con trỏ chuột tùy biến bằng hình ảnh cho Lumina)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Nạp ảnh con trỏ chuột do người dùng đặt trong res/ui/common/
 *   (cursor.png và tùy chọn cursor_click.png), tự động cắt viền trong suốt thừa,
 *   thu phóng nét mịn theo đúng kích thước chuẩn của hệ điều hành và áp dụng lên
 *   toàn bộ cửa sổ game. Nếu thiếu ảnh sẽ tự fallback về con trỏ mặc định an toàn.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & Đóng gói (Encapsulation) — tách biệt
 *   hoàn toàn thao tác Toolkit/AWT Cursor ra tầng tiện ích util/ độc lập, không
 *   tạo phụ thuộc chéo với core/, state/ hay ui/.
 * - Thứ tự đọc tiếp theo: Mở core/Main.java và core/GamePanel.java để xem nơi
 *   khởi tạo và đổi trạng thái con trỏ khi nhấn/nhả chuột.
 * =============================================================================
 */
public final class CursorManager {
    // === CẤU HÌNH ĐIỂM BẤM (HOTSPOT) & KÍCH THƯỚC CHUẨN ===

    /**
     * Vị trí điểm bấm (Hotspot) theo tỉ lệ 0.0 -> 1.0 trên ảnh con trỏ:
     * - (0.0, 0.0): Mũi nhọn ở góc trên-trái (phù hợp đa số mũi tên, đũa phép, bàn tay).
     * - (0.5, 0.5): Điểm bấm nằm chính giữa ảnh (phù hợp hình hồng tâm, ngôi sao tròn).
     */
    private static final double HOTSPOT_RATIO_X = 0.0;
    private static final double HOTSPOT_RATIO_Y = 0.0;

    private static final int PREFERRED_CURSOR_SIZE = 32;

    // === TRẠNG THÁI CON TRỎ ĐÃ NẠP ===

    private static Cursor defaultCursor = Cursor.getDefaultCursor();
    private static Cursor clickCursor = Cursor.getDefaultCursor();
    private static boolean customLoaded = false;

    private CursorManager() {}

    // === KHỞI TẠO & ÁP DỤNG CON TRỎ ===

    /**
     * Khởi tạo bộ con trỏ chuột từ đường dẫn ảnh (không cần ghi đuôi .png/.jpg/.jpeg).
     *
     * @param defaultBasePath Đường dẫn gốc ảnh con trỏ bình thường (ví dụ: res/ui/common/cursor)
     * @param clickBasePath   Đường dẫn gốc ảnh con trỏ khi nhấn chuột (tùy chọn, có thể không tồn tại)
     */
    public static void init(String defaultBasePath, String clickBasePath) {
        Cursor loadedDefault = createCustomCursor(defaultBasePath, "LuminaCursor");
        if (loadedDefault != null) {
            defaultCursor = loadedDefault;
            customLoaded = true;
        } else {
            defaultCursor = Cursor.getDefaultCursor();
            customLoaded = false;
        }

        Cursor loadedClick = createCustomCursor(clickBasePath, "LuminaCursorClick");
        clickCursor = (loadedClick != null) ? loadedClick : defaultCursor;
    }

    public static Cursor getDefaultCursor() {
        return defaultCursor;
    }

    public static Cursor getClickCursor() {
        return clickCursor;
    }

    public static boolean hasCustomCursor() {
        return customLoaded;
    }

    public static void applyDefault(Component component) {
        if (component != null) {
            component.setCursor(defaultCursor);
        }
    }

    public static void applyClick(Component component) {
        if (component != null) {
            component.setCursor(clickCursor);
        }
    }

    // === XÂY DỰNG CON TRỎ TỪ ẢNH (CẮT VIỀN & THU PHÓNG NÉT MỊN) ===

    private static Cursor createCustomCursor(String basePathWithoutExt, String cursorName) {
        if (basePathWithoutExt == null || basePathWithoutExt.isEmpty()) {
            return null;
        }

        // [Bước 1] Nạp ảnh (tự thử .png, .jpg, .jpeg) và cắt bỏ phần viền trong suốt thừa
        BufferedImage raw = ImageLoader.getOrLoadAnyExt(basePathWithoutExt);
        if (raw == null) {
            return null;
        }
        BufferedImage trimmed = ImageLoader.trimTransparentBounds(raw, 0);

        try {
            // [Bước 2] Hỏi hệ điều hành kích thước con trỏ tối ưu (Windows thường trả về 32x32 hoặc 48x48)
            Toolkit toolkit = Toolkit.getDefaultToolkit();
            Dimension bestSize = toolkit.getBestCursorSize(PREFERRED_CURSOR_SIZE, PREFERRED_CURSOR_SIZE);
            int canvasW = (bestSize != null && bestSize.width > 0) ? bestSize.width : PREFERRED_CURSOR_SIZE;
            int canvasH = (bestSize != null && bestSize.height > 0) ? bestSize.height : PREFERRED_CURSOR_SIZE;

            // [Bước 3] Thu phóng giữ nguyên tỉ lệ gốc vào khung canvasW x canvasH để ảnh không bị méo
            double scale = Math.min(
                    (double) canvasW / trimmed.getWidth(),
                    (double) canvasH / trimmed.getHeight()
            );
            int drawW = Math.max(1, (int) Math.round(trimmed.getWidth() * scale));
            int drawH = Math.max(1, (int) Math.round(trimmed.getHeight() * scale));

            // Nếu hotspot nằm giữa thì căn giữa ảnh; nếu góc trên-trái thì neo sát (0, 0)
            int drawX = (int) Math.round((canvasW - drawW) * HOTSPOT_RATIO_X);
            int drawY = (int) Math.round((canvasH - drawH) * HOTSPOT_RATIO_Y);

            BufferedImage cursorCanvas = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = cursorCanvas.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.drawImage(trimmed, drawX, drawY, drawW, drawH, null);
            g2.dispose();

            // [Bước 4] Tính tọa độ điểm bấm (Hotspot) nằm an toàn trong biên canvas
            int hotX = clamp((int) Math.round(drawX + (drawW - 1) * HOTSPOT_RATIO_X), 0, canvasW - 1);
            int hotY = clamp((int) Math.round(drawY + (drawH - 1) * HOTSPOT_RATIO_Y), 0, canvasH - 1);

            return toolkit.createCustomCursor(cursorCanvas, new Point(hotX, hotY), cursorName);
        } catch (Exception e) {
            return null;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
