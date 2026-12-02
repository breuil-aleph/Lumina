package ui;

import core.GamePanel;
import map.ImageHelper;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class PlayHUD {
    private static final String PATH_RESOURCE_HUD = "res/ui/resourcesHud.png";
    private static final String PATH_BTN_SAVE = "res/ui/btnSave.png";
    private static final String PATH_BTN_UPGRADE = "res/ui/btnUpgrade.png";
    private static final String[] PATH_SEEDS = {
            null,
            "res/gachasystem/seed_1.png",
            "res/gachasystem/seed_2.png",
            "res/gachasystem/seed_3.png",
            "res/gachasystem/seed_4.png"
    };

    // Layout constants (800x600 screen coordinate space)
    private static final int MARGIN_LEFT = 10;
    private static final int MARGIN_TOP = 10;
    private static final int MARGIN_RIGHT = 12;
    private static final int ELEMENT_GAP = 10;

    // Target reference sizes (height/width derived dynamically from trimmed aspect ratios)
    private static final int TARGET_HUD_WIDTH = 430;
    private static final int DEFAULT_HUD_HEIGHT = 140;
    private static final int TARGET_BUTTON_HEIGHT = 40;
    private static final int DEFAULT_SAVE_WIDTH = 82;
    private static final int DEFAULT_UPGRADE_WIDTH = 116;
    private static final int SEED_ICON_SIZE = 28;

    // Resource text colors matching the original HUD
    private static final Color COLOR_FIRE = new Color(255, 120, 80);
    private static final Color COLOR_WATER = new Color(80, 180, 255);
    private static final Color COLOR_EARTH = new Color(210, 140, 80);
    private static final Color COLOR_WIND = new Color(100, 255, 150);
    private static final Color COLOR_TEXT_SHADOW = new Color(0, 0, 0, 200);

    private final BufferedImage resourceHudImg;
    private final BufferedImage btnSaveImg;
    private final BufferedImage btnUpgradeImg;
    private final BufferedImage[] seedImages = new BufferedImage[5];

    private final Rectangle hudBounds;
    private final Rectangle saveBounds;
    private final Rectangle upgradeBounds;

    private boolean upgradeVisible = false;

    public PlayHUD() {
        this.resourceHudImg = trimTransparentBounds(ImageHelper.getOrLoadImage(PATH_RESOURCE_HUD));
        this.btnSaveImg = trimTransparentBounds(ImageHelper.getOrLoadImage(PATH_BTN_SAVE));
        this.btnUpgradeImg = trimTransparentBounds(ImageHelper.getOrLoadImage(PATH_BTN_UPGRADE));

        for (int i = 1; i <= 4; i++) {
            this.seedImages[i] = trimTransparentBounds(ImageHelper.getOrLoadImage(PATH_SEEDS[i]));
        }

        // 1. Resource HUD bounds (aspect ratio preserved after trimming outer transparent padding)
        int hudW = TARGET_HUD_WIDTH;
        int hudH = DEFAULT_HUD_HEIGHT;
        if (resourceHudImg != null && resourceHudImg.getWidth() > 0 && resourceHudImg.getHeight() > 0) {
            double aspect = (double) resourceHudImg.getWidth() / resourceHudImg.getHeight();
            hudH = (int) Math.round((hudW / aspect) * 0.75);
        }
        this.hudBounds = new Rectangle(MARGIN_LEFT, MARGIN_TOP, hudW, hudH);

        // 2. Button bounds (aspect ratios preserved)
        int btnH = TARGET_BUTTON_HEIGHT;

        int saveW = DEFAULT_SAVE_WIDTH;
        if (btnSaveImg != null && btnSaveImg.getWidth() > 0 && btnSaveImg.getHeight() > 0) {
            double saveAspect = (double) btnSaveImg.getWidth() / btnSaveImg.getHeight();
            saveW = (int) Math.round(btnH * saveAspect);
        }

        int upgradeW = DEFAULT_UPGRADE_WIDTH;
        if (btnUpgradeImg != null && btnUpgradeImg.getWidth() > 0 && btnUpgradeImg.getHeight() > 0) {
            double upgradeAspect = (double) btnUpgradeImg.getWidth() / btnUpgradeImg.getHeight();
            upgradeW = (int) Math.round(btnH * upgradeAspect);
        }

        int btnY = MARGIN_TOP + 6;
        int upgradeX = GamePanel.WIDTH - MARGIN_RIGHT - upgradeW;
        int saveX = upgradeX - ELEMENT_GAP - saveW;

        int minSaveX = hudBounds.x + hudBounds.width + ELEMENT_GAP;
        if (saveX < minSaveX) {
            saveX = minSaveX;
            upgradeX = saveX + saveW + ELEMENT_GAP;
        }

        this.saveBounds = new Rectangle(saveX, btnY, saveW, btnH);
        this.upgradeBounds = new Rectangle(upgradeX, btnY, upgradeW, btnH);
    }

    /**
     * Renders the 2x2 resource HUD (with seed icons), Save button, and conditional Upgrade button.
     */
    public void draw(Graphics2D g2, double[] energies, int[] seeds,
                     boolean showUpgrade, int nextUpgradeLevel, int upgradeCost) {
        this.upgradeVisible = showUpgrade;

        Graphics2D g = (Graphics2D) g2.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            drawResourcePanel(g, energies, seeds);
            drawSaveButton(g);
            if (showUpgrade) {
                drawUpgradeButton(g, nextUpgradeLevel, upgradeCost);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawResourcePanel(Graphics2D g, double[] energies, int[] seeds) {
        if (resourceHudImg != null) {
            g.drawImage(resourceHudImg, hudBounds.x, hudBounds.y, hudBounds.width, hudBounds.height, null);
        } else {
            g.setColor(new Color(20, 25, 35, 230));
            g.fillRoundRect(hudBounds.x, hudBounds.y, hudBounds.width, hudBounds.height, 12, 12);
            g.setColor(new Color(255, 215, 0));
            g.drawRoundRect(hudBounds.x, hudBounds.y, hudBounds.width, hudBounds.height, 12, 12);
        }

        double fireNL = (energies != null && energies.length > 1) ? energies[1] : 0.0;
        double waterNL = (energies != null && energies.length > 2) ? energies[2] : 0.0;
        double earthNL = (energies != null && energies.length > 3) ? energies[3] : 0.0;
        double windNL = (energies != null && energies.length > 4) ? energies[4] : 0.0;

        int fireSeeds = (seeds != null && seeds.length > 1) ? seeds[1] : 0;
        int waterSeeds = (seeds != null && seeds.length > 2) ? seeds[2] : 0;
        int earthSeeds = (seeds != null && seeds.length > 3) ? seeds[3] : 0;
        int windSeeds = (seeds != null && seeds.length > 4) ? seeds[4] : 0;

        String[] energyTexts = {
                null,
                String.format("Lửa: %.1f NL", fireNL),
                String.format("Nước: %.1f NL", waterNL),
                String.format("Đất: %.1f NL", earthNL),
                String.format("Gió: %.1f NL", windNL)
        };

        String[] seedTexts = {
                null,
                fireSeeds + " Hạt",
                waterSeeds + " Hạt",
                earthSeeds + " Hạt",
                windSeeds + " Hạt"
        };

        Color[] colors = { null, COLOR_FIRE, COLOR_WATER, COLOR_EARTH, COLOR_WIND };

        int outerInsetX = (int) Math.round(hudBounds.width * 0.032);
        int outerInsetY = (int) Math.round(hudBounds.height * 0.065);
        int dividerGapX = (int) Math.round(hudBounds.width * 0.022);
        int dividerGapY = (int) Math.round(hudBounds.height * 0.045);

        int innerX = hudBounds.x + outerInsetX;
        int innerY = hudBounds.y + outerInsetY;
        int cellW = (hudBounds.width - outerInsetX * 2 - dividerGapX) / 2;
        int cellH = (hudBounds.height - outerInsetY * 2 - dividerGapY) / 2;

        int iconSlotW = (int) Math.round(cellW * 0.27);
        int textPadLeft = 8;

        Font fontTop = new Font("Arial", Font.BOLD, 14);
        Font fontBottom = new Font("Arial", Font.BOLD, 12);

        g.setFont(fontTop);
        FontMetrics fmTop = g.getFontMetrics();
        g.setFont(fontBottom);
        FontMetrics fmBottom = g.getFontMetrics();

        int lineGap = 4;
        int totalTextH = fmTop.getHeight() + lineGap + fmBottom.getHeight();

        for (int elemId = 1; elemId <= 4; elemId++) {
            int col = (elemId == 1 || elemId == 3) ? 0 : 1;
            int row = (elemId == 1 || elemId == 2) ? 0 : 1;

            int cellX = innerX + col * (cellW + dividerGapX);
            int cellY = innerY + row * (cellH + dividerGapY);

            // Icon hạt giống bên trái
            BufferedImage seedImg = seedImages[elemId];
            if (seedImg != null && seedImg.getWidth() > 0 && seedImg.getHeight() > 0) {
                int maxIconW = Math.min(SEED_ICON_SIZE, iconSlotW - 8);
                int maxIconH = Math.min(SEED_ICON_SIZE, cellH - 10);
                double scale = Math.min((double) maxIconW / seedImg.getWidth(),
                                        (double) maxIconH / seedImg.getHeight());
                int drawW = Math.max(1, (int) Math.round(seedImg.getWidth() * scale));
                int drawH = Math.max(1, (int) Math.round(seedImg.getHeight() * scale));
                int iconX = cellX + (iconSlotW - drawW) / 2;
                int iconY = cellY + (cellH - drawH) / 2;
                g.drawImage(seedImg, iconX, iconY, drawW, drawH, null);
            }

            // Căn giữa cả khối 2 dòng theo chiều dọc của ô
            int textX = cellX + iconSlotW + textPadLeft;
            int blockTopY = cellY + (cellH - totalTextH) / 2;
            int topBaseline = blockTopY + fmTop.getAscent();
            int bottomBaseline = blockTopY + fmTop.getHeight() + lineGap + fmBottom.getAscent();

            // Dòng 1: Tên nguyên tố + Năng lượng (14px đậm, màu nguyên tố)
            g.setFont(fontTop);
            drawShadowedText(g, energyTexts[elemId], textX, topBaseline, colors[elemId]);

            // Dòng 2: Số lượng hạt (12px đậm, màu trắng ngà dễ đọc)
            g.setFont(fontBottom);
            drawShadowedText(g, seedTexts[elemId], textX, bottomBaseline, new Color(235, 240, 245));
        }
    }

    private void drawSaveButton(Graphics2D g) {
        if (btnSaveImg != null) {
            g.drawImage(btnSaveImg, saveBounds.x, saveBounds.y, saveBounds.width, saveBounds.height, null);
        } else {
            g.setColor(new Color(40, 90, 160));
            g.fillRoundRect(saveBounds.x, saveBounds.y, saveBounds.width, saveBounds.height, 10, 10);
            g.setColor(Color.WHITE);
            g.drawRoundRect(saveBounds.x, saveBounds.y, saveBounds.width, saveBounds.height, 10, 10);
        }

        g.setFont(new Font("Arial", Font.BOLD, 13));
        drawCenteredText(g, "SAVE", saveBounds, 0, Color.WHITE);
    }

    private void drawUpgradeButton(Graphics2D g, int nextLevel, int cost) {
        if (btnUpgradeImg != null) {
            g.drawImage(btnUpgradeImg, upgradeBounds.x, upgradeBounds.y, upgradeBounds.width, upgradeBounds.height, null);
        } else {
            g.setColor(new Color(40, 120, 60));
            g.fillRoundRect(upgradeBounds.x, upgradeBounds.y, upgradeBounds.width, upgradeBounds.height, 10, 10);
            g.setColor(Color.WHITE);
            g.drawRoundRect(upgradeBounds.x, upgradeBounds.y, upgradeBounds.width, upgradeBounds.height, 10, 10);
        }

        String label = "Up lv " + nextLevel + " (" + cost + " NL)";
        g.setFont(new Font("Arial", Font.BOLD, 11));
        int visualOffsetX = (btnUpgradeImg != null) ? 2 : 0;
        drawCenteredText(g, label, upgradeBounds, visualOffsetX, Color.WHITE);
    }

    private void drawShadowedText(Graphics2D g, String text, int x, int y, Color color) {
        g.setColor(COLOR_TEXT_SHADOW);
        g.drawString(text, x + 1, y + 1);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private void drawCenteredText(Graphics2D g, String text, Rectangle bounds, int offsetX, Color color) {
        FontMetrics fm = g.getFontMetrics();
        int textX = bounds.x + (bounds.width - fm.stringWidth(text)) / 2 + offsetX;
        int textY = bounds.y + (bounds.height + fm.getAscent() - fm.getDescent()) / 2;
        drawShadowedText(g, text, textX, textY, color);
    }

    /**
     * Crops outer transparent padding once at startup so aspect ratios and hitboxes
     * match the visible button/frame artwork even if the source PNG has extra canvas space.
     */
    private static BufferedImage trimTransparentBounds(BufferedImage src) {
        if (src == null || !src.getColorModel().hasAlpha()) {
            return src;
        }

        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = (src.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha > 12) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return src;
        }

        int pad = 2;
        minX = Math.max(0, minX - pad);
        minY = Math.max(0, minY - pad);
        maxX = Math.min(w - 1, maxX + pad);
        maxY = Math.min(h - 1, maxY + pad);

        return src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    public boolean isSaveClicked(int x, int y) {
        return saveBounds.contains(x, y);
    }

    public boolean isUpgradeClicked(int x, int y) {
        return upgradeVisible && upgradeBounds.contains(x, y);
    }

    public Rectangle getHudBounds() {
        return new Rectangle(hudBounds);
    }

    public Rectangle getSaveBounds() {
        return new Rectangle(saveBounds);
    }

    public Rectangle getUpgradeBounds() {
        return new Rectangle(upgradeBounds);
    }
}