package ui;

import data.ElementType;
import data.PlayerProgress;
import map.MapGeometry;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

/*
 * =============================================================================
 * LỚP: IslandFogRenderer (Màn sương mù phong ấn che phủ các đảo chưa mở khóa)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Phủ lớp mây mù dày đặc, vòng ma pháp xoay tròn, 12 hạt
 *   rune nhấp nháy và tấm biển "KHU VỰC PHONG ẤN — Mở khóa tại Gacha Banner X"
 *   lên Đảo 2, 3, 4 cho tới khi người chơi mở khóa chúng.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & DRY — tách hiệu ứng che phủ khỏi
 *   PlayState và lấy màu vòng ma pháp đồng bộ trực tiếp từ ElementType.
 * - Thứ tự đọc tiếp theo: Mở ui/AvatarCollectionTab.java và ui/PlayerStatsTab.java.
 * =============================================================================
 */
public class IslandFogRenderer {

    public void drawLockedIslands(Graphics2D g2, PlayerProgress progress) {
        if (progress == null) return;
        for (int isl = 2; isl <= 4; isl++) {
            if (!progress.isIslandUnlocked(isl)) {
                drawLockedIslandFog(g2, isl);
            }
        }
    }

    public void drawLockedIslandFog(Graphics2D g2, int islandId) {
        if (islandId < 2 || islandId > 4) return;

        int centerX = MapGeometry.getIslandCenterX(islandId);
        int centerY = MapGeometry.getIslandCenterY(islandId);
        double sec = System.currentTimeMillis() / 1000.0;

        Color auraColor = ElementType.getPrimaryColorById(islandId, Color.WHITE);
        Color deepMistColor = switch (islandId) {
            case 2 -> new Color(14, 24, 44);
            case 3 -> new Color(24, 15, 42);
            default -> new Color(12, 30, 32);
        };

        Composite oldComp = g2.getComposite();
        Stroke oldStroke = g2.getStroke();
        Paint oldPaint = g2.getPaint();

        int coreRx = 2050;
        int coreRy = 1150;
        AffineTransform oldTx = g2.getTransform();
        g2.translate(centerX, centerY);
        g2.scale(1.0, (double) coreRy / coreRx);

        RadialGradientPaint coreMist = new RadialGradientPaint(
                new Point2D.Float(0, 0),
                coreRx,
                new float[]{ 0.0f, 0.56f, 0.78f, 1.0f },
                new Color[]{
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 255),
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 248),
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 150),
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 0)
                }
        );
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        g2.setPaint(coreMist);
        g2.fillOval(-coreRx, -coreRx, coreRx * 2, coreRx * 2);
        g2.setTransform(oldTx);

        int cloudCount = 42;
        for (int i = 0; i < cloudCount; i++) {
            double ringRatio = (i < 14) ? 0.32 : ((i < 28) ? 0.68 : 0.96);
            double baseAng = (i * 2.39996) + sec * (i % 2 == 0 ? 0.05 : -0.04);
            double driftX = Math.sin(sec * 0.42 + i * 1.1) * 95.0;
            double driftY = Math.cos(sec * 0.35 + i * 0.9) * 55.0;

            double distX = ringRatio * 1360.0;
            double distY = ringRatio * 740.0;
            int cx = (int) (centerX + Math.cos(baseAng) * distX + driftX);
            int cy = (int) (centerY + Math.sin(baseAng) * distY + driftY);

            int cRx = (i < 14) ? 740 : (540 + (i % 5) * 70);
            int cRy = (int) (cRx * 0.62);

            boolean brightWisp = (i % 3 == 0);
            Color cCore = brightWisp
                    ? new Color(
                        Math.min(255, deepMistColor.getRed() + auraColor.getRed() / 3),
                        Math.min(255, deepMistColor.getGreen() + auraColor.getGreen() / 3),
                        Math.min(255, deepMistColor.getBlue() + auraColor.getBlue() / 3),
                        190
                    )
                    : new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 235);

            AffineTransform cloudTx = g2.getTransform();
            g2.translate(cx, cy);
            g2.scale(1.0, (double) cRy / cRx);
            RadialGradientPaint cloudPaint = new RadialGradientPaint(
                    new Point2D.Float(0, 0),
                    cRx,
                    new float[]{ 0.0f, 0.50f, 1.0f },
                    new Color[]{
                        cCore,
                        new Color(cCore.getRed(), cCore.getGreen(), cCore.getBlue(), cCore.getAlpha() / 2),
                        new Color(cCore.getRed(), cCore.getGreen(), cCore.getBlue(), 0)
                    }
            );
            g2.setPaint(cloudPaint);
            g2.fillOval(-cRx, -cRx, cRx * 2, cRx * 2);
            g2.setTransform(cloudTx);
        }

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.72f));
        g2.setColor(auraColor);
        g2.setStroke(new BasicStroke(8f));
        g2.drawOval(centerX - 1160, centerY - 580, 2320, 1160);

        float dashOuter = (float) ((sec * 50.0) % 140.0);
        g2.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{ 70f, 70f }, dashOuter));
        g2.drawOval(centerX - 1040, centerY - 520, 2080, 1040);

        float dashInner = (float) (120.0 - ((sec * 40.0) % 120.0));
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.52f));
        g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{ 40f, 80f }, dashInner));
        g2.drawOval(centerX - 840, centerY - 420, 1680, 840);

        for (int i = 0; i < 12; i++) {
            double ang = (i * Math.PI * 2.0 / 12.0) + sec * 0.18;
            int rx = (int) (centerX + Math.cos(ang) * 1160);
            int ry = (int) (centerY + Math.sin(ang) * 580);
            float pulse = (float) (0.45 + 0.45 * Math.sin(sec * 2.5 + i));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pulse));
            g2.setColor(auraColor);
            g2.fillOval(rx - 22, ry - 22, 44, 44);
            g2.setColor(Color.WHITE);
            g2.fillOval(rx - 9, ry - 9, 18, 18);
        }

        int badgeW = 920;
        int badgeH = 224;
        int bx = centerX - badgeW / 2;
        int by = centerY - badgeH / 2;

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.92f));
        g2.setColor(new Color(12, 16, 28));
        g2.fillRoundRect(bx, by, badgeW, badgeH, 54, 54);

        g2.setStroke(new BasicStroke(12f));
        g2.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 75));
        g2.drawRoundRect(bx - 4, by - 4, badgeW + 8, badgeH + 8, 58, 58);

        g2.setStroke(new BasicStroke(6f));
        g2.setColor(auraColor);
        g2.drawRoundRect(bx, by, badgeW, badgeH, 54, 54);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        g2.setFont(new Font("Arial", Font.BOLD, 56));
        g2.setColor(Color.WHITE);
        String lockTitle = "KHU VỰC PHONG ẤN";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(lockTitle, centerX - fm.stringWidth(lockTitle) / 2, by + 94);

        g2.setFont(new Font("Arial", Font.PLAIN, 44));
        g2.setColor(new Color(255, 228, 130));
        String reqText = "Mở khóa tại Gacha Banner " + (islandId - 1);
        fm = g2.getFontMetrics();
        g2.drawString(reqText, centerX - fm.stringWidth(reqText) / 2, by + 172);

        g2.setPaint(oldPaint);
        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }
}
