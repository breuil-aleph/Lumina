package core;

import state.GameStateManager;
import state.PlayState;
import util.CursorManager;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;

/*
 * =============================================================================
 * LỚP: GamePanel (Trái tim vòng lặp 60 FPS & Bộ điều khiển Camera)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "màn chiếu 800x600" kiêm "máy quay phim" của thế giới
 *   Lumina. Lớp này giữ nhịp game chạy đều 60 khung hình/giây, xử lý kéo thả bản đồ,
 *   lăn chuột phóng to/thu nhỏ, lướt camera êm ái tới các đảo và chuyển tiếp mọi
 *   cú click chuột xuống màn hình hiện tại.
 * - Điểm sáng OOP: Kế thừa JPanel để vẽ đồ họa 2D, triển khai Runnable để chạy
 *   trên luồng riêng không làm đơ giao diện, và Kết hợp (Composition) với
 *   GameStateManager để tách biệt vòng lặp kỹ thuật khỏi nội dung từng màn hình.
 * - Thứ tự đọc tiếp theo: Mở state/GameStateManager.java để xem cách điều phối
 *   chuyển đổi giữa các màn hình Intro -> Menu -> Story -> Play.
 * =============================================================================
 */
public class GamePanel extends JPanel implements Runnable {
    // === HẰNG SỐ MÀN HÌNH & GIỚI HẠN ZOOM ===

    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    private static final double MIN_ZOOM = 0.062;
    private static final double MAX_ZOOM = 1.5;

    // === THUỘC TÍNH VÒNG LẶP & CAMERA ===

    private Thread gameThread;
    private boolean isRunning = false;
    private final int FPS = 60;

    private GameStateManager gsm;

    private double cameraX = 0;
    private double cameraY = 0;
    private double zoom = 0.22;

    // Camera lướt & zoom mượt tới mục tiêu
    private boolean isCameraGliding = false;
    private double targetWorldX = 0;
    private double targetWorldY = 0;
    private double targetZoom = 0.22;

    // === KHỞI TẠO ===

    public GamePanel() {
        this.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.setFocusable(true);
        CursorManager.applyDefault(this);

        this.gsm = new GameStateManager(this);
        setupMouseListeners();
        clampCamera();
    }

    // === ĐIỀU KHIỂN CAMERA & CHUYỂN ĐỔI TỌA ĐỘ ===

    public double getCameraX() {
        return cameraX;
    }

    public double getCameraY() {
        return cameraY;
    }

    public double getZoom() {
        return zoom;
    }

    public void setCameraPosition(double cameraX, double cameraY) {
        this.cameraX = cameraX;
        this.cameraY = cameraY;
    }

    public void setZoom(double zoom) {
        this.zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
    }

    /*
     * Quy đổi tọa độ Màn hình (Screen 800x600) -> Thế giới (World 13000x10000).
     * Tại sao phải đổi? Vì khi vẽ ta áp dụng: screen = (world + camera) * zoom.
     * Muốn biết chuột đang bấm vào điểm nào trong thế giới, ta đảo ngược công thức:
     *   world = (screen / zoom) - camera.
     * Ví dụ: zoom = 0.5, cameraX = -1000, click tại screenX = 400 -> worldX = 400/0.5 - (-1000) = 1800.
     */
    public double screenToWorldX(double screenX) {
        return (screenX / zoom) - cameraX;
    }

    /** Chuyển tọa độ Y từ màn hình (px) sang không gian thế giới (world). */
    public double screenToWorldY(double screenY) {
        return (screenY / zoom) - cameraY;
    }

    /** Chuyển tọa độ X từ không gian thế giới sang tọa độ màn hình (px) (dùng để đặt popup nút nổi đúng vị trí ô đất). */
    public int worldToScreenX(double worldX) {
        return (int) Math.round((worldX + cameraX) * zoom);
    }

    /** Chuyển tọa độ Y từ không gian thế giới sang tọa độ màn hình (px). */
    public int worldToScreenY(double worldY) {
        return (int) Math.round((worldY + cameraY) * zoom);
    }

    /** Kích hoạt hiệu ứng lướt camera và zoom mượt tới tọa độ mục tiêu (dùng cho thanh dịch chuyển nhanh). */
    public void smoothPanAndZoomTo(double worldX, double worldY, double desiredZoom) {
        this.targetWorldX = worldX;
        this.targetWorldY = worldY;
        this.targetZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, desiredZoom));
        this.isCameraGliding = true;
    }

    public void centerCameraOnMap() {
        isCameraGliding = false;
        cameraX = (WIDTH / (2.0 * zoom)) - PlayState.MAP_CENTER_X;
        cameraY = (HEIGHT / (2.0 * zoom)) - PlayState.MAP_CENTER_Y;
    }

    /**
     * Kẹp tọa độ camera trong biên bản đồ MAP_BOUND_*; nếu vùng nhìn rộng hơn bản đồ thì căn giữa.
     */
    public void clampCamera() {
        double visibleWidth = WIDTH / zoom;
        double visibleHeight = HEIGHT / zoom;

        if (PlayState.MAP_TOTAL_WIDTH <= visibleWidth) {
            cameraX = (visibleWidth / 2.0) - PlayState.MAP_CENTER_X;
        } else {
            double maxCameraX = -PlayState.MAP_BOUND_LEFT;
            double minCameraX = visibleWidth - PlayState.MAP_BOUND_RIGHT;

            if (cameraX > maxCameraX) cameraX = maxCameraX;
            if (cameraX < minCameraX) cameraX = minCameraX;
        }

        if (PlayState.MAP_TOTAL_HEIGHT <= visibleHeight) {
            cameraY = (visibleHeight / 2.0) - PlayState.MAP_CENTER_Y;
        } else {
            double maxCameraY = -PlayState.MAP_BOUND_TOP;
            double minCameraY = visibleHeight - PlayState.MAP_BOUND_BOTTOM;

            if (cameraY > maxCameraY) cameraY = maxCameraY;
            if (cameraY < minCameraY) cameraY = minCameraY;
        }
    }

    // === XỬ LÝ SỰ KIỆN CHUỘT (KÉO BẢN ĐỒ, CLICK, ZOOM THEO CON TRỎ) ===

    private void setupMouseListeners() {
        MouseAdapter ma = new MouseAdapter() {
            int pressX, pressY;
            int lastX, lastY;
            boolean isDragging = false;

            @Override
            public void mousePressed(MouseEvent e) {
                // [Bước 1] Ghi nhớ vị trí nhấn chuột ban đầu để phân biệt "click chọn" hay "kéo bản đồ"
                requestFocusInWindow();
                CursorManager.applyClick(GamePanel.this);
                pressX = lastX = e.getX();
                pressY = lastY = e.getY();
                isDragging = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (gsm.isEndingActive()) return;
                // [Bước 2] Nếu chuột di chuyển quá 5px thì coi là kéo camera (tắt hiệu ứng lướt tự động)
                if (Math.hypot(e.getX() - pressX, e.getY() - pressY) > 5) {
                    isDragging = true;
                    isCameraGliding = false;
                }

                // Chia cho zoom để tốc độ kéo tay khớp đúng khoảng cách thực tế trên màn hình dù đang phóng to/thu nhỏ
                gsm.recordPlayerActivity();
                cameraX += (e.getX() - lastX) / zoom;
                cameraY += (e.getY() - lastY) / zoom;
                lastX = e.getX();
                lastY = e.getY();

                clampCamera();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                CursorManager.applyDefault(GamePanel.this);
                // [Bước 3] Chỉ chuyển thành sự kiện click nếu người chơi KHÔNG kéo bản đồ
                if (!isDragging) {
                    gsm.mousePressed(e.getX(), e.getY());
                }
                isDragging = false;
            }

            @Override
            public void mouseExited(MouseEvent e) {
                CursorManager.applyDefault(GamePanel.this);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                gsm.mouseMoved(e.getX(), e.getY());
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (gsm.isEndingActive()) return;
                isCameraGliding = false;
                gsm.recordPlayerActivity();
                double mouseX = e.getX();
                double mouseY = e.getY();

                // [Bước 1] Chụp lại điểm thế giới đang nằm ngay dưới mũi tên chuột trước khi đổi zoom
                double worldXBefore = screenToWorldX(mouseX);
                double worldYBefore = screenToWorldY(mouseY);

                // [Bước 2] Lăn lên (< 0) thì phóng to 15%, lăn xuống thì thu nhỏ 15%
                if (e.getWheelRotation() < 0) {
                    setZoom(zoom * 1.15);
                } else {
                    setZoom(zoom / 1.15);
                }

                // [Bước 3] Dời camera sao cho điểm worldXBefore/worldYBefore vẫn nằm đúng dưới con trỏ chuột (zoom-to-cursor)
                cameraX = (mouseX / zoom) - worldXBefore;
                cameraY = (mouseY / zoom) - worldYBefore;

                // [Bước 4] Kẹp lại để camera không lộ vùng đen ngoài rìa bản đồ
                clampCamera();
            }
        };

        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    // === VÒNG LẶP GAME 60 FPS (FIXED TIMESTEP) ===

    public void startGameThread() {
        gameThread = new Thread(this);
        isRunning = true;
        gameThread.start();
    }

    @Override
    public void run() {
        // [Bước 1] Tính khoảng thời gian cho mỗi khung hình: 1 giây = 1 tỷ ns -> 60 FPS ~ 16.67 ms/frame
        double drawInterval = 1000000000.0 / FPS;
        double nextDrawTime = System.nanoTime() + drawInterval;

        while (isRunning) {
            // [Bước 2] Cập nhật toàn bộ logic (năng lượng, hiệu ứng, camera)
            update();

            // [Bước 3] Yêu cầu Swing gọi paintComponent() để vẽ lại màn hình
            repaint();

            // [Bước 4] Tính thời gian còn dư trong khung hình và cho luồng ngủ đúng số mili-giây đó
            // Tại sao cần ngủ? Để game chạy cùng tốc độ 60 FPS trên mọi máy mạnh/yếu và không ăn 100% CPU.
            try {
                double remainingTime = nextDrawTime - System.nanoTime();
                remainingTime = remainingTime / 1000000.0;
                if (remainingTime < 0) remainingTime = 0;
                Thread.sleep((long) remainingTime);
                nextDrawTime += drawInterval;
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    /** Nội suy vị trí/zoom khi camera đang lướt mượt và gọi gsm.update(). */
    private void update() {
        if (isCameraGliding) {
            // Công thức nội suy tuyến tính giảm dần (Lerp): mỗi frame tiến thêm 14% - 16% quãng đường còn lại
            // Giúp camera khởi hành nhanh và giảm tốc êm ái khi tới gần hòn đảo đích.
            zoom += (targetZoom - zoom) * 0.14;
            double goalCamX = (WIDTH / (2.0 * zoom)) - targetWorldX;
            double goalCamY = (HEIGHT / (2.0 * zoom)) - targetWorldY;
            cameraX += (goalCamX - cameraX) * 0.16;
            cameraY += (goalCamY - cameraY) * 0.16;
            clampCamera();

            if (Math.abs(targetZoom - zoom) < 0.002 && Math.hypot(goalCamX - cameraX, goalCamY - cameraY) < 4.0) {
                zoom = targetZoom;
                cameraX = (WIDTH / (2.0 * zoom)) - targetWorldX;
                cameraY = (HEIGHT / (2.0 * zoom)) - targetWorldY;
                clampCamera();
                isCameraGliding = false;
            }
        }
        gsm.update();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // Tạo bản sao Graphics2D riêng (g.create) rồi dispose() trong finally để tránh làm bẩn trạng thái vẽ của Swing
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            if (GameSettings.isScreenShakeEnabled()) {
                int sx = GameSettings.getShakeOffsetX();
                int sy = GameSettings.getShakeOffsetY();
                if (sx != 0 || sy != 0) {
                    g2.translate(sx, sy);
                }
            }
            gsm.draw(g2);
        } finally {
            g2.dispose();
        }
    }
}