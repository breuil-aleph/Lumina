package core;

import state.GameStateManager;
import state.PlayState;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;

public class GamePanel extends JPanel implements Runnable {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    private Thread gameThread;
    private boolean isRunning = false;
    private final int FPS = 60;

    private GameStateManager gsm;

    public double cameraX = 0;
    public double cameraY = 0;
    public double zoom = 0.22;

    // Camera lướt & zoom mượt tới mục tiêu
    private boolean isCameraGliding = false;
    private double targetWorldX = 0;
    private double targetWorldY = 0;
    private double targetZoom = 0.22;

    public GamePanel() {
        this.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.setFocusable(true);

        this.gsm = new GameStateManager(this);
        setupMouseListeners();
        clampCamera();
    }

    public void smoothPanAndZoomTo(double worldX, double worldY, double desiredZoom) {
        this.targetWorldX = worldX;
        this.targetWorldY = worldY;
        this.targetZoom = Math.max(0.062, Math.min(1.5, desiredZoom));
        this.isCameraGliding = true;
    }

    public void centerCameraOnMap() {
        isCameraGliding = false;
        cameraX = (WIDTH / (2.0 * zoom)) - PlayState.MAP_CENTER_X;
        cameraY = (HEIGHT / (2.0 * zoom)) - PlayState.MAP_CENTER_Y;
    }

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

    private void setupMouseListeners() {
        MouseAdapter ma = new MouseAdapter() {
            int pressX, pressY;
            int lastX, lastY;
            boolean isDragging = false;

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                pressX = lastX = e.getX();
                pressY = lastY = e.getY();
                isDragging = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (gsm.isEndingActive()) return;
                if (Math.hypot(e.getX() - pressX, e.getY() - pressY) > 5) {
                    isDragging = true;
                    isCameraGliding = false;
                }

                gsm.recordPlayerActivity();
                cameraX += (e.getX() - lastX) / zoom;
                cameraY += (e.getY() - lastY) / zoom;
                lastX = e.getX();
                lastY = e.getY();

                clampCamera();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!isDragging) {
                    gsm.mousePressed(e.getX(), e.getY());
                }
                isDragging = false;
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

                double worldXBefore = (mouseX / zoom) - cameraX;
                double worldYBefore = (mouseY / zoom) - cameraY;

                double minZoom = 0.062;
                double maxZoom = 1.5;

                if (e.getWheelRotation() < 0) {
                    zoom = Math.min(maxZoom, zoom * 1.15);
                } else {
                    zoom = Math.max(minZoom, zoom / 1.15);
                }

                cameraX = (mouseX / zoom) - worldXBefore;
                cameraY = (mouseY / zoom) - worldYBefore;

                clampCamera();
            }
        };

        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    public void startGameThread() {
        gameThread = new Thread(this);
        isRunning = true;
        gameThread.start();
    }

    @Override
    public void run() {
        double drawInterval = 1000000000.0 / FPS;
        double nextDrawTime = System.nanoTime() + drawInterval;

        while (isRunning) {
            update();
            repaint();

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

    private void update() {
        if (isCameraGliding) {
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
        Graphics2D g2 = (Graphics2D) g;
        gsm.draw(g2);
        g2.dispose();
    }
}