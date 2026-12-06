package map;

import state.PlayState;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class TempleArea extends MapArea {
    public static final int ISLAND_ID = 0;
    public static final int SIZE = PlayState.TEMPLE_SIZE; // 8x8 ô[cite: 3]

    public static final int MAP0_WIDTH  = SIZE * PlayState.TILE_W;
    public static final int MAP0_HEIGHT = SIZE * PlayState.TILE_H;

    public static double scaleX = 2; 
    public static double scaleY = 2.5; 
    public static int offsetY = -500; 

    public static double end5ScaleX = 7.5;  // Phóng to chiều ngang của end 5 (gốc là 7.5)
    public static double end5ScaleY = 10;  // Phóng to chiều dọc của end 5 (gốc là 10.0)
    public static int end5OffsetX = 0;       // Dịch ngang trái (-) / phải (+) cho end 5
    public static int end5OffsetY = -2500;   // Dịch dọc lên (-) / xuống (+) cho end 5

    // =========================================================================
    // THÔNG SỐ ĐƯA TOÀN BỘ GỐC CÂY LÊN CAO
    // =========================================================================
    // Kích thước tán cây (rộng để vươn sang các đảo)
    public static int TREE_WIDTH = 4200;

    /**
     * KHOẢNG CÁCH GỐC CÂY CÁCH MẶT ĐẤT (px world):
     * - Giá trị càng lớn thì toàn bộ gốc và rễ cây càng bay lên cao tách khỏi mặt đảo.
     * - Bạn thử các mốc: 600, 1000, 1500 cho đến khi vừa mắt.
     */
    public static int ROOT_HEIGHT_ABOVE_GROUND = 600;

    private BufferedImage islandBgImg;
    private BufferedImage worldTreeImg;
    private BufferedImage[] endingTempleImgs = new BufferedImage[5];
    private boolean isEnding = false;
    private boolean hideWorldTree = false;
    public TempleArea() {
        super(false);
        loadImages();
    }

    @Override
    public void loadImages() {
        islandBgImg = ImageHelper.loadImage("res/map0/temple_island.png");
        if (islandBgImg == null) islandBgImg = ImageHelper.loadImage("res/temple/temple_island.png");
        for (int i = 0; i < 5; i++) {
            endingTempleImgs[i] = ImageHelper.loadImage("res/map0/temple_end" + (i + 1) + ".png");
        }
        worldTreeImg = ImageHelper.loadImage("res/map0/world_tree.png");
        if (worldTreeImg == null) worldTreeImg = ImageHelper.loadImage("res/temple/world_tree.png");
    }

    @Override
    public void drawTiles(Graphics2D g2) {
        this.hideWorldTree = false;
        int centerX = ImageHelper.getIslandCenterX(ISLAND_ID);
        int centerY = ImageHelper.getIslandCenterY(ISLAND_ID);

        if (islandBgImg != null) {
            int drawW = (int) (MAP0_WIDTH * scaleX);
            int drawH = (int) (MAP0_HEIGHT * scaleY);
            int drawX = centerX - (drawW / 2);
            int drawY = centerY - (drawH / 2) + offsetY;

            g2.drawImage(islandBgImg, drawX, drawY, drawW, drawH, null);
        } else {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    ImageHelper.drawIslandTile(g2, null, ISLAND_ID, r, c, new Color(45, 25, 65));
                }
            }
        }
    }
    /**
     * Vẽ hiệu ứng chuyển mờ dần (cross-fade) qua 5 ảnh ngôi đền đồng bộ với Ending
     */
    public void drawSteppedTemple(Graphics2D g2, int stepIndex, long stepChangedAt) {
        this.hideWorldTree = (stepIndex >= 0); // Bắt đầu từ end1 trở đi thì ẩn cây thế giới cũ

        int centerX = ImageHelper.getIslandCenterX(ISLAND_ID);
        int centerY = ImageHelper.getIslandCenterY(ISLAND_ID);

        if (stepIndex < 0) {
            drawTempleLayer(g2, islandBgImg, -1, centerX, centerY, 1.0f);
            return;
        }

        int curIdx = Math.min(stepIndex, endingTempleImgs.length - 1);
        int prevIdx = curIdx - 1;

        long elapsed = System.currentTimeMillis() - stepChangedAt;
        double fadeDurationMs = 1500.0; // Thời gian mờ dần sang ảnh mới mỗi lần click (1.5 giây)
        float alpha = (float) Math.min(1.0, elapsed / fadeDurationMs);

        java.awt.Composite oldComp = g2.getComposite();

        // Vẽ lớp ảnh trước đó làm nền lót trong lúc ảnh mới đang hiện mờ dần
        if (alpha < 1.0f) {
            if (prevIdx < 0) {
                drawTempleLayer(g2, islandBgImg, -1, centerX, centerY, 1.0f);
            } else {
                drawTempleLayer(g2, endingTempleImgs[prevIdx], prevIdx, centerX, centerY, 1.0f);
            }
        }

        // Vẽ ảnh đền của bước hiện tại đè lên với độ mờ alpha
        drawTempleLayer(g2, endingTempleImgs[curIdx], curIdx, centerX, centerY, alpha);

        g2.setComposite(oldComp);
    }

    private void drawTempleLayer(Graphics2D g2, BufferedImage img, int imgIndex, int centerX, int centerY, float alpha) {
        if (img == null || alpha <= 0.01f) return;

        boolean isEnd5 = (imgIndex == 4);
        double sx = isEnd5 ? end5ScaleX : scaleX;
        double sy = isEnd5 ? end5ScaleY : scaleY;
        int ox = isEnd5 ? end5OffsetX : 0;
        int oy = isEnd5 ? end5OffsetY : offsetY;

        int drawW = (int) (MAP0_WIDTH * sx);
        int drawH = (int) (MAP0_HEIGHT * sy);
        int drawX = centerX - (drawW / 2) + ox;
        int drawY = centerY - (drawH / 2) + oy;

        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
        g2.drawImage(img, drawX, drawY, drawW, drawH, null);
    }
    @Override
    public void drawObjects(Graphics2D g2) {
        if (worldTreeImg == null) return;

        int centerX = ImageHelper.getIslandCenterX(ISLAND_ID);
        int centerY = ImageHelper.getIslandCenterY(ISLAND_ID);

        int treeW = TREE_WIDTH;
        int treeH = (int) Math.round(worldTreeImg.getHeight() * ((double) treeW / worldTreeImg.getWidth()));

        // Căn giữa trục X theo tâm đảo
        int treeX = centerX - (treeW / 2);

        // =====================================================================
        // ĐƯA CẢ GỐC CÂY LÊN CAO:
        // Đáy của ảnh (gốc rễ cây) nằm tại: (centerY + offsetY) - ROOT_HEIGHT_ABOVE_GROUND
        // Do đó toạ độ đỉnh trên treeY = Đáy - treeH
        // =====================================================================
        int rootBaseY = (centerY + offsetY) - ROOT_HEIGHT_ABOVE_GROUND;
        int treeY = rootBaseY - treeH;

        g2.drawImage(worldTreeImg, treeX, treeY, treeW, treeH, null);
    }

    @Override
    public boolean isPlantable(int r, int c) {
        return false;
    }
}