package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

public final class LuminaTheme {

    // Bảng màu chủ đạo Lumina
    public static final Color BG_DEEP_TEAL       = new Color(11, 28, 32);       // #0B1C20
    public static final Color BG_PANEL_DARK      = new Color(15, 36, 42);
    public static final Color BG_CARD            = new Color(19, 44, 50);
    public static final Color BG_CARD_HOVER      = new Color(26, 58, 66);
    public static final Color BG_CARD_SELECTED   = new Color(32, 74, 82);

    public static final Color BORDER_GOLD        = new Color(201, 162, 75);     // #C9A24B
    public static final Color BORDER_GOLD_LIGHT  = new Color(242, 212, 130);
    public static final Color BORDER_GOLD_DIM    = new Color(125, 102, 54);
    public static final Color ACCENT_EMERALD     = new Color(30, 107, 91);      // #1E6B5B
    public static final Color ACCENT_EMERALD_HI  = new Color(46, 148, 126);

    public static final Color TEXT_PRIMARY       = new Color(242, 246, 245);
    public static final Color TEXT_SECONDARY     = new Color(175, 200, 202);
    public static final Color TEXT_MUTED         = new Color(125, 150, 154);
    public static final Color TEXT_GOLD          = new Color(255, 224, 130);
    public static final Color TEXT_SHADOW        = new Color(0, 0, 0, 200);

    // Màu 4 nguyên tố (đồng bộ với PlayHUD)
    public static final Color ELEM_FIRE          = new Color(255, 120, 80);
    public static final Color ELEM_WATER         = new Color(80, 180, 255);
    public static final Color ELEM_EARTH         = new Color(210, 140, 80);
    public static final Color ELEM_WIND          = new Color(100, 255, 150);
    public static final Color ELEM_NEUTRAL       = new Color(225, 215, 255);

    private LuminaTheme() {}

    public static Color getElementColor(int elementId) {
        return switch (elementId) {
            case 1 -> ELEM_FIRE;
            case 2 -> ELEM_WATER;
            case 3 -> ELEM_EARTH;
            case 4 -> ELEM_WIND;
            default -> ELEM_NEUTRAL;
        };
    }

    public static String getElementName(int elementId) {
        return switch (elementId) {
            case 1 -> "Lửa";
            case 2 -> "Nước";
            case 3 -> "Đất/Sét";
            case 4 -> "Gió";
            default -> "Cổ Đạo";
        };
    }

    /**
     * Tải ảnh tùy chọn từ ổ đĩa; trả về null nếu chưa có file để dùng Graphics2D fallback.
     */
    public static BufferedImage loadOptionalAsset(String path) {
        if (path == null || path.isEmpty()) return null;
        try {
            File f = new File(path);
            if (!f.exists() || !f.isFile()) return null;
            return ImageIO.read(f);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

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

    public static void drawSimpleCard(Graphics2D g, Rectangle r, Color fill, Color border, int arc) {
        Stroke oldStroke = g.getStroke();
        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setStroke(new BasicStroke(1.5f));
        g.setColor(border);
        g.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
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

    public static void drawShadowedText(Graphics2D g, String text, int x, int y, Color color) {
        if (text == null) return;
        g.setColor(TEXT_SHADOW);
        g.drawString(text, x + 1, y + 1);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    public static void drawCenteredText(Graphics2D g, String text, Rectangle r, Color color) {
        if (text == null) return;
        FontMetrics fm = g.getFontMetrics();
        int tx = r.x + (r.width - fm.stringWidth(text)) / 2;
        int ty = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        drawShadowedText(g, text, tx, ty, color);
    }

    public static int drawWrappedText(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight, Color color) {
        if (text == null || text.isEmpty()) return y;
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int currY = y;

        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (fm.stringWidth(test) > maxWidth && line.length() > 0) {
                drawShadowedText(g, line.toString(), x, currY, color);
                currY += lineHeight;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            drawShadowedText(g, line.toString(), x, currY, color);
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

    public static List<String> getDefaultAvatarIds() {
        List<String> ids = new ArrayList<>();
        ids.add("lumi");
        ids.add("fire_spirit");
        ids.add("aqua_spirit");
        ids.add("terra_guard");
        ids.add("zephyr");
        ids.add("sage_ancient");
        return ids;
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