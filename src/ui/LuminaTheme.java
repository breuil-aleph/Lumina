package ui;

import core.GamePanel;
import data.ElementType;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: LuminaTheme (Bộ quy chuẩn giao diện & Hộp công cụ vẽ chữ/khung dùng chung)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "bộ cẩm nang thiết kế" chứa bảng màu vàng-ngọc đặc trưng
 *   của Lumina, font chữ, hàm căn giữa chữ, đổ bóng chữ, tự xuống dòng (word-wrap)
 *   và hàm vẽ ảnh vừa khung giữ nguyên tỉ lệ khung hình.
 * - Điểm sáng OOP: Nguyên lý DRY (tái sử dụng ở hơn 9 màn hình khác nhau thay vì
 *   mỗi lớp tự viết lại vòng lặp ngắt dòng chữ) kết hợp lớp tiện ích final bất biến.
 * - Thứ tự đọc tiếp theo: Mở ui/PlayHUD.java để xem cách dựng thanh HUD trên màn chơi.
 * =============================================================================
 */
public final class LuminaTheme {

    // === BẢNG MÀU CHỦ ĐẠO LUMINA ===

    public static final Color BG_DEEP_TEAL       = new Color(11, 28, 32);       // #0B1C20
    public static final Color BORDER_GOLD        = new Color(201, 162, 75);     // #C9A24B
    public static final Color BORDER_GOLD_LIGHT  = new Color(242, 212, 130);
    public static final Color BORDER_GOLD_DIM    = new Color(125, 102, 54);

    public static final Color TEXT_PRIMARY       = new Color(242, 246, 245);
    public static final Color TEXT_SECONDARY     = new Color(175, 200, 202);
    public static final Color TEXT_MUTED         = new Color(125, 150, 154);
    public static final Color TEXT_GOLD          = new Color(255, 224, 130);
    public static final Color TEXT_SHADOW        = new Color(0, 0, 0, 200);

    // Màu trung tính mặc định khi không thuộc 4 nguyên tố
    public static final Color ELEM_NEUTRAL       = new Color(225, 215, 255);

    private LuminaTheme() {}

    // === TRA CỨU MÀU & TÊN NGUYÊN TỐ QUA ELEMENTTYPE ===

    public static Color getElementColor(int elementId) {
        return ElementType.getPrimaryColorById(elementId, ELEM_NEUTRAL);
    }

    public static String getElementName(int elementId) {
        return ElementType.getDisplayNameById(elementId, "Cổ Đạo");
    }

    // === VẼ KHUNG & ẢNH GIỮ TỈ LỆ ===

    /**
     * Vẽ khung viền đôi chạm vàng/đồng đặc trưng của Lumina.
     */
    public static void drawOrnateFrame(Graphics2D g, Rectangle r, Color fill, Color outerBorder, Color innerBorder, int arc) {
        Stroke oldStroke = g.getStroke();

        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);

        g.setStroke(new BasicStroke(2f));
        g.setColor(outerBorder);
        g.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);

        if (innerBorder != null && r.width > 12 && r.height > 12) {
            g.setStroke(new BasicStroke(1f));
            g.setColor(innerBorder);
            g.drawRoundRect(r.x + 4, r.y + 4, r.width - 8, r.height - 8, Math.max(4, arc - 4), Math.max(4, arc - 4));
        }

        // Chấm trang trí vàng ở 4 góc trong
        g.setColor(BORDER_GOLD_LIGHT);
        int dot = 3;
        g.fillRect(r.x + 7, r.y + 7, dot, dot);
        g.fillRect(r.x + r.width - 10, r.y + 7, dot, dot);
        g.fillRect(r.x + 7, r.y + r.height - 10, dot, dot);
        g.fillRect(r.x + r.width - 10, r.y + r.height - 10, dot, dot);

        g.setStroke(oldStroke);
    }

    public static void drawImageFit(Graphics2D g, BufferedImage image, int x, int y, int width, int height) {
        if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) return;
        double scale = Math.min((double) width / image.getWidth(), (double) height / image.getHeight());
        int drawW = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int drawH = Math.max(1, (int) Math.round(image.getHeight() * scale));
        int drawX = x + (width - drawW) / 2;
        int drawY = y + (height - drawH) / 2;
        g.drawImage(image, drawX, drawY, drawW, drawH, null);
    }

    // === VẼ CHỮ, CĂN GIỮA & NGẮT DÒNG TỰ ĐỘNG ===

    public static void drawShadowedText(Graphics2D g, String text, int x, int y, Color color) {
        if (text == null) return;
        g.setColor(TEXT_SHADOW);
        g.drawString(text, x + 1, y + 1);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    public static void drawCenteredText(Graphics2D g, String text, Rectangle r, Color color) {
        drawCenteredText(g, text, r, 0, color);
    }

    public static void drawCenteredText(Graphics2D g, String text, Rectangle r, int offsetX, Color color) {
        if (text == null) return;
        FontMetrics fm = g.getFontMetrics();
        int tx = r.x + (r.width - fm.stringWidth(text)) / 2 + offsetX;
        int ty = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        drawShadowedText(g, text, tx, ty, color);
    }

    public static void drawCenteredText(Graphics2D g, String text, Font font, Color color, int y) {
        if (text == null) return;
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        int x = (GamePanel.WIDTH - fm.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    public static void drawCenteredText(Graphics2D g, String text, Rectangle r, Font font, Color color) {
        if (text == null) return;
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        int tx = r.x + (r.width - fm.stringWidth(text)) / 2;
        int ty = r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }

    public static int drawWrappedTextPlain(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight, Color color) {
        if (text == null || text.isEmpty()) return y;
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int currY = y;

        g.setColor(color);
        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (fm.stringWidth(test) > maxWidth && line.length() > 0) {
                g.drawString(line.toString(), x, currY);
                currY += lineHeight;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, currY);
            currY += lineHeight;
        }
        return currY;
    }

    public static String truncateToWidth(FontMetrics fm, String text, int maxWidth) {
        if (text == null) return "";
        if (fm.stringWidth(text) <= maxWidth) return text;
        String ellipsis = "...";
        int targetW = maxWidth - fm.stringWidth(ellipsis);
        if (targetW <= 0) return ellipsis;
        for (int i = text.length() - 1; i > 0; i--) {
            String sub = text.substring(0, i);
            if (fm.stringWidth(sub) <= targetW) {
                return sub + ellipsis;
            }
        }
        return ellipsis;
    }

    public static Font fontBold(int size) {
        return new Font("Arial", Font.BOLD, size);
    }

    public static Font fontPlain(int size) {
        return new Font("Arial", Font.PLAIN, size);
    }

    public static Font fontItalic(int size) {
        return new Font("Arial", Font.ITALIC, size);
    }
}