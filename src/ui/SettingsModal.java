package ui;

import audio.SoundManager;
import core.AssetPaths;
import core.GamePanel;
import util.ImageLoader;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: SettingsModal (Hộp thoại Cài đặt tạm dừng trong màn chơi)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Hiện ra khi người chơi bấm nút bánh răng góc trên phải,
 *   cung cấp 4 lựa chọn nhanh: Save Game, Load Game, bật/tắt Âm Thanh và về Main Menu.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & giao tiếp sạch bằng Enum Action —
 *   SettingsModal không gọi trực tiếp GameStateManager mà chỉ trả về giá trị Action
 *   để PlayState tự quyết định bước chuyển cảnh tiếp theo (giảm khớp nối coupling).
 * - Thứ tự đọc tiếp theo: Mở ui/IslandFogRenderer.java để xem lớp sương mù phong ấn.
 * =============================================================================
 */
public class SettingsModal {

    public enum Action {
        NONE,
        CLOSED,
        SAVE,
        LOAD,
        TOGGLE_SOUND,
        MAIN_MENU
    }

    private boolean open = false;
    private final Rectangle modalBox;
    private final Rectangle btnSave;
    private final Rectangle btnLoad;
    private final Rectangle btnSetting;
    private final Rectangle btnMainMenu;
    private final Rectangle btnClose;

    public SettingsModal() {
        int mw = 320;
        int mh = 440;
        int mx = (GamePanel.WIDTH - mw) / 2;
        int my = (GamePanel.HEIGHT - mh) / 2;
        this.modalBox = new Rectangle(mx, my, mw, mh);

        int bW = 230;
        int bH = 46;
        int bX = mx + (mw - bW) / 2;
        this.btnSave     = new Rectangle(bX, my + 70, bW, bH);
        this.btnLoad     = new Rectangle(bX, my + 128, bW, bH);
        this.btnSetting  = new Rectangle(bX, my + 186, bW, bH);
        this.btnMainMenu = new Rectangle(bX, my + 244, bW, bH);
        this.btnClose    = new Rectangle(mx + mw - 42, my + 12, 30, 30);
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        this.open = true;
    }

    // === XỬ LÝ CLICK & VẼ HỘP THOẠI SETTINGS ===

    public Action handleClick(int x, int y) {
        if (!open) {
            return Action.NONE;
        }

        if (btnClose.contains(x, y) || !modalBox.contains(x, y)) {
            open = false;
            SoundManager.playClick();
            return Action.CLOSED;
        }
        if (btnSave.contains(x, y)) {
            open = false;
            SoundManager.playClick();
            return Action.SAVE;
        }
        if (btnLoad.contains(x, y)) {
            open = false;
            SoundManager.playClick();
            return Action.LOAD;
        }
        if (btnSetting.contains(x, y)) {
            SoundManager.toggle();
            SoundManager.playClick();
            return Action.TOGGLE_SOUND;
        }
        if (btnMainMenu.contains(x, y)) {
            open = false;
            SoundManager.setAmbientDesired(false);
            SoundManager.playClick();
            return Action.MAIN_MENU;
        }
        return Action.NONE;
    }

    public void draw(Graphics2D g2, int mouseX, int mouseY) {
        if (!open) return;

        g2.setColor(new Color(0, 0, 0, 175));
        g2.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);

        BufferedImage sBg = ImageLoader.getOrLoadAnyExt(AssetPaths.SETTINGS_BG);
        if (sBg != null) {
            g2.drawImage(sBg, modalBox.x, modalBox.y, modalBox.width, modalBox.height, null);
        } else {
            Stroke oldStroke = g2.getStroke();
            g2.setColor(new Color(14, 34, 28, 242));
            g2.fillRoundRect(modalBox.x, modalBox.y, modalBox.width, modalBox.height, 22, 22);
            g2.setColor(new Color(255, 215, 110));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(modalBox.x, modalBox.y, modalBox.width, modalBox.height, 22, 22);
            g2.setStroke(oldStroke);
        }

        BufferedImage closeImg = ImageLoader.getOrLoadAnyExt(AssetPaths.BTN_CLOSE);
        if (closeImg != null) {
            g2.drawImage(closeImg, btnClose.x, btnClose.y, btnClose.width, btnClose.height, null);
        } else {
            g2.setColor(new Color(175, 50, 50));
            g2.fillRoundRect(btnClose.x, btnClose.y, btnClose.width, btnClose.height, 10, 10);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString("X", btnClose.x + 10, btnClose.y + 20);
        }

        drawModalMenuButton(g2, btnSave, AssetPaths.BTN_SAVE, "Save Game", mouseX, mouseY);
        drawModalMenuButton(g2, btnLoad, AssetPaths.BTN_LOAD, "Load Game", mouseX, mouseY);

        boolean isSoundOn = SoundManager.isEnabled();
        drawModalMenuButton(
                g2,
                btnSetting,
                isSoundOn ? AssetPaths.BTN_SOUND_ON : AssetPaths.BTN_SOUND_OFF,
                isSoundOn ? "Sound: On" : "Sound: Off",
                mouseX,
                mouseY
        );

        drawModalMenuButton(g2, btnMainMenu, AssetPaths.BTN_MAINMENU, "Main Menu", mouseX, mouseY);
    }

    private void drawModalMenuButton(
            Graphics2D g2,
            Rectangle r,
            String baseImgPath,
            String text,
            int mouseX,
            int mouseY
    ) {
        boolean hovered = r.contains(mouseX, mouseY);
        int exp = hovered ? 8 : 0;
        int x = r.x - exp;
        int y = r.y - exp / 2;
        int w = r.width + exp * 2;
        int h = r.height + exp;

        BufferedImage btnImg = ImageLoader.getOrLoadAnyExt(baseImgPath);
        if (btnImg != null) {
            g2.drawImage(btnImg, x, y, w, h, null);
            return;
        }

        if (hovered) {
            g2.setColor(new Color(255, 248, 220));
            g2.fillRoundRect(x, y, w, h, 20, 20);
            g2.setColor(new Color(255, 170, 0));
            g2.drawRoundRect(x, y, w, h, 20, 20);
            g2.drawRoundRect(x - 1, y - 1, w + 2, h + 2, 22, 22);
            g2.setFont(new Font("Arial", Font.BOLD, 20));
            g2.setColor(new Color(60, 30, 0));
        } else {
            g2.setColor(new Color(20, 45, 35, 210));
            g2.fillRoundRect(x, y, w, h, 16, 16);
            g2.setColor(new Color(90, 160, 130));
            g2.drawRoundRect(x, y, w, h, 16, 16);
            g2.setFont(new Font("Arial", Font.BOLD, 18));
            g2.setColor(new Color(230, 245, 235));
        }

        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + ((h - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(text, tx, ty);
    }
}
