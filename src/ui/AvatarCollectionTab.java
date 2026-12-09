package ui;

import core.AssetPaths;
import data.AvatarType;
import data.ElementType;
import data.PlayerProgress;
import data.PlayerStats;
import util.ImageLoader;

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

/*
 * =============================================================================
 * LỚP: AvatarCollectionTab (Tab Bộ Sưu Tập 6 nhân vật trong cửa sổ Hồ Sơ)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Chia màn hình làm 2 cột: bên trái là danh sách 6 nhân vật,
 *   bên phải là sân khấu hào quang trưng bày ảnh toàn thân nhân vật đang chọn kèm
 *   mô tả, điều kiện mở khóa và nút Mở Khóa / Trang Bị.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & DRY — không viết cứng dữ liệu nhân vật
 *   mà duyệt trực tiếp Enum AvatarType.values() để dựng giao diện và xử lý mở khóa.
 * - Thứ tự đọc tiếp theo: Mở ui/PlayerStatsTab.java để xem tab thứ 2 của AvatarState.
 * =============================================================================
 */
public class AvatarCollectionTab {

    private static final AvatarType[] AVATARS = AvatarType.values();

    private final Rectangle leftPane;
    private final Rectangle rightPane;
    private final Rectangle btnAction;

    private final List<Rectangle> itemRects = new ArrayList<>();
    private AvatarType selectedAvatar = AvatarType.LUMI;

    private final BufferedImage[] fullImages = new BufferedImage[AVATARS.length];
    private final BufferedImage[] chibiImages = new BufferedImage[AVATARS.length];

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

        buildItemRects();
        loadAssets();
    }

    private void buildItemRects() {
        itemRects.clear();
        int pad = 8;
        int gap = 6;
        int count = AVATARS.length;
        int itemW = leftPane.width - pad * 2;
        int itemH = (leftPane.height - pad * 2 - gap * (count - 1)) / count;

        for (int i = 0; i < count; i++) {
            int y = leftPane.y + pad + i * (itemH + gap);
            itemRects.add(new Rectangle(leftPane.x + pad, y, itemW, itemH));
        }
    }

    private void loadAssets() {
        for (AvatarType avatar : AVATARS) {
            int idx = avatar.ordinal();
            fullImages[idx] = ImageLoader.getOrLoadImage(avatar.getFullImagePath());
            chibiImages[idx] = ImageLoader.getOrLoadImage(avatar.getChibiImagePath());
        }

        itemCardImg         = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("item_card"));
        itemCardSelectedImg = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("item_card_selected"));
        stageBgImg          = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("stage_bg"));
        badgeBgImg          = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("badge_bg"));
        btnEquipImg         = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("btn_equip"));
        btnEquippedImg      = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("btn_equipped"));
        btnUnlockImg        = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("btn_unlock"));
    }

    public void syncWithProgress(PlayerProgress progress, boolean selectEquipped) {
        if (progress == null) return;
        if (selectEquipped) {
            selectedAvatar = progress.getActiveAvatar();
        }
    }

    private boolean isUnlocked(AvatarType avatar, PlayerProgress progress) {
        return (progress != null) ? progress.isAvatarUnlocked(avatar.getId()) : avatar.isDefaultUnlocked();
    }

    // === VẼ DANH SÁCH TRÁI & CHI TIẾT SÂN KHẤU PHẢI ===

    public void draw(Graphics2D g, PlayerProgress progress) {
        AvatarType activeAvatar = (progress != null) ? progress.getActiveAvatar() : AvatarType.LUMI;
        drawLeftList(g, activeAvatar, progress);
        drawRightDetail(g, activeAvatar, progress);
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

    private void drawLeftList(Graphics2D g, AvatarType activeAvatar, PlayerProgress progress) {
        drawGlassPanel(g, leftPane, new Color(12, 22, 34, 200), new Color(120, 145, 180, 110), 1.2f, 14);

        for (int i = 0; i < AVATARS.length; i++) {
            AvatarType av = AVATARS[i];
            Rectangle r = itemRects.get(i);
            boolean isSelected = (av == selectedAvatar);
            boolean isHovered = (i == hoveredIndex);
            boolean isEquipped = (av == activeAvatar);
            boolean unlocked = isUnlocked(av, progress);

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

            int iconSize = dr.height - 14;
            int iconX = dr.x + 11;
            int iconY = dr.y + 7;
            if (cardImg == null) {
                Rectangle iconBox = new Rectangle(iconX, iconY, iconSize, iconSize);
                drawGlassPanel(g, iconBox, new Color(10, 18, 28, 220),
                        isSelected ? new Color(255, 215, 110, 210) : new Color(110, 135, 165, 110), 1.2f, 9);
            }

            if (chibiImages[i] != null) {
                LuminaTheme.drawImageFit(g, chibiImages[i], iconX + 2, iconY + 2, iconSize - 4, iconSize - 4);
            }

            if (!unlocked) {
                g.setColor(new Color(8, 12, 20, 125));
                g.fillRoundRect(iconX, iconY, iconSize, iconSize, 8, 8);
            }

            int textX = iconX + iconSize + 14;
            g.setFont(LuminaTheme.fontBold(13));
            g.setColor(unlocked ? Color.WHITE : new Color(185, 195, 208));
            g.drawString(av.getName(), textX, dr.y + 21);

            g.setFont(LuminaTheme.fontPlain(11));
            if (isEquipped) {
                g.setColor(new Color(95, 250, 165));
                g.drawString("• Đang trang bị", textX, dr.y + 39);
            } else if (unlocked) {
                g.setColor(new Color(115, 225, 255));
                g.drawString("• Đã sở hữu", textX, dr.y + 39);
            } else {
                g.setColor(new Color(145, 158, 175));
                g.drawString("• Chưa mở khóa", textX, dr.y + 39);
            }
        }
    }

    private void drawRightDetail(Graphics2D g, AvatarType activeAvatar, PlayerProgress progress) {
        drawGlassPanel(g, rightPane, new Color(12, 22, 34, 200), new Color(120, 145, 180, 110), 1.2f, 14);
        if (selectedAvatar == null) return;

        int idx = selectedAvatar.ordinal();
        boolean unlocked = isUnlocked(selectedAvatar, progress);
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

        Color aura = selectedAvatar.getAuraColor();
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
            LuminaTheme.drawImageFit(g, art, artX, artY, artMaxW, artMaxH);
        }

        String elemBadge = selectedAvatar.getElementBadgeText();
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
        LuminaTheme.drawShadowedText(g, selectedAvatar.getName(), textLeft, nameY, LuminaTheme.TEXT_GOLD);

        g.setFont(LuminaTheme.fontItalic(12));
        g.setColor(aura);
        g.drawString(selectedAvatar.getTitle(), textLeft, nameY + 17);

        g.setFont(LuminaTheme.fontPlain(12));
        LuminaTheme.drawWrappedTextPlain(g, selectedAvatar.getDescription(), textLeft, nameY + 35, textMaxW, 16, new Color(225, 236, 245));

        Rectangle condBox = new Rectangle(textLeft, btnAction.y - 38, textMaxW, 30);
        drawGlassPanel(g, condBox, new Color(10, 20, 30, 225), new Color(120, 145, 175, 100), 1.1f, 8);

        g.setFont(LuminaTheme.fontBold(12));
        if (unlocked) {
            LuminaTheme.drawCenteredText(g, "Trạng thái: Sẵn sàng xuất hành cùng bạn", condBox, new Color(110, 248, 165));
        } else {
            LuminaTheme.drawCenteredText(g, getUnlockRequirementText(selectedAvatar), condBox, new Color(255, 210, 105));
        }

        boolean isEquipped = (selectedAvatar == activeAvatar);
        int exp = (actionHovered && (!unlocked || !isEquipped)) ? 4 : 0;
        Rectangle actRect = new Rectangle(btnAction.x - exp, btnAction.y - exp / 2, btnAction.width + exp * 2, btnAction.height + exp);

        BufferedImage actImg = !unlocked ? btnUnlockImg : (isEquipped ? btnEquippedImg : btnEquipImg);
        if (actImg != null) {
            g.drawImage(actImg, actRect.x, actRect.y, actRect.width, actRect.height, null);
        } else {
            Color bgCol = !unlocked ? new Color(185, 110, 25, 235)
                    : (isEquipped ? new Color(36, 52, 66, 225) : new Color(32, 125, 92, 235));
            Color bdCol = (actionHovered && (!unlocked || !isEquipped))
                    ? new Color(255, 230, 130) : new Color(210, 175, 95);
            drawGlassPanel(g, actRect, bgCol, bdCol, 1.6f, 11);

            g.setFont(LuminaTheme.fontBold(13));
            String label = !unlocked ? "MỞ KHÓA NGAY" : (isEquipped ? "ĐANG TRANG BỊ" : "TRANG BỊ");
            LuminaTheme.drawCenteredText(g, label, actRect, isEquipped && unlocked ? LuminaTheme.TEXT_SECONDARY : Color.WHITE);
        }
    }

    private String getUnlockRequirementText(AvatarType av) {
        return switch (av.getUnlockType()) {
            case ENERGY -> "Mở khóa: Cần " + (int) av.getCostValue() + " NL nguyên tố " + getElementName(av.getElementId());
            case SEEDS  -> "Mở khóa: Cần " + (int) av.getCostValue() + " Hạt giống " + getElementName(av.getElementId());
            case STATS  -> "Mở khóa: Trồng tích lũy đủ " + av.getReqStatValue() + " cây";
            case DEFAULT -> "Mặc định";
        };
    }

    private String getElementName(int elementId) {
        return ElementType.getDisplayNameById(elementId, "");
    }

    // === XỬ LÝ CHỌN, MỞ KHÓA & TRANG BỊ AVATAR ===

    public String handleMousePressed(int x, int y, PlayerProgress progress) {
        for (int i = 0; i < itemRects.size(); i++) {
            if (itemRects.get(i).contains(x, y)) {
                selectedAvatar = AVATARS[i];
                return "Đã chọn " + selectedAvatar.getName() + ".";
            }
        }

        if (selectedAvatar != null && btnAction.contains(x, y) && progress != null) {
            if (progress.isAvatarUnlocked(selectedAvatar.getId())) {
                if (selectedAvatar == progress.getActiveAvatar()) {
                    return selectedAvatar.getName() + " đang được trang bị sẵn.";
                }
                if (progress.equipAvatar(selectedAvatar.getId())) {
                    return "Đã trang bị " + selectedAvatar.getName() + "!";
                }
                return "Không thể trang bị nhân vật này.";
            }

            boolean canUnlock = false;
            switch (selectedAvatar.getUnlockType()) {
                case ENERGY -> {
                    if (progress.getEnergy(selectedAvatar.getElementId()) >= selectedAvatar.getCostValue()) {
                        canUnlock = progress.consumeEnergy(selectedAvatar.getElementId(), selectedAvatar.getCostValue());
                    } else {
                        return "Chưa đủ " + (int) selectedAvatar.getCostValue() + " NL " + getElementName(selectedAvatar.getElementId()) + "!";
                    }
                }
                case SEEDS -> {
                    int seedCost = (int) selectedAvatar.getCostValue();
                    if (progress.getSeeds(selectedAvatar.getElementId()) >= seedCost) {
                        canUnlock = progress.consumeSeeds(selectedAvatar.getElementId(), seedCost);
                    } else {
                        return "Chưa đủ " + seedCost + " Hạt giống " + getElementName(selectedAvatar.getElementId()) + "!";
                    }
                }
                case STATS -> {
                    PlayerStats stats = progress.getStats();
                    if (stats != null && stats.getTotalPlantsPlanted() >= selectedAvatar.getReqStatValue()) {
                        canUnlock = true;
                    } else {
                        return "Cần trồng tích lũy đủ " + selectedAvatar.getReqStatValue() + " cây để mở khóa!";
                    }
                }
                case DEFAULT -> canUnlock = true;
            }

            if (canUnlock && progress.unlockAvatar(selectedAvatar.getId())) {
                progress.equipAvatar(selectedAvatar.getId());
                return "Mở khóa và trang bị thành công " + selectedAvatar.getName() + "!";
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
