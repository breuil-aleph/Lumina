package util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/*
 * =============================================================================
 * LỚP: ImageLoader (Kho nạp & lưu đệm hình ảnh dùng chung toàn ứng dụng)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "thủ kho hình ảnh" duy nhất của Lumina — chịu trách
 *   nhiệm đọc ảnh từ thư mục res/ đúng 1 lần rồi lưu đệm trong RAM (imageCache,
 *   trimmedCache) để 60 khung hình/giây không phải đọc lại từ ổ cứng, kèm hỗ trợ
 *   tự dò đuôi .png/.jpg/.jpeg và cắt viền trong suốt thừa cho hitbox khớp hình thật.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & DRY — tách hẳn tiện ích nạp ảnh ra tầng
 *   util/ độc lập khỏi map/MapGeometry, giúp core/, state/, ui/ nạp ảnh mà không
 *   bị phụ thuộc chéo vào package bản đồ map/.
 * - Thứ tự đọc tiếp theo: Mở map/MapGeometry.java để xem hệ thống toán học
 *   Isometric 2:1 và bố cục 5 hòn đảo ngũ giác.
 * =============================================================================
 */
public final class ImageLoader {
    // === BỘ NHỚ ĐỆM ẢNH (TRÁNH ĐỌC Ổ CỨNG LẶP LẠI) ===

    private static final Map<String, BufferedImage> imageCache = new HashMap<>();
    private static final Map<String, BufferedImage> trimmedCache = new HashMap<>();

    private ImageLoader() {}

    /**
     * Nạp ảnh trực tiếp từ file (trả về null nếu không tìm thấy, không làm sập game).
     */
    public static BufferedImage loadImage(String path) {
        try {
            File file = new File(path);
            if (file.exists()) return ImageIO.read(file);
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Nạp ảnh tự động có sử dụng Cache theo đường dẫn đầy đủ.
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
}
