package ui;

import core.AssetPaths;
import data.ElementType;
import data.PlayerProgress;
import data.PlayerStats;
import util.ImageLoader;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: PlayerStatsTab (Tab Thống Kê & Tiến Độ 4 Nguyên Tố trong cửa sổ Hồ Sơ)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Biến các con số khô khan trong PlayerStats thành 4 thẻ
 *   tổng quan (thời gian chơi, cây đã trồng, cây nâng cấp, lượt quay Gacha) và
 *   4 thẻ tiến độ nguyên tố kèm thanh bar phần trăm năng lượng tích lũy.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) — chỉ đọc dữ liệu từ PlayerProgress /
 *   PlayerStats để hiển thị (View thuần túy, không tự ý sửa đổi dữ liệu game).
 * - Thứ tự đọc tiếp theo: Mở ui/AvatarDialogueBubble.java và ui/AvatarDialogues.java.
 * =============================================================================
 */
public class PlayerStatsTab {

    private final Rectangle[] statCards = new Rectangle[4];
    private final Rectangle[] elementCards = new Rectangle[5];
    private final BufferedImage[] seedIcons = new BufferedImage[5];

    private BufferedImage statCardBgImg;
    private BufferedImage elemCardBgImg;

    private final int sectionHeader1Y;
    private final int sectionHeader2Y;

    public PlayerStatsTab(Rectangle contentBounds) {
        int x = contentBounds.x;
        int y = contentBounds.y;
        int w = contentBounds.width;

        this.sectionHeader1Y = y + 14;

        int topCardsY = y + 22;
        int topCardH = 100;
        int gapX = 12;
        int topCardW = (w - gapX * 3) / 4;
        for (int i = 0; i < 4; i++) {
            statCards[i] = new Rectangle(x + i * (topCardW + gapX), topCardsY, topCardW, topCardH);
        }

        this.sectionHeader2Y = topCardsY + topCardH + 20;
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
            ElementType elem = ElementType.fromId(elemId);
            seedIcons[elemId] = elem != null ? ImageLoader.getOrLoadImage(elem.getSeedPath()) : null;
        }

        statCardBgImg = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("stat_card"));
        elemCardBgImg = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("elem_card"));
    }

    private void drawGlassCard(Graphics2D g, Rectangle r, Color fill, Color border, int arc) {
        Stroke old = g.getStroke();
        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(border);
        g.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setStroke(old);
    }

    // === VẼ 4 THẺ TỔNG QUAN & 4 THẺ TIẾN ĐỘ NGUYÊN TỐ ===

    public void draw(Graphics2D g, PlayerProgress progress) {
        PlayerStats stats = (progress != null && progress.getStats() != null)
                ? progress.getStats()
                : new PlayerStats();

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
            if (statCardBgImg != null) {
                g.drawImage(statCardBgImg, r.x, r.y, r.width, r.height, null);
            } else {
                drawGlassCard(g, r, new Color(12, 22, 34, 205), new Color(120, 145, 180, 110), 12);
                g.setColor(accentColors[i]);
                g.fillRoundRect(r.x + 14, r.y + 6, r.width - 28, 3, 2, 2);
            }

            g.setFont(LuminaTheme.fontBold(10));
            LuminaTheme.drawCenteredText(g, titles[i], new Rectangle(r.x, r.y + 18, r.width, 16), LuminaTheme.TEXT_SECONDARY);

            g.setFont(LuminaTheme.fontBold(20));
            LuminaTheme.drawCenteredText(g, values[i], new Rectangle(r.x, r.y + 39, r.width, 32), accentColors[i]);

            g.setFont(LuminaTheme.fontPlain(10));
            LuminaTheme.drawCenteredText(g, subs[i], new Rectangle(r.x, r.y + 76, r.width, 16), LuminaTheme.TEXT_MUTED);
        }

        g.setFont(LuminaTheme.fontBold(12));
        LuminaTheme.drawShadowedText(g, "TIẾN ĐỘ 4 ĐẢO NGUYÊN TỐ", elementCards[1].x, sectionHeader2Y, LuminaTheme.TEXT_GOLD);

        double maxMilestone = 100.0;
        for (int elemId = 1; elemId <= 4; elemId++) {
            double collected = stats.getTotalEnergyCollected(elemId);
            if (collected > maxMilestone) maxMilestone = collected;
        }

        for (int elemId = 1; elemId <= 4; elemId++) {
            Rectangle r = elementCards[elemId];
            boolean unlocked = progress != null && progress.isIslandUnlocked(elemId);
            Color elemColor = LuminaTheme.getElementColor(elemId);

            if (elemCardBgImg != null) {
                g.drawImage(elemCardBgImg, r.x, r.y, r.width, r.height, null);
            } else {
                drawGlassCard(g, r,
                        unlocked ? new Color(12, 22, 34, 210) : new Color(12, 18, 28, 195),
                        unlocked ? new Color(elemColor.getRed(), elemColor.getGreen(), elemColor.getBlue(), 180)
                                 : new Color(110, 130, 160, 95),
                        12);
            }

            // Căn icon hạt giống vào chính giữa ô khung dọc bên trái của elem_card.png
            int iconBox = 44;
            int ix = r.x + 14;
            int iy = r.y + (r.height - iconBox) / 2;
            if (elemCardBgImg == null) {
                drawGlassCard(g, new Rectangle(ix, iy, iconBox, iconBox),
                        new Color(10, 18, 28, 220),
                        unlocked ? elemColor : new Color(110, 130, 160, 110), 9);
            }

            if (seedIcons[elemId] != null) {
                LuminaTheme.drawImageFit(g, seedIcons[elemId], ix + 3, iy + 3, iconBox - 6, iconBox - 6);
            }

            // Toàn bộ nội dung chữ & thanh tiến độ căn thẳng cột bên phải ô icon (không đè viền ô dọc)
            int tx = ix + iconBox + 24;
            int topY = r.y + 13;

            g.setFont(LuminaTheme.fontBold(13));
            LuminaTheme.drawShadowedText(g, LuminaTheme.getElementName(elemId) + " • " + ElementType.getIslandNameById(elemId, ""),
                    tx, topY + 14, unlocked ? elemColor : LuminaTheme.TEXT_SECONDARY);

            g.setFont(LuminaTheme.fontBold(9));
            String statusText = unlocked ? "ĐÃ MỞ" : "PHONG ẤN";
            int badgeW = g.getFontMetrics().stringWidth(statusText) + 12;
            Rectangle badgeRect = new Rectangle(r.x + r.width - badgeW - 14, topY, badgeW, 18);
            drawGlassCard(g, badgeRect,
                    unlocked ? new Color(20, 68, 58, 230) : new Color(55, 28, 34, 230),
                    unlocked ? new Color(110, 255, 175) : new Color(220, 110, 110), 6);
            LuminaTheme.drawCenteredText(g, statusText, badgeRect,
                    unlocked ? new Color(110, 255, 175) : new Color(255, 155, 155));

            double curNL = (progress != null) ? progress.getEnergy(elemId) : 0.0;
            int curSeed = (progress != null) ? progress.getSeeds(elemId) : 0;
            g.setFont(LuminaTheme.fontPlain(11));
            LuminaTheme.drawShadowedText(g,
                    String.format("Hiện có: %.1f NL  |  %d Hạt", curNL, curSeed),
                    tx, topY + 34, LuminaTheme.TEXT_PRIMARY);

            double totalCollected = stats.getTotalEnergyCollected(elemId);
            int barX = tx;
            int barY = r.y + r.height - 17;
            int barW = (r.x + r.width - 16) - barX;
            int barH = 7;

            g.setFont(LuminaTheme.fontPlain(10));
            LuminaTheme.drawShadowedText(g,
                    String.format("Tổng NL đã thu thập: %.1f NL", totalCollected),
                    barX, barY - 6, LuminaTheme.TEXT_SECONDARY);

            g.setColor(new Color(8, 16, 24, 220));
            g.fillRoundRect(barX, barY, barW, barH, 6, 6);

            double ratio = Math.min(1.0, totalCollected / maxMilestone);
            int fillW = (int) Math.round(barW * ratio);
            if (fillW > 0) {
                g.setColor(unlocked ? elemColor : LuminaTheme.TEXT_MUTED);
                g.fillRoundRect(barX, barY, Math.max(6, fillW), barH, 6, 6);
            }
            g.setColor(new Color(120, 145, 180, 110));
            g.drawRoundRect(barX, barY, barW, barH, 6, 6);
        }
    }
}