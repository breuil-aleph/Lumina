package state;

import audio.SoundManager;
import core.AssetPaths;
import core.GameSettings;
import util.ImageLoader;
import ui.LuminaTheme;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;

/*
 * =============================================================================
 * LỚP: MenuState (Màn hình Menu chính — Cửa ngõ chọn New Game / Load / Settings)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là sảnh chính sau màn Intro, cho phép người chơi bắt đầu
 *   hành trình mới, tải bản lưu cũ, bật/tắt âm thanh trong hộp thoại Settings hoặc
 *   thoát trò chơi.
 * - Điểm sáng OOP: Kế thừa GameState và tái sử dụng hàm vẽ chuẩn LuminaTheme +
 *   hệ thống nạp ảnh có dự phòng (có ảnh nút thì vẽ ảnh, thiếu ảnh thì tự vẽ nút đẹp).
 * - Thứ tự đọc tiếp theo: Mở state/StoryState.java (khi chọn New Game) hoặc
 *   state/SaveLoadState.java (khi chọn Load Game).
 * =============================================================================
 */
public class MenuState extends GameState {
    private BufferedImage bgImage;

    private Rectangle btnNew, btnLoad, btnSetting, btnExit;

    private boolean hoverNew = false;
    private boolean hoverLoad = false;
    private boolean hoverSetting = false;
    private boolean hoverExit = false;

    private boolean isSettingsOpen = false;
    private Rectangle modalBox = new Rectangle(240, 80, 320, 440);
    private Rectangle modalBtnAudio = new Rectangle(285, 150, 230, 46);
    private Rectangle modalBtnShake = new Rectangle(285, 208, 230, 46);
    private Rectangle modalBtnLanguage = new Rectangle(285, 266, 230, 46);
    private Rectangle modalBtnFullscreen = new Rectangle(285, 324, 230, 46);
    private Rectangle modalBtnClose = new Rectangle(518, 92, 30, 30);
    private int lastMouseX = -1, lastMouseY = -1;
    private int timer = 0;

    public MenuState(GameStateManager gsm) {
        super(gsm);
        init();
    }

    @Override
    public void init() {
        SoundManager.setAmbientDesired(false);

        try {
            InputStream is = getClass().getResourceAsStream("/ui/menu/bg_menu.png");
            if (is != null) {
                bgImage = ImageIO.read(is);
            }
        } catch (Exception e) {
            System.err.println("Dùng nền mặc định nếu chưa có bg_menu.png");
        }
        if (bgImage == null) {
            bgImage = ImageLoader.getOrLoadImage(AssetPaths.MENU_BG);
        }

        int btnWidth = 270;
        int btnHeight = 62;
        int btnGap = 6;
        int startX = (800 - btnWidth) / 2;
        int startY = 205;

        btnNew     = new Rectangle(startX, startY, btnWidth, btnHeight);
        btnLoad    = new Rectangle(startX, startY + (btnHeight + btnGap), btnWidth, btnHeight);
        btnSetting = new Rectangle(startX, startY + (btnHeight + btnGap) * 2, btnWidth, btnHeight);
        btnExit    = new Rectangle(startX, startY + (btnHeight + btnGap) * 3, btnWidth, btnHeight);

        SoundManager.playMenuBgm();
    }

    @Override
    public void update() {
        timer++;
    }

    // === VẼ MENU CHÍNH & HỘP THOẠI SETTINGS ===

    @Override
    public void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (bgImage != null) {
            g2.drawImage(bgImage, 0, 0, 800, 600, null);
        } else {
            g2.setColor(new Color(12, 28, 22));
            g2.fillRect(0, 0, 800, 600);
        }

        g2.setColor(new Color(0, 0, 0, 100));
        g2.fillRect(0, 0, 800, 600);

        double titleFloatY = Math.sin(timer * 0.05) * 5.0;
        drawLuminaTitle(g2, "LUMINA", (int) (115 + titleFloatY));

        LuminaTheme.drawCenteredText(g2, "A Magic Garden Adventure", new Font("Arial", Font.ITALIC, 14),
                new Color(200, 240, 220), (int) (145 + titleFloatY));

        drawMenuButtonPass(g2, false);
        drawMenuButtonPass(g2, true);

        if (isSettingsOpen) {
            drawSettingsModal(g2);
        }
    }

    private void drawMenuButtonPass(Graphics2D g2, boolean hoveredPass) {
        boolean hNew = hoverNew && !isSettingsOpen;
        boolean hLoad = hoverLoad && !isSettingsOpen;
        boolean hSet = hoverSetting && !isSettingsOpen;
        boolean hExit = hoverExit && !isSettingsOpen;

        if (hNew == hoveredPass)  drawMenuImageOrFallbackButton(g2, btnNew, AssetPaths.MENU_BTN_NEWGAME, "New Game", hNew);
        if (hLoad == hoveredPass) drawMenuImageOrFallbackButton(g2, btnLoad, AssetPaths.BTN_LOAD, "Load Game", hLoad);
        if (hSet == hoveredPass)  drawMenuImageOrFallbackButton(g2, btnSetting, AssetPaths.MENU_BTN_SETTING, "Settings", hSet);
        if (hExit == hoveredPass) drawMenuImageOrFallbackButton(g2, btnExit, AssetPaths.MENU_BTN_EXIT, "Exit", hExit);
    }

    private void drawSettingsModal(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 175));
        g2.fillRect(0, 0, 800, 600);

        BufferedImage sBg = ImageLoader.getOrLoadAnyExt(AssetPaths.SETTINGS_BG);
        if (sBg != null) {
            g2.drawImage(sBg, modalBox.x, modalBox.y, modalBox.width, modalBox.height, null);
        } else {
            g2.setColor(new Color(14, 34, 28, 242));
            g2.fillRoundRect(modalBox.x, modalBox.y, modalBox.width, modalBox.height, 22, 22);
            g2.setColor(new Color(255, 215, 110));
            g2.drawRoundRect(modalBox.x, modalBox.y, modalBox.width, modalBox.height, 22, 22);
        }

        BufferedImage closeImg = ImageLoader.getOrLoadTrimmed(AssetPaths.BTN_CLOSE);
        if (closeImg != null) {
            g2.drawImage(closeImg, modalBtnClose.x, modalBtnClose.y, modalBtnClose.width, modalBtnClose.height, null);
        } else {
            g2.setColor(new Color(175, 50, 50));
            g2.fillRoundRect(modalBtnClose.x, modalBtnClose.y, modalBtnClose.width, modalBtnClose.height, 10, 10);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString("X", modalBtnClose.x + 10, modalBtnClose.y + 20);
        }

        boolean isSoundOn = SoundManager.isEnabled();
        drawMenuImageOrFallbackButton(
                g2,
                modalBtnAudio,
                isSoundOn ? AssetPaths.BTN_SOUND_ON : AssetPaths.BTN_SOUND_OFF,
                isSoundOn ? "Sound: On" : "Sound: Off",
                modalBtnAudio.contains(lastMouseX, lastMouseY)
        );

        boolean isShakeOn = GameSettings.isScreenShakeEnabled();
        drawMenuImageOrFallbackButton(
                g2,
                modalBtnShake,
                isShakeOn ? AssetPaths.BTN_SHAKE_ON : AssetPaths.BTN_SHAKE_OFF,
                isShakeOn ? "Hiệu ứng rung: On" : "Hiệu ứng rung: Off",
                modalBtnShake.contains(lastMouseX, lastMouseY)
        );

        drawMenuImageOrFallbackButton(
                g2,
                modalBtnLanguage,
                AssetPaths.BTN_LANGUAGE_VI,
                "Ngôn ngữ: Tiếng Việt",
                modalBtnLanguage.contains(lastMouseX, lastMouseY)
        );

        drawMenuImageOrFallbackButton(
                g2,
                modalBtnFullscreen,
                AssetPaths.BTN_FULLSCREEN,
                "Full Screen",
                modalBtnFullscreen.contains(lastMouseX, lastMouseY)
        );
    }

    private void drawMenuImageOrFallbackButton(Graphics2D g2, Rectangle rect, String basePath, String text, boolean isHovered) {
        BufferedImage img = ImageLoader.getOrLoadTrimmed(basePath);
        if (img != null) {
            int expandW = isHovered ? 10 : 0;
            int expandH = isHovered ? 4 : 0;
            g2.drawImage(img,
                    rect.x - expandW,
                    rect.y - expandH,
                    rect.width + expandW * 2,
                    rect.height + expandH * 2,
                    null);
            return;
        }
        drawInteractiveButton(g2, rect, text, isHovered);
    }

    private void drawLuminaTitle(Graphics2D g2, String text, int y) {
        Font font = new Font("Serif", Font.BOLD, 64);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int x = (800 - fm.stringWidth(text)) / 2;

        g2.setColor(new Color(0, 0, 0, 220));
        g2.drawString(text, x + 5, y + 5);

        g2.setColor(new Color(255, 180, 0, 150));
        g2.drawString(text, x - 2, y);
        g2.drawString(text, x + 2, y);
        g2.drawString(text, x, y - 2);
        g2.drawString(text, x, y + 2);

        g2.setColor(new Color(255, 235, 140));
        g2.drawString(text, x, y);
    }

    private void drawInteractiveButton(Graphics2D g2, Rectangle rect, String text, boolean isHovered) {
        int x = rect.x;
        int y = rect.y;
        int w = rect.width;
        int h = rect.height;

        if (isHovered) {
            int expand = 8;
            x -= expand;
            y -= expand / 2;
            w += expand * 2;
            h += expand;

            g2.setColor(new Color(255, 248, 220));
            g2.fillRoundRect(x, y, w, h, 20, 20);

            g2.setColor(new Color(255, 170, 0));
            g2.drawRoundRect(x, y, w, h, 20, 20);
            g2.drawRoundRect(x - 1, y - 1, w + 2, h + 2, 22, 22);

            g2.setFont(new Font("Arial", Font.BOLD, 22));
            g2.setColor(new Color(60, 30, 0));
        } else {
            g2.setColor(new Color(20, 45, 35, 210));
            g2.fillRoundRect(x, y, w, h, 16, 16);

            g2.setColor(new Color(90, 160, 130));
            g2.drawRoundRect(x, y, w, h, 16, 16);

            g2.setFont(new Font("Arial", Font.BOLD, 20));
            g2.setColor(new Color(230, 245, 235));
        }

        // Tự co cỡ chữ nhẹ nếu nhãn dài hơn chiều ngang nút (khi chưa gắn ảnh nút)
        int fontSize = isHovered ? 22 : 20;
        Font btnFont = new Font("Arial", Font.BOLD, fontSize);
        g2.setFont(btnFont);
        FontMetrics fm = g2.getFontMetrics();
        while (fontSize > 13 && fm.stringWidth(text) > w - 20) {
            fontSize--;
            btnFont = new Font("Arial", Font.BOLD, fontSize);
            g2.setFont(btnFont);
            fm = g2.getFontMetrics();
        }
        int textX = x + (w - fm.stringWidth(text)) / 2;
        int textY = y + ((h - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(text, textX, textY);
    }

    // === XỬ LÝ DI CHUỘT & CLICK NÚT MENU ===

    @Override
    public void mouseMoved(int x, int y) {
        this.lastMouseX = x;
        this.lastMouseY = y;
        hoverNew = btnNew.contains(x, y);
        hoverLoad = btnLoad.contains(x, y);
        hoverSetting = btnSetting.contains(x, y);
        hoverExit = btnExit.contains(x, y);
    }

    @Override
    public void mousePressed(int x, int y) {
        if (isSettingsOpen) {
            if (modalBtnClose.contains(x, y) || !modalBox.contains(x, y)) {
                isSettingsOpen = false;
                SoundManager.playClick();
            } else if (modalBtnAudio.contains(x, y)) {
                SoundManager.toggle();
                SoundManager.playClick();
            } else if (modalBtnShake.contains(x, y)) {
                GameSettings.toggleScreenShake();
                SoundManager.playClick();
                if (GameSettings.isScreenShakeEnabled()) {
                    GameSettings.triggerScreenShake(8.0, 260L);
                }
            } else if (modalBtnLanguage.contains(x, y) || modalBtnFullscreen.contains(x, y)) {
                // Nút trưng bày (chưa gán chức năng)
                SoundManager.playClick();
            }
            return;
        }

        if (btnNew.contains(x, y)) {
            SoundManager.playClick();
            gsm.startNewGameDirectly();
        } else if (btnLoad.contains(x, y)) {
            SoundManager.playClick();
            gsm.openLoadMenu();
        } else if (btnSetting.contains(x, y)) {
            isSettingsOpen = true;
            SoundManager.playClick();
        } else if (btnExit.contains(x, y)) {
            SoundManager.playClick();
            System.exit(0);
        }
    }
}