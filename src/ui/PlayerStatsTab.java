package ui;

import data.PlayerStats;
import map.ImageHelper;
import state.PlayState;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

public class PlayerStatsTab {

    private static final String[] PATH_SEEDS = {
            null,
            "res/gachasystem/seed_1.png",
            "res/gachasystem/seed_2.png",
            "res/gachasystem/seed_3.png",
            "res/gachasystem/seed_4.png"
    };

    private static final String[] ISLAND_NAMES = {
            null,
            "Đảo Lửa",
            "Đảo Nước",
            "Đảo Đất/Sét",
            "Đảo Gió"
    };

    private final Rectangle[] statCards = new Rectangle[4];
    private final Rectangle[] elementCards = new Rectangle[5]; // index 1..4
    private final BufferedImage[] seedIcons = new BufferedImage[5];

    private final int sectionHeader1Y;
    private final int sectionHeader2Y;

    public PlayerStatsTab(Rectangle contentBounds) {
        int x = contentBounds.x;
        int y = contentBounds.y;
        int w = contentBounds.width;

        this.sectionHeader1Y = y + 16;

        // Tầng 1: 4 thẻ chỉ số người chơi nằm ngang
        int topCardsY = y + 24;
        int topCardH = 104;
        int gapX = 12;
        int topCardW = (w - gapX * 3) / 4;
        for (int i = 0; i < 4; i++) {
            statCards[i] = new Rectangle(x + i * (topCardW + gapX), topCardsY, topCardW, topCardH);
        }

        // Tầng 2: Lưới 2x2 tiến độ 4 nguyên tố
        this.sectionHeader2Y = topCardsY + topCardH + 22;
        int elemStartY = sectionHeader2Y + 8;
        int elemGapX = 12;
        int elemGapY = 10;
        int elemW = (w - elemGapX) / 2;
        int elemH = (contentBounds.y + contentBounds.height - elemStartY - elemGapY) / 2;

        for (int elemId = 1; elemId <= 4; elemId++) {
            int col = (elemId == 1 || elemId == 3) ? 0 : 1;
            int row = (elemId == 1 || elemId == 2) ? 0 : 1;
            elementCards[elemId] = new Rectangle(
                    x + col * (elemW + elemGapX),
                    elemStartY + row * (elemH + elemGapY),
                    elemW,
                    elemH
            );
            seedIcons[elemId] = ImageHelper.getOrLoadImage(PATH_SEEDS[elemId]);
        }
    }

    public void draw(Graphics2D g, PlayState playState) {
        PlayerStats stats = (playState != null && playState.getPlayerStats() != null)
                ? playState.getPlayerStats()
                : new PlayerStats();

        double[] energies = (playState != null) ? playState.getEnergiesArray() : new double[5];
        int[] seeds = (playState != null) ? playState.getSeedsArray() : new int[5];
        boolean[] mapUnlocked = (playState != null) ? playState.getMapUnlockedArray() : new boolean[]{ true, true, false, false, false };

        // Tiêu đề tầng 1
        g.setFont(LuminaTheme.fontBold(12));
        LuminaTheme.drawShadowedText(g, "TỔNG QUAN HÀNH TRÌNH", statCards[0].x, sectionHeader1Y, LuminaTheme.TEXT_GOLD);

        String[] titles = {
                "THỜI GIAN CHƠI",
                "CÂY ĐÃ TRỒNG",
                "CÂY NÂNG CẤP",
                "LƯỢT QUAY GACHA"
        };
        String[] values = {
                stats.getFormattedPlayTime(),
                String.valueOf(stats.getTotalPlantsPlanted()),
                String.valueOf(stats.getTotalPlantsUpgraded()),
                String.valueOf(stats.getTotalGachaRolls())
        };
        String[] subs = {
                "Tích lũy trong Lumina",
                "Hạt giống đã gieo",
                "Cấp độ đã cường hóa",
                "Lần triệu hồi linh vật"
        };
        Color[] accentColors = {
                new Color(120, 225, 255),
                new Color(110, 255, 175),
                LuminaTheme.TEXT_GOLD,
                new Color(225, 165, 255)
        };

        for (int i = 0; i < 4; i++) {
            Rectangle r = statCards[i];
            LuminaTheme.drawSimpleCard(g, r, LuminaTheme.BG_PANEL_DARK, LuminaTheme.BORDER_GOLD_DIM, 10);

            // Thanh nhấn màu trên đỉnh thẻ
            g.setColor(accentColors[i]);
            g.fillRoundRect(r.x + 12, r.y + 6, r.width - 24, 3, 2, 2);

            g.setFont(LuminaTheme.fontBold(10));
            LuminaTheme.drawCenteredText(g, titles[i], new Rectangle(r.x, r.y + 12, r.width, 18), LuminaTheme.TEXT_SECONDARY);

            g.setFont(LuminaTheme.fontBold(20));
            LuminaTheme.drawCenteredText(g, values[i], new Rectangle(r.x, r.y + 34, r.width, 34), accentColors[i]);

            g.setFont(LuminaTheme.fontPlain(10));
            LuminaTheme.drawCenteredText(g, subs[i], new Rectangle(r.x, r.y + 74, r.width, 18), LuminaTheme.TEXT_MUTED);
        }

        // Tiêu đề tầng 2
        g.setFont(LuminaTheme.fontBold(12));
        LuminaTheme.drawShadowedText(g, "TIẾN ĐỘ 4 ĐẢO NGUYÊN TỐ", elementCards[1].x, sectionHeader2Y, LuminaTheme.TEXT_GOLD);

        // Tính tổng NL tích lũy để vẽ thanh tỷ trọng / mốc tiến độ
        double maxMilestone = 100.0;
        for (int elemId = 1; elemId <= 4; elemId++) {
            double collected = stats.getTotalEnergyCollected(elemId);
            if (collected > maxMilestone) maxMilestone = collected;
        }

        for (int elemId = 1; elemId <= 4; elemId++) {
            Rectangle r = elementCards[elemId];
            boolean unlocked = (mapUnlocked != null && elemId < mapUnlocked.length && mapUnlocked[elemId]);
            Color elemColor = LuminaTheme.getElementColor(elemId);

            LuminaTheme.drawSimpleCard(g, r,
                    unlocked ? LuminaTheme.BG_PANEL_DARK : new Color(13, 26, 30),
                    unlocked ? elemColor : LuminaTheme.BORDER_GOLD_DIM, 10);

            // Ô icon hạt giống nguyên tố
            int iconBox = 44;
            int ix = r.x + 12;
            int iy = r.y + 12;
            g.setColor(LuminaTheme.BG_DEEP_TEAL);
            g.fillRoundRect(ix, iy, iconBox, iconBox, 8, 8);
            g.setColor(unlocked ? elemColor : LuminaTheme.TEXT_MUTED);
            g.drawRoundRect(ix, iy, iconBox, iconBox, 8, 8);

            if (seedIcons[elemId] != null) {
                LuminaTheme.drawImageFit(g, seedIcons[elemId], ix + 5, iy + 5, iconBox - 10, iconBox - 10);
            } else {
                g.setFont(LuminaTheme.fontBold(16));
                LuminaTheme.drawCenteredText(g, String.valueOf(elemId), new Rectangle(ix, iy, iconBox, iconBox), elemColor);
            }

            // Tên nguyên tố & đảo
            int tx = ix + iconBox + 10;
            g.setFont(LuminaTheme.fontBold(13));
            LuminaTheme.drawShadowedText(g, LuminaTheme.getElementName(elemId) + " • " + ISLAND_NAMES[elemId],
                    tx, iy + 16, unlocked ? elemColor : LuminaTheme.TEXT_SECONDARY);

            // Badge trạng thái mở đảo góc phải
            g.setFont(LuminaTheme.fontBold(9));
            String statusText = unlocked ? "ĐÃ MỞ" : "PHONG ẤN";
            int badgeW = g.getFontMetrics().stringWidth(statusText) + 12;
            Rectangle badgeRect = new Rectangle(r.x + r.width - badgeW - 10, iy, badgeW, 18);
            LuminaTheme.drawSimpleCard(g, badgeRect,
                    unlocked ? new Color(22, 74, 62) : new Color(45, 32, 36),
                    unlocked ? new Color(110, 255, 175) : new Color(220, 110, 110), 6);
            LuminaTheme.drawCenteredText(g, statusText, badgeRect,
                    unlocked ? new Color(110, 255, 175) : new Color(255, 155, 155));

            // Dòng tài nguyên hiện có
            double curNL = (energies != null && elemId < energies.length) ? energies[elemId] : 0.0;
            int curSeed = (seeds != null && elemId < seeds.length) ? seeds[elemId] : 0;
            g.setFont(LuminaTheme.fontPlain(11));
            LuminaTheme.drawShadowedText(g,
                    String.format("Hiện có: %.1f NL  |  %d Hạt", curNL, curSeed),
                    tx, iy + 36, LuminaTheme.TEXT_PRIMARY);

            // Thanh tiến độ tổng năng lượng thu thập
            double totalCollected = stats.getTotalEnergyCollected(elemId);
            int barX = r.x + 12;
            int barY = r.y + r.height - 22;
            int barW = r.width - 24;
            int barH = 10;

            g.setFont(LuminaTheme.fontPlain(10));
            LuminaTheme.drawShadowedText(g,
                    String.format("Tổng NL đã thu thập: %.1f NL", totalCollected),
                    barX, barY - 5, LuminaTheme.TEXT_SECONDARY);

            g.setColor(LuminaTheme.BG_DEEP_TEAL);
            g.fillRoundRect(barX, barY, barW, barH, 6, 6);

            double ratio = Math.min(1.0, totalCollected / maxMilestone);
            int fillW = (int) Math.round(barW * ratio);
            if (fillW > 0) {
                g.setColor(unlocked ? elemColor : LuminaTheme.TEXT_MUTED);
                g.fillRoundRect(barX, barY, Math.max(6, fillW), barH, 6, 6);
            }
            g.setColor(LuminaTheme.BORDER_GOLD_DIM);
            g.drawRoundRect(barX, barY, barW, barH, 6, 6);
        }
    }
}