package state;

import core.GamePanel;
import data.PlayerStats;
import map.ImageHelper;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Hệ thống Gacha dùng ảnh. Toàn bộ ảnh nằm trong res/gachasystem/
 */
public class GachaSystem {
    private static final String DIR = "res/gachasystem/";

    // ---- Chi phí mỗi lượt quay (đơn vị NL của banner đang chọn) ----
    private static final int[] COST_X1  = { 0, 1, 1, 1, 1 };
    private static final int[] COST_X10 = { 0, 10, 10, 10, 10 };

    // ---- Bảng tỉ lệ: ngưỡng cộng dồn (trên 100) và vật phẩm tương ứng ----
    // Vật phẩm: 0 = hụt, 1..4 = hạt Lửa/Nước/Đất/Gió, 5 = Sách Phép
    private static final int[][] CUT = {
            null,
            { 50, 99, 100 },
            { 70, 99, 100 },
            { 30, 70, 99, 100 },
            { 20, 40, 65, 99, 100 }
    };
    private static final int[][] DROP = {
            null,
            { 0, 1, 2 },
            { 1, 2, 3 },
            { 1, 2, 3, 4 },
            { 1, 2, 3, 4, 5 }
    };

    private static final String[] ELEMENT = { "", "Lửa", "Nước", "Đất", "Gió" };
    private static final String[] TITLES = {
            "",
            "Banner Lửa (50% Hụt | 49% Hạt Lửa | 1% Hạt Nước)",
            "Banner Nước (70% Hạt Lửa | 29% Hạt Nước | 1% Hạt Đất)",
            "Banner Đất (30% Lửa | 40% Nước | 29% Đất | 1% Hạt Gió)",
            "Banner Gió (20% Lửa | 20% Nước | 25% Đất | 34% Gió | 1% Sách)"
    };
    private static final Color[] THEME = {
            Color.GRAY, new Color(180, 50, 40), new Color(30, 100, 180),
            new Color(139, 85, 40), new Color(40, 140, 90)
    };

    private static final int SCREEN_BANNERS = 0; // chọn 1 trong 4 thanh
    private static final int SCREEN_BANNER = 1;  // khung banner đã chọn
    private static final int SCREEN_RESULT = 2;  // kết quả
    private static final int SCREEN_HISTORY = 3; // lịch sử quay
    private static final int SCREEN_DETAIL = 4;  // chi tiết cơ chế

    // ---- Lịch sử: mỗi phần tử {banner, vật phẩm}, mới nhất ở đầu ----
    // static để không mất khi GachaState tạo lại GachaSystem mỗi lần mở
    // (vẫn mất khi tắt game; muốn lưu lâu dài cần thêm vào SaveData)
    private static final int HISTORY_MAX = 100;
    private static final java.util.ArrayDeque<int[]> history = new java.util.ArrayDeque<>();

    private final int[] seeds;
    private final double[] energies;
    private final boolean[] mapUnlocked;
    private final Runnable onGetMagicBook;
    private final PlayerStats playerStats;

    private boolean open = false;
    private int screen = SCREEN_BANNERS;
    private int selected = 1;
    private String message = "";
    private final Random random = new Random();

    // ---- Hiệu ứng hover cho 4 thanh banner ----
    private int hovered = 0;                         // thanh đang được trỏ chuột (0 = không)
    private final float[] hoverAnim = new float[5];  // 0..1, mượt dần khi vào/ra
    private static final float HOVER_SPEED = 0.18f;  // tốc độ nổi lên (to hơn = nhanh hơn)
    private static final double HOVER_SCALE = 0.10;  // phóng to tối đa 10%

    // Kết quả lần quay gần nhất
    private final List<Integer> lastResults = new ArrayList<>();
    private final List<String> lastNotes = new ArrayList<>();

    // ---- Vùng bấm (toạ độ màn hình 800x600) ----
    private final Rectangle btnOpen = new Rectangle(GamePanel.WIDTH - 120, GamePanel.HEIGHT - 100, 100, 80);
    private final Rectangle btnClose = new Rectangle(700, 30, 50, 50);
    private final Rectangle btnBack = new Rectangle(50, 30, 50, 50);
    private final Rectangle btnDetail = new Rectangle(30, 530, 120, 45);   // góc dưới trái
    private final Rectangle btnHistory = new Rectangle(160, 530, 120, 45); // cạnh nút Chi tiết
    private final Rectangle btnPrev = new Rectangle(280, 530, 100, 34);
    private final Rectangle btnNext = new Rectangle(420, 530, 100, 34);
    private static final int HISTORY_PER_PAGE = 20;
    private int historyPage = 0;
    private final Rectangle[] bars = new Rectangle[5];
    private final Rectangle bannerBox = new Rectangle(130, 110, 540, 380);
    private final Rectangle btnX1 = new Rectangle(190, 390, 180, 60);
    private final Rectangle btnX10 = new Rectangle(430, 390, 180, 60);
    private final Rectangle resultBox = new Rectangle(60, 220, 680, 170);

    public GachaSystem(int[] seeds, double[] energies, boolean[] mapUnlocked, Runnable onGetMagicBook, PlayerStats playerStats) {
        this.seeds = seeds;
        this.energies = energies;
        this.mapUnlocked = mapUnlocked;
        this.onGetMagicBook = onGetMagicBook;
        this.playerStats = playerStats;

        for (int i = 1; i <= 4; i++) {
            bars[i] = new Rectangle(150, 130 + (i - 1) * 100, 500, 80);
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

    /** Gọi khi chuột di chuyển (GachaState chuyển tiếp xuống) */
    public void mouseMoved(int x, int y) {
        hovered = 0;
        if (open && screen == SCREEN_BANNERS) {
            for (int i = 1; i <= 4; i++) {
                if (bars[i].contains(x, y)) {
                    hovered = i;
                    break;
                }
            }
        }
    }

    // =====================================================================
    // Xử lý click: trả về true nếu Gacha đã "ăn" cú click
    // =====================================================================
    public boolean handleClick(int x, int y) {
        if (!open) {
            if (btnOpen.contains(x, y)) {
                setOpen(true);
                return true;
            }
            return false;
        }

        if (btnClose.contains(x, y)) {
            open = false;
            return false; // Trả về false để State biết là cần đóng màn hình Gacha
        }

        switch (screen) {
            case SCREEN_BANNERS:
                if (btnDetail.contains(x, y)) {
                    screen = SCREEN_DETAIL;
                    hovered = 0;
                    break;
                }
                if (btnHistory.contains(x, y)) {
                    screen = SCREEN_HISTORY;
                    historyPage = 0;
                    hovered = 0;
                    break;
                }
                for (int i = 1; i <= 4; i++) {
                    if (bars[i].contains(x, y)) {
                        selected = i;
                        screen = SCREEN_BANNER;
                        message = "Chọn số lượt quay.";
                        break;
                    }
                }
                break;

            case SCREEN_BANNER:
                if (btnBack.contains(x, y)) {
                    screen = SCREEN_BANNERS;
                } else if (btnX1.contains(x, y)) {
                    doRoll(1);
                } else if (btnX10.contains(x, y)) {
                    doRoll(10);
                }
                break;

            case SCREEN_RESULT:
                // Bấm bất kỳ chỗ nào để quay lại banner
                screen = SCREEN_BANNER;
                break;

            case SCREEN_DETAIL:
                if (btnBack.contains(x, y)) {
                    screen = SCREEN_BANNERS;
                }
                break;

            case SCREEN_HISTORY:
                if (btnBack.contains(x, y)) {
                    screen = SCREEN_BANNERS;
                } else if (btnPrev.contains(x, y) && historyPage > 0) {
                    historyPage--;
                } else if (btnNext.contains(x, y)
                        && (historyPage + 1) * HISTORY_PER_PAGE < history.size()) {
                    historyPage++;
                }
                break;
        }
        return true;
    }

    // =====================================================================
    // Vẽ
    // =====================================================================
    /** Nút GACHA ở HUD góc phải dưới (nếu vẽ ở HUD) */
    public void drawButton(Graphics2D g2) {
        BufferedImage img = img("button.png");
        if (img != null) {
            g2.drawImage(img, btnOpen.x, btnOpen.y, btnOpen.width, btnOpen.height, null);
        } else {
            g2.setColor(new Color(80, 50, 20, 230));
            g2.fillRoundRect(btnOpen.x, btnOpen.y, btnOpen.width, btnOpen.height, 15, 15);
            g2.setColor(new Color(255, 215, 0));
            g2.drawRoundRect(btnOpen.x, btnOpen.y, btnOpen.width, btnOpen.height, 15, 15);
            drawCentered(g2, "GACHA", btnOpen, new Font("Arial", Font.BOLD, 16), Color.YELLOW);
        }
    }

    /** Toàn bộ giao diện gacha */
    public void drawModal(Graphics2D g2) {
        // Nền tối
        BufferedImage bg = img("bg.jpg");
        if (bg != null) {
            g2.drawImage(bg, 0, 0, GamePanel.WIDTH, GamePanel.HEIGHT, null);
        } else {
            g2.setColor(new Color(20, 25, 40, 245));
            g2.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);
        }

        drawImageButton(g2, "close.png", btnClose, new Color(200, 40, 40), "X");

        switch (screen) {
            case SCREEN_BANNERS: drawBanners(g2); break;
            case SCREEN_BANNER:  drawBanner(g2); break;
            case SCREEN_RESULT:  drawResult(g2); break;
            case SCREEN_HISTORY: drawHistory(g2); break;
            case SCREEN_DETAIL:  drawDetail(g2); break;
        }
    }

    private void drawBanners(Graphics2D g2) {
        drawCentered(g2, "VÒNG QUAY NGUYÊN TỐ", new Rectangle(0, 40, GamePanel.WIDTH, 40),
                new Font("Arial", Font.BOLD, 26), Color.YELLOW);

        // Vẽ thanh đang hover sau cùng để nó nổi lên trên các thanh khác
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 1; i <= 4; i++) {
                // cập nhật độ nổi mượt dần
                if (pass == 0) {
                    float target = (i == hovered) ? 1f : 0f;
                    hoverAnim[i] += (target - hoverAnim[i]) * HOVER_SPEED;
                    if (Math.abs(target - hoverAnim[i]) < 0.005f) hoverAnim[i] = target;
                }
                boolean isTop = (i == hovered);
                if ((pass == 0) == isTop) continue;

                float a = hoverAnim[i];
                Rectangle b = bars[i];

                // phóng to quanh tâm khi đang hover
                int dw = (int) (b.width * HOVER_SCALE * a);
                int dh = (int) (b.height * HOVER_SCALE * a);
                int lift = (int) (6 * a); // nhấc lên trên một chút

                Rectangle r = new Rectangle(b.x - dw / 2, b.y - dh / 2 - lift,
                        b.width + dw, b.height + dh);

                // bóng đổ + viền sáng khi nổi
                if (a > 0.01f) {
                    g2.setColor(new Color(0, 0, 0, (int) (90 * a)));
                    g2.fillRoundRect(r.x + 4, r.y + 8, r.width, r.height, 14, 14);
                }
                drawImageButton(g2, "bar_" + i + ".jpg", r, THEME[i], "Banner " + ELEMENT[i]);
                if (a > 0.01f) {
                    g2.setColor(new Color(255, 230, 120, (int) (230 * a)));
                    g2.setStroke(new java.awt.BasicStroke(3f));
                    g2.drawRoundRect(r.x, r.y, r.width, r.height, 14, 14);
                    g2.setStroke(new java.awt.BasicStroke(1f));
                }
            }
        }

        drawImageButton(g2, "detail_btn.png", btnDetail, new Color(70, 70, 100), "CHI TIẾT");
        drawImageButton(g2, "history_btn.png", btnHistory, new Color(70, 70, 100), "LỊCH SỬ");
    }

    private void drawDetail(Graphics2D g2) {
        drawImageButton(g2, "back.png", btnBack, new Color(90, 90, 110), "<");
        drawCentered(g2, "CHI TIẾT CƠ CHẾ GACHA", new Rectangle(0, 40, GamePanel.WIDTH, 40),
                new Font("Arial", Font.BOLD, 24), Color.YELLOW);

        int cx = 100, cw = 600, ch = 95;
        for (int e = 1; e <= 4; e++) {
            int cy = 100 + (e - 1) * 105;

            g2.setColor(new Color(0, 0, 0, 170));
            g2.fillRoundRect(cx, cy, cw, ch, 14, 14);
            g2.setColor(THEME[e].brighter());
            g2.drawRoundRect(cx, cy, cw, ch, 14, 14);

            drawItem(g2, e, cx + 12, cy + 12, 40); // ảnh hạt của banner

            g2.setFont(new Font("Arial", Font.BOLD, 16));
            g2.setColor(Color.YELLOW);
            g2.drawString("Banner " + ELEMENT[e], cx + 66, cy + 24);

            g2.setFont(new Font("Arial", Font.PLAIN, 13));
            g2.setColor(new Color(200, 240, 255));
            g2.drawString("Tốn NL " + ELEMENT[e] + ":  x1 = " + COST_X1[e] + " NL   |   x10 = " + COST_X10[e] + " NL",
                    cx + 66, cy + 46);

            g2.setColor(Color.WHITE);
            g2.drawString("Tỉ lệ:  " + rateLine(e), cx + 66, cy + 66);

            g2.setFont(new Font("Arial", Font.ITALIC, 12));
            g2.setColor(new Color(255, 230, 120));
            g2.drawString(rareNote(e), cx + 66, cy + 84);
        }
    }

    private String shortName(int item) {
        if (item >= 1 && item <= 4) return "Hạt " + ELEMENT[item];
        if (item == 5) return "Sách Phép";
        return "Hụt";
    }

    /** Tạo dòng tỉ lệ từ bảng CUT/DROP nên luôn khớp với logic quay */
    private String rateLine(int e) {
        StringBuilder sb = new StringBuilder();
        int prev = 0;
        for (int i = 0; i < CUT[e].length; i++) {
            if (i > 0) sb.append("  |  ");
            sb.append(CUT[e][i] - prev).append("% ").append(shortName(DROP[e][i]));
            prev = CUT[e][i];
        }
        return sb.toString();
    }

    private String rareNote(int e) {
        int last = DROP[e][DROP[e].length - 1];
        int pct = CUT[e][CUT[e].length - 1] - CUT[e][CUT[e].length - 2];
        if (last == 5) return "Hiếm " + pct + "%: nhận Quyển Sách Phép";
        return "Hiếm " + pct + "%: nhận Hạt " + ELEMENT[last] + " và mở khóa Đảo " + ELEMENT[last];
    }

    private void drawHistory(Graphics2D g2) {
        drawImageButton(g2, "back.png", btnBack, new Color(90, 90, 110), "<");

        drawCentered(g2, "LỊCH SỬ QUAY (" + history.size() + "/" + HISTORY_MAX + ")",
                new Rectangle(0, 40, GamePanel.WIDTH, 40), new Font("Arial", Font.BOLD, 24), Color.YELLOW);

        int tx = 130, tw = 540, rowH = 20, headY = 95, rowY = 120;

        // khung nền mờ
        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRoundRect(tx - 10, headY - 5, tw + 20, rowH * HISTORY_PER_PAGE + 50, 14, 14);

        // tiêu đề cột
        Font head = new Font("Arial", Font.BOLD, 14);
        g2.setFont(head);
        g2.setColor(new Color(200, 220, 255));
        g2.drawString("#", tx + 8, headY + 14);
        g2.drawString("Banner", tx + 70, headY + 14);
        g2.drawString("Vật phẩm", tx + 260, headY + 14);

        if (history.isEmpty()) {
            drawCentered(g2, "Chưa có lượt quay nào.", new Rectangle(0, 280, GamePanel.WIDTH, 30),
                    new Font("Arial", Font.ITALIC, 16), Color.LIGHT_GRAY);
        }

        Font row = new Font("Arial", Font.PLAIN, 14);
        g2.setFont(row);
        int idx = 0;
        int from = historyPage * HISTORY_PER_PAGE;
        int to = from + HISTORY_PER_PAGE;
        int line = 0;
        for (int[] e : history) { // e[0] = banner, e[1] = vật phẩm (mới nhất trước)
            if (idx >= from && idx < to) {
                int y = rowY + line * rowH;
                if (line % 2 == 0) {
                    g2.setColor(new Color(255, 255, 255, 18));
                    g2.fillRect(tx, y, tw, rowH);
                }
                g2.setColor(Color.LIGHT_GRAY);
                g2.drawString(String.valueOf(idx + 1), tx + 8, y + 15);
                g2.setColor(THEME[e[0]].brighter());
                g2.drawString("Banner " + ELEMENT[e[0]], tx + 70, y + 15);
                g2.setColor(itemColor(e[1]));
                g2.drawString(itemName(e[1]), tx + 260, y + 15);
                line++;
            }
            idx++;
            if (idx >= to) break;
        }

        // nút trang trước / sau
        int pages = Math.max(1, (history.size() + HISTORY_PER_PAGE - 1) / HISTORY_PER_PAGE);
        drawImageButton(g2, "prev.png", btnPrev, historyPage > 0 ? new Color(70, 70, 100) : new Color(45, 45, 55), "< Trước");
        drawImageButton(g2, "next.png", btnNext,
                (historyPage + 1) < pages ? new Color(70, 70, 100) : new Color(45, 45, 55), "Sau >");
        drawCentered(g2, "Trang " + (historyPage + 1) + "/" + pages,
                new Rectangle(btnPrev.x + btnPrev.width, btnPrev.y, btnNext.x - btnPrev.x - btnPrev.width, btnPrev.height),
                new Font("Arial", Font.BOLD, 13), Color.WHITE);
    }

    private String itemName(int item) {
        if (item >= 1 && item <= 4) return "Hạt Giống " + ELEMENT[item];
        if (item == 5) return "Sách Phép";
        return "Không nhận được gì";
    }

    private Color itemColor(int item) {
        if (item == 5) return new Color(255, 215, 0);
        if (item >= 1 && item <= 4) return Color.WHITE;
        return Color.GRAY;
    }

    private void drawBanner(Graphics2D g2) {
        drawImageButton(g2, "back.png", btnBack, new Color(90, 90, 110), "<");

        // Khung banner
        BufferedImage bb = img("banner_bg_" + selected + ".jpg");
        if (bb == null) bb = img("banner_bg.jpg"); // ảnh chung nếu chưa có ảnh riêng
        if (bb != null) {
            g2.drawImage(bb, bannerBox.x, bannerBox.y, bannerBox.width, bannerBox.height, null);
        } else {
            g2.setColor(new Color(30, 36, 55));
            g2.fillRoundRect(bannerBox.x, bannerBox.y, bannerBox.width, bannerBox.height, 20, 20);
            g2.setColor(THEME[selected]);
            g2.drawRoundRect(bannerBox.x, bannerBox.y, bannerBox.width, bannerBox.height, 20, 20);
        }

        drawCentered(g2, "BANNER " + ELEMENT[selected].toUpperCase(),
                new Rectangle(bannerBox.x, bannerBox.y + 20, bannerBox.width, 40),
                new Font("Arial", Font.BOLD, 24), Color.YELLOW);
        // Ô năng lượng hiện có ở góc phải trên (muốn góc trái: đổi x thành bannerBox.x + 12)
        Rectangle eb = new Rectangle(bannerBox.x + bannerBox.width - 122, bannerBox.y + 12, 110, 44);
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRoundRect(eb.x, eb.y, eb.width, eb.height, 12, 12);
        g2.setColor(THEME[selected].brighter());
        g2.drawRoundRect(eb.x, eb.y, eb.width, eb.height, 12, 12);
        drawItem(g2, selected, eb.x + 6, eb.y + 6, 32); // ảnh seed_1..4 theo banner
        g2.setFont(new Font("Arial", Font.BOLD, 18));
        g2.setColor(Color.WHITE);
        g2.drawString(String.format("%.1f", energies[selected]), eb.x + 46, eb.y + 29);

        // 2 nút quay
        drawImageButton(g2, "btn_x1.jpg", btnX1, THEME[selected], "QUAY x1");
        drawImageButton(g2, "btn_x10.jpg", btnX10, THEME[selected], "QUAY x10");

        // Giá dưới mỗi nút
        Font small = new Font("Arial", Font.BOLD, 14);
        drawCentered(g2, "Cần " + COST_X1[selected] + " NL", new Rectangle(btnX1.x, btnX1.y + 62, btnX1.width, 22), small, Color.WHITE);
        drawCentered(g2, "Cần " + COST_X10[selected] + " NL", new Rectangle(btnX10.x, btnX10.y + 62, btnX10.width, 22), small, Color.WHITE);

        if (!message.isEmpty()) {
            drawCentered(g2, message, new Rectangle(bannerBox.x, bannerBox.y + 335, bannerBox.width, 30),
                    new Font("Arial", Font.BOLD, 14), Color.ORANGE);
        }
    }

    private void drawResult(Graphics2D g2) {
        drawCentered(g2, "KẾT QUẢ", new Rectangle(0, 120, GamePanel.WIDTH, 40),
                new Font("Arial", Font.BOLD, 28), Color.YELLOW);

        // Khung ngang
        BufferedImage rb = img("result_bg.jpg");
        if (rb != null) {
            g2.drawImage(rb, resultBox.x, resultBox.y, resultBox.width, resultBox.height, null);
        } else {
            g2.setColor(new Color(30, 36, 55));
            g2.fillRoundRect(resultBox.x, resultBox.y, resultBox.width, resultBox.height, 20, 20);
            g2.setColor(new Color(255, 215, 0));
            g2.drawRoundRect(resultBox.x, resultBox.y, resultBox.width, resultBox.height, 20, 20);
        }

        // Các vật phẩm xếp thành hàng ngang trên khung
        int n = lastResults.size();
        int icon = 56, gap = 10;
        int totalW = n * icon + (n - 1) * gap;
        int startX = resultBox.x + (resultBox.width - totalW) / 2;
        int y = resultBox.y + (resultBox.height - icon) / 2;
        for (int i = 0; i < n; i++) {
            drawItem(g2, lastResults.get(i), startX + i * (icon + gap), y, icon);
        }

        // Ghi chú (mở khoá đảo, sách...)
        int ny = resultBox.y + resultBox.height + 30;
        for (String note : lastNotes) {
            drawCentered(g2, note, new Rectangle(0, ny, GamePanel.WIDTH, 24),
                    new Font("Arial", Font.BOLD, 16), new Color(255, 230, 120));
            ny += 26;
        }

        drawCentered(g2, "[Bấm vào bất kỳ đâu để tiếp tục]", new Rectangle(0, 540, GamePanel.WIDTH, 24),
                new Font("Arial", Font.ITALIC, 13), Color.LIGHT_GRAY);
    }

    /** Vẽ 1 vật phẩm: ảnh nếu có, không thì hình tròn màu + chữ */
    private void drawItem(Graphics2D g2, int item, int x, int y, int size) {
        String file = item >= 1 && item <= 4 ? "seed_" + item + ".png"
                : item == 5 ? "book.png" : "none.png";
        BufferedImage im = img(file);
        if (im != null) {
            g2.drawImage(im, x, y, size, size, null);
            return;
        }
        Color c = item >= 1 && item <= 4 ? THEME[item] : item == 5 ? new Color(150, 90, 200) : Color.DARK_GRAY;
        g2.setColor(c);
        g2.fillOval(x, y, size, size);
        g2.setColor(Color.WHITE);
        g2.drawOval(x, y, size, size);
        String t = item >= 1 && item <= 4 ? ELEMENT[item] : item == 5 ? "Sách" : "Hụt";
        drawCentered(g2, t, new Rectangle(x, y, size, size), new Font("Arial", Font.BOLD, 12), Color.WHITE);
    }

    // =====================================================================
    // Logic quay
    // =====================================================================
    private void doRoll(int times) {
        int cost = (times == 1) ? COST_X1[selected] : COST_X10[selected];
        if (energies[selected] < cost) {
            message = "Không đủ Năng Lượng! Cần " + cost + " NL " + ELEMENT[selected] + ".";
            return;
        }
        energies[selected] -= cost;

        if (playerStats != null) {
            for (int i = 0; i < times; i++) {
                playerStats.incrementGachaRolls();
            }
        }

        lastResults.clear();
        lastNotes.clear();
        for (int i = 0; i < times; i++) {
            lastResults.add(rollOnce(selected));
        }
        screen = SCREEN_RESULT;
    }

    /** Quay 1 lần, cập nhật kho và trả về mã vật phẩm */
    private int rollOnce(int element) {
        int r = random.nextInt(100);
        int[] cut = CUT[element];
        int[] drop = DROP[element];

        int idx = 0;
        while (idx < cut.length - 1 && r >= cut[idx]) idx++;
        int item = drop[idx];
        boolean rare = (idx == cut.length - 1);

        history.addFirst(new int[] { element, item });
        while (history.size() > HISTORY_MAX) history.removeLast();

        if (item >= 1 && item <= 4) {
            seeds[item]++;
            if (rare) {
                mapUnlocked[item] = true;
                lastNotes.add("MỞ KHÓA ĐẢO " + ELEMENT[item].toUpperCase() + "!");
            }
        } else if (item == 5) {
            if (onGetMagicBook != null) {
                onGetMagicBook.run();
            }
            lastNotes.add("HUYỀN THOẠI! Nhận QUYỂN SÁCH PHÉP!");
        }
        return item;
    }

    private BufferedImage img(String name) {
        return ImageHelper.getOrLoadImage(DIR + name);
    }

    private void drawImageButton(Graphics2D g2, String file, Rectangle r, Color fallback, String label) {
        BufferedImage im = img(file);
        if (im != null) {
            g2.drawImage(im, r.x, r.y, r.width, r.height, null);
            return;
        }
        g2.setColor(fallback);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
        g2.setColor(Color.WHITE);
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
        drawCentered(g2, label, r, new Font("Arial", Font.BOLD, 16), Color.WHITE);
    }

    private void drawCentered(Graphics2D g2, String text, Rectangle r, Font font, Color color) {
        g2.setFont(font);
        g2.setColor(color);
        FontMetrics fm = g2.getFontMetrics();
        int tx = r.x + (r.width - fm.stringWidth(text)) / 2;
        int ty = r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, tx, ty);
    }
}