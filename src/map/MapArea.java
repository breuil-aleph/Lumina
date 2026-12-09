package map;

import data.ElementType;
import state.PlayState;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP TRỪU TƯỢNG: MapArea (Bản thiết kế gốc cho cả 5 hòn đảo bay trong Lumina)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "khuôn mẫu chung" quy định mọi hòn đảo đều phải biết
 *   cách nạp ảnh, vẽ mặt đảo, vẽ vật thể, cho biết ô nào trồng được cây và tự
 *   đổi diện mạo theo 3 mốc tiến độ: <5 cây (hoang tàn), 10 cây (50% hiệu ứng),
 *   15 cây (100% hiệu ứng rực rỡ).
 * - Điểm sáng OOP: Thể hiện trọn vẹn 3 trụ cột Trừu tượng hóa + Kế thừa + Đa hình
 *   cùng mẫu Template Method (drawBaseLayer, drawStageLayer): PlayState chỉ cần
 *   duyệt 1 vòng lặp for trên MapArea[] mà không cần if-else phân loại từng đảo.
 * - Thứ tự đọc tiếp theo: Mở lần lượt map/TempleArea.java, FireArea.java,
 *   WaterArea.java, ThunderArea.java, WindArea.java để thấy cách mỗi đảo ghi đè.
 * =============================================================================
 */
public abstract class MapArea {
    protected final int islandId;
    protected boolean isUnlocked;

    public MapArea(int islandId, boolean isUnlocked) {
        this.islandId = islandId;
        this.isUnlocked = isUnlocked;
    }

    // === HỢP ĐỒNG TRỪU TƯỢNG & HOOK CHO CÁC ĐẢO CON ===

    public abstract void loadImages();
    public abstract void drawTiles(Graphics2D g2);
    public abstract void drawObjects(Graphics2D g2);

    /**
     * Vẽ lớp phủ đè lên trên cây (ví dụ quả cầu sấm sét hoặc luồng gió tầng trên).
     * Mặc định không vẽ gì; các đảo có lớp overlay sẽ override phương thức này.
     */
    public void drawOverlay(Graphics2D g2) {}

    /**
     * Hệ số phóng to bề mặt đảo khi vẽ nền (mặc định 1.0; Đảo Gió override 1.1).
     */
    public double getTileRenderScale() {
        return 1.0;
    }

    /**
     * Kích thước và độ lệch Y khi vẽ trạng thái đảo hoang (dưới 5 cây).
     */
    public int getBarrenDrawWidth() {
        return PlayState.ISLAND_SIZE * PlayState.TILE_W;
    }

    public int getBarrenDrawHeight() {
        return PlayState.ISLAND_SIZE * PlayState.TILE_H;
    }

    public int getBarrenOffsetY() {
        return 0;
    }

    // === TEMPLATE METHOD VẼ ĐẢO THEO TIẾN ĐỘ (5 / 10 / 15 CÂY) ===

    /*
     * Template Method vẽ lớp nền đảo (tự động chọn ảnh đảo hoang khi < 5 cây).
     * Lưu & khôi phục AffineTransform quanh tâm đảo khi scale != 1.0 (ví dụ Đảo Gió phóng 1.1x)
     * để phép phóng to chỉ tác động lên riêng hòn đảo này mà không làm lệch các đảo khác.
     */
    public final void drawBaseLayer(Graphics2D g2, BufferedImage barrenImg, int plantCount) {
        double scale = getTileRenderScale();
        AffineTransform oldTx = null;
        if (scale != 1.0) {
            int cx = MapGeometry.getIslandCenterX(islandId);
            int cy = MapGeometry.getIslandCenterY(islandId);
            oldTx = g2.getTransform();
            g2.translate(cx, cy);
            g2.scale(scale, scale);
            g2.translate(-cx, -cy);
        }

        if (plantCount < 5 && barrenImg != null) {
            int cx = MapGeometry.getIslandCenterX(islandId);
            int cy = MapGeometry.getIslandCenterY(islandId);
            int w = getBarrenDrawWidth();
            int h = getBarrenDrawHeight();
            g2.drawImage(barrenImg, cx - w / 2, cy - h / 2 + getBarrenOffsetY(), w, h, null);
        } else {
            drawTiles(g2);
        }

        if (oldTx != null) {
            g2.setTransform(oldTx);
        }
    }

    /**
     * Vẽ lớp vật thể (overlay=false) hoặc lớp phủ tầng trên (overlay=true) theo mốc tiến độ 10/15 cây.
     */
    public final void drawStageLayer(Graphics2D g2, int plantCount, boolean overlay) {
        if (plantCount < 10) return;
        Composite oldComp = g2.getComposite();
        if (plantCount < 15) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        }
        if (overlay) {
            drawOverlay(g2);
        } else {
            drawObjects(g2);
        }
        g2.setComposite(oldComp);
    }

    /**
     * Kiểm tra ô (r, c) có cho phép trồng cây hay không.
     * Mặc định là cho trồng nếu không override.
     */
    public boolean isPlantable(int r, int c) {
        return true;
    }

    public int getIslandId() { return islandId; }
    public ElementType getElementType() { return ElementType.fromId(islandId); }
    public boolean isUnlocked() { return isUnlocked; }
    public void setUnlocked(boolean unlocked) { this.isUnlocked = unlocked; }
}
