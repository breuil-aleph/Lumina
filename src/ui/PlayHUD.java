package ui;

import core.AssetPaths;
import core.GamePanel;
import data.AvatarType;
import data.ElementType;
import data.PlayerProgress;
import util.ImageLoader;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: PlayHUD (Bảng điều khiển cố định 4 góc màn hình khi đang chơi)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Hiển thị liên tục các thông tin và nút bấm quan trọng nhất
 *   ở 4 góc màn hình 800x600: kho Năng Lượng & Hạt Giống 4 hệ (trên trái),
 *   nút Sách Phép & Cài đặt (trên phải), Avatar chibi (dưới trái) và nút Gacha
 *   (dưới phải) kèm hiệu ứng phóng to nổi nhẹ khi rê chuột.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & DRY — tách hoàn toàn phần HUD ra khỏi
 *   PlayState và lấy màu chữ, tên nguyên tố, ảnh hạt giống trực tiếp từ ElementType.
 * - Thứ tự đọc tiếp theo: Mở ui/TileActionPopup.java để xem popup tương tác nổi
 *   ngay phía trên từng ô đất được chọn.
 * =============================================================================
 */
public class PlayHUD {
    private static final int MARGIN_LEFT = 10;
    private static final int MARGIN_TOP = 10;
    private static final int MARGIN_RIGHT = 12;
    private static final int ELEMENT_GAP = 10;

    private static final int TARGET_HUD_WIDTH = 335;
    private static final int DEFAULT_HUD_HEIGHT = 104;
    private static final int SEED_ICON_SIZE = 22;
    private static final int TOP_BTN_SIZE = 54;

    private static final int AVATAR_BOX_SIZE = 103;
    private static final int AVATAR_PAD = 15;
    private static final int AVATAR_MARGIN = 8;
    private static final int GACHA_BTN_SIZE = 130;
    private static final int GACHA_MARGIN = 8;

    private static final float HOVER_SPEED = 0.25f;
    private static final double HOVER_SCALE = 0.10;
    private static final int HOVER_LIFT = 6;

    private final BufferedImage resourceHudImg;
    private final BufferedImage btnSettingImg;
    private final BufferedImage btnBookImg;
    private final BufferedImage avatarFrameImg;
    private final BufferedImage gachaBtnImg;
    private final BufferedImage[] seedImages = new BufferedImage[5];
    private final BufferedImage[] avatarChibiImages = new BufferedImage[AvatarType.values().length];

    private final Rectangle hudBounds;
    private final Rectangle settingBounds;
    private final Rectangle bookBounds;
    private final Rectangle avatarFrameBounds;
    private final Rectangle btnAvatar;
    private final Rectangle btnGacha;

    private int mouseX = -1;
    private int mouseY = -1;
    private float avatarHoverAnim = 0f;
    private float gachaHoverAnim = 0f;
    private boolean bookVisible = false;

    public PlayHUD() {
        this.resourceHudImg = ImageLoader.trimTransparentBounds(ImageLoader.getOrLoadImage(AssetPaths.HUD_RESOURCES), 2);
        this.btnSettingImg = ImageLoader.trimTransparentBounds(ImageLoader.getOrLoadImage(AssetPaths.HUD_BTN_SETTING), 2);
        this.btnBookImg = ImageLoader.trimTransparentBounds(ImageLoader.getOrLoadImage(AssetPaths.HUD_BTN_MAGIC_BOOK), 2);
        this.avatarFrameImg = ImageLoader.getOrLoadImage(AssetPaths.HUD_AVATAR_FRAME);
        this.gachaBtnImg = ImageLoader.getOrLoadImage(AssetPaths.GACHA_BUTTON);

        for (ElementType elem : ElementType.values()) {
            this.seedImages[elem.getId()] = ImageLoader.trimTransparentBounds(
                    ImageLoader.getOrLoadImage(elem.getSeedPath()), 2);
        }
        for (AvatarType avatar : AvatarType.values()) {
            this.avatarChibiImages[avatar.ordinal()] = ImageLoader.getOrLoadImage(avatar.getChibiImagePath());
        }

        int hudW = TARGET_HUD_WIDTH;
        int hudH = DEFAULT_HUD_HEIGHT;
        if (resourceHudImg != null && resourceHudImg.getWidth() > 0 && resourceHudImg.getHeight() > 0) {
            double aspect = (double) resourceHudImg.getWidth() / resourceHudImg.getHeight();
            hudH = (int) Math.round((hudW / aspect) * 0.75);
        }
        this.hudBounds = new Rectangle(MARGIN_LEFT, MARGIN_TOP, hudW, hudH);

        int btnY = MARGIN_TOP + 4;
        int settingX = GamePanel.WIDTH - MARGIN_RIGHT - TOP_BTN_SIZE;
        int bookX = settingX - ELEMENT_GAP - TOP_BTN_SIZE;
        this.settingBounds = new Rectangle(settingX, btnY, TOP_BTN_SIZE, TOP_BTN_SIZE);
        this.bookBounds = new Rectangle(bookX, btnY, TOP_BTN_SIZE, TOP_BTN_SIZE);

        int frameTotalSize = AVATAR_BOX_SIZE + AVATAR_PAD * 2;
        this.avatarFrameBounds = new Rectangle(
                AVATAR_MARGIN,
                GamePanel.HEIGHT - frameTotalSize - AVATAR_MARGIN,
                frameTotalSize,
                frameTotalSize
        );
        this.btnAvatar = new Rectangle(
                avatarFrameBounds.x + AVATAR_PAD,
                avatarFrameBounds.y + AVATAR_PAD,
                AVATAR_BOX_SIZE,
                AVATAR_BOX_SIZE
        );
        this.btnGacha = new Rectangle(
                GamePanel.WIDTH - GACHA_BTN_SIZE - GACHA_MARGIN,
                GamePanel.HEIGHT - GACHA_BTN_SIZE - GACHA_MARGIN,
                GACHA_BTN_SIZE,
                GACHA_BTN_SIZE
        );
    }

    // === VẼ TOÀN BỘ THÀNH PHẦN HUD ===

    public void updateMousePos(int x, int y) {
        this.mouseX = x;
        this.mouseY = y;
    }

    public void draw(Graphics2D g2, PlayerProgress progress, boolean interactive) {
        boolean hasMagicBook = progress != null && progress.hasMagicBook();
        this.bookVisible = hasMagicBook;

        Graphics2D g = (Graphics2D) g2.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            drawAvatarButton(g, progress, interactive);
            drawGachaButton(g, interactive);
            drawResourcePanel(g, progress);
            drawSettingButton(g, interactive);
            if (hasMagicBook) {
                drawMagicBookButton(g, interactive);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawAvatarButton(Graphics2D g, PlayerProgress progress, boolean interactive) {
        boolean hovered = interactive && avatarFrameBounds.contains(mouseX, mouseY);
        float target = hovered ? 1f : 0f;
        avatarHoverAnim += (target - avatarHoverAnim) * HOVER_SPEED;
        if (Math.abs(target - avatarHoverAnim) < 0.005f) avatarHoverAnim = target;

        float a = avatarHoverAnim;
        int lift = (int) (HOVER_LIFT * a);

        int fdw = (int) (avatarFrameBounds.width * HOVER_SCALE * a);
        int fdh = (int) (avatarFrameBounds.height * HOVER_SCALE * a);
        Rectangle frameRect = new Rectangle(
                avatarFrameBounds.x - fdw / 2,
                avatarFrameBounds.y - fdh / 2 - lift,
                avatarFrameBounds.width + fdw,
                avatarFrameBounds.height + fdh
        );
        if (avatarFrameImg != null) {
            g.drawImage(avatarFrameImg, frameRect.x, frameRect.y, frameRect.width, frameRect.height, null);
        } else {
            Stroke oldS = g.getStroke();
            g.setStroke(new BasicStroke(a > 0.1f ? 4f : 3f));
            g.setColor(a > 0.1f ? new Color(255, 240, 130) : new Color(255, 215, 0, 210));
            g.drawRoundRect(frameRect.x, frameRect.y, frameRect.width, frameRect.height, 14, 14);
            g.setStroke(oldS);
        }

        int dw = (int) (btnAvatar.width * HOVER_SCALE * a);
        int dh = (int) (btnAvatar.height * HOVER_SCALE * a);
        Rectangle avatarRect = new Rectangle(
                btnAvatar.x - dw / 2,
                btnAvatar.y - dh / 2 - lift,
                btnAvatar.width + dw,
                btnAvatar.height + dh
        );

        AvatarType activeAvatar = (progress != null) ? progress.getActiveAvatar() : AvatarType.LUMI;
        BufferedImage chibiImg = avatarChibiImages[activeAvatar.ordinal()];
        if (chibiImg != null) {
            g.drawImage(chibiImg, avatarRect.x, avatarRect.y, avatarRect.width, avatarRect.height, null);
        } else {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 30));
            String activeId = activeAvatar.getId();
            String initial = activeId.isEmpty() ? "L" : activeId.substring(0, 1).toUpperCase();
            FontMetrics fm = g.getFontMetrics();
            g.drawString(
                    initial,
                    avatarRect.x + (avatarRect.width - fm.stringWidth(initial)) / 2,
                    avatarRect.y + (avatarRect.height + fm.getAscent()) / 2
            );
        }
    }

    private void drawGachaButton(Graphics2D g, boolean interactive) {
        boolean hovered = interactive && btnGacha.contains(mouseX, mouseY);
        float target = hovered ? 1f : 0f;
        gachaHoverAnim += (target - gachaHoverAnim) * HOVER_SPEED;
        if (Math.abs(target - gachaHoverAnim) < 0.005f) gachaHoverAnim = target;

        int gdw = (int) (btnGacha.width * HOVER_SCALE * gachaHoverAnim);
        int gdh = (int) (btnGacha.height * HOVER_SCALE * gachaHoverAnim);
        int gLift = (int) (HOVER_LIFT * gachaHoverAnim);

        Rectangle drawRect = new Rectangle(
                btnGacha.x - gdw / 2,
                btnGacha.y - gdh / 2 - gLift,
                btnGacha.width + gdw,
                btnGacha.height + gdh
        );

        if (gachaBtnImg != null && gachaBtnImg.getWidth() > 0 && gachaBtnImg.getHeight() > 0) {
            LuminaTheme.drawImageFit(g, gachaBtnImg, drawRect.x, drawRect.y, drawRect.width, drawRect.height);
        } else {
            g.setColor(hovered ? new Color(115, 75, 30, 245) : new Color(80, 50, 20, 230));
            g.fillRoundRect(drawRect.x, drawRect.y, drawRect.width, drawRect.height, 15, 15);
            g.setColor(hovered ? Color.WHITE : new Color(255, 215, 0));
            g.drawRoundRect(drawRect.x, drawRect.y, drawRect.width, drawRect.height, 15, 15);
            g.setFont(new Font("Arial", Font.BOLD, 16));
            g.setColor(Color.YELLOW);
            FontMetrics fm = g.getFontMetrics();
            String txt = "GACHA";
            g.drawString(
                    txt,
                    drawRect.x + (drawRect.width - fm.stringWidth(txt)) / 2,
                    drawRect.y + (drawRect.height + fm.getAscent()) / 2 - 2
            );
        }
    }

    private void drawResourcePanel(Graphics2D g, PlayerProgress progress) {
        if (resourceHudImg != null) {
            g.drawImage(resourceHudImg, hudBounds.x, hudBounds.y, hudBounds.width, hudBounds.height, null);
        } else {
            g.setColor(new Color(20, 25, 35, 230));
            g.fillRoundRect(hudBounds.x, hudBounds.y, hudBounds.width, hudBounds.height, 12, 12);
            g.setColor(new Color(255, 215, 0));
            g.drawRoundRect(hudBounds.x, hudBounds.y, hudBounds.width, hudBounds.height, 12, 12);
        }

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

        Font fontTop = new Font("Arial", Font.BOLD, 12);
        Font fontBottom = new Font("Arial", Font.BOLD, 10);

        g.setFont(fontTop);
        FontMetrics fmTop = g.getFontMetrics();
        g.setFont(fontBottom);
        FontMetrics fmBottom = g.getFontMetrics();

        int lineGap = 4;
        int totalTextH = fmTop.getHeight() + lineGap + fmBottom.getHeight();

        for (ElementType elem : ElementType.values()) {
            int elemId = elem.getId();
            int col = (elemId == 1 || elemId == 3) ? 0 : 1;
            int row = (elemId == 1 || elemId == 2) ? 0 : 1;

            int cellX = innerX + col * (cellW + dividerGapX);
            int cellY = innerY + row * (cellH + dividerGapY);

            BufferedImage seedImg = seedImages[elemId];
            if (seedImg != null && seedImg.getWidth() > 0 && seedImg.getHeight() > 0) {
                int maxIconW = Math.min(SEED_ICON_SIZE, iconSlotW - 8);
                int maxIconH = Math.min(SEED_ICON_SIZE, cellH - 10);
                double scale = Math.min(
                        (double) maxIconW / seedImg.getWidth(),
                        (double) maxIconH / seedImg.getHeight()
                );
                int drawW = Math.max(1, (int) Math.round(seedImg.getWidth() * scale));
                int drawH = Math.max(1, (int) Math.round(seedImg.getHeight() * scale));
                int iconX = cellX + (iconSlotW - drawW) / 2;
                int iconY = cellY + (cellH - drawH) / 2;
                g.drawImage(seedImg, iconX, iconY, drawW, drawH, null);
            }

            double energy = (progress != null) ? progress.getEnergy(elemId) : 0.0;
            int seeds = (progress != null) ? progress.getSeeds(elemId) : 0;
            String energyText = String.format("%s: %.1f NL", elem.getDisplayName(), energy);
            String seedText = seeds + " Hạt";

            int textX = cellX + iconSlotW + textPadLeft;
            int blockTopY = cellY + (cellH - totalTextH) / 2;
            int topBaseline = blockTopY + fmTop.getAscent();
            int bottomBaseline = blockTopY + fmTop.getHeight() + lineGap + fmBottom.getAscent();

            g.setFont(fontTop);
            LuminaTheme.drawShadowedText(g, energyText, textX, topBaseline, elem.getPrimaryColor());

            g.setFont(fontBottom);
            LuminaTheme.drawShadowedText(g, seedText, textX, bottomBaseline, new Color(235, 240, 245));
        }
    }

    private Rectangle getHoveredRect(Rectangle base, boolean interactive) {
        if (!interactive || !base.contains(mouseX, mouseY)) return base;
        int expand = 4;
        return new Rectangle(base.x - expand, base.y - expand, base.width + expand * 2, base.height + expand * 2);
    }

    private void drawSettingButton(Graphics2D g, boolean interactive) {
        boolean hovered = interactive && settingBounds.contains(mouseX, mouseY);
        Rectangle r = getHoveredRect(settingBounds, interactive);

        if (btnSettingImg != null) {
            g.drawImage(btnSettingImg, r.x, r.y, r.width, r.height, null);
        } else {
            g.setColor(hovered ? new Color(65, 105, 175, 250) : new Color(45, 75, 130, 235));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            g.setColor(hovered ? new Color(255, 230, 120) : Color.WHITE);
            g.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            g.setFont(new Font("Arial", Font.BOLD, 11));
            LuminaTheme.drawCenteredText(g, "SETTING", r, 0, Color.WHITE);
        }
    }

    private void drawMagicBookButton(Graphics2D g, boolean interactive) {
        boolean hovered = interactive && bookBounds.contains(mouseX, mouseY);
        Rectangle r = getHoveredRect(bookBounds, interactive);

        if (btnBookImg != null) {
            g.drawImage(btnBookImg, r.x, r.y, r.width, r.height, null);
        } else {
            g.setColor(hovered ? new Color(115, 45, 165, 250) : new Color(85, 30, 125, 235));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            g.setColor(hovered ? Color.WHITE : new Color(255, 215, 0));
            g.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            g.setFont(new Font("Arial", Font.BOLD, 11));
            LuminaTheme.drawCenteredText(g, "SÁCH", r, 0, new Color(255, 235, 140));
        }
    }

    // === KIỂM TRA VÙNG CLICK & TỌA ĐỘ AVATAR ===

    public boolean isSettingClicked(int x, int y) {
        return settingBounds.contains(x, y);
    }

    public boolean isMagicBookClicked(int x, int y) {
        return bookVisible && bookBounds.contains(x, y);
    }

    public boolean isAvatarClicked(int x, int y) {
        return avatarFrameBounds.contains(x, y);
    }

    public boolean isGachaClicked(int x, int y) {
        return btnGacha.contains(x, y);
    }

    public Rectangle getAvatarBounds() {
        return new Rectangle(btnAvatar);
    }
}
