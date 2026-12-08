package map;

import core.AssetPaths;
import data.ElementType;
import state.PlayState;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: WaterArea (Đảo 2 — Băng Tuyết Đảo, mở khóa tại Gacha Banner 1)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Hòn đảo nguyên tố Nước nằm ở góc Đông Bắc với khung cảnh
 *   mùa đông tuyết rơi và cỗ xe tuần lộc bay trên không trung.
 * - Điểm sáng OOP: Minh họa đẹp cho mẫu Kết hợp (Composition) song song với Kế thừa
 *   (MapArea): thay vì nhét hàng trăm dòng code tuyết rơi & tuần lộc vào đây,
 *   WaterArea tách sang lớp chuyên trách WinterEffectsManager để giữ file gọn gàng.
 * - Thứ tự đọc tiếp theo: Mở map/WinterEffectsManager.java để xem chi tiết hiệu ứng
 *   tuyết rơi, người tuyết và hoạt ảnh sprite-sheet 6 frame của tuần lộc.
 * =============================================================================
 */
public class WaterArea extends MapArea {
    public static final int ISLAND_ID = ElementType.WATER.getId();
    public static final int SIZE = PlayState.ISLAND_SIZE;

    // --- Ảnh nền tĩnh của Đảo Băng ---
    private BufferedImage islandImg;
    private final WinterEffectsManager effectsManager;

    public static final int MAP2_WIDTH  = 13 * PlayState.TILE_W;
    public static final int MAP2_HEIGHT = 17 * PlayState.TILE_H;

    public WaterArea() {
        super(ISLAND_ID, false);
        loadImages();

        int centerX = ImageHelper.getIslandCenterX(ISLAND_ID);
        int centerY = ImageHelper.getIslandCenterY(ISLAND_ID);
        effectsManager = new WinterEffectsManager(centerX, centerY, MAP2_WIDTH, MAP2_HEIGHT);
    }

    @Override
    public void loadImages() {
        islandImg = ImageHelper.loadImage(AssetPaths.WATER_ISLAND);
    }

    @Override
    public void drawTiles(Graphics2D g2) {
        int centerX = ImageHelper.getIslandCenterX(ISLAND_ID);
        int centerY = ImageHelper.getIslandCenterY(ISLAND_ID);

        if (islandImg != null) {
            ImageHelper.drawAreaBackground(g2, islandImg, centerX, centerY, MAP2_WIDTH, MAP2_HEIGHT);
        } else {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    ImageHelper.drawIslandTile(g2, null, ISLAND_ID, r, c, new Color(30, 90, 150));
                }
            }
        }
    }

    @Override
    public void drawObjects(Graphics2D g2) {
        // Vẽ hiệu ứng mùa đông (tuyết rơi, người tuyết, tuần lộc)
        if (effectsManager != null) {
            effectsManager.update();
            effectsManager.draw(g2);
        }
    }
    // Danh sách các tọa độ {r, c} KHÔNG CHO TRỒNG trên Đảo Nước (bạn nhìn số trên grid rồi điền thêm vào đây)
    private static final int[][] BLOCKED_TILES = {
        {9, 2}, {9, 3}, {9, 4}, {9, 5}
    };

    @Override
    public int getBarrenDrawWidth() {
        return MAP2_WIDTH;
    }

    @Override
    public int getBarrenDrawHeight() {
        return MAP2_HEIGHT;
    }

    @Override
    public boolean isPlantable(int r, int c) {
        // 1. Cấm viền ngoài cùng (r = 0, r = 11, c = 0, c = 11) - sửa số 1 thành 2 nếu muốn cấm 2 vòng ngoài
        if (r < 1 || r > SIZE - 3 || c < 1 || c > SIZE - 3) {
            return false;
        }

        // 2. Cấm các ô lẻ nằm trong danh sách BLOCKED_TILES
        for (int[] tile : BLOCKED_TILES) {
            if (tile[0] == r && tile[1] == c) {
                return false;
            }
        }

        return true;
    }
}