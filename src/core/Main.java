package core;

import map.ImageHelper;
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

public class Main {
    private static int dragOffsetX, dragOffsetY;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Lumina");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);
            window.setUndecorated(true); // Tắt thanh tiêu đề nhỏ mặc định của Windows

            // 1. Nạp và tạo bộ Icon đa kích thước nét căng cho cả thanh tiêu đề lẫn Taskbar
            BufferedImage rawIcon = ImageHelper.loadImage("res/general/icon.png");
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

            // 2. Tự vẽ thanh tiêu đề riêng (cao 38px, Icon 28x28 to rõ)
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

            // Kéo thả thanh tiêu đề để di chuyển cửa sổ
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

            // 3. Nút Thu nhỏ (–) và Đóng (×) góc phải (tự vẽ tâm chuẩn, không bao giờ mất chữ)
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
            container.add(titleBar, BorderLayout.NORTH);
            container.add(gamePanel, BorderLayout.CENTER);

            window.setContentPane(container);
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);

            gamePanel.startGameThread();
        });
    }

    private static JButton createTitleBtn(String symbol, Color hoverBg) {
        JButton btn = new JButton() {
            private boolean hovered = false;

            {
                setMargin(new Insets(0, 0, 0, 0));
                setFocusPainted(false);
                setBorderPainted(false);
                setContentAreaFilled(false);
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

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