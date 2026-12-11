package ui;

import audio.SoundManager;
import core.AssetPaths;
import core.GamePanel;
import core.GameSettings;
import data.ElementType;
import data.PlayerProgress;
import data.PlayerStats;
import util.ImageLoader;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/*
 * =============================================================================
 * LỚP: GachaSystem (Cỗ máy vòng quay nguyên tố 4 Banner & Hiệu ứng nổ SSR 1%)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "cửa hàng triệu hồi" giúp người chơi tiêu Năng Lượng
 *   quay x1 hoặc x10 để tìm hạt giống, mở khóa các đảo bị phong ấn (tỉ lệ 1%) và
 *   săn cuốn Sách Thánh ở Banner 4 để phá đảo game; kèm bảng Chi Tiết và Lịch Sử.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & Đóng gói toàn bộ xác suất rơi (CUT/DROP),
 *   trạng thái 5 màn hình con và hạt pháo hoa SSR; đồng bộ tên/màu qua ElementType.
 * - Thứ tự đọc tiếp theo: Mở state/SaveLoadState.java để xem giao diện lưu/tải 3 slot.
 * =============================================================================
 */
public class GachaSystem {
    // === CẤU HÌNH HẰNG SỐ, CHI PHÍ & BẢNG XÁC SUẤT TÍCH LŨY (0..99) ===

    private static final String DIR = AssetPaths.DIR_UI_GACHA;

    private static final int ENERGY_GAP_TO_CLOSE = 45;
    private static final int RESULT_OFFSET_Y = -17;

    private static final int SCREEN_BANNERS = 0;
    private static final int SCREEN_BANNER = 1;
    private static final int SCREEN_RESULT = 2;
    private static final int SCREEN_HISTORY = 3;
    private static final int SCREEN_DETAIL = 4;

    private static final int HISTORY_MAX = 100;
    private static final int HISTORY_PER_PAGE = 20;
    private static final float HOVER_SPEED = 0.18f;
    private static final double HOVER_SCALE = 0.10;

    private static final int[] COST_X1  = { 0, 1, 1, 1, 1 };
    private static final int[] COST_X10 = { 0, 10, 10, 10, 10 };

    /*
     * BẢNG NGƯỠNG TỶ LỆ RƠI TÍCH LŨY (CUT) & VẬT PHẨM TƯƠNG ỨNG (DROP):
     * Cách đọc cực kỳ dễ hiểu (random số nguyên r từ 0 đến 99 — tổng 100 trường hợp):
     *   Ví dụ Banner 1 (Lửa): CUT = {50, 99, 100}, DROP = {0, 1, 2}
     *     - Nếu r nằm trong [0..49]  (50 số -> 50%): nhận DROP[0] = 0 (Hụt, không có gì).
     *     - Nếu r nằm trong [50..98] (49 số -> 49%): nhận DROP[1] = 1 (Hạt Lửa).
     *     - Nếu r đúng bằng 99       (1 số  ->  1%): nhận DROP[2] = 2 (Hạt Nước -> MỞ ĐẢO 2 + NỔ SSR!).
     * Tương tự với Banner 2/3/4 — mốc cuối cùng (r == 99, tức 1%) luôn là phần thưởng siêu hiếm!
     */
    private static final int[][] CUT = {
            null,
            { 50, 99, 100 },           // Banner 1 (Lửa): 50% hụt, 49% hạt Lửa, 1% hạt Nước (mở Đảo 2)
            { 70, 99, 100 },           // Banner 2 (Nước): 70% hạt Lửa, 29% hạt Nước, 1% hạt Sét (mở Đảo 3)
            { 30, 70, 99, 100 },       // Banner 3 (Sét): 30% Lửa, 40% Nước, 29% Sét, 1% hạt Gió (mở Đảo 4)
            { 20, 40, 65, 99, 100 }    // Banner 4 (Gió): 20% Lửa, 20% Nước, 25% Sét, 34% Gió, 1% Sách Phép
    };
    /** Mã vật phẩm tương ứng với từng khoảng của CUT (0 = hụt, 1..4 = hạt nguyên tố, 5 = Sách Phép). */
    private static final int[][] DROP = {
            null,
            { 0, 1, 2 },
            { 1, 2, 3 },
            { 1, 2, 3, 4 },
            { 1, 2, 3, 4, 5 }
    };

    // Lịch sử quay dùng chung trong phiên chạy (tối đa HISTORY_MAX lượt gần nhất)
    private static final java.util.ArrayDeque<int[]> history = new java.util.ArrayDeque<>();

    // === THUỘC TÍNH TRẠNG THÁI, VÙNG NÚT & HIỆU ỨNG SSR ===

    private final PlayerProgress progress;
    private final Runnable onGetMagicBook;
    private final Random random = new Random();

    private boolean open = false;
    private int screen = SCREEN_BANNERS;
    private int selected = 1;
    private String message = "";
    private int historyPage = 0;

    private int hovered = 0;
    private int lastMouseX = -1, lastMouseY = -1;
    private final float[] hoverAnim = new float[5];

    private final List<Integer> lastResults = new ArrayList<>();
    private final List<Boolean> lastRareFlags = new ArrayList<>();

    private final Rectangle btnClose = new Rectangle(716, 22, 46, 46);
    private final Rectangle btnBack = new Rectangle(38, 22, 46, 46);
    private final Rectangle btnDetail = new Rectangle(28, 530, 124, 44);
    private final Rectangle btnHistory = new Rectangle(162, 530, 124, 44);
    private final Rectangle btnPrev = new Rectangle(280, 530, 100, 34);
    private final Rectangle btnNext = new Rectangle(420, 530, 100, 34);
    private final Rectangle[] bars = new Rectangle[5];
    private final Rectangle bannerBox = new Rectangle(130, 110, 540, 380);
    private final Rectangle btnX1 = new Rectangle(190, 395, 180, 58);
    private final Rectangle btnX10 = new Rectangle(430, 395, 180, 58);
    private final Rectangle resultBox = new Rectangle(60, 220, 680, 170);

    private boolean ssrBoomActive = false;
    private long ssrBoomStartMs = 0;
    private final List<SsrParticle> ssrParticles = new ArrayList<>();

    // === KHỞI TẠO & TRẠNG THÁI MỞ/ĐÓNG ===

    public GachaSystem(PlayerProgress progress, Runnable onGetMagicBook) {
        this.progress = progress;
        this.onGetMagicBook = onGetMagicBook;

        for (int i = 1; i <= 4; i++) {
            bars[i] = new Rectangle(150, 148 + (i - 1) * 95, 500, 80);
        }
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
        if (open) {
            this.screen = SCREEN_BANNERS;
            this.message = "";
            this.hovered = 0;
        }
    }

    private boolean isBannerLocked(int bannerId) {
        if (bannerId <= 1) return false;
        return progress == null || !progress.isIslandUnlocked(bannerId);
    }

    public void mouseMoved(int x, int y) {
        this.lastMouseX = x;
        this.lastMouseY = y;
        hovered = 0;
        if (open && screen == SCREEN_BANNERS) {
            for (int i = 1; i <= 4; i++) {
                if (!isBannerLocked(i) && bars[i].contains(x, y)) {
                    hovered = i;
                    break;
                }
            }
        }
    }

    // === XỬ LÝ SỰ KIỆN CHUỘT TRONG MODAL GACHA ===

    public boolean handleClick(int x, int y) {
        if (!open) {
            return false;
        }

        if (btnClose.contains(x, y)) {
            SoundManager.playClick();
            open = false;
            ssrBoomActive = false;
            return false;
        }

        switch (screen) {
            case SCREEN_BANNERS:
                if (btnDetail.contains(x, y)) {
                    SoundManager.playClick();
                    screen = SCREEN_DETAIL;
                    hovered = 0;
                    break;
                }
                if (btnHistory.contains(x, y)) {
                    SoundManager.playClick();
                    screen = SCREEN_HISTORY;
                    historyPage = 0;
                    hovered = 0;
                    break;
                }
                for (int i = 1; i <= 4; i++) {
                    if (bars[i].contains(x, y)) {
                        if (isBannerLocked(i)) {
                            break;
                        }
                        SoundManager.playClick();
                        selected = i;
                        screen = SCREEN_BANNER;
                        message = "";
                        break;
                    }
                }
                break;

            case SCREEN_BANNER:
                if (btnBack.contains(x, y)) {
                    SoundManager.playClick();
                    screen = SCREEN_BANNERS;
                    message = "";
                } else if (btnX1.contains(x, y)) {
                    doRoll(1);
                } else if (btnX10.contains(x, y)) {
                    doRoll(10);
                }
                break;

            case SCREEN_RESULT:
                if (ssrBoomActive && (System.currentTimeMillis() - ssrBoomStartMs) < 2400L) {
                    // Đang bùng nổ đồ hiếm/SSR: không cho skip sớm
                    return true;
                }
                SoundManager.playClick();
                ssrBoomActive = false;
                screen = SCREEN_BANNER;
                message = "";
                break;

            case SCREEN_DETAIL:
                if (btnBack.contains(x, y)) {
                    SoundManager.playClick();
                    screen = SCREEN_BANNERS;
                }
                break;

            case SCREEN_HISTORY:
                if (btnBack.contains(x, y)) {
                    SoundManager.playClick();
                    screen = SCREEN_BANNERS;
                } else if (btnPrev.contains(x, y) && historyPage > 0) {
                    SoundManager.playClick();
                    historyPage--;
                } else if (btnNext.contains(x, y)
                        && (historyPage + 1) * HISTORY_PER_PAGE < history.size()) {
                    SoundManager.playClick();
                    historyPage++;
                }
                break;
        }
        return true;
    }

    // === VẼ GIAO DIỆN 5 MÀN HÌNH CON & HIỆU ỨNG NỔ SSR ===

    public void drawModal(Graphics2D g2) {
        AffineTransform oldTx = g2.getTransform();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (GameSettings.isScreenShakeEnabled() && ssrBoomActive && screen == SCREEN_RESULT) {
            long elapsed = System.currentTimeMillis() - ssrBoomStartMs;
            if (elapsed < 1400) {
                double decay = 1.0 - (elapsed / 1400.0);
                int shake = (int) (28 * decay);
                g2.translate((random.nextDouble() * 2 - 1) * shake, (random.nextDouble() * 2 - 1) * shake);
            }
        }

        BufferedImage bg = imgAnyExt("bg");
        if (bg != null) {
            g2.drawImage(bg, 0, 0, GamePanel.WIDTH, GamePanel.HEIGHT, null);
        } else {
            g2.setColor(new Color(20, 25, 40, 245));
            g2.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);
        }

        drawHoverImageButton(g2, "close", btnClose, new Color(200, 40, 40), "X");

        switch (screen) {
            case SCREEN_BANNERS: drawBanners(g2); break;
            case SCREEN_BANNER:  drawBanner(g2); break;
            case SCREEN_RESULT:  drawResult(g2); break;
            case SCREEN_HISTORY: drawHistory(g2); break;
            case SCREEN_DETAIL:  drawDetail(g2); break;
        }

        g2.setTransform(oldTx);
    }

    private void drawBanners(Graphics2D g2) {
        BufferedImage titleGachaImg = imgAnyExt("title_gacha");

        if (titleGachaImg != null && titleGachaImg.getWidth() > 0 && titleGachaImg.getHeight() > 0) {
            int maxW = 760, maxH = 120;
            double scale = Math.min((double) maxW / titleGachaImg.getWidth(), (double) maxH / titleGachaImg.getHeight());
            int dw = (int) Math.round(titleGachaImg.getWidth() * scale);
            int dh = (int) Math.round(titleGachaImg.getHeight() * scale);
            int dx = (GamePanel.WIDTH - dw) / 2;
            int dy = 6 + (maxH - dh) / 2;
            g2.drawImage(titleGachaImg, dx, dy, dw, dh, null);
        } else {
            LuminaTheme.drawCenteredText(g2, "VÒNG QUAY NGUYÊN TỐ", new Rectangle(0, 40, GamePanel.WIDTH, 40),
                    new Font("Arial", Font.BOLD, 26), Color.YELLOW);
        }

        for (int pass = 0; pass < 2; pass++) {
            for (int i = 1; i <= 4; i++) {
                boolean locked = isBannerLocked(i);

                if (pass == 0) {
                    float target = (!locked && i == hovered) ? 1f : 0f;
                    hoverAnim[i] += (target - hoverAnim[i]) * HOVER_SPEED;
                    if (Math.abs(target - hoverAnim[i]) < 0.005f) hoverAnim[i] = target;
                }
                boolean isTop = (!locked && i == hovered);
                if ((pass == 0) == isTop) continue;

                float a = hoverAnim[i];
                Rectangle b = bars[i];

                int dw = (int) (b.width * HOVER_SCALE * a);
                int dh = (int) (b.height * HOVER_SCALE * a);
                int lift = (int) (6 * a);

                Rectangle r = new Rectangle(b.x - dw / 2, b.y - dh / 2 - lift,
                        b.width + dw, b.height + dh);

                if (a > 0.01f) {
                    g2.setColor(new Color(0, 0, 0, (int) (90 * a)));
                    g2.fillRoundRect(r.x + 4, r.y + 8, r.width, r.height, 14, 14);
                }

                if (locked) {
                    BufferedImage lockedImg = imgAnyExt("bar_" + i + "_locked");

                    if (lockedImg != null) {
                        g2.drawImage(lockedImg, r.x, r.y, r.width, r.height, null);
                    } else {
                        drawImageButton(g2, "bar_" + i + ".png", r, elementTheme(i), "Banner " + elementName(i));
                        g2.setColor(new Color(10, 12, 20, 180));
                        g2.fillRoundRect(r.x, r.y, r.width, r.height, 14, 14);
                        LuminaTheme.drawCenteredText(g2, "ĐÃ KHÓA (Cần mở Đảo " + i + ")", r,
                                new Font("Arial", Font.BOLD, 16), new Color(255, 195, 95));
                    }
                } else {
                    drawImageButton(g2, "bar_" + i + ".png", r, elementTheme(i), "Banner " + elementName(i));
                }

                if (a > 0.01f) {
                    g2.setColor(new Color(255, 230, 120, (int) (230 * a)));
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawRoundRect(r.x, r.y, r.width, r.height, 14, 14);
                    g2.setStroke(new BasicStroke(1f));
                }
            }
        }

        drawHoverImageButton(g2, "detail_btn", btnDetail, new Color(70, 70, 100), "CHI TIẾT");
        drawHoverImageButton(g2, "history_btn", btnHistory, new Color(70, 70, 100), "LỊCH SỬ");
    }

    private void drawDetail(Graphics2D g2) {
        BufferedImage detailImg = imgAnyExt("detail_bg");

        if (detailImg != null && detailImg.getWidth() > 0 && detailImg.getHeight() > 0) {
            double scale = Math.min((double) GamePanel.WIDTH / detailImg.getWidth(),
                                    (double) GamePanel.HEIGHT / detailImg.getHeight());
            int dw = (int) Math.round(detailImg.getWidth() * scale);
            int dh = (int) Math.round(detailImg.getHeight() * scale);
            int dx = (GamePanel.WIDTH - dw) / 2;
            int dy = (GamePanel.HEIGHT - dh) / 2;

            g2.drawImage(detailImg, dx, dy, dw, dh, null);
        } else {
            LuminaTheme.drawCenteredText(g2, "[Chưa có ảnh: " + DIR + "detail_bg.png]",
                    new Rectangle(0, 260, GamePanel.WIDTH, 40),
                    new Font("Arial", Font.BOLD, 18), Color.YELLOW);
        }

        drawHoverImageButton(g2, "back", btnBack, new Color(90, 90, 110), "<");
        drawHoverImageButton(g2, "close", btnClose, new Color(200, 40, 40), "X");
    }

    private void drawHistory(Graphics2D g2) {
        drawHoverImageButton(g2, "back", btnBack, new Color(90, 90, 110), "<");

        LuminaTheme.drawCenteredText(g2, "LỊCH SỬ QUAY (" + history.size() + "/" + HISTORY_MAX + ")",
                new Rectangle(0, 40, GamePanel.WIDTH, 40), new Font("Arial", Font.BOLD, 24), Color.YELLOW);

        int tx = 130, tw = 540, rowH = 20, headY = 95, rowY = 120;

        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRoundRect(tx - 10, headY - 5, tw + 20, rowH * HISTORY_PER_PAGE + 50, 14, 14);

        Font head = new Font("Arial", Font.BOLD, 14);
        g2.setFont(head);
        g2.setColor(new Color(200, 220, 255));
        g2.drawString("#", tx + 8, headY + 14);
        g2.drawString("Banner", tx + 70, headY + 14);
        g2.drawString("Vật phẩm", tx + 260, headY + 14);

        if (history.isEmpty()) {
            LuminaTheme.drawCenteredText(g2, "Chưa có lượt quay nào.", new Rectangle(0, 280, GamePanel.WIDTH, 30),
                    new Font("Arial", Font.ITALIC, 16), Color.LIGHT_GRAY);
        }

        Font row = new Font("Arial", Font.PLAIN, 14);
        g2.setFont(row);
        int idx = 0;
        int from = historyPage * HISTORY_PER_PAGE;
        int to = from + HISTORY_PER_PAGE;
        int line = 0;
        for (int[] e : history) {
            if (idx >= from && idx < to) {
                int y = rowY + line * rowH;
                if (line % 2 == 0) {
                    g2.setColor(new Color(255, 255, 255, 18));
                    g2.fillRect(tx, y, tw, rowH);
                }
                g2.setColor(Color.LIGHT_GRAY);
                g2.drawString(String.valueOf(idx + 1), tx + 8, y + 15);
                g2.setColor(elementTheme(e[0]).brighter());
                g2.drawString("Banner " + elementName(e[0]), tx + 70, y + 15);
                g2.setColor(itemColor(e[1]));
                g2.drawString(itemName(e[1]), tx + 260, y + 15);
                line++;
            }
            idx++;
            if (idx >= to) break;
        }

        int pages = Math.max(1, (history.size() + HISTORY_PER_PAGE - 1) / HISTORY_PER_PAGE);
        drawHoverImageButton(g2, "prev", btnPrev, historyPage > 0 ? new Color(70, 70, 100) : new Color(45, 45, 55), "< Trước");
        drawHoverImageButton(g2, "next", btnNext,
                (historyPage + 1) < pages ? new Color(70, 70, 100) : new Color(45, 45, 55), "Sau >");
        LuminaTheme.drawCenteredText(g2, "Trang " + (historyPage + 1) + "/" + pages,
                new Rectangle(btnPrev.x + btnPrev.width, btnPrev.y, btnNext.x - btnPrev.x - btnPrev.width, btnPrev.height),
                new Font("Arial", Font.BOLD, 13), Color.WHITE);
    }

    private String itemName(int item) {
        if (item >= 1 && item <= 4) return "Hạt Giống " + elementName(item);
        if (item == 5) return "Sách Phép";
        return "Không nhận được gì";
    }

    private Color itemColor(int item) {
        if (item == 5) return new Color(255, 215, 0);
        if (item >= 1 && item <= 4) return Color.WHITE;
        return Color.GRAY;
    }

    private void drawBanner(Graphics2D g2) {
        drawHoverImageButton(g2, "back", btnBack, new Color(90, 90, 110), "<");

        BufferedImage bb = imgAnyExt("banner_bg_" + selected);
        if (bb == null) bb = imgAnyExt("banner_bg");

        if (bb != null) {
            g2.drawImage(bb, bannerBox.x, bannerBox.y, bannerBox.width, bannerBox.height, null);
        } else {
            g2.setColor(new Color(30, 36, 55));
            g2.fillRoundRect(bannerBox.x, bannerBox.y, bannerBox.width, bannerBox.height, 20, 20);
            g2.setColor(elementTheme(selected));
            g2.drawRoundRect(bannerBox.x, bannerBox.y, bannerBox.width, bannerBox.height, 20, 20);
        }

        // Khung hiển thị số năng lượng ở góc trên bên phải, ngang hàng nút X
        int ebW = 148, ebH = 46;
        int ebX = btnClose.x - ENERGY_GAP_TO_CLOSE - ebW;
        int ebY = btnClose.y + (btnClose.height - ebH) / 2;
        Rectangle eb = new Rectangle(ebX, ebY, ebW, ebH);

        BufferedImage energyBoxImg = imgAnyExt("energy_box");

        if (energyBoxImg != null) {
            g2.drawImage(energyBoxImg, eb.x, eb.y, eb.width, eb.height, null);
        } else {
            g2.setColor(new Color(14, 20, 34, 205));
            g2.fillRoundRect(eb.x, eb.y, eb.width, eb.height, 14, 14);
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(new Color(255, 220, 120, 190));
            g2.drawRoundRect(eb.x, eb.y, eb.width, eb.height, 14, 14);
            g2.setStroke(new BasicStroke(1f));
        }

        drawItem(g2, selected, eb.x + 14, eb.y + (eb.height - 28) / 2, 28);
        g2.setFont(new Font("Arial", Font.BOLD, 16));
        g2.setColor(Color.WHITE);
        double currentEnergy = (progress != null) ? progress.getEnergy(selected) : 0.0;
        String nlText = String.format("%.1f NL", currentEnergy);
        FontMetrics fmNl = g2.getFontMetrics();
        g2.drawString(nlText, eb.x + 50, eb.y + (eb.height - fmNl.getHeight()) / 2 + fmNl.getAscent());

        drawHoverImageButton(g2, "btn_x1", btnX1, elementTheme(selected), "QUAY x1");
        drawHoverImageButton(g2, "btn_x10", btnX10, elementTheme(selected), "QUAY x10");

        if (!message.isEmpty()) {
            LuminaTheme.drawCenteredText(g2, message, new Rectangle(bannerBox.x, bannerBox.y + 345, bannerBox.width, 28),
                    new Font("Arial", Font.BOLD, 14), Color.ORANGE);
        }
    }

    private void drawHoverImageButton(Graphics2D g2, String baseName, Rectangle r, Color fallback, String label) {
        boolean hov = r.contains(lastMouseX, lastMouseY);
        int exp = hov ? 3 : 0;
        Rectangle dr = new Rectangle(r.x - exp, r.y - exp, r.width + exp * 2, r.height + exp * 2);

        BufferedImage im = imgAnyExt(baseName);
        if (im != null) {
            g2.drawImage(im, dr.x, dr.y, dr.width, dr.height, null);
        } else {
            drawImageButton(g2, baseName + ".png", dr, fallback, label);
        }
    }

    private void drawResult(Graphics2D g2) {
        drawSsrMegaBackground(g2);

        BufferedImage rb = imgAnyExt("result_bg");
        if (rb != null) {
            g2.drawImage(rb, resultBox.x, resultBox.y, resultBox.width, resultBox.height, null);
        } else {
            g2.setColor(new Color(22, 30, 48, 225));
            g2.fillRoundRect(resultBox.x, resultBox.y, resultBox.width, resultBox.height, 20, 20);
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(new Color(255, 215, 110, 190));
            g2.drawRoundRect(resultBox.x, resultBox.y, resultBox.width, resultBox.height, 20, 20);
            g2.setStroke(new BasicStroke(1f));
        }

        int n = lastResults.size();
        int icon = 48, gap = 8;
        int totalW = n * icon + (n - 1) * gap;
        int startX = resultBox.x + (resultBox.width - totalW) / 2;
        int y = resultBox.y + (resultBox.height - icon) / 2 + RESULT_OFFSET_Y;
        double sec = System.currentTimeMillis() / 1000.0;

        for (int i = 0; i < n; i++) {
            int ix = startX + i * (icon + gap);
            boolean isRareItem = (i < lastRareFlags.size() && lastRareFlags.get(i));

            if (isRareItem) {
                drawRareItemSpotlight(g2, ix, y, icon, sec);
            }

            drawItem(g2, lastResults.get(i), ix, y, icon);

            if (isRareItem) {
                g2.setColor(new Color(255, 245, 110));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(ix - 4, y - 4, icon + 8, icon + 8, 14, 14);
                g2.setStroke(new BasicStroke(1f));
                LuminaTheme.drawCenteredText(g2, "HIẾM", new Rectangle(ix - 14, y - 22, icon + 28, 18),
                        new Font("Arial", Font.BOLD, 11), new Color(255, 235, 90));
            }
        }

        LuminaTheme.drawCenteredText(g2, "[Bấm vào bất kỳ đâu để tiếp tục]", new Rectangle(0, 540, GamePanel.WIDTH, 24),
                new Font("Arial", Font.ITALIC, 13), Color.LIGHT_GRAY);

        drawSsrMegaForeground(g2);
    }

    private void drawRareItemSpotlight(Graphics2D g2, int x, int y, int size, double sec) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int glowR = (int) (size * (1.30 + 0.16 * Math.sin(sec * 6.5)));

        Composite oldComp = g2.getComposite();

        RadialGradientPaint rgp = new RadialGradientPaint(
                new Point2D.Float(cx, cy),
                glowR,
                new float[]{ 0.0f, 0.5f, 1.0f },
                new Color[]{
                    new Color(255, 252, 180, 250),
                    new Color(255, 195, 45, 165),
                    new Color(255, 140, 0, 0)
                }
        );
        g2.setPaint(rgp);
        g2.fillOval(cx - glowR, cy - glowR, glowR * 2, glowR * 2);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.75f));
        g2.setColor(new Color(255, 245, 160));
        for (int k = 0; k < 8; k++) {
            double a1 = sec * 2.6 + k * (Math.PI / 4.0);
            double a2 = a1 + 0.16;
            int rLen = (int) (size * 1.18);
            int[] px = { cx, (int) (cx + Math.cos(a1) * rLen), (int) (cx + Math.cos(a2) * rLen) };
            int[] py = { cy, (int) (cy + Math.sin(a1) * rLen), (int) (cy + Math.sin(a2) * rLen) };
            g2.fillPolygon(px, py, 3);
        }

        g2.setComposite(oldComp);
    }

    private void drawSsrMegaBackground(Graphics2D g2) {
        if (!ssrBoomActive) return;
        long elapsed = System.currentTimeMillis() - ssrBoomStartMs;
        if (elapsed > 3600) {
            ssrBoomActive = false;
            ssrParticles.clear();
            return;
        }

        int cx = GamePanel.WIDTH / 2;
        int cy = resultBox.y + resultBox.height / 2;
        Composite oldComp = g2.getComposite();

        double spin = elapsed * 0.0025;
        int rayLen = 1000;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        g2.setColor(new Color(255, 225, 70));
        for (int i = 0; i < 24; i++) {
            double a1 = spin + i * (Math.PI * 2.0 / 24.0);
            double a2 = a1 + 0.075;
            int[] px = { cx, (int) (cx + Math.cos(a1) * rayLen), (int) (cx + Math.cos(a2) * rayLen) };
            int[] py = { cy, (int) (cy + Math.sin(a1) * rayLen), (int) (cy + Math.sin(a2) * rayLen) };
            g2.fillPolygon(px, py, 3);
        }

        Stroke oldStroke = g2.getStroke();
        for (int ring = 0; ring < 3; ring++) {
            long rElapsed = elapsed - ring * 140L;
            if (rElapsed > 0 && rElapsed < 900) {
                float p = rElapsed / 900f;
                int rad = (int) (p * 650);
                float alpha = (1.0f - p) * 0.85f;
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                g2.setStroke(new BasicStroke(12f * (1.0f - p) + 2f));
                g2.setColor(ring == 1 ? new Color(100, 245, 255) : new Color(255, 230, 90));
                g2.drawOval(cx - rad, cy - rad, rad * 2, rad * 2);
            }
        }
        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }

    private void drawSsrMegaForeground(Graphics2D g2) {
        if (!ssrBoomActive) return;
        long elapsed = System.currentTimeMillis() - ssrBoomStartMs;
        Composite oldComp = g2.getComposite();
        Stroke oldStroke = g2.getStroke();

        for (int i = ssrParticles.size() - 1; i >= 0; i--) {
            SsrParticle p = ssrParticles.get(i);
            p.prevX = p.x;
            p.prevY = p.y;
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= 0.955;
            p.vy = p.vy * 0.955 + 0.22;
            p.life -= 0.016;

            if (p.life <= 0) {
                ssrParticles.remove(i);
                continue;
            }

            float alpha = (float) Math.max(0.0, Math.min(1.0, p.life / p.maxLife));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(p.color);
            int s = Math.max(2, (int) (p.size * alpha));

            if (p.shapeType == 1) {
                g2.fillRect((int) p.x - s, (int) p.y - 2, s * 2, 4);
                g2.fillRect((int) p.x - 2, (int) p.y - s, 4, s * 2);
            } else if (p.shapeType == 2) {
                g2.setStroke(new BasicStroke(Math.max(2f, s * 0.45f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine((int) p.prevX, (int) p.prevY, (int) p.x, (int) p.y);
            } else {
                g2.fillOval((int) p.x - s, (int) p.y - s, s * 2, s * 2);
                g2.setColor(Color.WHITE);
                g2.fillOval((int) p.x - s / 3, (int) p.y - s / 3, Math.max(2, s * 2 / 3), Math.max(2, s * 2 / 3));
            }
        }

        if (elapsed < 650) {
            float flashAlpha = (float) Math.pow(1.0 - (elapsed / 650.0), 1.5);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, flashAlpha));
            g2.setColor(new Color(255, 250, 210));
            g2.fillRect(-60, -60, GamePanel.WIDTH + 120, GamePanel.HEIGHT + 120);
        }

        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }

    private void drawItem(Graphics2D g2, int item, int x, int y, int size) {
        String file = item >= 1 && item <= 4 ? "seed_" + item + ".png"
                : item == 5 ? "book.png" : "none.png";
        BufferedImage im = img(file);
        if (im != null) {
            g2.drawImage(im, x, y, size, size, null);
            return;
        }
        Color c = item >= 1 && item <= 4 ? elementTheme(item) : item == 5 ? new Color(150, 90, 200) : Color.DARK_GRAY;
        g2.setColor(c);
        g2.fillOval(x, y, size, size);
        g2.setColor(Color.WHITE);
        g2.drawOval(x, y, size, size);
        String t = item >= 1 && item <= 4 ? elementName(item) : item == 5 ? "Sách" : "Hụt";
        LuminaTheme.drawCenteredText(g2, t, new Rectangle(x, y, size, size), new Font("Arial", Font.BOLD, 12), Color.WHITE);
    }

    // === NGHIỆP VỤ QUAY THƯỞNG & TÍNH TỈ LỆ HIẾM (1% SSR) ===

    /** Thực hiện gói quay x1 hoặc x10 theo đúng 4 bước kiểm tra -> thống kê -> tung ngẫu nhiên -> hiện kết quả. */
    private void doRoll(int times) {
        // [Bước 1] Kiểm tra và trừ Năng Lượng tương ứng với Banner đang chọn (không đủ thì báo lỗi và dừng)
        int cost = (times == 1) ? COST_X1[selected] : COST_X10[selected];
        if (progress == null || !progress.consumeEnergy(selected, cost)) {
            message = "Không đủ Năng Lượng! Cần " + cost + " NL " + elementName(selected) + ".";
            SoundManager.playClick();
            return;
        }
        SoundManager.playGachaRoll();

        // [Bước 2] Cộng số lượt quay vào PlayerStats để hiển thị trên tab Thống Kê
        PlayerStats stats = progress.getStats();
        if (stats != null) {
            for (int i = 0; i < times; i++) {
                stats.incrementGachaRolls();
            }
        }

        // [Bước 3] Xóa danh sách kết quả cũ rồi chạy vòng lặp quay từng lượt (rollOnce)
        ssrBoomActive = false;
        lastResults.clear();
        lastRareFlags.clear();
        for (int i = 0; i < times; i++) {
            lastResults.add(rollOnce(selected));
        }

        // [Bước 4] Chuyển sang màn hình hiển thị kết quả (nếu trúng 1% hiếm thì rollOnce đã kích hoạt nổ SSR)
        screen = SCREEN_RESULT;
    }

    /** Quay ngẫu nhiên 1 lượt theo bảng ngưỡng CUT/DROP, cộng thưởng và kích hoạt nổ SSR nếu rơi mốc 1%. */
    private int rollOnce(int element) {
        // [Bước 1] Bốc ngẫu nhiên 1 số r trong [0..99] và dò xem r rơi vào khoảng ngưỡng CUT nào
        int r = random.nextInt(100);
        int[] cut = CUT[element];
        int[] drop = DROP[element];

        int idx = 0;
        while (idx < cut.length - 1 && r >= cut[idx]) idx++;
        int item = drop[idx];
        boolean rare = (idx == cut.length - 1); // Mốc cuối cùng luôn là phần thưởng hiếm 1%
        lastRareFlags.add(rare);

        // [Bước 2] Ghi vào đầu danh sách lịch sử (tối đa 100 lượt gần nhất)
        history.addFirst(new int[] { element, item });
        while (history.size() > HISTORY_MAX) history.removeLast();

        // [Bước 3] Trao phần thưởng: Hạt giống (1..4) hoặc Sách Phép (5), và kích hoạt nổ SSR nếu là mốc hiếm
        if (item >= 1 && item <= 4) {
            progress.addSeeds(item, 1);
            if (rare) {
                progress.unlockIsland(item);
                triggerSsrMegaExplosion();
            }
        } else if (item == 5) {
            if (onGetMagicBook != null) {
                onGetMagicBook.run();
            } else {
                progress.unlockMagicBook();
            }
            triggerSsrMegaExplosion();
        }
        return item;
    }

    private BufferedImage img(String name) {
        return ImageLoader.getOrLoadImage(DIR + name);
    }

    private BufferedImage imgAnyExt(String baseName) {
        return ImageLoader.getOrLoadAnyExt(DIR + baseName);
    }

    private void drawImageButton(Graphics2D g2, String file, Rectangle r, Color fallback, String label) {
        BufferedImage im = img(file);
        if (im == null && file.endsWith(".png")) {
            im = imgAnyExt(file.substring(0, file.length() - 4));
        }
        if (im != null) {
            g2.drawImage(im, r.x, r.y, r.width, r.height, null);
            return;
        }

        Stroke oldStroke = g2.getStroke();
        Color darkBg = new Color(
                Math.max(20, fallback.getRed() / 3),
                Math.max(24, fallback.getGreen() / 3),
                Math.max(36, fallback.getBlue() / 3),
                225
        );
        g2.setColor(darkBg);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);

        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(new Color(255, 220, 130, 170));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);

        g2.setStroke(oldStroke);
        LuminaTheme.drawCenteredText(g2, label, r, new Font("Arial", Font.BOLD, 14), new Color(245, 245, 250));
    }

    // === HÀM HỖ TRỢ NGUYÊN TỐ & HIỆU ỨNG NỔ SSR ===

    private static String elementName(int id) {
        return ElementType.getDisplayNameById(id, "");
    }

    private static Color elementTheme(int id) {
        ElementType elem = ElementType.fromId(id);
        return elem != null ? elem.getSecondaryColor() : Color.GRAY;
    }

    private void triggerSsrMegaExplosion() {
        ssrBoomActive = true;
        ssrBoomStartMs = System.currentTimeMillis();
        ssrParticles.clear();
        SoundManager.playBoom();

        int cx = GamePanel.WIDTH / 2;
        int cy = resultBox.y + resultBox.height / 2;

        Color[] palette = {
            new Color(255, 240, 80),
            new Color(255, 130, 30),
            new Color(255, 70, 210),
            new Color(80, 245, 255),
            new Color(170, 120, 255),
            Color.WHITE
        };

        for (int i = 0; i < 240; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double speed = 5.0 + random.nextDouble() * 24.0;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed - 2.5;
            double size = 6.0 + random.nextDouble() * 14.0;
            double maxLife = 1.4 + random.nextDouble() * 1.6;
            Color c = palette[random.nextInt(palette.length)];
            ssrParticles.add(new SsrParticle(cx, cy, vx, vy, size, maxLife, c, i % 3));
        }
    }

    // === LỚP NỘI BỘ HẠT PHÁO HOA SSR ===

    private static class SsrParticle {
        double x, y, prevX, prevY, vx, vy, size, life, maxLife;
        Color color;
        int shapeType;

        SsrParticle(double x, double y, double vx, double vy, double size, double maxLife, Color color, int shapeType) {
            this.x = this.prevX = x;
            this.y = this.prevY = y;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.life = this.maxLife = maxLife;
            this.color = color;
            this.shapeType = shapeType;
        }
    }
}