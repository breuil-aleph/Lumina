package state;

import core.GamePanel;
import ui.AvatarCollectionTab;
import ui.LuminaTheme;
import ui.PlayerStatsTab;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class AvatarState extends GameState {

    private static final int TAB_COLLECTION = 0;
    private static final int TAB_STATS      = 1;
    private static final double POPUP_BG_SCALE = 1.15;

    private final PlayState playState;

    // Khung Popup trung tâm 680x510 trên màn hình 800x600
    private Rectangle popupBounds;
    private Rectangle tabCollectionBounds;
    private Rectangle tabStatsBounds;
    private Rectangle contentBounds;
    private Rectangle btnBack;

    private AvatarCollectionTab collectionTab;
    private PlayerStatsTab statsTab;

    // 4 slot asset PNG ngoài khung (nullable - fallback Graphics2D)
    private BufferedImage popupBgImg;
    private BufferedImage tabActiveImg;
    private BufferedImage tabInactiveImg;
    private BufferedImage btnBackImg;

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
        int popupW = 680;
        int popupH = 510;
        int popupX = (GamePanel.WIDTH - popupW) / 2;   // 60
        int popupY = (GamePanel.HEIGHT - popupH) / 2; // 45
        popupBounds = new Rectangle(popupX, popupY, popupW, popupH);

        int padX = 16;
        int innerW = popupW - padX * 2; // 648

        // Thanh 2 Tab trên cùng
        int tabY = popupY + 16;
        int tabH = 38;
        int tabGap = 12;
        int tabW = (innerW - tabGap) / 2; // 318
        tabCollectionBounds = new Rectangle(popupX + padX, tabY, tabW, tabH);
        tabStatsBounds = new Rectangle(popupX + padX + tabW + tabGap, tabY, tabW, tabH);

        // Footer nút QUAY LẠI & dòng trạng thái
        int footerH = 38;
        int footerY = popupY + popupH - footerH - 14;
        btnBack = new Rectangle(popupX + padX, footerY, 120, footerH);

        // Vùng nội dung chính ở giữa
        int contentY = tabY + tabH + 10;
        int contentH = footerY - contentY - 10;
        contentBounds = new Rectangle(popupX + padX, contentY, innerW, contentH);

        // Tải các slot asset PNG tùy chọn
        popupBgImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/popup_bg.png");
        tabActiveImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/tab_active.png");
        tabInactiveImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/tab_inactive.png");
        btnBackImg = LuminaTheme.loadOptionalAsset("res/ui/avatar_menu/btn_back.png");

        collectionTab = new AvatarCollectionTab(contentBounds);
        collectionTab.syncWithPlayState(playState, true);
        statsTab = new PlayerStatsTab(contentBounds);
    }

    @Override
    public void update() {
        // Giữ PlayState tạm dừng ở nền khi mở popup
    }

    @Override
    public void draw(Graphics2D g2) {
        // 1. Vẽ PlayState đang tạm dừng ở nền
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

            // 2. Lớp phủ tối bán trong suốt (alpha ~ 190)
            g.setColor(new Color(4, 12, 15, 190));
            g.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);

            // 3. Khung Popup chính (scale ảnh nền từ tâm popupBounds)
            if (popupBgImg != null) {
                int drawW = (int) Math.round(popupBounds.width * POPUP_BG_SCALE);
                int drawH = (int) Math.round(popupBounds.height * POPUP_BG_SCALE);
                int drawX = popupBounds.x - (drawW - popupBounds.width) / 2;
                int drawY = popupBounds.y - (drawH - popupBounds.height) / 2;
                g.drawImage(popupBgImg, drawX, drawY, drawW, drawH, null);
            } else {
                LuminaTheme.drawOrnateFrame(
                        g, popupBounds,
                        LuminaTheme.BG_DEEP_TEAL,
                        LuminaTheme.BORDER_GOLD,
                        LuminaTheme.BORDER_GOLD_DIM,
                        16
                );
            }

            // 4. Hai nút chuyển Tab
            drawTabButton(g, tabCollectionBounds, "BỘ SƯU TẬP AVATAR",
                    activeTab == TAB_COLLECTION, hoveredTab == TAB_COLLECTION);
            drawTabButton(g, tabStatsBounds, "THỐNG KÊ & NGUYÊN TỐ",
                    activeTab == TAB_STATS, hoveredTab == TAB_STATS);

            // 5. Nội dung Tab đang chọn
            if (activeTab == TAB_COLLECTION) {
                collectionTab.draw(g, playState);
            } else {
                statsTab.draw(g, playState);
            }

            // 6. Footer: [QUAY LẠI] + thông báo hệ thống
            drawFooter(g);
        } finally {
            g.dispose();
        }
    }

    private void drawTabButton(Graphics2D g, Rectangle r, String label, boolean isActive, boolean isHovered) {
        BufferedImage slotImg = isActive ? tabActiveImg : tabInactiveImg;
        if (slotImg != null) {
            g.drawImage(slotImg, r.x, r.y, r.width, r.height, null);
        } else {
            Color fill = isActive
                    ? LuminaTheme.ACCENT_EMERALD
                    : (isHovered ? LuminaTheme.BG_CARD_HOVER : LuminaTheme.BG_CARD);
            Color border = isActive
                    ? LuminaTheme.BORDER_GOLD_LIGHT
                    : (isHovered ? LuminaTheme.BORDER_GOLD : LuminaTheme.BORDER_GOLD_DIM);
            LuminaTheme.drawOrnateFrame(g, r, fill, border, null, 10);
        }

        g.setFont(LuminaTheme.fontBold(13));
        Color textCol = isActive ? LuminaTheme.TEXT_GOLD : LuminaTheme.TEXT_SECONDARY;
        LuminaTheme.drawCenteredText(g, label, r, textCol);
    }

    private void drawFooter(Graphics2D g) {
        Rectangle drawBack = backHovered
                ? new Rectangle(btnBack.x - 2, btnBack.y - 2, btnBack.width + 4, btnBack.height + 4)
                : btnBack;

        if (btnBackImg != null) {
            g.drawImage(btnBackImg, drawBack.x, drawBack.y, drawBack.width, drawBack.height, null);
        } else {
            Color bg = backHovered ? new Color(175, 58, 58) : new Color(138, 42, 42);
            LuminaTheme.drawOrnateFrame(g, drawBack, bg, LuminaTheme.BORDER_GOLD, null, 10);
        }

        g.setFont(LuminaTheme.fontBold(12));
        LuminaTheme.drawCenteredText(g, "QUAY LẠI", drawBack, LuminaTheme.TEXT_PRIMARY);

        // Khung thông báo hệ thống bên phải nút QUAY LẠI
        int statusX = btnBack.x + btnBack.width + 12;
        int statusW = (popupBounds.x + popupBounds.width - 16) - statusX;
        Rectangle statusRect = new Rectangle(statusX, btnBack.y, statusW, btnBack.height);
        LuminaTheme.drawSimpleCard(g, statusRect, LuminaTheme.BG_PANEL_DARK, LuminaTheme.BORDER_GOLD_DIM, 8);

        g.setFont(LuminaTheme.fontPlain(11));
        FontMetrics fm = g.getFontMetrics();
        String fullText = "Hệ thống: " + systemMessage;
        String safeText = LuminaTheme.truncateToWidth(fm, fullText, statusW - 20);
        LuminaTheme.drawShadowedText(g, safeText, statusRect.x + 10,
                statusRect.y + (statusRect.height + fm.getAscent() - fm.getDescent()) / 2,
                LuminaTheme.TEXT_GOLD);
    }

    private void closePopup() {
        if (playState != null) {
            playState.resetStatsTimer();
            gsm.resumePlayState(playState);
        }
    }

    @Override
    public void mousePressed(int x, int y) {
        // Click ra ngoài vùng popup hoặc bấm [QUAY LẠI] để đóng overlay
        if (!popupBounds.contains(x, y) || btnBack.contains(x, y)) {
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
            String feedback = collectionTab.handleMousePressed(x, y, playState);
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