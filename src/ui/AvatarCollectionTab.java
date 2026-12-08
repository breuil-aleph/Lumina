package ui;

import data.PlayerStats;
import map.ImageHelper;
import state.PlayState;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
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
        public final String description;
        public final String unlockType;
        public final int elementId;
        public final double costValue;
        public final int reqStatValue;
        public boolean unlocked;

        public AvatarEntry(String id, String name, String title, String description, boolean unlocked,
                           String unlockType, int elementId, double costValue, int reqStatValue) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.description = description;
            this.unlocked = unlocked;
            this.unlockType = unlockType;
            this.elementId = elementId;
            this.costValue = costValue;
            this.reqStatValue = reqStatValue;
        }
    }

    private final Rectangle bounds;
    private final Rectangle leftPane;
    private final Rectangle rightPane;
    private final Rectangle btnAction;

    private final List<AvatarEntry> avatars = new ArrayList<>();
    private final List<Rectangle> itemRects = new ArrayList<>();
    private AvatarEntry selectedAvatar;

    private final BufferedImage[] fullImages = new BufferedImage[6];
    private final BufferedImage[] chibiImages = new BufferedImage[6];

    private BufferedImage itemCardImg;
    private BufferedImage itemCardSelectedImg;
    private BufferedImage stageBgImg;
    private BufferedImage badgeBgImg;
    private BufferedImage btnEquipImg;
    private BufferedImage btnEquippedImg;
    private BufferedImage btnUnlockImg;

    private int hoveredIndex = -1;
    private boolean actionHovered = false;
    private final long animStartMs = System.currentTimeMillis();

    public AvatarCollectionTab(Rectangle bounds) {
        this.bounds = new Rectangle(bounds);

        int gap = 12;
        int leftW = 256;
        int rightW = bounds.width - leftW - gap;

        this.leftPane = new Rectangle(bounds.x, bounds.y, leftW, bounds.height);
        this.rightPane = new Rectangle(bounds.x + leftW + gap, bounds.y, rightW, bounds.height);

        int actW = 216;
        int actH = 38;
        this.btnAction = new Rectangle(
                rightPane.x + (rightPane.width - actW) / 2,
                rightPane.y + rightPane.height - actH - 10,
                actW,
                actH
        );

        initEntries();
        buildItemRects();
        loadAssets();
    }

    private void initEntries() {
        avatars.clear();
        avatars.add(new AvatarEntry(
                "lumi", "Lữ Khách Lumi", "Người Khởi Hành Ánh Sáng",
                "Nhà thám hiểm trẻ mang trong mình hạt giống hy vọng đánh thức khu vườn Lumina.",
                true, "DEFAULT", 1, 0, 0
        ));
        avatars.add(new AvatarEntry(
                "fire_spirit", "Hỏa Linh Viêm Hộ", "Linh Hồn Ngọn Lửa Nguyên Sơ",
                "Bảo hộ ngọn lửa bất diệt của Đảo Lửa, truyền hơi ấm nuôi dưỡng những mầm cây rực rỡ.",
                false, "ENERGY", 1, 10.0, 0
        ));
        avatars.add(new AvatarEntry(
                "aqua_spirit", "Tinh Linh Nước", "Người Gác Suối Nguồn Băng Giá",
                "Bảo hộ dòng chảy tinh khiết của Đảo Nước, mang lại sự thanh lọc và sinh khí dồi dào.",
                false, "ENERGY", 2, 10.0, 0
        ));
        avatars.add(new AvatarEntry(
                "terra_guard", "Hộ Vệ Nham Thạch", "Chiến Binh Lôi Đình Kiên Cố",
                "Hộ vệ cổ xưa của Đảo Sét, nắm giữ sức mạnh sấm sét và nền tảng vững chắc ngàn năm.",
                false, "SEEDS", 3, 5.0, 0
        ));
        avatars.add(new AvatarEntry(
                "zephyr", "Zephyr Phong Kỵ", "Kỵ Sĩ Của Những Cơn Gió Tự Do",
                "Lãng khách cưỡi gió trên tầng không Đảo Gió, gieo rắc hạt mầm đi khắp bốn phương trời.",
                false, "ENERGY", 4, 15.0, 0
        ));
        avatars.add(new AvatarEntry(
                "sage_ancient", "Hiền Giả Cổ Đạo", "Bậc Thầy Tri Thức Đền Trung Tâm",
                "Người nắm giữ bí mật cổ thư phong ấn và nguồn linh lực tối thượng của Cây Thần.",
                false, "STATS", 0, 0, 10
        ));
        selectedAvatar = avatars.get(0);
    }

    private void buildItemRects() {
        itemRects.clear();
        int pad = 8;
        int gap = 6;
        int count = avatars.size();
        int itemW = leftPane.width - pad * 2;
        int itemH = (leftPane.height - pad * 2 - gap * (count - 1)) / count;

        for (int i = 0; i < count; i++) {
            int y = leftPane.y + pad + i * (itemH + gap);
            itemRects.add(new Rectangle(leftPane.x + pad, y, itemW, itemH));
        }
    }

    private void loadAssets() {
        String[] ids = { "lumi", "fire_spirit", "aqua_spirit", "terra_guard", "zephyr", "sage_ancient" };
        for (int i = 0; i < ids.length; i++) {
            fullImages[i] = ImageHelper.getOrLoadImage("res/avt/" + ids[i] + ".png");
            chibiImages[i] = ImageHelper.getOrLoadImage("res/avt/" + ids[i] + "_chibi.png");
        }

        itemCardImg         = loadMenuImg("item_card");
        itemCardSelectedImg = loadMenuImg("item_card_selected");
        stageBgImg          = loadMenuImg("stage_bg");
        badgeBgImg          = loadMenuImg("badge_bg");
        btnEquipImg         = loadMenuImg("btn_equip");
        btnEquippedImg      = loadMenuImg("btn_equipped");
        btnUnlockImg        = loadMenuImg("btn_unlock");
    }

    private BufferedImage loadMenuImg(String baseName) {
        BufferedImage img = ImageHelper.getOrLoadImage("res/ui/avatar_menu/" + baseName + ".png");
        if (img == null) img = ImageHelper.getOrLoadImage("res/ui/avatar_menu/" + baseName + ".jpg");
        return img;
    }

    public void syncWithPlayState(PlayState playState, boolean selectEquipped) {
        if (playState == null) return;
        String activeId = playState.getActiveAvatarId();
        for (AvatarEntry entry : avatars) {
            entry.unlocked = playState.isAvatarUnlocked(entry.id);
            if (selectEquipped && entry.id.equals(activeId)) {
                selectedAvatar = entry;
            }
        }
    }

    public void draw(Graphics2D g, PlayState playState) {
        syncWithPlayState(playState, false);
        String activeId = (playState != null) ? playState.getActiveAvatarId() : "lumi";

        drawLeftList(g, activeId);
        drawRightDetail(g, activeId);
    }

    private void drawGlassPanel(Graphics2D g, Rectangle r, Color fill, Color border, float strokeW, int arc) {
        Stroke old = g.getStroke();
        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setStroke(new BasicStroke(strokeW));
        g.setColor(border);
        g.drawRoundRect(r.x, r.y, r.width, r.height, arc, arc);
        g.setStroke(old);
    }

    private void drawLeftList(Graphics2D g, String activeId) {
        drawGlassPanel(g, leftPane, new Color(12, 22, 34, 200), new Color(120, 145, 180, 110), 1.2f, 14);

        for (int i = 0; i < avatars.size(); i++) {
            AvatarEntry av = avatars.get(i);
            Rectangle r = itemRects.get(i);
            boolean isSelected = (av == selectedAvatar);
            boolean isHovered = (i == hoveredIndex);
            boolean isEquipped = av.id.equals(activeId);

            int exp = isHovered && !isSelected ? 2 : 0;
            Rectangle dr = new Rectangle(r.x - exp, r.y - exp / 2, r.width + exp * 2, r.height + exp);

            BufferedImage cardImg = isSelected ? itemCardSelectedImg : itemCardImg;
            if (cardImg != null) {
                g.drawImage(cardImg, dr.x, dr.y, dr.width, dr.height, null);
            } else {
                Color bg = isSelected ? new Color(32, 76, 86, 225)
                        : (isHovered ? new Color(24, 44, 62, 210) : new Color(16, 30, 44, 195));
                Color border = isSelected ? new Color(255, 220, 120)
                        : (isEquipped ? new Color(85, 225, 155, 190) : new Color(100, 125, 155, 95));
                drawGlassPanel(g, dr, bg, border, isSelected ? 1.8f : 1.1f, 11);
            }

            // Căn avatar chibi nằm lọt trong ô vuông trái của item_card.png, không vẽ đè khung thừa
            int iconSize = dr.height - 14;
            int iconX = dr.x + 11;
            int iconY = dr.y + 7;
            if (cardImg == null) {
                Rectangle iconBox = new Rectangle(iconX, iconY, iconSize, iconSize);
                drawGlassPanel(g, iconBox, new Color(10, 18, 28, 220),
                        isSelected ? new Color(255, 215, 110, 210) : new Color(110, 135, 165, 110), 1.2f, 9);
            }

            if (chibiImages[i] != null) {
                drawImageFit(g, chibiImages[i], iconX + 2, iconY + 2, iconSize - 4, iconSize - 4);
            }

            if (!av.unlocked) {
                g.setColor(new Color(8, 12, 20, 125));
                g.fillRoundRect(iconX, iconY, iconSize, iconSize, 8, 8);
            }

            int textX = iconX + iconSize + 14;
            g.setFont(LuminaTheme.fontBold(13));
            g.setColor(av.unlocked ? Color.WHITE : new Color(185, 195, 208));
            g.drawString(av.name, textX, dr.y + 21);

            g.setFont(LuminaTheme.fontPlain(11));
            if (isEquipped) {
                g.setColor(new Color(95, 250, 165));
                g.drawString("• Đang trang bị", textX, dr.y + 39);
            } else if (av.unlocked) {
                g.setColor(new Color(115, 225, 255));
                g.drawString("• Đã sở hữu", textX, dr.y + 39);
            } else {
                g.setColor(new Color(145, 158, 175));
                g.drawString("• Chưa mở khóa", textX, dr.y + 39);
            }
        }
    }

    private void drawRightDetail(Graphics2D g, String activeId) {
        drawGlassPanel(g, rightPane, new Color(12, 22, 34, 200), new Color(120, 145, 180, 110), 1.2f, 14);
        if (selectedAvatar == null) return;

        int idx = getEntryIndex(selectedAvatar.id);
        double sec = (System.currentTimeMillis() - animStartMs) / 1000.0;

        int stageX = rightPane.x + 14;
        int stageY = rightPane.y + 10;
        int stageW = rightPane.width - 28;
        int stageH = 152;
        Rectangle stageRect = new Rectangle(stageX, stageY, stageW, stageH);

        if (stageBgImg != null) {
            g.drawImage(stageBgImg, stageRect.x, stageRect.y, stageRect.width, stageRect.height, null);
        } else {
            drawGlassPanel(g, stageRect, new Color(10, 20, 32, 225), new Color(130, 155, 190, 100), 1.2f, 12);
        }

        Color aura = getElementAuraColor(selectedAvatar);
        int cx = stageRect.x + stageRect.width / 2;
        int cy = stageRect.y + stageRect.height / 2 + 2;
        int glowR = (int) (72 + Math.sin(sec * 3.0) * 5);

        Composite oldComp = g.getComposite();
        RadialGradientPaint rgp = new RadialGradientPaint(
                new Point2D.Float(cx, cy),
                glowR,
                new float[]{ 0.0f, 0.6f, 1.0f },
                new Color[]{
                    new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 145),
                    new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 45),
                    new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 0)
                }
        );
        g.setPaint(rgp);
        g.fillOval(cx - glowR, cy - glowR, glowR * 2, glowR * 2);

        if (stageBgImg == null) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
            g.setColor(aura);
            Stroke oldStroke = g.getStroke();
            g.setStroke(new BasicStroke(1.6f));
            g.drawOval(cx - 56, stageRect.y + stageRect.height - 28, 112, 18);
            g.setStroke(oldStroke);
        }
        g.setComposite(oldComp);

        int bob = (int) Math.round(Math.sin(sec * 2.6) * 4);
        BufferedImage art = (fullImages[idx] != null) ? fullImages[idx] : chibiImages[idx];
        if (art != null) {
            int artMaxW = (int) Math.round((stageRect.width - 40) * 0.75);
            int artMaxH = (int) Math.round((stageRect.height - 18) * 0.75);
            int artX = stageRect.x + (stageRect.width - artMaxW) / 2;
            int artY = stageRect.y + (stageRect.height - artMaxH) / 2 - 2 + bob;
            drawImageFit(g, art, artX, artY, artMaxW, artMaxH);
        }

        String elemBadge = getElementBadgeText(selectedAvatar);
        g.setFont(LuminaTheme.fontBold(11));
        FontMetrics fmBadge = g.getFontMetrics();
        int badgeW = fmBadge.stringWidth(elemBadge) + 20;
        int badgeH = 22;
        Rectangle badgeRect = new Rectangle(stageRect.x + stageRect.width - badgeW - 8, stageRect.y + 8, badgeW, badgeH);

        if (badgeBgImg != null) {
            g.drawImage(badgeBgImg, badgeRect.x, badgeRect.y, badgeRect.width, badgeRect.height, null);
        } else {
            drawGlassPanel(g, badgeRect, new Color(14, 24, 36, 235), aura, 1.2f, 8);
        }
        LuminaTheme.drawCenteredText(g, elemBadge, badgeRect, aura);

        int textLeft = rightPane.x + 16;
        int textMaxW = rightPane.width - 32;
        int nameY = stageRect.y + stageRect.height + 22;

        g.setFont(LuminaTheme.fontBold(17));
        LuminaTheme.drawShadowedText(g, selectedAvatar.name, textLeft, nameY, LuminaTheme.TEXT_GOLD);

        g.setFont(LuminaTheme.fontItalic(12));
        g.setColor(aura);
        g.drawString(selectedAvatar.title, textLeft, nameY + 17);

        g.setFont(LuminaTheme.fontPlain(12));
        g.setColor(new Color(225, 236, 245));
        drawWrappedText(g, selectedAvatar.description, textLeft, nameY + 35, textMaxW, 16);

        Rectangle condBox = new Rectangle(textLeft, btnAction.y - 38, textMaxW, 30);
        drawGlassPanel(g, condBox, new Color(10, 20, 30, 225), new Color(120, 145, 175, 100), 1.1f, 8);

        g.setFont(LuminaTheme.fontBold(12));
        if (selectedAvatar.unlocked) {
            LuminaTheme.drawCenteredText(g, "Trạng thái: Sẵn sàng xuất hành cùng bạn", condBox, new Color(110, 248, 165));
        } else {
            LuminaTheme.drawCenteredText(g, getUnlockRequirementText(selectedAvatar), condBox, new Color(255, 210, 105));
        }

        boolean isEquipped = selectedAvatar.id.equals(activeId);
        int exp = (actionHovered && (!selectedAvatar.unlocked || !isEquipped)) ? 4 : 0;
        Rectangle actRect = new Rectangle(btnAction.x - exp, btnAction.y - exp / 2, btnAction.width + exp * 2, btnAction.height + exp);

        BufferedImage actImg = !selectedAvatar.unlocked ? btnUnlockImg : (isEquipped ? btnEquippedImg : btnEquipImg);
        if (actImg != null) {
            g.drawImage(actImg, actRect.x, actRect.y, actRect.width, actRect.height, null);
        } else {
            Color bgCol = !selectedAvatar.unlocked ? new Color(185, 110, 25, 235)
                    : (isEquipped ? new Color(36, 52, 66, 225) : new Color(32, 125, 92, 235));
            Color bdCol = (actionHovered && (!selectedAvatar.unlocked || !isEquipped))
                    ? new Color(255, 230, 130) : new Color(210, 175, 95);
            drawGlassPanel(g, actRect, bgCol, bdCol, 1.6f, 11);

            g.setFont(LuminaTheme.fontBold(13));
            String label = !selectedAvatar.unlocked ? "MỞ KHÓA NGAY" : (isEquipped ? "ĐANG TRANG BỊ" : "TRANG BỊ");
            LuminaTheme.drawCenteredText(g, label, actRect, isEquipped && selectedAvatar.unlocked ? LuminaTheme.TEXT_SECONDARY : Color.WHITE);
        }
    }

    private Color getElementAuraColor(AvatarEntry av) {
        if ("sage_ancient".equals(av.id)) return new Color(255, 220, 110);
        return switch (av.elementId) {
            case 1 -> new Color(255, 145, 75);
            case 2 -> new Color(95, 205, 255);
            case 3 -> new Color(205, 145, 255);
            case 4 -> new Color(105, 248, 195);
            default -> new Color(255, 220, 120);
        };
    }

    private String getElementBadgeText(AvatarEntry av) {
        if ("sage_ancient".equals(av.id)) return "Hệ Cổ Đạo";
        return switch (av.elementId) {
            case 1 -> "Hệ Lửa";
            case 2 -> "Hệ Nước";
            case 3 -> "Hệ Đất";
            case 4 -> "Hệ Gió";
            default -> "Tự Do";
        };
    }

    private String getUnlockRequirementText(AvatarEntry av) {
        return switch (av.unlockType) {
            case "ENERGY" -> "Mở khóa: Cần " + (int) av.costValue + " NL nguyên tố " + getElementName(av.elementId);
            case "SEEDS"  -> "Mở khóa: Cần " + (int) av.costValue + " Hạt giống " + getElementName(av.elementId);
            case "STATS"  -> "Mở khóa: Trồng tích lũy đủ " + av.reqStatValue + " cây";
            default       -> "Mặc định";
        };
    }

    private String getElementName(int elementId) {
        return switch (elementId) {
            case 1 -> "Lửa";
            case 2 -> "Nước";
            case 3 -> "Đất";
            case 4 -> "Gió";
            default -> "";
        };
    }

    private int getEntryIndex(String id) {
        for (int i = 0; i < avatars.size(); i++) {
            if (avatars.get(i).id.equals(id)) return i;
        }
        return 0;
    }

    private void drawImageFit(Graphics2D g, BufferedImage img, int x, int y, int w, int h) {
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) return;
        double scale = Math.min((double) w / img.getWidth(), (double) h / img.getHeight());
        int dw = (int) Math.round(img.getWidth() * scale);
        int dh = (int) Math.round(img.getHeight() * scale);
        g.drawImage(img, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
    }

    private void drawWrappedText(Graphics2D g, String text, int x, int y, int maxW, int lineH) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int curY = y;
        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g.drawString(line.toString(), x, curY);
                curY += lineH;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, curY);
        }
    }

    public String handleMousePressed(int x, int y, PlayState playState) {
        for (int i = 0; i < itemRects.size(); i++) {
            if (itemRects.get(i).contains(x, y)) {
                selectedAvatar = avatars.get(i);
                return "Đã chọn " + selectedAvatar.name + ".";
            }
        }

        if (selectedAvatar != null && btnAction.contains(x, y) && playState != null) {
            syncWithPlayState(playState, false);
            if (selectedAvatar.unlocked) {
                if (selectedAvatar.id.equals(playState.getActiveAvatarId())) {
                    return selectedAvatar.name + " đang được trang bị sẵn.";
                }
                if (playState.equipAvatar(selectedAvatar.id)) {
                    return "Đã trang bị " + selectedAvatar.name + "!";
                }
                return "Không thể trang bị nhân vật này.";
            }

            boolean canUnlock = false;
            if ("ENERGY".equals(selectedAvatar.unlockType)) {
                if (playState.getEnergy(selectedAvatar.elementId) >= selectedAvatar.costValue) {
                    canUnlock = playState.consumeEnergy(selectedAvatar.elementId, selectedAvatar.costValue);
                } else {
                    return "Chưa đủ " + (int) selectedAvatar.costValue + " NL " + getElementName(selectedAvatar.elementId) + "!";
                }
            } else if ("SEEDS".equals(selectedAvatar.unlockType)) {
                if (playState.getSeeds(selectedAvatar.elementId) >= (int) selectedAvatar.costValue) {
                    canUnlock = playState.consumeSeeds(selectedAvatar.elementId, (int) selectedAvatar.costValue);
                } else {
                    return "Chưa đủ " + (int) selectedAvatar.costValue + " Hạt giống " + getElementName(selectedAvatar.elementId) + "!";
                }
            } else if ("STATS".equals(selectedAvatar.unlockType)) {
                PlayerStats stats = playState.getPlayerStats();
                if (stats != null && stats.getTotalPlantsPlanted() >= selectedAvatar.reqStatValue) {
                    canUnlock = true;
                } else {
                    return "Cần trồng tích lũy đủ " + selectedAvatar.reqStatValue + " cây để mở khóa!";
                }
            }

            if (canUnlock && playState.unlockAvatar(selectedAvatar.id)) {
                selectedAvatar.unlocked = true;
                playState.equipAvatar(selectedAvatar.id);
                return "Mở khóa và trang bị thành công " + selectedAvatar.name + "!";
            }
        }
        return null;
    }

    public void handleMouseMoved(int x, int y) {
        hoveredIndex = -1;
        for (int i = 0; i < itemRects.size(); i++) {
            if (itemRects.get(i).contains(x, y)) {
                hoveredIndex = i;
                break;
            }
        }
        actionHovered = btnAction.contains(x, y);
    }
}