package ui;

import data.PlayerStats;
import state.PlayState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class AvatarCollectionTab {

    public static class AvatarEntry {
        public final String id;
        public final String name;
        public final String title;
        public final String lore;
        public final String unlockType; // "DEFAULT", "ENERGY", "SEEDS", "STATS"
        public final int elementId;     // 0: Cổ Đạo, 1: Lửa, 2: Nước, 3: Đất/Sét, 4: Gió
        public final double costValue;
        public final int reqStatValue;
        public boolean unlocked;

        public AvatarEntry(String id, String name, String title, String lore,
                           String unlockType, int elementId, double costValue, int reqStatValue) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.lore = lore;
            this.unlockType = unlockType;
            this.elementId = elementId;
            this.costValue = costValue;
            this.reqStatValue = reqStatValue;
        }
    }

    private final List<AvatarEntry> avatars = new ArrayList<>();
    private final Rectangle[] rowBounds = new Rectangle[6];
    private final Rectangle leftColRect;
    private final Rectangle rightColRect;
    private final Rectangle pedestalRect;
    private final Rectangle btnAction;

    private final BufferedImage[] chibiImages = new BufferedImage[6];
    private final BufferedImage[] portraitImages = new BufferedImage[6];

    // Nullable PNG slots (code-first, PNG-later)
    private final BufferedImage charRowBgImg;
    private final BufferedImage pedestalBgImg;
    private final BufferedImage btnActionImg;

    private int selectedIndex = 0;
    private int hoveredRowIndex = -1;
    private boolean actionHovered = false;
    private final long animStartTime = System.currentTimeMillis();

    public AvatarCollectionTab(Rectangle contentBounds) {
        int leftW = 275;
        int gap = 12;
        int rightW = contentBounds.width - leftW - gap;

        this.leftColRect = new Rectangle(contentBounds.x, contentBounds.y, leftW, contentBounds.height);
        this.rightColRect = new Rectangle(contentBounds.x + leftW + gap, contentBounds.y, rightW, contentBounds.height);

        int rowH = 54;
        int rowGap = 7;
        int startY = leftColRect.y + 8;
        for (int i = 0; i < 6; i++) {
            rowBounds[i] = new Rectangle(leftColRect.x + 6, startY + i * (rowH + rowGap), leftColRect.width - 12, rowH);
        }

        int pedW = 240;
        int pedH = 175;
        int pedX = rightColRect.x + (rightColRect.width - pedW) / 2;
        int pedY = rightColRect.y + 12;
        this.pedestalRect = new Rectangle(pedX, pedY, pedW, pedH);

        int actW = 220;
        int actH = 42;
        this.btnAction = new Rectangle(
                rightColRect.x + (rightColRect.width - actW) / 2,
                rightColRect.y + rightColRect.height - actH - 12,
                actW,
                actH
        );

        // Tải slot UI PNG tùy chọn
        this.charRowBgImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/char_row_bg.png");
        this.pedestalBgImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/pedestal_bg.png");
        this.btnActionImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/btn_action.png");

        initEntries();
        loadCharacterAssets();
    }

    private void initEntries() {
        avatars.clear();
        avatars.add(new AvatarEntry(
                "lumi", "Lữ Khách Lumi", "Người Khởi Hành Ánh Sáng",
                "Nhà thám hiểm trẻ mang trong mình hạt giống hy vọng đánh thức khu vườn Lumina.",
                "DEFAULT", 1, 0, 0
        ));
        avatars.add(new AvatarEntry(
                "fire_spirit", "Hỏa Linh Viêm Hộ", "Tinh Linh Ngọn Lửa Nguyên Sơ",
                "Sinh ra từ lõi dung nham ấm áp của Đảo Lửa, giúp cây trồng rực cháy sức sống.",
                "ENERGY", 1, 10.0, 0
        ));
        avatars.add(new AvatarEntry(
                "aqua_spirit", "Tinh Linh Nước", "Sứ Giả Dòng Chảy Thanh Khiết",
                "Bảo hộ nguồn nước thiêng của Đảo Nước, nuôi dưỡng mọi mầm xanh bằng sương mai.",
                "ENERGY", 2, 10.0, 0
        ));
        avatars.add(new AvatarEntry(
                "terra_guard", "Hộ Vệ Nham Thạch", "Lá Chắn Vững Chãi Đảo Đất",
                "Chiến binh cổ xưa mang nhịp đập của sấm sét và lòng đất sâu thẳm.",
                "SEEDS", 3, 5.0, 0
        ));
        avatars.add(new AvatarEntry(
                "zephyr", "Zephyr Phong Kỵ", "Kỵ Sĩ Tầng Không Tự Do",
                "Lướt trên những luồng gió vĩnh cửu của Đảo Gió, mang phấn hoa đi khắp bầu trời.",
                "ENERGY", 4, 15.0, 0
        ));
        avatars.add(new AvatarEntry(
                "sage_ancient", "Hiền Giả Cổ Đạo", "Bậc Thầy Ấn Ký Đền Trung Tâm",
                "Người nắm giữ tri thức phong ấn cổ xưa và bí mật hồi sinh Cây Thần Ánh Sáng.",
                "STATS", 0, 0, 10
        ));
    }

    private void loadCharacterAssets() {
        for (int i = 0; i < avatars.size(); i++) {
            String id = avatars.get(i).id;
            chibiImages[i] = LuminaTheme.loadOptionalAsset("res/avt/" + id + "_chibi.png");
            portraitImages[i] = LuminaTheme.loadOptionalAsset("res/avt/" + id + ".png");
        }
    }

    public void syncWithPlayState(PlayState playState, boolean selectEquipped) {
        if (playState == null) return;
        String activeId = playState.getActiveAvatarId();
        for (int i = 0; i < avatars.size(); i++) {
            AvatarEntry entry = avatars.get(i);
            entry.unlocked = playState.isAvatarUnlocked(entry.id);
            if (selectEquipped && entry.id.equals(activeId)) {
                selectedIndex = i;
            }
        }
    }

    public void draw(Graphics2D g, PlayState playState) {
        syncWithPlayState(playState, false);
        String activeId = (playState != null) ? playState.getActiveAvatarId() : "lumi";

        // Nền 2 cột
        LuminaTheme.drawSimpleCard(g, leftColRect, LuminaTheme.BG_PANEL_DARK, LuminaTheme.BORDER_GOLD_DIM, 10);
        LuminaTheme.drawSimpleCard(g, rightColRect, LuminaTheme.BG_PANEL_DARK, LuminaTheme.BORDER_GOLD_DIM, 10);

        drawCharacterList(g, activeId);
        drawCharacterDetail(g, activeId);
    }

    private void drawCharacterList(Graphics2D g, String activeId) {
        for (int i = 0; i < avatars.size(); i++) {
            AvatarEntry av = avatars.get(i);
            Rectangle r = rowBounds[i];
            boolean isSelected = (i == selectedIndex);
            boolean isHovered = (i == hoveredRowIndex);
            boolean isEquipped = av.id.equals(activeId);

            if (charRowBgImg != null) {
                g.drawImage(charRowBgImg, r.x, r.y, r.width, r.height, null);
                if (isSelected || isHovered) {
                    g.setColor(isSelected ? new Color(255, 220, 110, 45) : new Color(255, 255, 255, 22));
                    g.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);
                }
            } else {
                Color bg = isSelected ? LuminaTheme.BG_CARD_SELECTED
                        : (isHovered ? LuminaTheme.BG_CARD_HOVER : LuminaTheme.BG_CARD);
                Color border = isEquipped ? LuminaTheme.ACCENT_EMERALD_HI
                        : (isSelected ? LuminaTheme.BORDER_GOLD_LIGHT : LuminaTheme.BORDER_GOLD_DIM);
                LuminaTheme.drawSimpleCard(g, r, bg, border, 8);
            }

            // Ô chibi mini 42x42 bên trái
            int iconSize = 42;
            int iconX = r.x + 8;
            int iconY = r.y + (r.height - iconSize) / 2;
            Color elemColor = LuminaTheme.getElementColor(av.elementId);

            g.setColor(new Color(12, 24, 28));
            g.fillRoundRect(iconX, iconY, iconSize, iconSize, 8, 8);
            g.setColor(av.unlocked ? elemColor : LuminaTheme.TEXT_MUTED);
            g.drawRoundRect(iconX, iconY, iconSize, iconSize, 8, 8);

            if (chibiImages[i] != null) {
                LuminaTheme.drawImageFit(g, chibiImages[i], iconX + 2, iconY + 2, iconSize - 4, iconSize - 4);
            } else {
                g.setFont(LuminaTheme.fontBold(16));
                String initial = av.name.substring(0, 1).toUpperCase();
                LuminaTheme.drawCenteredText(g, initial, new Rectangle(iconX, iconY, iconSize, iconSize), elemColor);
            }

            // Tên nhân vật & trạng thái
            int textX = iconX + iconSize + 10;
            g.setFont(LuminaTheme.fontBold(12));
            LuminaTheme.drawShadowedText(g, av.name, textX, r.y + 22,
                    av.unlocked ? LuminaTheme.TEXT_PRIMARY : LuminaTheme.TEXT_SECONDARY);

            g.setFont(LuminaTheme.fontPlain(10));
            if (isEquipped) {
                LuminaTheme.drawShadowedText(g, "● Đang trang bị", textX, r.y + 40, new Color(110, 255, 175));
            } else if (av.unlocked) {
                LuminaTheme.drawShadowedText(g, "! Đã mở khóa", textX, r.y + 40, LuminaTheme.TEXT_GOLD);
            } else {
                LuminaTheme.drawShadowedText(g, "X Chưa mở khóa", textX, r.y + 40, LuminaTheme.TEXT_MUTED);
            }
        }
    }

    private void drawCharacterDetail(Graphics2D g, String activeId) {
        AvatarEntry av = avatars.get(selectedIndex);
        Color elemColor = LuminaTheme.getElementColor(av.elementId);

        // 1. Bệ trưng bày Chibi lớn
        if (pedestalBgImg != null) {
            g.drawImage(pedestalBgImg, pedestalRect.x, pedestalRect.y, pedestalRect.width, pedestalRect.height, null);
        } else {
            LuminaTheme.drawOrnateFrame(g, pedestalRect, LuminaTheme.BG_DEEP_TEAL,
                    LuminaTheme.BORDER_GOLD, LuminaTheme.BORDER_GOLD_DIM, 12);

            // Hào quang nguyên tố tỏa nhẹ sau lưng nhân vật
            int cx = pedestalRect.x + pedestalRect.width / 2;
            int cy = pedestalRect.y + pedestalRect.height / 2 - 4;
            int radius = 78;
            RadialGradientPaint glow = new RadialGradientPaint(
                    new Point2D.Float(cx, cy),
                    radius,
                    new float[]{ 0.0f, 0.7f, 1.0f },
                    new Color[]{
                            new Color(elemColor.getRed(), elemColor.getGreen(), elemColor.getBlue(), 85),
                            new Color(elemColor.getRed(), elemColor.getGreen(), elemColor.getBlue(), 25),
                            new Color(elemColor.getRed(), elemColor.getGreen(), elemColor.getBlue(), 0)
                    }
            );
            g.setPaint(glow);
            g.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);

            // Đế tròn isometric dưới chân
            Stroke oldS = g.getStroke();
            g.setColor(new Color(elemColor.getRed(), elemColor.getGreen(), elemColor.getBlue(), 110));
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(cx - 56, pedestalRect.y + pedestalRect.height - 34, 112, 20);
            g.setStroke(oldS);
        }

        // Nhún nhẹ ảnh avatar (khung bên phải)
        double sec = (System.currentTimeMillis() - animStartTime) / 1000.0;
        int bobY = (int) Math.round(Math.sin(sec * 2.6) * 4.0);

        BufferedImage displayImg = (portraitImages[selectedIndex] != null)
        ? portraitImages[selectedIndex]
        : chibiImages[selectedIndex];

        int artBoxSize = 148;
        int artX = pedestalRect.x + (pedestalRect.width - artBoxSize) / 2;
        int artY = pedestalRect.y + (pedestalRect.height - artBoxSize) / 2 - 4 + bobY;

        if (displayImg != null) {
            LuminaTheme.drawImageFit(g, displayImg, artX, artY, artBoxSize, artBoxSize);
        } else {
            int circle = 86;
            int cx = pedestalRect.x + (pedestalRect.width - circle) / 2;
            int cy = pedestalRect.y + (pedestalRect.height - circle) / 2 - 6 + bobY;
            g.setColor(elemColor);
            g.fillOval(cx, cy, circle, circle);
            g.setFont(LuminaTheme.fontBold(34));
            LuminaTheme.drawCenteredText(g, av.name.substring(0, 1).toUpperCase(),
                    new Rectangle(cx, cy, circle, circle), LuminaTheme.BG_DEEP_TEAL);
        }

        // Badge nguyên tố góc trên phải bệ đứng
        g.setFont(LuminaTheme.fontBold(10));
        String tag = "Hệ " + LuminaTheme.getElementName(av.elementId);
        int tagW = g.getFontMetrics().stringWidth(tag) + 14;
        Rectangle tagRect = new Rectangle(pedestalRect.x + pedestalRect.width - tagW - 10, pedestalRect.y + 10, tagW, 20);
        LuminaTheme.drawSimpleCard(g, tagRect, new Color(10, 24, 28, 220), elemColor, 6);
        LuminaTheme.drawCenteredText(g, tag, tagRect, elemColor);

        // 2. Tên, danh hiệu & lore
        int textLeft = rightColRect.x + 16;
        int textMaxW = rightColRect.width - 32;
        int currY = pedestalRect.y + pedestalRect.height + 22;

        g.setFont(LuminaTheme.fontBold(16));
        LuminaTheme.drawShadowedText(g, av.name, textLeft, currY, LuminaTheme.TEXT_GOLD);

        currY += 17;
        g.setFont(LuminaTheme.fontItalic(11));
        LuminaTheme.drawShadowedText(g, av.title, textLeft, currY, elemColor);

        currY += 18;
        g.setFont(LuminaTheme.fontPlain(11));
        currY = LuminaTheme.drawWrappedText(g, av.lore, textLeft, currY, textMaxW, 15, LuminaTheme.TEXT_SECONDARY);

        // 3. Khung điều kiện mở khóa
        int condY = btnAction.y - 44;
        Rectangle condRect = new Rectangle(textLeft, condY, textMaxW, 34);
        LuminaTheme.drawSimpleCard(g, condRect, LuminaTheme.BG_CARD, LuminaTheme.BORDER_GOLD_DIM, 8);

        g.setFont(LuminaTheme.fontBold(11));
        if (av.unlocked) {
            LuminaTheme.drawCenteredText(g, "Trạng thái: Sẵn sàng xuất hành cùng bạn", condRect, new Color(110, 255, 175));
        } else {
            String req = switch (av.unlockType) {
                case "ENERGY" -> "Yêu cầu: Tiêu hao " + (int) av.costValue + " NL " + LuminaTheme.getElementName(av.elementId);
                case "SEEDS" -> "Yêu cầu: Tiêu hao " + (int) av.costValue + " Hạt giống " + LuminaTheme.getElementName(av.elementId);
                case "STATS" -> "Yêu cầu: Trồng tích lũy " + av.reqStatValue + " cây trên các đảo";
                default -> "Điều kiện đặc biệt";
            };
            LuminaTheme.drawCenteredText(g, req, condRect, new Color(255, 200, 95));
        }

        // 4. Nút hành động chính (TRANG BỊ / MỞ KHÓA)
        boolean isEquipped = av.id.equals(activeId);
        Rectangle drawBtn = actionHovered && !isEquipped
                ? new Rectangle(btnAction.x - 2, btnAction.y - 2, btnAction.width + 4, btnAction.height + 4)
                : btnAction;

        if (btnActionImg != null) {
            g.drawImage(btnActionImg, drawBtn.x, drawBtn.y, drawBtn.width, drawBtn.height, null);
        } else {
            Color btnFill;
            Color btnBorder;
            if (!av.unlocked) {
                btnFill = actionHovered ? new Color(185, 125, 35) : new Color(155, 100, 25);
                btnBorder = LuminaTheme.BORDER_GOLD_LIGHT;
            } else if (isEquipped) {
                btnFill = new Color(36, 56, 62);
                btnBorder = LuminaTheme.TEXT_MUTED;
            } else {
                btnFill = actionHovered ? LuminaTheme.ACCENT_EMERALD_HI : LuminaTheme.ACCENT_EMERALD;
                btnBorder = LuminaTheme.BORDER_GOLD_LIGHT;
            }
            LuminaTheme.drawOrnateFrame(g, drawBtn, btnFill, btnBorder, null, 10);
        }

        g.setFont(LuminaTheme.fontBold(13));
        String label = !av.unlocked ? "MỞ KHÓA NGAY" : (isEquipped ? "ĐANG TRANG BỊ" : "TRANG BỊ");
        Color textCol = isEquipped ? LuminaTheme.TEXT_SECONDARY : LuminaTheme.TEXT_PRIMARY;
        LuminaTheme.drawCenteredText(g, label, drawBtn, textCol);
    }

    public String handleMousePressed(int x, int y, PlayState playState) {
        for (int i = 0; i < rowBounds.length; i++) {
            if (rowBounds[i].contains(x, y)) {
                selectedIndex = i;
                return "Đã chọn " + avatars.get(i).name + ".";
            }
        }

        if (btnAction.contains(x, y) && playState != null) {
            syncWithPlayState(playState, false);
            AvatarEntry av = avatars.get(selectedIndex);

            if (av.unlocked) {
                if (av.id.equals(playState.getActiveAvatarId())) {
                    return av.name + " đang được trang bị.";
                }
                if (playState.equipAvatar(av.id)) {
                    return "Đã trang bị " + av.name + "!";
                }
                return "Không thể trang bị nhân vật này.";
            }

            boolean canUnlock = false;
            switch (av.unlockType) {
                case "ENERGY" -> {
                    if (playState.getEnergy(av.elementId) >= av.costValue) {
                        canUnlock = playState.consumeEnergy(av.elementId, av.costValue);
                    } else {
                        return "Cần đủ " + (int) av.costValue + " NL " + LuminaTheme.getElementName(av.elementId) + " để mở khóa!";
                    }
                }
                case "SEEDS" -> {
                    if (playState.getSeeds(av.elementId) >= (int) av.costValue) {
                        canUnlock = playState.consumeSeeds(av.elementId, (int) av.costValue);
                    } else {
                        return "Cần đủ " + (int) av.costValue + " Hạt giống " + LuminaTheme.getElementName(av.elementId) + "!";
                    }
                }
                case "STATS" -> {
                    PlayerStats stats = playState.getPlayerStats();
                    if (stats != null && stats.getTotalPlantsPlanted() >= av.reqStatValue) {
                        canUnlock = true;
                    } else {
                        int current = (stats != null) ? stats.getTotalPlantsPlanted() : 0;
                        return "Cần trồng thêm " + Math.max(0, av.reqStatValue - current) + " cây nữa để mở khóa!";
                    }
                }
                default -> {
                }
            }

            if (canUnlock && playState.unlockAvatar(av.id)) {
                av.unlocked = true;
                playState.equipAvatar(av.id);
                return "Mở khóa & trang bị thành công " + av.name + "!";
            }
        }

        return null;
    }

    public void handleMouseMoved(int x, int y) {
        hoveredRowIndex = -1;
        for (int i = 0; i < rowBounds.length; i++) {
            if (rowBounds[i].contains(x, y)) {
                hoveredRowIndex = i;
                break;
            }
        }
        actionHovered = btnAction.contains(x, y);
    }
}