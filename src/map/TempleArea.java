package map;

import core.AssetPaths;
import state.PlayState;
import util.ImageLoader;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/*
 * =============================================================================
 * LỚP: TempleArea (Đảo 0 — Đền Thờ Trung Tâm & Hiệu ứng Hồi Sinh 5 Bước Ending)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là trung tâm của cả thế giới Lumina, nơi Cây Thần đang
 *   ngủ yên. Khi người chơi nhận được Sách Thánh và kích hoạt Ending, lớp này sẽ
 *   tạo hiệu ứng chuyển mờ dần (cross-fade) qua 5 trạng thái hồi sinh rực rỡ.
 * - Điểm sáng OOP: Kế thừa MapArea và ghi đè isPlantable() trả về false (cấm
 *   trồng cây tại khu vực đền thờ), đồng thời bổ sung hàm chuyên biệt drawSteppedTemple().
 * - Thứ tự đọc tiếp theo: Mở map/FireArea.java để xem hòn đảo nguyên tố đầu tiên.
 * =============================================================================
 */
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

    // === BẢNG MÀU VÀNG KIM CHO HIỆU ỨNG CÂY THẦN HỒI SINH ===
    private static final Color GOLD_WHITE   = new Color(255, 253, 232);
    private static final Color GOLD_BRIGHT  = new Color(255, 232, 128);
    private static final Color GOLD_PURE    = new Color(255, 206, 68);
    private static final Color GOLD_DEEP    = new Color(242, 162, 32);
    private static final Color GOLD_AMBER   = new Color(218, 126, 18);

    private static final int GOLDEN_LEAF_COUNT = 75;
    private static final int GOLDEN_MOTE_COUNT = 90;
    private static final int CANOPY_GLINT_COUNT = 45;
    private static final int WEEPING_DROP_COUNT = 24;

    private BufferedImage islandBgImg;
    private BufferedImage worldTreeImg;
    private final BufferedImage[] endingTempleImgs = new BufferedImage[5];

    // Hệ thống hạt vàng kim cố định (khởi tạo 1 lần, không cấp phát rác mỗi frame)
    private final GoldenLeaf[] goldenLeaves = new GoldenLeaf[GOLDEN_LEAF_COUNT];
    private final GoldenMote[] goldenMotes = new GoldenMote[GOLDEN_MOTE_COUNT];
    private final CanopyGlint[] canopyGlints = new CanopyGlint[CANOPY_GLINT_COUNT];
    private final WeepingLightDrop[] weepingDrops = new WeepingLightDrop[WEEPING_DROP_COUNT];
    private long lastVfxUpdateMs = 0L;

    public TempleArea() {
        super(ISLAND_ID, false);
        loadImages();
        initGoldenTreeEffects();
    }

    private void initGoldenTreeEffects() {
        Random rng = new Random(202605L);
        Color[] leafPalette = { GOLD_WHITE, GOLD_BRIGHT, GOLD_PURE, GOLD_DEEP, GOLD_AMBER };

        for (int i = 0; i < GOLDEN_LEAF_COUNT; i++) {
            GoldenLeaf lf = new GoldenLeaf();
            lf.u = 0.08 + rng.nextDouble() * 0.84;
            lf.v = 0.14 + rng.nextDouble() * 0.64;
            lf.fallSpeed = 0.022 + rng.nextDouble() * 0.032;
            lf.swayAmp = 0.012 + rng.nextDouble() * 0.024;
            lf.swayFreq = 1.1 + rng.nextDouble() * 1.6;
            lf.phase = rng.nextDouble() * Math.PI * 2.0;
            lf.rotSpeed = (rng.nextBoolean() ? 1 : -1) * (0.9 + rng.nextDouble() * 1.8);
            lf.size = 34 + rng.nextInt(38);
            lf.color = leafPalette[rng.nextInt(leafPalette.length)];
            goldenLeaves[i] = lf;
        }

        for (int i = 0; i < GOLDEN_MOTE_COUNT; i++) {
            GoldenMote m = new GoldenMote();
            m.u = 0.10 + rng.nextDouble() * 0.80;
            m.v = 0.10 + rng.nextDouble() * 0.72;
            m.riseSpeed = 0.018 + rng.nextDouble() * 0.034;
            m.driftAmp = 0.008 + rng.nextDouble() * 0.018;
            m.phase = rng.nextDouble() * Math.PI * 2.0;
            m.radius = 18 + rng.nextInt(34);
            m.bright = (i % 3 == 0);
            goldenMotes[i] = m;
        }

        for (int i = 0; i < CANOPY_GLINT_COUNT; i++) {
            CanopyGlint g = new CanopyGlint();
            // Phân bố hình vòm theo tán lá vàng của temple_end5.png
            double t = rng.nextDouble() * Math.PI;
            double spread = Math.sqrt(rng.nextDouble());
            g.u = 0.50 + Math.cos(t) * 0.40 * spread;
            g.v = 0.34 - Math.sin(t) * 0.24 * spread + (rng.nextDouble() - 0.5) * 0.07;
            g.size = 62 + rng.nextInt(82);
            g.speed = 1.6 + rng.nextDouble() * 2.4;
            g.phase = rng.nextDouble() * Math.PI * 2.0;
            canopyGlints[i] = g;
        }

        for (int i = 0; i < WEEPING_DROP_COUNT; i++) {
            WeepingLightDrop d = new WeepingLightDrop();
            boolean leftSide = (i % 2 == 0);
            d.u = leftSide
                    ? (0.10 + rng.nextDouble() * 0.28)
                    : (0.62 + rng.nextDouble() * 0.28);
            d.startV = 0.24 + rng.nextDouble() * 0.14;
            d.endV = 0.52 + rng.nextDouble() * 0.24;
            d.progress = rng.nextDouble();
            d.speed = 0.14 + rng.nextDouble() * 0.18;
            d.tailLen = 130 + rng.nextInt(150);
            weepingDrops[i] = d;
        }
    }

    @Override
    public void loadImages() {
        islandBgImg = ImageLoader.loadImage(AssetPaths.TEMPLE_ISLAND);
        for (int i = 0; i < 5; i++) {
            endingTempleImgs[i] = ImageLoader.loadImage(AssetPaths.templeEnd(i + 1));
        }
        worldTreeImg = ImageLoader.loadImage(AssetPaths.TEMPLE_WORLD_TREE);
    }

    // === VẼ NỀN ĐỀN THỜ & HIỆU ỨNG CROSS-FADE 5 GIAI ĐOẠN ENDING ===

    @Override
    public void drawTiles(Graphics2D g2) {
        int centerX = MapGeometry.getIslandCenterX(ISLAND_ID);
        int centerY = MapGeometry.getIslandCenterY(ISLAND_ID);

        if (islandBgImg != null) {
            int drawW = (int) (MAP0_WIDTH * scaleX);
            int drawH = (int) (MAP0_HEIGHT * scaleY);
            int drawX = centerX - (drawW / 2);
            int drawY = centerY - (drawH / 2) + offsetY;

            g2.drawImage(islandBgImg, drawX, drawY, drawW, drawH, null);
        } else {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    MapGeometry.drawIslandTile(g2, null, ISLAND_ID, r, c, new Color(45, 25, 65));
                }
            }
        }
    }
    /**
     * Vẽ hiệu ứng chuyển mờ dần (cross-fade) qua 5 ảnh ngôi đền đồng bộ với Ending
     */
    public void drawSteppedTemple(Graphics2D g2, int stepIndex, long stepChangedAt) {
        int centerX = MapGeometry.getIslandCenterX(ISLAND_ID);
        int centerY = MapGeometry.getIslandCenterY(ISLAND_ID);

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

        // Tầng hiệu ứng vàng kim PHÍA SAU Cây Thần (Hào quang Thái Dương, Tia nắng Thánh Quang, Cột ánh sáng)
        if (isEnd5) {
            updateGoldenTreeEffects();
            drawGoldenBackdropAura(g2, drawX, drawY, drawW, drawH, alpha);
        }

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.drawImage(img, drawX, drawY, drawW, drawH, null);

        // Tầng hiệu ứng vàng kim PHÍA TRƯỚC Cây Thần (Trái tim ấn ký, Vòng cổ ngữ, Lá vàng, Đom đóm, Dải lụa, Sao tán cây)
        if (isEnd5) {
            drawGoldenForegroundEffects(g2, drawX, drawY, drawW, drawH, alpha);
        }
    }

    // === HỆ THỐNG HIỆU ỨNG VÀNG KIM CÂY THẦN HỒI SINH (10 LỚP ÁNH SÁNG) ===

    private void updateGoldenTreeEffects() {
        long now = System.currentTimeMillis();
        if (lastVfxUpdateMs == 0L) {
            lastVfxUpdateMs = now;
            return;
        }
        double dt = Math.min(0.05, (now - lastVfxUpdateMs) / 1000.0);
        lastVfxUpdateMs = now;
        if (dt <= 0.0) return;

        for (GoldenLeaf lf : goldenLeaves) {
            lf.v += lf.fallSpeed * dt;
            if (lf.v > 0.84) {
                lf.v = 0.12 + (lf.phase % 0.14);
            }
        }
        for (GoldenMote m : goldenMotes) {
            m.v -= m.riseSpeed * dt;
            if (m.v < 0.04) {
                m.v = 0.72 + (m.phase % 0.12);
            }
        }
        for (WeepingLightDrop d : weepingDrops) {
            d.progress += d.speed * dt;
            if (d.progress >= 1.0) {
                d.progress -= 1.0;
            }
        }
    }

    private void drawGoldenBackdropAura(Graphics2D g2, int drawX, int drawY, int drawW, int drawH, float masterAlpha) {
        if (masterAlpha <= 0.02f) return;

        double sec = System.currentTimeMillis() / 1000.0;
        int coreX = drawX + (int) (drawW * 0.504);
        int coreY = drawY + (int) (drawH * 0.445);
        int canopyY = drawY + (int) (drawH * 0.30);

        Composite oldComp = g2.getComposite();
        Paint oldPaint = g2.getPaint();
        Stroke oldStroke = g2.getStroke();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Cột ánh sáng Hoàng Kim xuyên trời vươn qua tim Cây Thần
        double pillarPulse = 0.88 + 0.12 * Math.sin(sec * 1.9);
        int[] pillarWidths = { 2900, 1750, 820 };
        float[] pillarAlphas = { 0.13f, 0.20f, 0.28f };
        Color[] pillarCols = { GOLD_DEEP, GOLD_PURE, GOLD_WHITE };
        int pillarTop = drawY - 1200;
        int pillarHeight = (int) (drawH * 0.86) + 1200;
        for (int i = 0; i < pillarWidths.length; i++) {
            int pw = (int) (pillarWidths[i] * pillarPulse);
            g2.setComposite(alphaComp(pillarAlphas[i] * masterAlpha));
            g2.setColor(pillarCols[i]);
            g2.fillRoundRect(coreX - pw / 2, pillarTop, pw, pillarHeight, pw / 2, pw / 2);
        }

        // 2. Hào quang Thái Dương Vàng Kim khổng lồ ôm trọn vòm tán cây
        float haloR = (float) (5400 + Math.sin(sec * 1.4) * 320);
        g2.setComposite(alphaComp(0.75f * masterAlpha));
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Float(coreX, canopyY),
                haloR,
                new float[]{ 0.0f, 0.32f, 0.65f, 1.0f },
                new Color[]{
                    new Color(255, 250, 210, 175),
                    new Color(255, 215, 85, 115),
                    new Color(240, 155, 28, 45),
                    new Color(240, 155, 28, 0)
                }
        ));
        g2.fillOval((int) (coreX - haloR), (int) (canopyY - haloR * 0.72), (int) (haloR * 2), (int) (haloR * 1.44));

        // 3. 20 tia nắng Thánh Quang vàng kim xoay ngược chiều nhau từ tim Cây Thần
        drawSunRays(g2, coreX, coreY, 12, sec * 0.11, 5600, 0.115, GOLD_PURE, 0.22f * masterAlpha);
        drawSunRays(g2, coreX, coreY, 8, -sec * 0.16 + 0.4, 4300, 0.085, GOLD_WHITE, 0.24f * masterAlpha);

        g2.setStroke(oldStroke);
        g2.setPaint(oldPaint);
        g2.setComposite(oldComp);
    }

    private void drawSunRays(
            Graphics2D g2, int cx, int cy, int rayCount, double angleOffset,
            double radius, double halfSpreadRad, Color color, float alpha
    ) {
        if (alpha <= 0.01f) return;
        g2.setComposite(alphaComp(alpha));
        g2.setColor(color);
        for (int i = 0; i < rayCount; i++) {
            double a = angleOffset + i * (Math.PI * 2.0 / rayCount);
            int[] rx = {
                cx,
                (int) (cx + Math.cos(a - halfSpreadRad) * radius),
                (int) (cx + Math.cos(a + halfSpreadRad) * radius)
            };
            int[] ry = {
                cy,
                (int) (cy + Math.sin(a - halfSpreadRad) * radius * 0.78),
                (int) (cy + Math.sin(a + halfSpreadRad) * radius * 0.78)
            };
            g2.fillPolygon(rx, ry, 3);
        }
    }

    private void drawGoldenForegroundEffects(Graphics2D g2, int drawX, int drawY, int drawW, int drawH, float masterAlpha) {
        if (masterAlpha <= 0.02f) return;

        double sec = System.currentTimeMillis() / 1000.0;
        int coreX = drawX + (int) (drawW * 0.504);
        int coreY = drawY + (int) (drawH * 0.452);
        int altarX = drawX + (int) (drawW * 0.500);
        int altarY = drawY + (int) (drawH * 0.658);

        Composite oldComp = g2.getComposite();
        Paint oldPaint = g2.getPaint();
        Stroke oldStroke = g2.getStroke();
        AffineTransform oldTx = g2.getTransform();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 4. Vòng tròn Ma Pháp Hoàng Kim xoay dưới bệ Đền Thờ (gốc rễ)
        drawGoldenAltarRings(g2, altarX, altarY, sec, masterAlpha);

        // 5. Trái tim Vàng Kim trên thân cây: Quầng sáng nhịp thở + 2 vòng cổ ngữ + Ngôi sao + Sóng xung kích
        drawSacredHeartEffects(g2, coreX, coreY, sec, masterAlpha);

        // 6. 3 dải lụa linh khí vàng kim bay lượn 3D quanh thân & tán Cây Thần
        drawOrbitingGoldenRibbons(g2, coreX, coreY - 260, sec, masterAlpha);

        // 7. 24 giọt ánh sáng vàng rủ xuống dọc theo các nhánh lá liễu
        drawWeepingLightStrands(g2, drawX, drawY, drawW, drawH, sec, masterAlpha);

        // 8. 45 ngôi sao 4 cánh lấp lánh rải khắp vòm tán lá vàng kim
        for (CanopyGlint glint : canopyGlints) {
            double twinkle = 0.5 + 0.5 * Math.sin(sec * glint.speed + glint.phase);
            double sharp = twinkle * twinkle * twinkle;
            if (sharp < 0.08) continue;

            int gx = drawX + (int) (drawW * glint.u);
            int gy = drawY + (int) (drawH * glint.v);
            int sz = (int) (glint.size * (0.45 + 0.75 * sharp));
            drawFourPointStar(g2, gx, gy, sz, GOLD_WHITE, GOLD_PURE, (float) (sharp * 0.92f * masterAlpha));
        }

        // 9. 90 hạt đom đóm & bụi sao vàng kim trôi bồng bềnh lên trời
        for (GoldenMote m : goldenMotes) {
            double mx = drawX + drawW * (m.u + Math.sin(sec * 1.4 + m.phase) * m.driftAmp);
            double my = drawY + drawH * m.v;
            float twinkle = (float) (0.35 + 0.65 * (0.5 + 0.5 * Math.sin(sec * 3.8 + m.phase)));
            float a = twinkle * masterAlpha;
            int r = m.radius;

            g2.setComposite(alphaComp(0.42f * a));
            g2.setColor(m.bright ? GOLD_BRIGHT : GOLD_PURE);
            g2.fillOval((int) mx - r, (int) my - r, r * 2, r * 2);

            int innerR = Math.max(5, r / 3);
            g2.setComposite(alphaComp(0.95f * a));
            g2.setColor(GOLD_WHITE);
            g2.fillOval((int) mx - innerR, (int) my - innerR, innerR * 2, innerR * 2);
        }

        // 10. 75 chiếc lá vàng kim rơi chao đảo lả tả từ tán cây
        for (GoldenLeaf lf : goldenLeaves) {
            double sway = Math.sin(sec * lf.swayFreq + lf.phase) * lf.swayAmp;
            double lx = drawX + drawW * (lf.u + sway);
            double ly = drawY + drawH * lf.v;

            float edgeFade = 1.0f;
            if (lf.v < 0.18) edgeFade = (float) Math.max(0.0, (lf.v - 0.12) / 0.06);
            else if (lf.v > 0.74) edgeFade = (float) Math.max(0.0, (0.84 - lf.v) / 0.10);
            float a = edgeFade * 0.90f * masterAlpha;
            if (a <= 0.02f) continue;

            AffineTransform tx = g2.getTransform();
            g2.translate(lx, ly);
            g2.rotate(sec * lf.rotSpeed + lf.phase);

            int lw = lf.size;
            int lh = Math.max(14, (int) (lf.size * 0.48));
            // Quầng phản sáng nhẹ quanh lá vàng
            g2.setComposite(alphaComp(a * 0.35f));
            g2.setColor(GOLD_BRIGHT);
            g2.fillOval(-lw / 2 - 8, -lh / 2 - 6, lw + 16, lh + 12);

            // Hình chiếc lá nhọn 2 đầu
            Path2D.Double leafShape = new Path2D.Double();
            leafShape.moveTo(-lw / 2.0, 0);
            leafShape.quadTo(0, -lh * 0.85, lw / 2.0, 0);
            leafShape.quadTo(0, lh * 0.85, -lw / 2.0, 0);
            leafShape.closePath();

            g2.setComposite(alphaComp(a));
            g2.setColor(lf.color);
            g2.fill(leafShape);

            // Gân lá ánh sáng trắng vàng ở giữa
            g2.setColor(GOLD_WHITE);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawLine(-lw / 3, 0, lw / 3, 0);

            g2.setTransform(tx);
        }

        g2.setTransform(oldTx);
        g2.setStroke(oldStroke);
        g2.setPaint(oldPaint);
        g2.setComposite(oldComp);
    }

    private void drawSacredHeartEffects(Graphics2D g2, int coreX, int coreY, double sec, float masterAlpha) {
        // Quầng sáng đập nhịp ngay tại tim Cây Thần
        double beat = 0.5 + 0.5 * Math.sin(sec * 2.8);
        float glowR = (float) (880 + beat * 190);
        g2.setComposite(alphaComp((float) ((0.65 + 0.25 * beat) * masterAlpha)));
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Float(coreX, coreY),
                glowR,
                new float[]{ 0.0f, 0.30f, 0.65f, 1.0f },
                new Color[]{
                    new Color(255, 255, 240, 235),
                    new Color(255, 224, 102, 165),
                    new Color(245, 166, 35, 60),
                    new Color(245, 166, 35, 0)
                }
        ));
        g2.fillOval((int) (coreX - glowR), (int) (coreY - glowR), (int) (glowR * 2), (int) (glowR * 2));

        // 2 vòng cổ ngữ vàng kim xoay ngược chiều quanh tim cây
        int innerR = 420;
        int outerR = 610;
        g2.setComposite(alphaComp(0.75f * masterAlpha));
        g2.setColor(GOLD_BRIGHT);
        g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                new float[]{ 52f, 28f }, wrapDashPhase(sec * 95.0, 80f)));
        g2.drawOval(coreX - innerR, coreY - innerR, innerR * 2, innerR * 2);

        g2.setComposite(alphaComp(0.55f * masterAlpha));
        g2.setColor(GOLD_PURE);
        g2.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                new float[]{ 75f, 45f }, wrapDashPhase(-sec * 70.0, 120f)));
        g2.drawOval(coreX - outerR, coreY - outerR, outerR * 2, outerR * 2);

        // 8 hạt ngọc ánh sáng xoay trên vòng ngoài
        for (int i = 0; i < 8; i++) {
            double ang = sec * 0.55 + i * (Math.PI * 2.0 / 8.0);
            int rx = (int) (coreX + Math.cos(ang) * outerR);
            int ry = (int) (coreY + Math.sin(ang) * outerR);
            drawFourPointStar(g2, rx, ry, 72, GOLD_WHITE, GOLD_PURE, 0.85f * masterAlpha);
        }

        // Ngôi sao 4 cánh chói sáng ngay chính giữa tim cây
        int starSize = (int) (460 + beat * 110);
        drawFourPointStar(g2, coreX, coreY, starSize, GOLD_WHITE, GOLD_BRIGHT, 0.92f * masterAlpha);

        // 3 đợt sóng xung kích vàng kim lan tỏa liên tục từ tim ra khắp tán cây
        for (int w = 0; w < 3; w++) {
            double prog = (sec * 0.34 + w / 3.0) % 1.0;
            int wr = (int) (260 + prog * 3600);
            float wa = (float) ((1.0 - prog) * (1.0 - prog) * 0.62 * masterAlpha);
            if (wa <= 0.01f) continue;

            g2.setComposite(alphaComp(wa));
            g2.setColor(w % 2 == 0 ? GOLD_BRIGHT : GOLD_PURE);
            g2.setStroke(new BasicStroke((float) (18.0 * (1.0 - prog * 0.65))));
            g2.drawOval(coreX - wr, coreY - (int) (wr * 0.72), wr * 2, (int) (wr * 1.44));
        }
    }

    private void drawGoldenAltarRings(Graphics2D g2, int altarX, int altarY, double sec, float masterAlpha) {
        int rx1 = 1050, ry1 = 440;
        int rx2 = 1480, ry2 = 620;

        // Quầng sáng vàng ấm tỏa quanh bệ đền
        g2.setComposite(alphaComp(0.45f * masterAlpha));
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Float(altarX, altarY),
                rx2,
                new float[]{ 0.0f, 0.55f, 1.0f },
                new Color[]{
                    new Color(255, 240, 165, 140),
                    new Color(255, 198, 60, 65),
                    new Color(255, 198, 60, 0)
                }
        ));
        g2.fillOval(altarX - rx2, altarY - ry2, rx2 * 2, ry2 * 2);

        // 2 vòng ma pháp phối cảnh 2.5D xoay quanh bệ đền
        g2.setComposite(alphaComp(0.62f * masterAlpha));
        g2.setColor(GOLD_BRIGHT);
        g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                new float[]{ 64f, 36f }, wrapDashPhase(sec * 85.0, 100f)));
        g2.drawOval(altarX - rx1, altarY - ry1, rx1 * 2, ry1 * 2);

        g2.setComposite(alphaComp(0.45f * masterAlpha));
        g2.setColor(GOLD_PURE);
        g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                new float[]{ 95f, 55f }, wrapDashPhase(-sec * 65.0, 150f)));
        g2.drawOval(altarX - rx2, altarY - ry2, rx2 * 2, ry2 * 2);

        // 12 điểm sáng vàng xoay quanh vòng bệ đền
        for (int i = 0; i < 12; i++) {
            double ang = -sec * 0.45 + i * (Math.PI * 2.0 / 12.0);
            int px = (int) (altarX + Math.cos(ang) * rx2);
            int py = (int) (altarY + Math.sin(ang) * ry2);
            int r = (i % 2 == 0) ? 26 : 16;
            g2.setComposite(alphaComp(0.85f * masterAlpha));
            g2.setColor(i % 2 == 0 ? GOLD_WHITE : GOLD_PURE);
            g2.fillOval(px - r, py - r, r * 2, r * 2);
        }
    }

    private void drawOrbitingGoldenRibbons(Graphics2D g2, int cx, int cy, double sec, float masterAlpha) {
        double[][] orbits = {
            { 2550, 920,  0.65,  0.0,  -0.14 },
            { 3450, 1180, -0.48, 2.1,   0.16 },
            { 1850, 680,  0.92,  4.2,   0.05 }
        };

        for (int idx = 0; idx < orbits.length; idx++) {
            double rx = orbits[idx][0];
            double ry = orbits[idx][1];
            double speed = orbits[idx][2];
            double phase = orbits[idx][3];
            double tilt = orbits[idx][4];
            double cosT = Math.cos(tilt);
            double sinT = Math.sin(tilt);

            int trailSteps = 18;
            for (int k = 0; k < trailSteps; k++) {
                double t = k / (double) trailSteps;
                double ang = sec * speed + phase - k * 0.085;
                double lx = Math.cos(ang) * rx;
                double ly = Math.sin(ang) * ry;
                int px = (int) (cx + lx * cosT - ly * sinT);
                int py = (int) (cy + lx * sinT + ly * cosT);

                float fade = (float) ((1.0 - t) * (1.0 - t));
                int glowSize = (int) (24 + 54 * (1.0 - t));
                g2.setComposite(alphaComp(fade * 0.55f * masterAlpha));
                g2.setColor(idx == 0 ? GOLD_BRIGHT : GOLD_PURE);
                g2.fillOval(px - glowSize / 2, py - glowSize / 2, glowSize, glowSize);

                int coreSize = Math.max(8, glowSize / 2);
                g2.setComposite(alphaComp(fade * 0.92f * masterAlpha));
                g2.setColor(GOLD_WHITE);
                g2.fillOval(px - coreSize / 2, py - coreSize / 2, coreSize, coreSize);
            }
        }
    }

    private void drawWeepingLightStrands(
            Graphics2D g2, int drawX, int drawY, int drawW, int drawH, double sec, float masterAlpha
    ) {
        for (int i = 0; i < weepingDrops.length; i++) {
            WeepingLightDrop d = weepingDrops[i];
            double p = d.progress;
            double v = d.startV + (d.endV - d.startV) * p;
            int x = drawX + (int) (drawW * d.u + Math.sin(sec * 1.8 + i) * 32);
            int y = drawY + (int) (drawH * v);

            float fade = (float) Math.sin(p * Math.PI);
            if (fade <= 0.05f) continue;

            g2.setComposite(alphaComp(fade * 0.52f * masterAlpha));
            g2.setColor(GOLD_PURE);
            g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x, y - d.tailLen, x, y);

            g2.setComposite(alphaComp(fade * 0.92f * masterAlpha));
            g2.setColor(GOLD_WHITE);
            g2.fillOval(x - 14, y - 14, 28, 28);
        }
    }

    private void drawFourPointStar(
            Graphics2D g2, int cx, int cy, int size, Color coreColor, Color outerColor, float alpha
    ) {
        if (alpha <= 0.01f || size <= 2) return;
        double outer = size / 2.0;
        double inner = outer * 0.22;

        Path2D.Double star = new Path2D.Double();
        star.moveTo(cx, cy - outer);
        star.quadTo(cx + inner, cy - inner, cx + outer, cy);
        star.quadTo(cx + inner, cy + inner, cx, cy + outer);
        star.quadTo(cx - inner, cy + inner, cx - outer, cy);
        star.quadTo(cx - inner, cy - inner, cx, cy - outer);
        star.closePath();

        g2.setComposite(alphaComp(alpha * 0.55f));
        g2.setColor(outerColor);
        g2.fill(star);

        double smallOuter = outer * 0.58;
        double smallInner = smallOuter * 0.24;
        Path2D.Double core = new Path2D.Double();
        core.moveTo(cx, cy - smallOuter);
        core.quadTo(cx + smallInner, cy - smallInner, cx + smallOuter, cy);
        core.quadTo(cx + smallInner, cy + smallInner, cx, cy + smallOuter);
        core.quadTo(cx - smallInner, cy + smallInner, cx - smallOuter, cy);
        core.quadTo(cx - smallInner, cy - smallInner, cx, cy - smallOuter);
        core.closePath();

        g2.setComposite(alphaComp(alpha));
        g2.setColor(coreColor);
        g2.fill(core);
    }

    private static float wrapDashPhase(double value, float period) {
        double mod = value % period;
        if (mod < 0) mod += period;
        return (float) mod;
    }

    private static AlphaComposite alphaComp(float alpha) {
        float clamped = Math.max(0.0f, Math.min(1.0f, alpha));
        return AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamped);
    }
    @Override
    public void drawObjects(Graphics2D g2) {
        if (worldTreeImg == null) return;

        int centerX = MapGeometry.getIslandCenterX(ISLAND_ID);
        int centerY = MapGeometry.getIslandCenterY(ISLAND_ID);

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

    public void drawLabel(Graphics2D g2, boolean revived) {
        String text = revived
                ? "ĐỀN THỜ TRUNG TÂM [ĐÃ HỒI SINH]"
                : "ĐỀN THỜ TRUNG TÂM [NIÊM PHONG]";
        int x = PlayState.TEMPLE_CENTER_X;
        int y = PlayState.TEMPLE_CENTER_Y + 520;
        g2.setFont(new Font("Arial", Font.BOLD, 28));
        g2.setColor(Color.BLACK);
        g2.drawString(text, x - 180 + 2, y + 2);
        g2.setColor(new Color(255, 215, 0));
        g2.drawString(text, x - 180, y);
    }

    @Override
    public boolean isPlantable(int r, int c) {
        return false;
    }

    // === LỚP NỘI BỘ HẠT HIỆU ỨNG VÀNG KIM ===

    private static class GoldenLeaf {
        double u, v, fallSpeed, swayAmp, swayFreq, phase, rotSpeed;
        int size;
        Color color;
    }

    private static class GoldenMote {
        double u, v, riseSpeed, driftAmp, phase;
        int radius;
        boolean bright;
    }

    private static class CanopyGlint {
        double u, v, speed, phase;
        int size;
    }

    private static class WeepingLightDrop {
        double u, startV, endV, progress, speed;
        int tailLen;
    }
}