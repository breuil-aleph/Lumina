package core;

import util.CursorManager;
import util.ImageLoader;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Taskbar;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/*
 * =============================================================================
 * LỚP: Main (Điểm khởi chạy toàn bộ ứng dụng Lumina)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Đây là "cánh cửa mở vào game" — nơi hệ điều hành gọi
 *   hàm main() đầu tiên để dựng cửa sổ ứng dụng không viền, gắn thanh tiêu đề
 *   tự vẽ có icon nét căng, đặt màn hình game (GamePanel) vào giữa rồi bấm nút
 *   khởi động vòng lặp 60 FPS.
 * - Điểm sáng OOP: Áp dụng nguyên lý Đơn trách nhiệm (SRP) — tách hẳn phần vỏ
 *   cửa sổ Windows (JFrame, kéo cửa sổ, nút thu nhỏ/đóng) ra khỏi phần ruột
 *   chạy game nằm trong GamePanel.
 * - Thứ tự đọc tiếp theo: Mở core/GamePanel.java để xem vòng lặp 60 FPS và
 *   hệ thống Camera hoạt động ra sao.
 * =============================================================================
 */
public class Main {
    private static int dragOffsetX, dragOffsetY;

    // === KHỞI TẠO CỬA SỔ ỨNG DỤNG (EDT) ===

    public static void main(String[] args) {
        // [Bước 1] Đưa việc khởi tạo giao diện Swing lên luồng EDT (Event Dispatch Thread)
        // Tại sao làm vậy? Vì Swing không an toàn đa luồng (not thread-safe), tạo JFrame trên EDT giúp tránh giật/treo UI.
        SwingUtilities.invokeLater(() -> {
            // [Bước 2] Tạo cửa sổ chính cố định kích thước và tắt khung tiêu đề mặc định của Windows
            JFrame window = new JFrame("Lumina");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);
            window.setUndecorated(true); // Tắt thanh tiêu đề nhỏ mặc định của Windows

            // Nạp con trỏ chuột tùy biến bằng hình ảnh (nếu có file res/ui/common/cursor.png)
            CursorManager.init(AssetPaths.CURSOR_DEFAULT, AssetPaths.CURSOR_CLICK);

            // [Bước 3] Nạp icon ứng dụng và thu phóng sẵn nhiều kích cỡ (16px -> 256px)
            // Tại sao tạo nhiều kích cỡ? Để Windows/Taskbar chọn đúng cỡ phù hợp mà không bị răng cưa hay mờ ảnh.
            BufferedImage rawIcon = ImageLoader.loadImage(AssetPaths.APP_ICON);
            if (rawIcon != null) {
                int[] sizes = { 16, 20, 24, 32, 40, 48, 64, 128, 256 };
                List<Image> iconList = new ArrayList<>();

                for (int s : sizes) {
                    BufferedImage scaled = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D gIcon = scaled.createGraphics();
                    gIcon.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    gIcon.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    gIcon.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    gIcon.drawImage(rawIcon, 0, 0, s, s, null);
                    gIcon.dispose();
                    iconList.add(scaled);
                }

                window.setIconImages(iconList);

                try {
                    if (Taskbar.isTaskbarSupported()) {
                        Taskbar.getTaskbar().setIconImage(rawIcon);
                    }
                } catch (UnsupportedOperationException | SecurityException ignored) {}
            }

            // [Bước 4] Tự vẽ thanh tiêu đề riêng cao 38px (thay thế thanh tiêu đề mặc định đã ẩn ở Bước 2)
            int titleBarH = 38;
            int iconSize = 28;

            JPanel titleBar = new JPanel(null) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                    // Nền thanh tiêu đề
                    g2.setColor(new Color(14, 22, 34));
                    g2.fillRect(0, 0, getWidth(), getHeight());

                    // Đường viền vàng mảnh ngăn cách với màn hình game
                    g2.setColor(new Color(255, 215, 110, 120));
                    g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);

                    // Vẽ Icon góc trên trái
                    if (rawIcon != null) {
                        g2.drawImage(rawIcon, 8, (titleBarH - iconSize) / 2, iconSize, iconSize, null);
                    }

                    // Tên game Lumina
                    g2.setFont(new Font("Serif", Font.BOLD, 17));
                    g2.setColor(new Color(255, 230, 130));
                    g2.drawString("Lumina", 8 + iconSize + 10, 24);
                }
            };
            titleBar.setPreferredSize(new Dimension(GamePanel.WIDTH, titleBarH));

            // [Bước 5] Gắn bộ lắng nghe chuột để người chơi kéo thanh tiêu đề di chuyển cửa sổ
            MouseAdapter dragAdapter = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    dragOffsetX = e.getX();
                    dragOffsetY = e.getY();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    window.setLocation(e.getXOnScreen() - dragOffsetX, e.getYOnScreen() - dragOffsetY);
                }
            };
            titleBar.addMouseListener(dragAdapter);
            titleBar.addMouseMotionListener(dragAdapter);

            // [Bước 6] Tạo 2 nút Thu nhỏ (–) và Đóng (×) góc phải, ghép với GamePanel rồi bật vòng lặp game
            JButton btnMin = createTitleBtn("–", new Color(45, 65, 95));
            btnMin.setBounds(GamePanel.WIDTH - 80, 4, 36, 30);
            btnMin.addActionListener(e -> window.setState(Frame.ICONIFIED));

            JButton btnExit = createTitleBtn("×", new Color(185, 45, 45));
            btnExit.setBounds(GamePanel.WIDTH - 40, 4, 36, 30);
            btnExit.addActionListener(e -> System.exit(0));

            titleBar.add(btnMin);
            titleBar.add(btnExit);

            JPanel container = new JPanel(new BorderLayout());
            GamePanel gamePanel = new GamePanel();
            CursorManager.applyDefault(titleBar);
            CursorManager.applyDefault(container);
            container.add(titleBar, BorderLayout.NORTH);
            container.add(gamePanel, BorderLayout.CENTER);

            window.setContentPane(container);
            CursorManager.applyDefault(window);
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);

            // [Bước 7] Khởi chạy luồng game 60 FPS (GamePanel.run)
            gamePanel.startGameThread();
        });
    }

    // === TẠO NÚT THANH TIÊU ĐỀ TÙY BIẾN ===

    private static JButton createTitleBtn(String symbol, Color hoverBg) {
        JButton btn = new JButton() {
            private boolean hovered = false;

            {
                setMargin(new Insets(0, 0, 0, 0));
                setFocusPainted(false);
                setBorderPainted(false);
                setContentAreaFilled(false);
                setOpaque(false);
                if (CursorManager.hasCustomCursor()) {
                    CursorManager.applyDefault(this);
                } else {
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }

                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                if (hovered) {
                    g2.setColor(hoverBg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                }

                g2.setFont(new Font("Arial", Font.BOLD, 16));
                g2.setColor(hovered ? Color.WHITE : new Color(220, 225, 235));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(symbol)) / 2;
                int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(symbol, tx, ty);
                g2.dispose();
            }
        };
        return btn;
    }
}