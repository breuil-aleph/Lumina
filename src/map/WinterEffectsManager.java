package map;

import core.AssetPaths;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/*
 * =============================================================================
 * LỚP: WinterEffectsManager (Đạo diễn hiệu ứng mùa đông của Đảo Nước)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Tạo sức sống cho Băng Tuyết Đảo bằng 3 yếu tố chuyển động
 *   độc lập: 35 bông tuyết rơi xoay tròn, 2 người tuyết đi dạo qua lại và cỗ xe
 *   tuần lộc bay nhấp nhô theo sóng sin kèm vệt bụi sao băng giá.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & Đóng gói gọn bằng các lớp tĩnh nội bộ
 *   (private static class Snowflake, Snowman, ReindeerSleigh) để không lộ chi tiết
 *   ra bên ngoài package map.
 * - Thứ tự đọc tiếp theo: Mở map/ThunderArea.java để xem cách vẽ tia sét phân nhánh
 *   và lớp overlay bay trên ngọn cây.
 * =============================================================================
 */
public class WinterEffectsManager {
    private List<Snowflake> snowflakes = new ArrayList<>();
    private List<Snowman> snowmen = new ArrayList<>();
    private ReindeerSleigh sleigh;

    private int islandCenterX, islandCenterY, islandWidth, islandHeight;

    public WinterEffectsManager(int centerX, int centerY, int width, int height) {
        this.islandCenterX = centerX;
        this.islandCenterY = centerY;
        this.islandWidth = width;
        this.islandHeight = height;

        // Khởi tạo 35 bông tuyết rơi và xoay tròn trong phạm vi đảo
        for (int i = 0; i < 35; i++) {
            snowflakes.add(new Snowflake(centerX, centerY, width, height));
        }
        
        snowmen.add(new Snowman(centerX - 120, centerY - 50));
        snowmen.add(new Snowman(centerX + 80, centerY + 30));

        sleigh = new ReindeerSleigh(centerX - width / 2, centerY - height / 2 - 40);
    }

    public void update() {
        for (Snowflake sf : snowflakes) {
            sf.update(islandCenterX, islandCenterY, islandWidth, islandHeight);
        }
        for (Snowman sm : snowmen) {
            sm.update();
        }
        sleigh.update(islandCenterX, islandWidth);
    }

    public void draw(Graphics2D g2) {
        sleigh.draw(g2);
        for (Snowman sm : snowmen) {
            sm.draw(g2);
        }
        for (Snowflake sf : snowflakes) {
            sf.draw(g2);
        }
    }

    // --- LỚP BÔNG TUYẾT RƠI & XOAY TRÒN ---
    private static class Snowflake {
        double x, y;
        double speedY, speedX;
        double angle = 0;       // Góc xoay hiện tại của bông tuyết
        double rotSpeed;        // Tốc độ xoay nhanh/chậm
        int size;               // Kích thước hiển thị bông tuyết
        int cX, cY, w, h;
        private static BufferedImage snowImg;

        public Snowflake(int centerX, int centerY, int width, int height) {
            this.cX = centerX;
            this.cY = centerY;
            this.w = width;
            this.h = height;
            
            // Nạp ảnh bông tuyết (chỉ load 1 lần dùng chung)
            if (snowImg == null) {
                snowImg = ImageHelper.loadImage(AssetPaths.WATER_SNOWFLAKE);
            }
            reset();
        }

        public void reset() {
            x = cX - (w / 2.0) + Math.random() * w;
            y = cY - (h / 2.0) - Math.random() * 200;
            speedY = 0.8 + Math.random() * 1.5; // Tốc độ rơi nhẹ nhàng
            speedX = -0.2 + Math.random() * 0.4; // Gió thổi ngang lất phất
            rotSpeed = -0.03 + Math.random() * 0.06; // Tốc độ và hướng xoay ngẫu nhiên
            size = 16 + (int)(Math.random() * 16);     // Kích thước từ 16 đến 32 pixel
        }

        public void update(int centerX, int centerY, int width, int height) {
            y += speedY;
            x += speedX + Math.sin(y * 0.04) * 0.3; // Hiệu ứng lượn sóng theo gió
            angle += rotSpeed;                      // Tăng góc xoay theo thời gian

            // Khi rơi qua khỏi đáy đảo thì tái sinh lại ở phía trên
            if (y > centerY + (height / 2.0)) {
                x = centerX - (width / 2.0) + Math.random() * width;
                y = centerY - (height / 2.0) - 50;
            }
        }

        public void draw(Graphics2D g2) {
            if (snowImg != null) {
                // Lưu trạng thái cọ vẽ cũ
                AffineTransform oldTransform = g2.getTransform();

                // Dịch chuyển tâm cọ vẽ đến vị trí bông tuyết và thực hiện xoay góc (angle)
                g2.translate(x + size / 2.0, y + size / 2.0);
                g2.rotate(angle);

                // Vẽ ảnh bông tuyết (căn giữa tâm xoay)
                g2.drawImage(snowImg, -size / 2, -size / 2, size, size, null);

                // Khôi phục trạng thái cọ vẽ
                g2.setTransform(oldTransform);
            } else {
                // Dự phòng nếu chưa tìm thấy ảnh
                g2.setColor(Color.WHITE);
                g2.fillOval((int)x, (int)y, size / 2, size / 2);
            }
        }
    }

    // --- NGƯỜI TUYẾT ---
    private static class Snowman {
        double x, y;
        double startX;
        int direction = 1;

        public Snowman(double x, double y) {
            this.x = x;
            this.y = y;
            this.startX = x;
        }

        public void update() {
            x += 0.3 * direction;
            if (x > startX + 70) direction = -1;
            if (x < startX - 70) direction = 1;
        }

        public void draw(Graphics2D g2) {
            g2.setColor(Color.WHITE);
            g2.fillOval((int)x, (int)y + 12, 22, 22);
            g2.fillOval((int)x + 3, (int)y + 4, 16, 16);
            g2.fillOval((int)x + 5, (int)y, 12, 12);
            
            g2.setColor(Color.BLACK);
            g2.fillRect((int)x + 7, (int)y + 3, 2, 2);
            g2.fillRect((int)x + 11, (int)y + 3, 2, 2);
        }
    }

    // --- TUẦN LỘC BAY & HIỆU ỨNG CHÂN CHUYỂN ĐỘNG + BỤI PHÉP THUẬT ---
    private static class ReindeerSleigh {
        private static final int FRAME_COUNT = 6;
        double x, y, baseY;
        double angle = 0;
        double animTimer = 0;
        int currentFrame = 0;
        private BufferedImage sleighImg;
        private BufferedImage[] frames;
        private final List<FrostSparkle> trailSparkles = new ArrayList<>();

        public ReindeerSleigh(double startX, double startY) {
            this.x = startX;
            this.y = startY;
            this.baseY = startY;

            BufferedImage sheet = ImageHelper.loadImage(AssetPaths.WATER_REINDEER_SHEET);
            if (sheet != null) {
                frames = new BufferedImage[FRAME_COUNT];
                int fw = sheet.getWidth() / FRAME_COUNT;
                int fh = sheet.getHeight();
                for (int i = 0; i < FRAME_COUNT; i++) {
                    frames[i] = sheet.getSubimage(i * fw, 0, fw, fh);
                }
            } else {
                sleighImg = ImageHelper.loadImage(AssetPaths.WATER_REINDEER);
            }
        }

        public void update(int centerX, int width) {
            x += 1.4;
            angle += 0.05;
            // Sóng sin(angle) dao động trong [-1, +1] -> nhân 14 giúp tuần lộc bay nhấp nhô lên xuống ±14px quanh baseY
            y = baseY + Math.sin(angle) * 14.0;

            // Chuyển frame hoạt ảnh chân phi nước đại
            animTimer += 0.22;
            if (animTimer >= 1.0) {
                currentFrame = (currentFrame + 1) % FRAME_COUNT;
                animTimer = 0;
            }

            // Sinh hạt bụi sao tuyết lấp lánh phía sau vó chân tuần lộc
            if (Math.random() < 0.75) {
                trailSparkles.add(new FrostSparkle(
                    x + 22 + Math.random() * 20,
                    y + 42 + Math.random() * 18
                ));
            }
            for (int i = trailSparkles.size() - 1; i >= 0; i--) {
                FrostSparkle sp = trailSparkles.get(i);
                sp.update();
                if (sp.alpha <= 0.02f) {
                    trailSparkles.remove(i);
                }
            }

            if (x > centerX + (width / 2.0)) {
                x = centerX - (width / 2.0) - 110;
            }
        }

        public void draw(Graphics2D g2) {
            // Vẽ dải bụi sao tuyết phía sau
            for (FrostSparkle sp : trailSparkles) {
                sp.draw(g2);
            }

            BufferedImage imgToDraw = (frames != null) ? frames[currentFrame] : sleighImg;
            if (imgToDraw != null) {
                int drawW = 110;
                int drawH = (int) (drawW * ((double) imgToDraw.getHeight() / imgToDraw.getWidth()));

                // Nghiêng nhẹ theo nhịp sóng bay
                double tiltRad = Math.cos(angle) * 0.07;
                AffineTransform old = g2.getTransform();
                g2.rotate(tiltRad, x + drawW / 2.0, y + drawH / 2.0);
                g2.drawImage(imgToDraw, (int) x, (int) y, drawW, drawH, null);
                g2.setTransform(old);
            } else {
                g2.setColor(new Color(180, 120, 70));
                g2.fillRect((int) x, (int) y, 35, 12);
                g2.setColor(Color.YELLOW);
                g2.setFont(new Font("Arial", Font.BOLD, 10));
                g2.drawString("Tuần Lộc", (int) x - 10, (int) y - 4);
            }
        }

        private static class FrostSparkle {
            double sx, sy, vx, vy, size;
            float alpha = 0.9f;

            FrostSparkle(double x, double y) {
                this.sx = x;
                this.sy = y;
                this.vx = -0.6 - Math.random() * 0.8;
                this.vy = 0.15 + (Math.random() - 0.5) * 0.5;
                this.size = 2.5 + Math.random() * 3.5;
            }

            void update() {
                sx += vx;
                sy += vy;
                alpha -= 0.028f;
            }

            void draw(Graphics2D g2) {
                int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
                g2.setColor(new Color(140, 225, 255, a / 2));
                int gSize = (int) (size * 2.2);
                g2.fillOval((int) (sx - gSize / 2.0), (int) (sy - gSize / 2.0), gSize, gSize);

                g2.setColor(new Color(235, 250, 255, a));
                int cSize = (int) size;
                g2.fillOval((int) (sx - cSize / 2.0), (int) (sy - cSize / 2.0), cSize, cSize);
            }
        }
    }
}