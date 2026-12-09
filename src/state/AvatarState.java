package state;

import core.AssetPaths;
import core.GamePanel;
import data.PlayerProgress;
import util.ImageLoader;
import ui.AvatarCollectionTab;
import ui.LuminaTheme;
import ui.PlayerStatsTab;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: AvatarState (Khung cửa sổ Hồ sơ người chơi: Bộ Sưu Tập Avatar & Thống Kê)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Hiện đè lên màn chơi khi người chơi bấm khung Avatar ở góc
 *   dưới trái, cho phép chuyển qua lại giữa 2 tab (xem/mở khóa/đeo nhân vật và
 *   xem bảng thống kê thành tích) rồi bấm Quay Lại để chơi tiếp.
 * - Điểm sáng OOP: Kế thừa GameState và Kết hợp (Composition) với 2 lớp tab độc lập
 *   (AvatarCollectionTab, PlayerStatsTab) để mỗi lớp chỉ lo đúng 1 phần giao diện (SRP).
 * - Thứ tự đọc tiếp theo: Mở ui/AvatarCollectionTab.java và ui/PlayerStatsTab.java.
 * =============================================================================
 */
public class AvatarState extends GameState {

    private static final int TAB_COLLECTION = 0;
    private static final int TAB_STATS      = 1;

    private final PlayState playState;

    private Rectangle popupBounds;
    private Rectangle tabCollectionBounds;
    private Rectangle tabStatsBounds;
    private Rectangle contentBounds;
    private Rectangle btnBack;

    private AvatarCollectionTab collectionTab;
    private PlayerStatsTab statsTab;

    private BufferedImage popupBgImg;
    private BufferedImage tabActiveImg;
    private BufferedImage tabInactiveImg;
    private BufferedImage btnBackImg;
    private BufferedImage statusBarImg;

    private int activeTab = TAB_COLLECTION;
    private int hoveredTab = -1;
    private boolean backHovered = false;
    private String systemMessage = "Chọn nhân vật để xem chi tiết hoặc trang bị.";

    public AvatarState(GameStateManager gsm, PlayState playState) {
        super(gsm);
        this.playState = playState;
        init();
    }

    @Override
    public void init() {
        int popupW = 676;
        int popupH = 492;
        int popupX = (GamePanel.WIDTH - popupW) / 2;   // 62
        int popupY = (GamePanel.HEIGHT - popupH) / 2; // 54
        popupBounds = new Rectangle(popupX, popupY, popupW, popupH);

        int padX = 14;
        int innerW = popupW - padX * 2; // 648

        int tabY = popupY + 12;
        int tabH = 38;
        int tabGap = 14;
        int tabW = (innerW - tabGap) / 2; // 317
        tabCollectionBounds = new Rectangle(popupX + padX, tabY, tabW, tabH);
        tabStatsBounds = new Rectangle(popupX + padX + tabW + tabGap, tabY, tabW, tabH);

        int footerH = 36;
        int footerY = popupY + popupH - footerH - 12;
        btnBack = new Rectangle(popupX + padX, footerY, 118, footerH);

        int contentY = tabY + tabH + 10;
        int contentH = footerY - contentY - 10;
        contentBounds = new Rectangle(popupX + padX, contentY, innerW, contentH);

        popupBgImg     = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("popup_bg"));
        tabActiveImg   = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("tab_active"));
        tabInactiveImg = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("tab_inactive"));
        btnBackImg     = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("btn_back"));
        statusBarImg   = ImageLoader.getOrLoadAnyExt(AssetPaths.avatarMenuBase("status_bar"));

        collectionTab = new AvatarCollectionTab(contentBounds);
        collectionTab.syncWithProgress(getProgress(), true);
        statsTab = new PlayerStatsTab(contentBounds);
    }

    private PlayerProgress getProgress() {
        return playState != null ? playState.getProgress() : null;
    }

    @Override
    public void update() {}

    // === VẼ KHUNG POPUP & CHUYỂN TAB ===

    @Override
    public void draw(Graphics2D g2) {
        if (playState != null) {
            playState.draw(g2);
        } else {
            g2.setColor(LuminaTheme.BG_DEEP_TEAL);
            g2.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);
        }

        Graphics2D g = (Graphics2D) g2.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            g.setColor(new Color(6, 10, 18, 225));
            g.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);

            if (popupBgImg != null) {
                g.drawImage(popupBgImg, 0, 0, GamePanel.WIDTH, GamePanel.HEIGHT, null);
            } else {
                LuminaTheme.drawOrnateFrame(
                        g, popupBounds,
                        LuminaTheme.BG_DEEP_TEAL,
                        LuminaTheme.BORDER_GOLD,
                        LuminaTheme.BORDER_GOLD_DIM,
                        18
                );
            }

            drawTabButton(g, tabCollectionBounds, "BỘ SƯU TẬP AVATAR",
                    activeTab == TAB_COLLECTION, hoveredTab == TAB_COLLECTION);
            drawTabButton(g, tabStatsBounds, "THỐNG KÊ & NGUYÊN TỐ",
                    activeTab == TAB_STATS, hoveredTab == TAB_STATS);

            if (activeTab == TAB_COLLECTION) {
                collectionTab.draw(g, getProgress());
            } else {
                statsTab.draw(g, getProgress());
            }

            drawFooter(g);
        } finally {
            g.dispose();
        }
    }

    private void drawTabButton(Graphics2D g, Rectangle r, String label, boolean isActive, boolean isHovered) {
        int exp = (!isActive && isHovered) ? 2 : 0;
        Rectangle dr = new Rectangle(r.x - exp, r.y - exp / 2, r.width + exp * 2, r.height + exp);

        BufferedImage slotImg = isActive ? tabActiveImg : tabInactiveImg;
        if (slotImg != null) {
            g.drawImage(slotImg, dr.x, dr.y, dr.width, dr.height, null);
        } else {
            Color fill = isActive
                    ? new Color(28, 92, 82, 235)
                    : (isHovered ? new Color(24, 46, 58, 220) : new Color(14, 28, 38, 210));
            Color border = isActive
                    ? new Color(255, 220, 125)
                    : (isHovered ? new Color(180, 160, 105) : new Color(110, 125, 145, 140));
            g.setColor(fill);
            g.fillRoundRect(dr.x, dr.y, dr.width, dr.height, 12, 12);
            g.setStroke(new BasicStroke(isActive ? 1.8f : 1.2f));
            g.setColor(border);
            g.drawRoundRect(dr.x, dr.y, dr.width, dr.height, 12, 12);
            g.setStroke(new BasicStroke(1f));
        }

        g.setFont(LuminaTheme.fontBold(13));
        Color textCol = isActive ? new Color(255, 232, 145) : new Color(185, 202, 212);
        Rectangle textRect = new Rectangle(dr.x, dr.y + 4, dr.width, dr.height);
        LuminaTheme.drawCenteredText(g, label, textRect, textCol);
    }

    private void drawFooter(Graphics2D g) {
        int exp = backHovered ? 3 : 0;
        Rectangle drawBack = new Rectangle(btnBack.x - exp, btnBack.y - exp / 2, btnBack.width + exp * 2, btnBack.height + exp);

        if (btnBackImg != null) {
            g.drawImage(btnBackImg, drawBack.x, drawBack.y, drawBack.width, drawBack.height, null);
        } else {
            Color bg = backHovered ? new Color(180, 56, 56, 240) : new Color(142, 42, 46, 230);
            g.setColor(bg);
            g.fillRoundRect(drawBack.x, drawBack.y, drawBack.width, drawBack.height, 12, 12);
            g.setStroke(new BasicStroke(1.5f));
            g.setColor(backHovered ? new Color(255, 225, 130) : new Color(210, 170, 95));
            g.drawRoundRect(drawBack.x, drawBack.y, drawBack.width, drawBack.height, 12, 12);
            g.setStroke(new BasicStroke(1f));

            g.setFont(LuminaTheme.fontBold(12));
            LuminaTheme.drawCenteredText(g, "QUAY LẠI", drawBack, Color.WHITE);
        }

        int statusX = btnBack.x + btnBack.width + 12;
        int statusW = (popupBounds.x + popupBounds.width - 14) - statusX;
        Rectangle statusRect = new Rectangle(statusX, btnBack.y, statusW, btnBack.height);

        if (statusBarImg != null) {
            g.drawImage(statusBarImg, statusRect.x, statusRect.y, statusRect.width, statusRect.height, null);
        } else {
            g.setColor(new Color(12, 22, 34, 210));
            g.fillRoundRect(statusRect.x, statusRect.y, statusRect.width, statusRect.height, 10, 10);
            g.setColor(new Color(120, 145, 175, 110));
            g.drawRoundRect(statusRect.x, statusRect.y, statusRect.width, statusRect.height, 10, 10);
        }

        // Dịch chữ sang phải (x + 28) để né ngôi sao trang trí bên trái của status_bar.png
        g.setFont(LuminaTheme.fontPlain(11));
        FontMetrics fm = g.getFontMetrics();
        String fullText = "Hệ thống: " + systemMessage;
        String safeText = LuminaTheme.truncateToWidth(fm, fullText, statusW - 50);
        LuminaTheme.drawShadowedText(g, safeText, statusRect.x + 36,
                statusRect.y + (statusRect.height + fm.getAscent() - fm.getDescent()) / 2,
                new Color(255, 228, 140));
    }

    private void closePopup() {
        if (playState != null) {
            playState.resetStatsTimer();
            gsm.resumePlayState(playState);
        }
    }

    // === XỬ LÝ CLICK & HOVER ===

    @Override
    public void mousePressed(int x, int y) {
        if (btnBack.contains(x, y)) {
            closePopup();
            return;
        }

        if (tabCollectionBounds.contains(x, y)) {
            activeTab = TAB_COLLECTION;
            systemMessage = "Đang xem Bộ Sưu Tập Avatar.";
            return;
        }

        if (tabStatsBounds.contains(x, y)) {
            activeTab = TAB_STATS;
            systemMessage = "Đang xem Thống Kê & Tiến Độ Nguyên Tố.";
            return;
        }

        if (activeTab == TAB_COLLECTION && contentBounds.contains(x, y)) {
            String feedback = collectionTab.handleMousePressed(x, y, getProgress());
            if (feedback != null) {
                systemMessage = feedback;
            }
        }
    }

    @Override
    public void mouseMoved(int x, int y) {
        backHovered = btnBack.contains(x, y);

        hoveredTab = -1;
        if (tabCollectionBounds.contains(x, y)) hoveredTab = TAB_COLLECTION;
        else if (tabStatsBounds.contains(x, y)) hoveredTab = TAB_STATS;

        if (activeTab == TAB_COLLECTION) {
            collectionTab.handleMouseMoved(x, y);
        }
    }
}