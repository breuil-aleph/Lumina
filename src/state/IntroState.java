package state;

import audio.SoundManager;
import core.AssetPaths;
import util.ImageLoader;
import ui.LuminaTheme;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/*
 * =============================================================================
 * LỚP: IntroState (Màn hình mở đầu 3 pha khi vừa bật ứng dụng)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là màn hình đầu tiên người chơi nhìn thấy — chiếu lần lượt
 *   (1) Tiêu đề game Lumina, (2) Logo nhóm cùng 4 linh vật bay quanh quỹ đạo elip,
 *   (3) Hiệu ứng tối dần rồi tự động chuyển sang Menu chính (hoặc bấm chuột để bỏ qua).
 * - Điểm sáng OOP: Kế thừa GameState và tự đóng gói máy trạng thái mini (phase 0/1/2)
 *   cùng lớp nội bộ MagicSparkle cho 35 hạt sáng bay lên.
 * - Thứ tự đọc tiếp theo: Mở state/MenuState.java để xem màn hình Menu chính.
 * =============================================================================
 */
public class IntroState extends GameState {
    // === HẰNG SỐ 3 PHA INTRO & THỜI LƯỢNG (THEO FRAME 60 FPS) ===

    private static final int PHASE_GAME_TITLE = 0;
    private static final int PHASE_TEAM_INTRO = 1;
    private static final int PHASE_GLOBAL_OUT = 2;

    private static final int TITLE_FADE_IN_FRAMES  = 75;
    private static final int TITLE_HOLD_FRAMES     = 110;
    private static final int TITLE_FADE_OUT_FRAMES = 90;

    private static final int TEAM_FADE_IN_FRAMES   = 150;
    private static final int TEAM_HOLD_FRAMES      = 150;
    private static final int GLOBAL_OUT_FRAMES     = 120;

    // === THUỘC TÍNH TÀI NGUYÊN, QUỸ ĐẠO & TRẠNG THÁI FADE ===

    private Image bgGif;
    private BufferedImage gameTitleImg;
    private BufferedImage teamLogoImg;
    private final BufferedImage[] cowImages = new BufferedImage[4];

    private final Color[] memberColors = {
        new Color(255, 175, 190),
        new Color(130, 210, 255),
        new Color(255, 225, 115),
        new Color(150, 245, 175)
    };

    private int phase = PHASE_GAME_TITLE;
    private int phaseTimer = 0;
    private int timer = 0;
    private double cowOrbitAngle = 0;

    private float titleAlpha = 0.0f;
    private float teamAlpha = 0.0f;
    private float globalAlpha = 1.0f;

    private final double centerX = 400;
    private final double centerY = 285;
    private final double radiusX = 280;
    private final double radiusY = 135;

    private final ArrayList<MagicSparkle> sparkles = new ArrayList<>();
    private final Random rand = new Random();

    // === KHỞI TẠO ===

    public IntroState(GameStateManager gsm) {
        super(gsm);
        init();
    }

    @Override
    public void init() {
        SoundManager.setAmbientDesired(false);
        SoundManager.playMenuBgm();

        try {
            File gifFile = new File(AssetPaths.INTRO_BG_GIF);
            if (gifFile.exists()) {
                bgGif = new ImageIcon(gifFile.getPath()).getImage();
            } else {
                URL gifUrl = getClass().getResource("/scenes/intro/bg_intro.gif");
                if (gifUrl != null) {
                    bgGif = new ImageIcon(gifUrl).getImage();
                }
            }
        } catch (Exception ignored) {}

        gameTitleImg = loadIntroImage("game_title");
        teamLogoImg  = loadIntroImage("team_logo");

        for (int i = 0; i < 4; i++) {
            cowImages[i] = loadIntroImage("cow" + (i + 1));
        }

        for (int i = 0; i < 35; i++) {
            MagicSparkle s = new MagicSparkle();
            s.x = rand.nextInt(800);
            s.y = rand.nextInt(600);
            s.speed = 0.4 + rand.nextDouble() * 1.2;
            s.size = 2 + rand.nextInt(4);
            s.opacity = 0.2f + rand.nextFloat() * 0.7f;
            sparkles.add(s);
        }
    }

    private BufferedImage loadIntroImage(String baseName) {
        BufferedImage img = ImageLoader.getOrLoadAnyExt(AssetPaths.DIR_SCENES_INTRO + baseName);
        if (img != null) return img;

        String[] exts = { ".png", ".jpg" };
        for (String ext : exts) {
            try (InputStream is = getClass().getResourceAsStream("/scenes/intro/" + baseName + ext)) {
                if (is != null) return ImageIO.read(is);
            } catch (Exception ignored) {}
        }
        return null;
    }

    // === CẬP NHẬT HOẠT ẢNH 3 PHA (TITLE -> TEAM -> FADE OUT) ===

    @Override
    public void update() {
        timer++;
        phaseTimer++;
        cowOrbitAngle += 0.032;

        for (MagicSparkle s : sparkles) {
            s.y -= s.speed;
            if (s.y < 0) {
                s.y = 600;
                s.x = rand.nextInt(800);
            }
        }

        if (phase == PHASE_GAME_TITLE) {
            if (phaseTimer <= TITLE_FADE_IN_FRAMES) {
                titleAlpha = Math.min(1.0f, phaseTimer / (float) TITLE_FADE_IN_FRAMES);
            } else if (phaseTimer <= TITLE_FADE_IN_FRAMES + TITLE_HOLD_FRAMES) {
                titleAlpha = 1.0f;
            } else {
                int outTick = phaseTimer - TITLE_FADE_IN_FRAMES - TITLE_HOLD_FRAMES;
                titleAlpha = Math.max(0.0f, 1.0f - (outTick / (float) TITLE_FADE_OUT_FRAMES));
                if (titleAlpha <= 0.0f) {
                    phase = PHASE_TEAM_INTRO;
                    phaseTimer = 0;
                }
            }
        } else if (phase == PHASE_TEAM_INTRO) {
            if (phaseTimer <= TEAM_FADE_IN_FRAMES) {
                teamAlpha = Math.min(1.0f, phaseTimer / (float) TEAM_FADE_IN_FRAMES);
            } else if (phaseTimer <= TEAM_FADE_IN_FRAMES + TEAM_HOLD_FRAMES) {
                teamAlpha = 1.0f;
            } else {
                phase = PHASE_GLOBAL_OUT;
                phaseTimer = 0;
            }
        } else if (phase == PHASE_GLOBAL_OUT) {
            globalAlpha = Math.max(0.0f, 1.0f - (phaseTimer / (float) GLOBAL_OUT_FRAMES));
            if (globalAlpha <= 0.0f) {
                gsm.setState(GameStateManager.MENU);
            }
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, 800, 600);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, globalAlpha));

        if (bgGif != null) {
            g2.drawImage(bgGif, 0, 0, 800, 600, gsm.getGamePanel());
        } else {
            g2.setColor(new Color(15, 12, 32));
            g2.fillRect(0, 0, 800, 600);
        }

        g2.setColor(new Color(255, 245, 180));
        for (MagicSparkle s : sparkles) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, s.opacity * globalAlpha));
            g2.fillOval((int) s.x, (int) s.y, (int) s.size, (int) s.size);
        }

        if (phase == PHASE_GAME_TITLE && titleAlpha > 0.005f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, titleAlpha * globalAlpha));
            if (gameTitleImg != null && gameTitleImg.getWidth() > 0 && gameTitleImg.getHeight() > 0) {
                g2.drawImage(gameTitleImg, 0, 0, 800, 600, null);
            } else {
                drawGlowingFallbackTitle(g2, "LUMINA", 305);
            }
        }

        double floatY = Math.sin(timer * 0.07) * 7.0;

        if ((phase == PHASE_TEAM_INTRO || phase == PHASE_GLOBAL_OUT) && teamAlpha > 0.005f) {
            float combinedTeamAlpha = teamAlpha * globalAlpha;
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, combinedTeamAlpha));

            // Quỹ đạo elip: x = centerX + cos(góc) * radiusX, y = centerY + sin(góc) * radiusY
            // Cộng thêm (i * PI/2) để 4 linh vật cách đều nhau đúng 90 độ trên quỹ đạo
            for (int i = 0; i < 4; i++) {
                double currentAngle = cowOrbitAngle + (i * Math.PI / 2.0);
                double cowX = centerX + Math.cos(currentAngle) * radiusX;
                double cowY = centerY + Math.sin(currentAngle) * radiusY + Math.sin(timer * 0.14 + i) * 7;
                drawFlyingCow(g2, (int) cowX, (int) cowY, i);
            }

            if (teamLogoImg != null && teamLogoImg.getWidth() > 0 && teamLogoImg.getHeight() > 0) {
                drawCenteredImageFit(g2, teamLogoImg, 440, 220, (int) (centerY + floatY));
            } else {
                drawGlowingFallbackTitle(g2, "BÒ BIẾT BAY", (int) (centerY + floatY));
                LuminaTheme.drawCenteredText(g2, "Nhóm 21", new Font("Arial", Font.BOLD, 18),
                        new Color(215, 235, 255), (int) (centerY + 45 + floatY));
            }
        }

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f * globalAlpha));
        LuminaTheme.drawCenteredText(g2, "Click chuột để tiếp tục...", new Font("Arial", Font.PLAIN, 13),
                Color.LIGHT_GRAY, 565);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }

    private void drawCenteredImageFit(Graphics2D g2, BufferedImage img, int maxW, int maxH, int centerYPos) {
        double scale = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
        int dw = (int) Math.round(img.getWidth() * scale);
        int dh = (int) Math.round(img.getHeight() * scale);
        int dx = (800 - dw) / 2;
        int dy = centerYPos - dh / 2;
        g2.drawImage(img, dx, dy, dw, dh, null);
    }

    private void drawGlowingFallbackTitle(Graphics2D g2, String text, int y) {
        Font font = new Font("Arial", Font.BOLD, 52);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int x = (800 - fm.stringWidth(text)) / 2;

        g2.setColor(new Color(10, 5, 25, 200));
        g2.drawString(text, x + 4, y + 4);

        g2.setColor(new Color(0, 200, 240));
        g2.drawString(text, x - 1, y - 1);
        g2.drawString(text, x + 1, y - 1);
        g2.drawString(text, x - 1, y + 1);
        g2.drawString(text, x + 1, y + 1);

        g2.setColor(Color.WHITE);
        g2.drawString(text, x, y);
    }

    private void drawFlyingCow(Graphics2D g2, int x, int y, int index) {
        int cowSize = 72;
        Color aura = memberColors[index];

        java.awt.Composite oldComp = g2.getComposite();
        java.awt.Paint oldPaint = g2.getPaint();
        AffineTransform oldTx = g2.getTransform();

        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        int glowR = (int) (cowSize * 0.85 + Math.sin(timer * 0.12 + index) * 4);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        g2.setPaint(new RadialGradientPaint(
                new Point2D.Float(x, y),
                glowR,
                new float[]{ 0.0f, 0.55f, 1.0f },
                new Color[]{
                    new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 190),
                    new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 65),
                    new Color(aura.getRed(), aura.getGreen(), aura.getBlue(), 0)
                }
        ));
        g2.fillOval(x - glowR, y - glowR, glowR * 2, glowR * 2);

        for (int t = 1; t <= 4; t++) {
            double trailAngle = cowOrbitAngle + (index * Math.PI / 2.0) - t * 0.11;
            double tx = centerX + Math.cos(trailAngle) * radiusX;
            double ty = centerY + Math.sin(trailAngle) * radiusY + Math.sin(timer * 0.14 + index - t * 0.3) * 7;
            float ta = Math.max(0.05f, 0.45f - t * 0.10f);
            int rDot = Math.max(3, 9 - t * 2);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ta));
            g2.setColor(t % 2 == 0 ? aura : Color.WHITE);
            g2.fillOval((int) tx - rDot / 2, (int) ty - rDot / 2, rDot, rDot);
        }

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        double tilt = Math.sin(timer * 0.14 + index) * 0.12;
        g2.translate(x, y);
        g2.rotate(tilt);

        int drawX = -cowSize / 2;
        int drawY = -cowSize / 2;

        if (cowImages[index] != null) {
            g2.drawImage(cowImages[index], drawX, drawY, cowSize, cowSize, null);
        } else {
            g2.setColor(aura);
            g2.fillOval(drawX, drawY, cowSize, cowSize);

            int wingOffset = (int) (Math.sin(timer * 0.35 + index) * 4);
            g2.setColor(new Color(255, 255, 255, 220));
            g2.fillOval(drawX - 8, drawY + 14 + wingOffset, 16, 12);
            g2.fillOval(drawX + cowSize - 8, drawY + 14 - wingOffset, 16, 12);
        }

        g2.setTransform(oldTx);
        g2.setPaint(oldPaint);
        g2.setComposite(oldComp);
    }

    @Override
    public void mousePressed(int x, int y) {
        gsm.setState(GameStateManager.MENU);
    }

    @Override
    public void mouseMoved(int x, int y) {}

    // === LỚP NỘI BỘ HẠT SÁNG INTRO ===

    private static class MagicSparkle {
        double x, y, speed, size;
        float opacity;
    }
}