package state;

import core.AssetPaths;
import data.AvatarType;
import data.ElementType;
import data.SaveData;
import data.SaveManager;
import util.ImageLoader;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: SaveLoadState (Màn hình Lưu & Tải hành trình với 3 khe lưu Slot 1 - 3)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "tủ hồ sơ 3 ngăn" cho phép người chơi lưu tiến trình
 *   đang chơi (MODE_SAVE) hoặc chọn 1 bản lưu cũ để tiếp tục (MODE_LOAD), kèm xem
 *   trước ảnh Avatar, thời gian lưu, số đảo đã mở và tài nguyên 4 hệ ngay trên thẻ.
 * - Điểm sáng OOP: Kế thừa GameState và tái sử dụng cùng 1 màn hình cho 2 chế độ
 *   Save/Load nhờ biến mode; ủy quyền hoàn toàn việc đọc/ghi file cho SaveManager.
 * - Thứ tự đọc tiếp theo: Mở ui/LuminaTheme.java để bước vào package giao diện ui/.
 * =============================================================================
 */
public class SaveLoadState extends GameState {
    public static final int MODE_SAVE = 1;
    public static final int MODE_LOAD = 2;

    private int mode;
    private PlayState playStateRef;

    private Rectangle[] slotBoxes = new Rectangle[4];
    private SaveData[] slotPreviews = new SaveData[4];
    private Rectangle btnBack;
    private String statusMessage = "";
    private int hoveredSlot = -1;
    private int lastMouseX = -1, lastMouseY = -1;

    private BufferedImage bgSaveLoadImg;
    private BufferedImage titleSaveImg;
    private BufferedImage titleLoadImg;
    private BufferedImage slotCardImg;
    private BufferedImage slotEmptyImg;
    private BufferedImage btnBackImg;
    private BufferedImage[] seedIcons = new BufferedImage[5];

    public SaveLoadState(GameStateManager gsm, int mode, PlayState playStateRef) {
        super(gsm);
        this.mode = mode;
        this.playStateRef = playStateRef;
        init();
    }

    @Override
    public void init() {
        int boxW = 640, boxH = 114;
        int startX = (800 - boxW) / 2;

        slotBoxes[1] = new Rectangle(startX, 128, boxW, boxH);
        slotBoxes[2] = new Rectangle(startX, 252, boxW, boxH);
        slotBoxes[3] = new Rectangle(startX, 376, boxW, boxH);

        btnBack = new Rectangle((800 - 150) / 2, 522, 150, 46);

        bgSaveLoadImg = ImageLoader.getOrLoadAnyExt(AssetPaths.SAVELOAD_BG);
        titleSaveImg  = ImageLoader.getOrLoadAnyExt(AssetPaths.SAVELOAD_TITLE_SAVE);
        titleLoadImg  = ImageLoader.getOrLoadAnyExt(AssetPaths.SAVELOAD_TITLE_LOAD);
        slotCardImg   = ImageLoader.getOrLoadAnyExt(AssetPaths.SAVELOAD_SLOT_CARD);
        slotEmptyImg  = ImageLoader.getOrLoadAnyExt(AssetPaths.SAVELOAD_SLOT_EMPTY);
        btnBackImg    = ImageLoader.getOrLoadAnyExt(AssetPaths.SAVELOAD_BTN_BACK);

        for (int i = 1; i <= 4; i++) {
            seedIcons[i] = ImageLoader.getOrLoadImage(AssetPaths.seed(i));
        }

        refreshSlotPreviews();
    }

    private void refreshSlotPreviews() {
        for (int i = 1; i <= 3; i++) {
            slotPreviews[i] = SaveManager.hasSave(i) ? SaveManager.load(i) : null;
        }
    }

    @Override
    public void update() {}

    @Override
    public void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (bgSaveLoadImg != null) {
            g2.drawImage(bgSaveLoadImg, 0, 0, 800, 600, null);
        } else {
            g2.setColor(new Color(14, 22, 34));
            g2.fillRect(0, 0, 800, 600);
        }

        BufferedImage titleImg = (mode == MODE_SAVE) ? titleSaveImg : titleLoadImg;
        if (titleImg != null && titleImg.getWidth() > 0 && titleImg.getHeight() > 0) {
            int maxW = 760, maxH = 110; // Gấp đôi kích thước cũ (540 x 68)
            double scale = Math.min((double) maxW / titleImg.getWidth(), (double) maxH / titleImg.getHeight());
            int dw = (int) Math.round(titleImg.getWidth() * scale);
            int dh = (int) Math.round(titleImg.getHeight() * scale);
            int dx = (800 - dw) / 2;
            int dy = 4 + (maxH - dh) / 2;
            g2.drawImage(titleImg, dx, dy, dw, dh, null);
        } else {
            g2.setFont(new Font("Serif", Font.BOLD, 30));
            String title = (mode == MODE_SAVE) ? "LƯU HÀNH TRÌNH" : "TIẾP TỤC HÀNH TRÌNH";
            FontMetrics fmTitle = g2.getFontMetrics();
            int titleX = (800 - fmTitle.stringWidth(title)) / 2;
            g2.setColor(new Color(0, 0, 0, 200));
            g2.drawString(title, titleX + 2, 68);
            g2.setColor(new Color(255, 230, 130));
            g2.drawString(title, titleX, 66);
        }

        // === VẼ 3 THẺ SLOT SAVE / LOAD ===

        for (int i = 1; i <= 3; i++) {
            Rectangle base = slotBoxes[i];
            boolean hovered = (hoveredSlot == i);
            int exp = hovered ? 4 : 0;
            Rectangle r = new Rectangle(base.x - exp, base.y - exp / 2, base.width + exp * 2, base.height + exp);

            boolean exists = SaveManager.hasSave(i);
            SaveData preview = slotPreviews[i];

            BufferedImage cardBg = (exists && preview != null) ? slotCardImg : slotEmptyImg;
            if (cardBg != null) {
                g2.drawImage(cardBg, r.x, r.y, r.width, r.height, null);
            } else {
                g2.setColor(exists ? new Color(24, 42, 64, 235) : new Color(22, 28, 38, 210));
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 18, 18);
                g2.setStroke(new BasicStroke(hovered ? 2.5f : 1.5f));
                g2.setColor(hovered ? new Color(255, 225, 110) : (exists ? new Color(95, 175, 235, 190) : new Color(90, 100, 120, 140)));
                g2.drawRoundRect(r.x, r.y, r.width, r.height, 18, 18);
                g2.setStroke(new BasicStroke(1f));
            }

            if (exists && preview != null) {
                // Căn Avatar nằm chính giữa tâm ô khung vuông bên trái của slot_card.png
                int avBoxSize = 62;
                int avX = r.x + 50;
                int avY = r.y + (r.height - avBoxSize) / 2;

                if (cardBg == null) {
                    g2.setColor(new Color(15, 24, 38, 220));
                    g2.fillRoundRect(avX, avY, avBoxSize, avBoxSize, 12, 12);
                    g2.setColor(new Color(255, 215, 100, 200));
                    g2.drawRoundRect(avX, avY, avBoxSize, avBoxSize, 12, 12);
                }

                String rawAvId = preview.getActiveAvatarId();
                String avId = (rawAvId != null && !rawAvId.isEmpty()) ? rawAvId : AvatarType.LUMI.getId();
                BufferedImage avImg = ImageLoader.getOrLoadImage(AssetPaths.avatarChibi(avId));
                if (avImg != null) {
                    g2.drawImage(avImg, avX + 2, avY + 2, avBoxSize - 4, avBoxSize - 4, null);
                }

                int infoX = avX + avBoxSize + 30;

                // Hàng 1: Hạ thấp xuống r.y + 39 để không chạm viền vàng trên
                g2.setFont(new Font("Arial", Font.BOLD, 16));
                g2.setColor(new Color(255, 225, 115));
                g2.drawString("SLOT " + i, infoX, r.y + 39);

                int mapCount = 0;
                for (int m = 1; m <= 4; m++) {
                    if (preview.isMapUnlocked(m)) mapCount++;
                }
                g2.setFont(new Font("Arial", Font.PLAIN, 12));
                g2.setColor(new Color(195, 225, 250));
                String timeStr = (preview.getSaveTime() != null) ? preview.getSaveTime() : "Không rõ";
                g2.drawString("Lưu lúc: " + timeStr + "  •  Đảo mở: " + mapCount + "/4  •  Nhân vật: " + avId.toUpperCase(),
                        infoX + 68, r.y + 38);

                // Hàng 2: 4 ô tài nguyên nằm gọn trong lòng khung (r.y + 48, cao 46px)
                int rightMargin = 34;
                int colWidth = (r.width - (infoX - r.x) - rightMargin) / 4;
                for (int e = 1; e <= 4; e++) {
                    int ex = infoX + (e - 1) * colWidth;
                    int ey = r.y + 48;
                    int eh = 46;

                    g2.setColor(new Color(14, 22, 34, 185));
                    g2.fillRoundRect(ex, ey, colWidth - 6, eh, 10, 10);

                    if (seedIcons[e] != null) {
                        g2.drawImage(seedIcons[e], ex + 6, ey + (eh - 22) / 2, 22, 22, null);
                    }

                    double nl = preview.getEnergyAmount(e);
                    int sd = preview.getSeedCount(e);

                    g2.setFont(new Font("Arial", Font.BOLD, 12));
                    g2.setColor(ElementType.getPrimaryColorById(e, Color.WHITE));
                    g2.drawString(ElementType.getDisplayNameById(e, "") + ": " + String.format("%.1f", nl), ex + 32, ey + 19);

                    g2.setFont(new Font("Arial", Font.PLAIN, 11));
                    g2.setColor(new Color(235, 240, 248));
                    g2.drawString(sd + " Hạt giống", ex + 32, ey + 36);
                }
            } else {
                // Slot trống căn lùi vào trong cho cân với viền khung
                g2.setFont(new Font("Arial", Font.BOLD, 17));
                g2.setColor(new Color(180, 195, 215));
                g2.drawString("SLOT " + i, r.x + 36, r.y + 50);

                g2.setFont(new Font("Arial", Font.ITALIC, 13));
                g2.setColor(new Color(145, 160, 180));
                String emptyTxt = (mode == MODE_SAVE) ? "[Trống — Bấm để lưu tiến trình vào ô này]" : "[Trống — Chưa có dữ liệu lưu]";
                g2.drawString(emptyTxt, r.x + 36, r.y + 76);
            }
        }

        if (!statusMessage.isEmpty()) {
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.setColor(new Color(255, 230, 110));
            g2.drawString(statusMessage, (800 - g2.getFontMetrics().stringWidth(statusMessage)) / 2, 502);
        }

        boolean backHover = btnBack.contains(lastMouseX, lastMouseY);
        int bExp = backHover ? 4 : 0;
        Rectangle bRect = new Rectangle(btnBack.x - bExp, btnBack.y - bExp / 2, btnBack.width + bExp * 2, btnBack.height + bExp);

        if (btnBackImg != null) {
            g2.drawImage(btnBackImg, bRect.x, bRect.y, bRect.width, bRect.height, null);
        } else {
            g2.setColor(backHover ? new Color(255, 248, 220) : new Color(20, 45, 35, 225));
            g2.fillRoundRect(bRect.x, bRect.y, bRect.width, bRect.height, 14, 14);
            g2.setColor(backHover ? new Color(255, 170, 0) : new Color(90, 160, 130));
            g2.drawRoundRect(bRect.x, bRect.y, bRect.width, bRect.height, 14, 14);

            g2.setFont(new Font("Arial", Font.BOLD, 16));
            g2.setColor(backHover ? new Color(60, 30, 0) : new Color(230, 245, 235));
            String backStr = "QUAY LẠI";
            g2.drawString(backStr, bRect.x + (bRect.width - g2.getFontMetrics().stringWidth(backStr)) / 2, bRect.y + 29);
        }
    }

    // === XỬ LÝ LƯU / TẢI KHI CLICK SLOT ===

    @Override
    public void mousePressed(int x, int y) {
        if (btnBack.contains(x, y)) {
            if (playStateRef != null) {
                playStateRef.reopenSettingsModal();
                gsm.resumePlayState(playStateRef);
            } else {
                gsm.setState(GameStateManager.MENU);
            }
            return;
        }

        for (int i = 1; i <= 3; i++) {
            if (slotBoxes[i].contains(x, y)) {
                if (mode == MODE_SAVE) {
                    if (playStateRef != null) {
                        SaveData data = playStateRef.exportSaveData();
                        boolean success = SaveManager.save(data, i);
                        statusMessage = success ? "Đã lưu hành trình vào Slot " + i + "!" : "Lỗi khi lưu dữ liệu!";
                        if (success) {
                            slotPreviews[i] = data;
                        }
                    }
                } else {
                    if (SaveManager.hasSave(i)) {
                        SaveData data = SaveManager.load(i);
                        if (data != null) {
                            gsm.loadGameFromSave(data);
                        } else {
                            slotPreviews[i] = null;
                            statusMessage = "Không thể đọc dữ liệu ở Slot " + i + "!";
                        }
                    } else {
                        slotPreviews[i] = null;
                        statusMessage = "Slot " + i + " chưa có dữ liệu để tải!";
                    }
                }
                return;
            }
        }
    }

    @Override
    public void mouseMoved(int x, int y) {
        this.lastMouseX = x;
        this.lastMouseY = y;
        hoveredSlot = -1;
        for (int i = 1; i <= 3; i++) {
            if (slotBoxes[i].contains(x, y)) {
                hoveredSlot = i;
                break;
            }
        }
    }
}