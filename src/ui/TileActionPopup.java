package ui;

import audio.SoundManager;
import core.AssetPaths;
import core.GamePanel;
import data.PlayerProgress;
import entity.Plant;
import map.MapGeometry;
import util.ImageLoader;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: TileActionPopup (Menu nút nổi Trồng / Nâng cấp / Đào ngay trên ô đất)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Khi người chơi bấm vào một ô đất hợp lệ, lớp này tính vị trí
 *   màn hình của ô đó (worldToScreen) rồi bật nút TRỒNG (nếu ô trống) hoặc cặp nút
 *   NÂNG CẤP + ĐÀO (nếu đã có cây), đồng thời thực thi trừ hạt/năng lượng khi bấm.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) — tách toàn bộ logic tương tác trên ô đất
 *   ra khỏi PlayState và giao tiếp sạch qua đối tượng dữ liệu PlayerProgress.
 * - Thứ tự đọc tiếp theo: Mở ui/LuminaFeaturesUI.java để xem hệ thống Fever x2,
 *   Tinh Hoa Rơi, nền vũ trụ và thanh dịch chuyển nhanh 5 đảo.
 * =============================================================================
 */
public class TileActionPopup {

    private static final int TILE_POPUP_BTN_SIZE = 100;

    private final BufferedImage iconPlantImg;
    private final BufferedImage iconUpgradeImg;
    private final BufferedImage iconDigImg;

    private final Rectangle plantBounds = new Rectangle();
    private final Rectangle upgradeBounds = new Rectangle();
    private final Rectangle digBounds = new Rectangle();

    public TileActionPopup() {
        this.iconPlantImg = ImageLoader.getOrLoadImage(AssetPaths.HUD_BTN_PLANT);
        this.iconUpgradeImg = ImageLoader.getOrLoadImage(AssetPaths.HUD_BTN_UPGRADE);
        this.iconDigImg = ImageLoader.getOrLoadImage(AssetPaths.HUD_BTN_DIG);
    }

    public void clearBounds() {
        plantBounds.setBounds(0, 0, 0, 0);
        upgradeBounds.setBounds(0, 0, 0, 0);
        digBounds.setBounds(0, 0, 0, 0);
    }

    // === XỬ LÝ HÀNH ĐỘNG TRỒNG / NÂNG CẤP / ĐÀO CÂY ===

    public boolean handleClick(
            int x,
            int y,
            PlayerProgress progress,
            int selectedIsland,
            int selectedRow,
            int selectedCol,
            boolean tilePlantable,
            LuminaFeaturesUI featuresUI
    ) {
        if (progress == null || selectedIsland < 1 || selectedIsland > 4 || selectedRow < 0 || selectedCol < 0) {
            return false;
        }
        Plant currentPlant = progress.getPlant(selectedIsland, selectedRow, selectedCol);

        if (currentPlant == null && plantBounds.contains(x, y)) {
            if (tilePlantable && progress.consumeSeeds(selectedIsland, 1)) {
                progress.setPlant(selectedIsland, selectedRow, selectedCol, new Plant(selectedRow, selectedCol, selectedIsland));
                progress.getStats().incrementPlantsPlanted();
                SoundManager.playPlantSeed();
                if (featuresUI != null) {
                    featuresUI.addFeverCharge(1);
                    featuresUI.checkIslandMilestone(selectedIsland, progress.getIslandPlantCount(selectedIsland));
                }
            }
            return true;
        }

        if (currentPlant != null && upgradeBounds.contains(x, y) && currentPlant.getLevel() < 3) {
            if (progress.consumeEnergy(currentPlant.getElementId(), currentPlant.getUpgradeCost())) {
                currentPlant.upgrade();
                progress.getStats().incrementPlantsUpgraded();
                SoundManager.playPlantUpgrade();
                if (featuresUI != null) {
                    featuresUI.addFeverCharge(1);
                }
            }
            return true;
        }

        if (currentPlant != null && digBounds.contains(x, y)) {
            progress.setPlant(selectedIsland, selectedRow, selectedCol, null);
            SoundManager.playPlantDig();
            return true;
        }

        return false;
    }

    // === VẼ POPUP NÚT NỔI TRÊN Ô ĐẤT ĐANG CHỌN ===

    public void draw(
            Graphics2D g2,
            GamePanel gp,
            PlayerProgress progress,
            int selectedIsland,
            int selectedRow,
            int selectedCol,
            boolean tilePlantable,
            int mouseX,
            int mouseY
    ) {
        clearBounds();

        if (selectedIsland < 1 || selectedIsland > 4 || selectedRow < 0 || selectedCol < 0) return;
        if (!tilePlantable || gp == null || progress == null) return;

        int isoX = MapGeometry.getIslandIsoX(selectedIsland, selectedRow, selectedCol);
        int isoY = MapGeometry.getIslandIsoY(selectedIsland, selectedRow, selectedCol);

        double zoom = gp.getZoom();
        int screenX = gp.worldToScreenX(isoX);
        int screenY = gp.worldToScreenY(isoY);

        double popupScale = Math.max(0.50, Math.min(1.0, zoom * 2.2));
        int btnSize = (int) Math.round(TILE_POPUP_BTN_SIZE * popupScale);
        int fontSizeMain = Math.max(8, (int) Math.round(12 * popupScale));
        int fontSizeSub = Math.max(7, (int) Math.round(10 * popupScale));

        Plant existingPlant = progress.getPlant(selectedIsland, selectedRow, selectedCol);

        if (existingPlant == null) {
            int bx = screenX - btnSize / 2;
            int by = screenY - btnSize - (int) Math.round(8 * popupScale);
            plantBounds.setBounds(bx, by, btnSize, btnSize);

            int drawSize = btnSize;
            int drawX = bx;
            int drawY = by;
            if (plantBounds.contains(mouseX, mouseY)) {
                drawX -= 4;
                drawY -= 4;
                drawSize += 8;
            }

            boolean hasSeed = progress.getSeeds(selectedIsland) > 0;
            if (iconPlantImg != null) {
                g2.drawImage(iconPlantImg, drawX, drawY, drawSize, drawSize, null);
            } else {
                g2.setColor(hasSeed ? new Color(34, 150, 75, 235) : new Color(90, 90, 90, 220));
                g2.fillRoundRect(drawX, drawY, drawSize, drawSize, (int) (14 * popupScale), (int) (14 * popupScale));
                g2.setColor(hasSeed ? new Color(160, 255, 180) : Color.LIGHT_GRAY);
                g2.drawRoundRect(drawX, drawY, drawSize, drawSize, (int) (14 * popupScale), (int) (14 * popupScale));

                g2.setFont(new Font("Arial", Font.BOLD, fontSizeMain));
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                String txt = "TRỒNG";
                g2.drawString(txt, drawX + (drawSize - fm.stringWidth(txt)) / 2, drawY + (int) (drawSize * 0.46));

                g2.setFont(new Font("Arial", Font.PLAIN, fontSizeSub));
                String sub = "(" + progress.getSeeds(selectedIsland) + ")";
                fm = g2.getFontMetrics();
                g2.drawString(sub, drawX + (drawSize - fm.stringWidth(sub)) / 2, drawY + (int) (drawSize * 0.78));
            }
        } else {
            boolean canUpgrade = existingPlant.getLevel() < 3;
            int cost = existingPlant.getUpgradeCost();
            boolean enoughEnergy = progress.getEnergy(existingPlant.getElementId()) >= cost;

            int gap = Math.max(6, (int) Math.round(10 * popupScale));
            int anchorY = screenY - (int) Math.round(65 * popupScale) - btnSize;
            anchorY = Math.max(58, anchorY);

            if (canUpgrade) {
                int totalW = btnSize * 2 + gap;
                int startX = screenX - totalW / 2;

                upgradeBounds.setBounds(startX, anchorY, btnSize, btnSize);
                int upX = startX;
                int upY = anchorY;
                int upSize = btnSize;
                if (upgradeBounds.contains(mouseX, mouseY)) {
                    upX -= 4;
                    upY -= 4;
                    upSize += 8;
                }

                if (iconUpgradeImg != null) {
                    g2.drawImage(iconUpgradeImg, upX, upY, upSize, upSize, null);
                } else {
                    g2.setColor(enoughEnergy ? new Color(35, 135, 65, 240) : new Color(80, 85, 95, 230));
                    g2.fillRoundRect(upX, upY, upSize, upSize, (int) (14 * popupScale), (int) (14 * popupScale));
                    g2.setColor(enoughEnergy ? Color.YELLOW : Color.GRAY);
                    g2.drawRoundRect(upX, upY, upSize, upSize, (int) (14 * popupScale), (int) (14 * popupScale));

                    g2.setFont(new Font("Arial", Font.BOLD, fontSizeMain));
                    g2.setColor(Color.WHITE);
                    FontMetrics fm = g2.getFontMetrics();
                    String upLabel = "UP";
                    g2.drawString(upLabel, upX + (upSize - fm.stringWidth(upLabel)) / 2, upY + (int) (upSize * 0.44));
                }
                g2.setFont(new Font("Arial", Font.BOLD, fontSizeSub));
                g2.setColor(Color.YELLOW);
                String upTxt = "Lv." + (existingPlant.getLevel() + 1) + " (" + cost + ")";
                FontMetrics fmUp = g2.getFontMetrics();
                g2.drawString(upTxt, upX + (upSize - fmUp.stringWidth(upTxt)) / 2, upY + upSize - (int) (6 * popupScale));

                int digX = startX + btnSize + gap;
                digBounds.setBounds(digX, anchorY, btnSize, btnSize);
                drawDigButton(g2, digX, anchorY, btnSize, fontSizeMain, popupScale, mouseX, mouseY);
            } else {
                int digX = screenX - btnSize / 2;
                digBounds.setBounds(digX, anchorY, btnSize, btnSize);
                drawDigButton(g2, digX, anchorY, btnSize, fontSizeMain, popupScale, mouseX, mouseY);
            }
        }
    }

    private void drawDigButton(
            Graphics2D g2,
            int x,
            int y,
            int size,
            int fontSize,
            double scale,
            int mouseX,
            int mouseY
    ) {
        if (digBounds.contains(mouseX, mouseY)) {
            x -= 4;
            y -= 4;
            size += 8;
        }
        if (iconDigImg != null) {
            g2.drawImage(iconDigImg, x, y, size, size, null);
        } else {
            g2.setColor(new Color(175, 45, 45, 240));
            g2.fillRoundRect(x, y, size, size, (int) (14 * scale), (int) (14 * scale));
            g2.setColor(new Color(255, 160, 160));
            g2.drawRoundRect(x, y, size, size, (int) (14 * scale), (int) (14 * scale));

            g2.setFont(new Font("Arial", Font.BOLD, fontSize));
            g2.setColor(Color.WHITE);
            String txt = "ĐÀO";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, x + (size - fm.stringWidth(txt)) / 2, y + (size + fm.getAscent()) / 2 - 2);
        }
    }
}
