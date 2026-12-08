package map;

import data.PlayerProgress;
import state.PlayState;
import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/*
 * =============================================================================
 * LỚP: ImageHelper (Kho đệm ảnh & Bộ máy toán học tọa độ Isometric 2.5D)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Làm 2 việc cực kỳ quan trọng:
 *     (1) "Thủ kho ảnh": Nạp ảnh từ ổ đĩa đúng 1 lần rồi giữ trong RAM (Cache)
 *         để 60 khung hình/giây không phải đọc lại từ ổ cứng.
 *     (2) "Kỹ sư trắc địa": Đặt vị trí 5 hòn đảo quanh hình ngũ giác và chuyển đổi
 *         qua lại giữa ô lưới (hàng r, cột c) <-> tọa độ pixel (worldX, worldY).
 * - Điểm sáng OOP: Nguyên lý Đơn trách nhiệm (SRP) & DRY — gom toàn bộ toán học
 *   Isometric và quản lý bộ nhớ đệm vào 1 lớp tiện ích dùng chung cho cả dự án.
 * - Thứ tự đọc tiếp theo: Mở map/MapArea.java để xem cách 5 hòn đảo kế thừa và
 *   áp dụng Đa hình trong bản đồ.
 * =============================================================================
 */
public class ImageHelper {
    // === BỘ NHỚ ĐỆM ẢNH (TRÁNH ĐỌC Ổ CỨNG LẶP LẠI) ===

    // Bộ nhớ đệm tránh việc nạp lại ảnh nhiều lần từ ổ cứng
    private static final Map<String, BufferedImage> imageCache = new HashMap<>();
    private static final Map<String, BufferedImage> trimmedCache = new HashMap<>();

    /**
     * Nạp ảnh từ file (trả về null nếu không tìm thấy, không làm sập game)
     */
    public static BufferedImage loadImage(String path) {
        try {
            File file = new File(path);
            if (file.exists()) return ImageIO.read(file);
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Nạp ảnh tự động có sử dụng Cache
     */
    public static BufferedImage getOrLoadImage(String path) {
        if (path == null || path.isEmpty()) return null;
        if (!imageCache.containsKey(path)) {
            BufferedImage img = loadImage(path);
            imageCache.put(path, img);
        }
        return imageCache.get(path);
    }

    /**
     * Nạp ảnh có cache theo đường dẫn chưa có phần mở rộng (thử lần lượt .png, .jpg, .jpeg).
     */
    public static BufferedImage getOrLoadAnyExt(String basePathWithoutExt) {
        if (basePathWithoutExt == null || basePathWithoutExt.isEmpty()) return null;
        String[] exts = { ".png", ".jpg", ".jpeg" };
        for (String ext : exts) {
            BufferedImage img = getOrLoadImage(basePathWithoutExt + ext);
            if (img != null) return img;
        }
        return null;
    }

    /**
     * Nạp ảnh có cache theo đường dẫn chưa có phần mở rộng và cắt bỏ viền trong suốt thừa (padding = 0).
     */
    public static BufferedImage getOrLoadTrimmed(String basePathWithoutExt) {
        return getOrLoadTrimmed(basePathWithoutExt, 0);
    }

    /**
     * Nạp ảnh có cache theo đường dẫn chưa có phần mở rộng và cắt bỏ viền trong suốt thừa với khoảng đệm an toàn.
     */
    public static BufferedImage getOrLoadTrimmed(String basePathWithoutExt, int padding) {
        if (basePathWithoutExt == null || basePathWithoutExt.isEmpty()) return null;
        String key = basePathWithoutExt + "#" + padding;
        if (!trimmedCache.containsKey(key)) {
            BufferedImage img = getOrLoadAnyExt(basePathWithoutExt);
            trimmedCache.put(key, img != null ? trimTransparentBounds(img, padding) : null);
        }
        return trimmedCache.get(key);
    }

    /**
     * Cắt bỏ viền trong suốt thừa quanh ảnh PNG với khoảng đệm an toàn (padding px)
     * để tỉ lệ hiển thị và hitbox khớp phần hình thật.
     */
    public static BufferedImage trimTransparentBounds(BufferedImage src, int padding) {
        if (src == null || !src.getColorModel().hasAlpha()) return src;

        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((src.getRGB(x, y) >>> 24) & 0xFF) > 12) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX < minX || maxY < minY) return src;

        if (padding > 0) {
            minX = Math.max(0, minX - padding);
            minY = Math.max(0, minY - padding);
            maxX = Math.min(w - 1, maxX + padding);
            maxY = Math.min(h - 1, maxY + padding);
        }

        return src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /*
     * =========================================================================
     * ĐẶT 4 HÒN ĐẢO QUANH ĐỀN THỜ BẰNG LƯỢNG GIÁC HÌNH NGŨ GIÁC
     * -------------------------------------------------------------------------
     * Hãy tưởng tượng một vòng tròn tâm là Đền Thờ (cx, cy), bán kính R = 4200px:
     *   - Tọa độ X trên vòng tròn: x = cx + R * cos(góc)
     *   - Tọa độ Y trên vòng tròn: y = cy - R * 0.5 * sin(góc)
     * Tại sao Y lại nhân 0.5 và có dấu trừ (-)?
     *   + Nhân 0.5 để ép vòng tròn thành hình elip dẹt tỉ lệ 2:1 đúng góc nhìn nghiêng Isometric.
     *   + Dấu trừ (-) vì trục Y màn hình máy tính hướng XUỐNG dưới (ngược trục Oy toán học).
     * Ví dụ: Đảo 2 (Nước, góc 18 độ - Đông Bắc): cos(18°) ~ +0.95 (bên phải tâm),
     *        sin(18°) ~ +0.31 -> trừ đi nên nằm phía trên tâm.
     * =========================================================================
     */

    // Khoảng cách bán kính từ tâm đến các đảo vệ tinh (tính theo pixel)
    private static final double PENTAGON_RADIUS = 4200.0;

    /**
     * Lấy toạ độ tâm X của từng đảo trong không gian World
     */
    public static int getIslandCenterX(int islandId) {
        int cx = PlayState.TEMPLE_CENTER_X;

        // Góc tính theo độ toán học (0 = Phải, 90 = Trên, 180 = Trái, 270 = Dưới)
        // Hệ toạ độ màn hình máy tính: Y hướng xuống dưới nên toạ độ Y sẽ lấy -sin(angle)
        return switch (islandId) {
            // Đảo 1 (Lửa - Đỏ): Góc trên bên trái (Tây Bắc ~ 162 độ)
            case 1 -> cx + (int) Math.round(PENTAGON_RADIUS * Math.cos(Math.toRadians(162)));

            // Đảo 2 (Nước - Xanh dương): Góc trên bên phải (Đông Bắc ~ 18 độ)
            case 2 -> cx + (int) Math.round(PENTAGON_RADIUS * Math.cos(Math.toRadians(18)));

            // Đảo 3 (Sét - Tím): Góc dưới bên trái (Tây Nam ~ 234 độ)
            case 3 -> cx + (int) Math.round(PENTAGON_RADIUS * Math.cos(Math.toRadians(234)));

            // Đảo 4 (Gió - Xanh lá): Góc dưới bên phải (Đông Nam ~ 306 độ)
            case 4 -> cx + (int) Math.round(PENTAGON_RADIUS * Math.cos(Math.toRadians(306)));

            // Đảo 0 (Đền thờ): Nằm chính giữa tâm
            default -> cx;
        };
    }

    /**
     * Lấy toạ độ tâm Y của từng đảo trong không gian World
     * Lưu ý: Nhân hệ số 0.5 theo tỉ lệ phối cảnh Isometric 2:1 (TILE_H / TILE_W)
     */
    // Trong ImageHelper.java

// Độ dời hạ thấp các đảo xuống (muốn đảo xuống thấp bao nhiêu px thì tăng số này lên)
    public static final int GLOBAL_OFFSET_Y = 1800; 

    public static int getIslandCenterY(int islandId) {
    // Thêm GLOBAL_OFFSET_Y vào tâm gốc
    int cy = PlayState.TEMPLE_CENTER_Y + GLOBAL_OFFSET_Y; 
    double isoRatioY = 0.5;

    return switch (islandId) {
        case 1 -> cy - (int) Math.round(PENTAGON_RADIUS * isoRatioY * Math.sin(Math.toRadians(162)));
        case 2 -> cy - (int) Math.round(PENTAGON_RADIUS * isoRatioY * Math.sin(Math.toRadians(18)));
        case 3 -> cy - (int) Math.round(PENTAGON_RADIUS * isoRatioY * Math.sin(Math.toRadians(234)));
        case 4 -> cy - (int) Math.round(PENTAGON_RADIUS * isoRatioY * Math.sin(Math.toRadians(306)));
        default -> cy;
    };
    }

    /*
     * =========================================================================
     * CÔNG THỨC CHIẾU XUÔI ISOMETRIC 2:1 (Lưới ô (r, c) -> Pixel (isoX, isoY))
     * -------------------------------------------------------------------------
     * Trong góc nhìn Isometric (ô đất hình thoi rộng TILE_W=240, cao TILE_H=120):
     *   - Đi sang phải 1 cột (c tăng +1): điểm vẽ trượt chéo xuống-phải (+120px X, +60px Y).
     *   - Đi xuống dưới 1 hàng (r tăng +1): điểm vẽ trượt chéo xuống-trái (-120px X, +60px Y).
     * Do đó:
     *   isoX = centerX + (offsetC - offsetR) * (TILE_W / 2)
     *   isoY = centerY + (offsetC + offsetR) * (TILE_H / 2)
     * Ví dụ trên đảo 12x12 (tâm lưới ở 5.5):
     *   + Ô (5, 5) có offsetR = -0.5, offsetC = -0.5 -> X = centerX, Y = centerY - 60 (ngay trên tâm đảo).
     *   + Ô (5, 6) tăng c thêm 1 -> X tăng +120px (qua phải), Y tăng +60px (xuống dưới).
     * =========================================================================
     */

    /**
     * Tính toạ độ X trên màn hình của ô (r, c) trên hòn đảo cụ thể
     */
    public static int getIslandIsoX(int islandId, int r, int c) {
        // [Bước 1] Lấy tâm của hòn đảo và kích thước lưới (Đền 8x8, 4 đảo nguyên tố 12x12)
        int islandCenterX = getIslandCenterX(islandId);
        int size = (islandId == 0) ? PlayState.TEMPLE_SIZE : PlayState.ISLAND_SIZE;

        // [Bước 2] Đổi (r, c) về độ lệch tính từ chính giữa lưới để ô trung tâm trùng khít tâm đảo
        double offsetC = c - (size - 1) / 2.0;
        double offsetR = r - (size - 1) / 2.0;

        // [Bước 3] Áp dụng công thức hình thoi Isometric theo trục ngang (c kéo sang phải, r kéo sang trái)
        return (int) Math.round(islandCenterX + (offsetC - offsetR) * (PlayState.TILE_W / 2.0));
    }

    /**
     * Tính toạ độ Y trên màn hình của ô (r, c) trên hòn đảo cụ thể
     */
    public static int getIslandIsoY(int islandId, int r, int c) {
        // [Bước 1] Lấy tâm Y của hòn đảo và kích thước lưới
        int islandCenterY = getIslandCenterY(islandId);
        int size = (islandId == 0) ? PlayState.TEMPLE_SIZE : PlayState.ISLAND_SIZE;

        // [Bước 2] Tính độ lệch so với tâm lưới
        double offsetC = c - (size - 1) / 2.0;
        double offsetR = r - (size - 1) / 2.0;

        // [Bước 3] Cả r và c tăng đều kéo điểm vẽ đi xuống theo trục Y
        return (int) Math.round(islandCenterY + (offsetC + offsetR) * (PlayState.TILE_H / 2.0));
    }

    // =========================================================================
    // CÁC HÀM VẼ ĐỒ HOẠ
    // =========================================================================

    /**
     * Vẽ một ô đất hình thoi thuộc một đảo
     */
    public static void drawIslandTile(Graphics2D g2, BufferedImage img, int islandId, int r, int c, Color fallback) {
        int isoX = getIslandIsoX(islandId, r, c);
        int isoY = getIslandIsoY(islandId, r, c);

        if (img != null) {
            g2.drawImage(img, isoX - (PlayState.TILE_W / 2), isoY - (PlayState.TILE_H / 2), PlayState.TILE_W, PlayState.TILE_H, null);
        } else {
            g2.setColor(fallback);
            int[] xp = { isoX, isoX + PlayState.TILE_W / 2, isoX, isoX - PlayState.TILE_W / 2 };
            int[] yp = { isoY - PlayState.TILE_H / 2, isoY, isoY + PlayState.TILE_H / 2, isoY };
            g2.fillPolygon(xp, yp, 4);
            g2.setColor(new Color(255, 255, 255, 45));
            g2.drawPolygon(xp, yp, 4);
        }
    }

    /**
     * Vẽ vật thể/trang trí cắm gốc vào tâm ô của một đảo
     */
    public static void drawIslandObject(Graphics2D g2, BufferedImage img, int islandId, int r, int c, int w, int h) {
        if (img == null) return;
        int isoX = getIslandIsoX(islandId, r, c);
        int isoY = getIslandIsoY(islandId, r, c);

        int drawX = isoX - (w / 2);
        int drawY = isoY - h + (PlayState.TILE_H / 2);
        g2.drawImage(img, drawX, drawY, w, h, null);
    }

    /**
     * Vẽ ảnh nền to bao phủ trọn vẹn toàn bộ một hòn đảo dựa theo tâm
     */
    public static void drawAreaBackground(Graphics2D g2, BufferedImage img, int centerX, int centerY, int totalW, int totalH) {
        if (img == null) return;
        int drawX = centerX - (totalW / 2);
        int drawY = centerY - (totalH / 2);
        g2.drawImage(img, drawX, drawY, totalW, totalH, null);
    }

    public static Polygon getDiamondPolygon(int centerX, int centerY, int w, int h) {
        return new Polygon(
                new int[] { centerX, centerX + w / 2, centerX, centerX - w / 2 },
                new int[] { centerY - h / 2, centerY, centerY + h / 2, centerY },
                4
        );
    }

    public static void drawSelectedTileHighlight(Graphics2D g2, int islandId, int row, int col) {
        int isoX = getIslandIsoX(islandId, row, col);
        int isoY = getIslandIsoY(islandId, row, col);
        Polygon poly = getDiamondPolygon(isoX, isoY, PlayState.TILE_W, PlayState.TILE_H);
        g2.setColor(new Color(255, 255, 255, 120));
        g2.fillPolygon(poly);
        g2.setColor(Color.YELLOW);
        g2.drawPolygon(poly);
    }

    /*
     * Phép chiếu NGƯỢC Isometric: từ điểm chuột (worldX, worldY) giải ngược tìm ra [islandId, row, col].
     * Cách giải hệ 2 phương trình ở trên:
     *   (1) dx / (TILE_W/2) = offsetC - offsetR  => 2*dx/TILE_W = offsetC - offsetR
     *   (2) dy / (TILE_H/2) = offsetC + offsetR  => 2*dy/TILE_H = offsetC + offsetR
     * Cộng (1) + (2) rồi chia 2 -> ra offsetC; Lấy (2) - (1) rồi chia 2 -> ra offsetR!
     */
    public static int[] findTileAtWorld(double worldX, double worldY, PlayerProgress progress) {
        for (int isl = 0; isl <= 4; isl++) {
            if (isl >= 1 && (progress == null || !progress.isIslandUnlocked(isl))) continue;
            int size = (isl == 0) ? PlayState.TEMPLE_SIZE : PlayState.ISLAND_SIZE;
            double dx = worldX - getIslandCenterX(isl);
            double dy = worldY - getIslandCenterY(isl);

            int clickedCol = (int) Math.round((dy / PlayState.TILE_H) + (dx / PlayState.TILE_W) + ((size - 1) / 2.0));
            int clickedRow = (int) Math.round((dy / PlayState.TILE_H) - (dx / PlayState.TILE_W) + ((size - 1) / 2.0));
            if (clickedRow >= 0 && clickedRow < size && clickedCol >= 0 && clickedCol < size) {
                return new int[]{ isl, clickedRow, clickedCol };
            }
        }
        return null;
    }

    public static void drawDebugAllGrids(Graphics2D g2, MapArea[] islandAreas) {
        Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();

        g2.setStroke(new BasicStroke(2f));
        g2.setFont(new Font("Arial", Font.BOLD, 22));

        for (int isl = 1; isl <= 4; isl++) {
            MapArea area = (islandAreas != null && isl < islandAreas.length) ? islandAreas[isl] : null;
            if (area == null) continue;

            for (int r = 0; r < PlayState.ISLAND_SIZE; r++) {
                for (int c = 0; c < PlayState.ISLAND_SIZE; c++) {
                    int isoX = getIslandIsoX(isl, r, c);
                    int isoY = getIslandIsoY(isl, r, c);
                    Polygon poly = getDiamondPolygon(isoX, isoY, PlayState.TILE_W, PlayState.TILE_H);

                    boolean canPlant = area.isPlantable(r, c);
                    if (canPlant) {
                        g2.setColor(new Color(0, 255, 100, 45));
                        g2.fillPolygon(poly);
                        g2.setColor(new Color(0, 255, 100, 200));
                        g2.drawPolygon(poly);
                    } else {
                        g2.setColor(new Color(255, 50, 50, 55));
                        g2.fillPolygon(poly);
                        g2.setColor(new Color(255, 80, 80, 180));
                        g2.drawPolygon(poly);
                        g2.drawLine(isoX - PlayState.TILE_W / 4, isoY, isoX + PlayState.TILE_W / 4, isoY);
                    }

                    String coord = r + "," + c;
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = isoX - fm.stringWidth(coord) / 2;
                    int ty = isoY + fm.getAscent() / 2 - 2;

                    g2.setColor(Color.BLACK);
                    g2.drawString(coord, tx + 2, ty + 2);
                    g2.setColor(canPlant ? Color.WHITE : new Color(255, 160, 160));
                    g2.drawString(coord, tx, ty);
                }
            }
        }

        g2.setStroke(oldStroke);
        g2.setFont(oldFont);
    }
}