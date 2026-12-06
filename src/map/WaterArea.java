package map;

import state.PlayState;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class WaterArea extends MapArea {
    public static final int ISLAND_ID = 2;
    public static final int SIZE = PlayState.ISLAND_SIZE;

    // --- Ảnh nền tĩnh của Đảo Băng ---
    private BufferedImage islandImg;

    private BufferedImage plantLv1Img;
    private BufferedImage plantLv2Img;
    private BufferedImage plantLv3Img;

    private double swayTimer = 0;
    private WinterEffectsManager effectsManager;

    public static final int MAP2_WIDTH  = 13 * PlayState.TILE_W;
    public static final int MAP2_HEIGHT = 17 * PlayState.TILE_H;

    public WaterArea() {
        super(false);
        loadImages();

        int centerX = ImageHelper.getIslandCenterX(ISLAND_ID);
        int centerY = ImageHelper.getIslandCenterY(ISLAND_ID);
        effectsManager = new WinterEffectsManager(centerX, centerY, MAP2_WIDTH, MAP2_HEIGHT);
    }

    @Override
    public void loadImages() {
        islandImg = ImageHelper.loadImage("res/map2/map2_island.png");

        // Load ảnh cây trồng
        plantLv1Img = ImageHelper.loadImage("res/map2/plant_lv1.png");
        plantLv2Img = ImageHelper.loadImage("res/map2/plant_lv2.png");
        plantLv3Img = ImageHelper.loadImage("res/map2/plant_lv3.png");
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
        swayTimer += 0.04;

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
    public void drawSwayingPlant(Graphics2D g2, BufferedImage plantImg, int x, int y) {
        if (plantImg == null) return;

        double angleInDegrees = Math.sin(swayTimer) * 4.0;
        double pivotX = x + plantImg.getWidth() / 2.0;
        double pivotY = y + plantImg.getHeight();

        AffineTransform oldTransform = g2.getTransform();
        g2.rotate(Math.toRadians(angleInDegrees), pivotX, pivotY);
        g2.drawImage(plantImg, x, y, null);
        g2.setTransform(oldTransform);
    }

    public BufferedImage getPlantLv1Img() { return plantLv1Img; }
    public BufferedImage getPlantLv2Img() { return plantLv2Img; }
    public BufferedImage getPlantLv3Img() { return plantLv3Img; }
}