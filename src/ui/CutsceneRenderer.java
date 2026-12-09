package ui;

import core.AssetPaths;
import core.GamePanel;
import data.PlayerProgress;
import map.TempleArea;
import state.PlayState;
import util.ImageLoader;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;

/*
 * =============================================================================
 * LỚP: CutsceneRenderer (Đạo diễn chiếu phim Mở khóa đảo & Ending hồi sinh)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Phụ trách toàn bộ cảnh điện ảnh trong màn chơi gồm:
 *   cutscene chào mừng mỗi khi mở khóa đảo mới, chuỗi Ending 6 câu thoại kết hợp
 *   chuyển nền cross-fade hồi sinh Cây Thần khi bấm Sách Phép, và màn hình chiến thắng.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) + Đóng gói trạng thái cutscene; dùng
 *   callback IntConsumer để báo ngược lại PlayState tự quay camera về đảo vừa mở
 *   mà không tạo phụ thuộc vòng tròn giữa 2 lớp.
 * - Thứ tự đọc tiếp theo: Mở ui/SettingsModal.java và ui/IslandFogRenderer.java.
 * =============================================================================
 */
public class CutsceneRenderer {

    private static final String VICTORY_TITLE = "CỤ BẢO HỘ LUMOS  •  CHÚC MỪNG PHÁ ĐẢO LUMINA!";
    private static final String VICTORY_TEXT = "Tuyệt vời quá, Lữ Khách huyền thoại! Cả bốn hòn đảo Lửa – Băng – Sấm – Gió đã trọn vẹn thức giấc, cuốn Sách Thánh thất lạc đã trở về và Cây Thần Ánh Sáng nay bừng nở rực rỡ hơn bao giờ hết! Chúc mừng bạn đã hồi sinh Đảo Thần và chính thức PHÁ ĐẢO GAME LUMINA!";

    private static final String[] MAP_UNLOCK_TITLES = {
        "",
        "HỎA TINH ĐẢO  •  Ngọn Lửa Khởi Nguyên",
        "BĂNG TUYẾT ĐẢO  •  Cực Quang Thức Giấc",
        "LÔI ĐÌNH ĐẢO  •  Nhịp Đập Sấm Rền",
        "PHONG VÂN ĐẢO  •  Khúc Ca Gió Ngàn"
    };

    private static final String[] MAP_UNLOCK_DIALOGUES = {
        "",
        "Giữa màn sương lạnh lẽo của đại phong ấn, trái tim dung nham nơi Hỏa Tinh Đảo vẫn kiêu hãnh rực cháy! Hãy gieo mầm trên thềm đá đỏ — để từng đốm lửa sinh mệnh thắp lại nhịp thở đầu tiên cho Cây Thần!",
        "Làn sương ngủ đông ngàn năm vỡ tan dưới dải cực quang xanh biếc! Băng Tuyết Đảo cựa mình tỉnh giấc — nơi những tháp pha lê ngân vang khúc hát tinh khôi, kết tinh dòng linh lực mát lành truyền về Đảo Thần!",
        "Một tia chớp tím xé toạc bầu trời tĩnh mịch, đánh thức viên Lôi Cầu cổ xưa đang say ngủ! Giữa tiếng sấm vang vọng vách đá thạch anh, luồng sinh khí mãnh liệt như mạch điện sống đang cuộn trào trở lại!",
        "Ngọn gió ngọc lục bảo cuốn phăng bức màn phong ấn cuối cùng, trả lại bầu trời nắng ấm cho Phong Vân Đảo! Bốn nguồn linh khí đất trời nay đã hội tụ — thời khắc tìm Sách Thánh hồi sinh Cây Thần đã điểm!"
    };

    private static final Color[] MAP_UNLOCK_PRIMARY = {
        Color.WHITE, new Color(255, 185, 75), new Color(125, 235, 255), new Color(215, 155, 255), new Color(120, 250, 210)
    };
    private static final Color[] MAP_UNLOCK_SECONDARY = {
        Color.GRAY, new Color(255, 90, 30), new Color(50, 165, 255), new Color(155, 70, 255), new Color(45, 200, 165)
    };
    private static final Color[] MAP_UNLOCK_TINT = {
        new Color(18, 22, 34), new Color(32, 16, 14), new Color(12, 24, 42), new Color(24, 14, 40), new Color(12, 30, 28)
    };

    private static final String[][] ENDING_DIALOGUES = {
        { "Sách Phép Cổ", "Trang sách cổ phát sáng rực rỡ! Phong ấn ngàn năm bao phủ Đền Trung Tâm đang bắt đầu rung chuyển..." },
        { "Sách Phép Cổ", "Dòng chảy năng lượng từ Đảo Lửa và Đảo Nước đang hội tụ về trung tâm khu vườn!" },
        { "Cụ Bảo Hộ Lumos", "Nhìn kìa! Sức mạnh của Sét và Gió cũng đã hòa vào luồng ánh sáng thiêng liêng!" },
        { "Lữ Khách Lumi", "Mặt đất đang chuyển mình... những vết nứt phong ấn trên ngôi đền dần tan biến!" },
        { "Cụ Bảo Hộ Lumos", "Cây Thần Ánh Sáng đang vươn mình thức giấc! Nguồn sinh khí bất tận đã trở lại với Lumina!" },
        { "Cụ Bảo Hộ Lumos", "Chúc mừng con, người bảo hộ vĩ đại! Thế giới Lumina đã hoàn toàn hồi sinh rực rỡ!" }
    };

    private final BufferedImage[] endingBgImages = new BufferedImage[5];
    private final BufferedImage[] mapUnlockImages = new BufferedImage[5];
    private final BufferedImage victoryEndingImg;

    private boolean isEndingActive = false;
    private boolean isEndingCompleted = false;
    private int endingStage = -1;
    private long endingStageChangedAt = 0;
    private int endingDialogueIndex = 0;

    private boolean isVictoryScreenActive = false;
    private long victoryScreenStartMs = 0;

    private boolean[] mapUnlockShown = { true, false, false, false, false };
    private int activeUnlockCutsceneId = -1;
    private long unlockCutsceneStartMs = 0;

    public CutsceneRenderer() {
        for (int i = 0; i < 5; i++) {
            endingBgImages[i] = ImageLoader.getOrLoadImage(AssetPaths.endingBg(i + 1));
        }
        for (int i = 1; i <= 4; i++) {
            mapUnlockImages[i] = ImageLoader.getOrLoadImage(AssetPaths.unlockMapScene(i));
        }
        victoryEndingImg = ImageLoader.getOrLoadImage(AssetPaths.STORY_VICTORY);
    }

    public void resetForNewGame() {
        isEndingActive = false;
        isEndingCompleted = false;
        endingStage = -1;
        endingDialogueIndex = 0;
        isVictoryScreenActive = false;
        mapUnlockShown = new boolean[]{ true, false, false, false, false };
        activeUnlockCutsceneId = -1;
    }

    public void syncUnlockedIslands(PlayerProgress progress) {
        if (progress == null) return;
        for (int i = 1; i <= 4; i++) {
            mapUnlockShown[i] = progress.isIslandUnlocked(i);
        }
        activeUnlockCutsceneId = -1;
    }

    public boolean isEndingActive() {
        return isEndingActive;
    }

    public boolean isEndingCompleted() {
        return isEndingCompleted;
    }

    public boolean hasActiveOverlay() {
        return isVictoryScreenActive || (activeUnlockCutsceneId >= 1 && activeUnlockCutsceneId <= 4) || isEndingActive;
    }

    // === CẬP NHẬT & XỬ LÝ TƯƠNG TÁC CUTSCENE ===

    public void startEnding() {
        isEndingActive = true;
        endingDialogueIndex = 0;
        endingStage = -1;
        endingStageChangedAt = System.currentTimeMillis();
    }

    public void updateUnlockCutscenes(long now, PlayerProgress progress, IntConsumer onIslandUnlocked) {
        if (progress == null || activeUnlockCutsceneId != -1 || isEndingActive) return;
        for (int isl = 1; isl <= 4; isl++) {
            if (progress.isIslandUnlocked(isl) && !mapUnlockShown[isl]) {
                mapUnlockShown[isl] = true;
                activeUnlockCutsceneId = isl;
                unlockCutsceneStartMs = now;
                if (onIslandUnlocked != null) {
                    onIslandUnlocked.accept(isl);
                }
                break;
            }
        }
    }

    public boolean handleMousePressed(int x, int y) {
        if (isVictoryScreenActive) {
            if (System.currentTimeMillis() - victoryScreenStartMs >= 300) {
                isVictoryScreenActive = false;
            }
            return true;
        }
        if (activeUnlockCutsceneId != -1) {
            if (System.currentTimeMillis() - unlockCutsceneStartMs >= 250) {
                activeUnlockCutsceneId = -1;
            }
            return true;
        }
        if (isEndingActive) {
            if (x >= 690 && x <= 780 && y >= 18 && y <= 54) {
                isEndingActive = false;
                isEndingCompleted = true;
                endingStage = 4;
                endingStageChangedAt = System.currentTimeMillis() - 2000;
                endingDialogueIndex = 0;
                return true;
            }
            endingDialogueIndex++;
            endingStage++;
            endingStageChangedAt = System.currentTimeMillis();
            if (endingDialogueIndex >= ENDING_DIALOGUES.length) {
                isEndingActive = false;
                isEndingCompleted = true;
                endingStage = 4;
                endingDialogueIndex = 0;
                isVictoryScreenActive = true;
                victoryScreenStartMs = System.currentTimeMillis();
            }
            return true;
        }
        return false;
    }

    // === VẼ NỀN THẾ GIỚI, ĐỀN THỜ & CÁC LỚP OVERLAY CUTSCENE ===

    public void drawWorldBackground(Graphics2D g2, BufferedImage normalBg) {
        if (!isEndingActive && isEndingCompleted) {
            drawBgLayer(g2, endingBgImages[4], 1.0f);
            return;
        }

        if (!isEndingActive || endingStage < 0) {
            drawBgLayer(g2, normalBg, 1.0f);
            return;
        }

        int curIdx = Math.min(endingStage, endingBgImages.length - 1);
        int prevIdx = curIdx - 1;

        long elapsed = System.currentTimeMillis() - endingStageChangedAt;
        double fadeDurationMs = 1500.0;
        float alpha = (float) Math.min(1.0, elapsed / fadeDurationMs);

        Composite oldComp = g2.getComposite();

        if (alpha < 1.0f) {
            if (prevIdx < 0) {
                drawBgLayer(g2, normalBg, 1.0f);
            } else {
                drawBgLayer(g2, endingBgImages[prevIdx], 1.0f);
            }
        }

        drawBgLayer(g2, endingBgImages[curIdx], alpha);
        g2.setComposite(oldComp);
    }

    public void drawTempleTiles(Graphics2D g2, TempleArea templeArea) {
        if (templeArea == null) return;
        if (isEndingActive) {
            templeArea.drawSteppedTemple(g2, endingStage, endingStageChangedAt);
        } else if (isEndingCompleted) {
            templeArea.drawSteppedTemple(g2, 4, endingStageChangedAt);
        } else {
            templeArea.drawTiles(g2);
        }
    }

    public void drawActiveOverlay(Graphics2D g2) {
        if (isVictoryScreenActive) {
            drawVictoryEndingOverlay(g2, victoryScreenStartMs);
        } else if (activeUnlockCutsceneId >= 1 && activeUnlockCutsceneId <= 4) {
            drawMapUnlockOverlay(g2, activeUnlockCutsceneId, unlockCutsceneStartMs);
        } else if (isEndingActive) {
            drawEndingStoryOverlay(g2, endingDialogueIndex);
        }
    }

    private void drawBgLayer(Graphics2D g2, BufferedImage img, float alpha) {
        if (img == null || alpha <= 0.01f) return;

        int bh = (int) PlayState.MAP_TOTAL_HEIGHT;
        int by = (int) PlayState.MAP_BOUND_TOP;
        double aspect = (double) img.getWidth() / img.getHeight();
        int bw = (int) Math.max(PlayState.MAP_TOTAL_WIDTH, Math.round(bh * aspect));
        int bx = (int) Math.round(PlayState.MAP_CENTER_X - bw / 2.0);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.drawImage(img, bx, by, bw, bh, null);
    }

    private void drawEndingStoryOverlay(Graphics2D g2, int endingDialogueIndex) {
        if (endingDialogueIndex < 0 || endingDialogueIndex >= ENDING_DIALOGUES.length) return;

        int boxX = 40, boxY = 425, boxW = 720, boxH = 145;

        BufferedImage endBoxImg = ImageLoader.getOrLoadAnyExt(AssetPaths.ENDING_DIALOGUE_BOX);
        if (endBoxImg == null) endBoxImg = ImageLoader.getOrLoadAnyExt(AssetPaths.STORY_DIALOGUE_BOX);

        if (endBoxImg != null) {
            g2.drawImage(endBoxImg, boxX, boxY, boxW, boxH, null);
        } else {
            g2.setColor(new Color(16, 20, 34, 215));
            g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);
            g2.setColor(new Color(255, 215, 0, 220));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);
        }

        String speaker = ENDING_DIALOGUES[endingDialogueIndex][0];
        String content = ENDING_DIALOGUES[endingDialogueIndex][1];

        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.setColor(new Color(255, 225, 120));
        g2.drawString(speaker, boxX + 28, boxY + 34);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        LuminaTheme.drawWrappedTextPlain(g2, content, boxX + 28, boxY + 62, boxW - 56, 24, Color.WHITE);

        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(200, 215, 240));
        String hint = (endingDialogueIndex < ENDING_DIALOGUES.length - 1)
                ? "Click chuột để tiếp tục (" + (endingDialogueIndex + 1) + "/" + ENDING_DIALOGUES.length + ") >>"
                : "Click chuột để hoàn tất & quay lại khu vườn >>";
        g2.drawString(hint, boxX + boxW - g2.getFontMetrics().stringWidth(hint) - 26, boxY + boxH - 16);
    }

    private void drawVictoryEndingOverlay(Graphics2D g2, long victoryScreenStartMs) {
        int w = GamePanel.WIDTH;
        int h = GamePanel.HEIGHT;

        Composite oldComp = g2.getComposite();
        Stroke oldStroke = g2.getStroke();
        Paint oldPaint = g2.getPaint();

        long elapsed = System.currentTimeMillis() - victoryScreenStartMs;
        float fadeAlpha = (float) Math.min(1.0, elapsed / 500.0);

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fadeAlpha));

        Color primary = new Color(255, 222, 110);
        Color secondary = new Color(255, 160, 45);

        g2.setColor(new Color(12, 14, 28));
        g2.fillRect(0, 0, w, h);

        if (victoryEndingImg != null) {
            int drawW = w;
            int drawH = (int) Math.round(drawW * (double) victoryEndingImg.getHeight() / victoryEndingImg.getWidth());
            g2.drawImage(victoryEndingImg, 0, 0, drawW, drawH, null);

            g2.setPaint(new GradientPaint(
                0, Math.max(0, drawH - 115), new Color(12, 14, 28, 0),
                0, drawH, new Color(12, 14, 28, 255)
            ));
            g2.fillRect(0, Math.max(0, drawH - 115), w, 125);
        }

        int m = 10;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 95));
        g2.setStroke(new BasicStroke(5.5f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 225));
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 90));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(m + 5, m + 5, w - (m + 5) * 2, h - (m + 5) * 2, 14, 14);

        drawUnlockStar(g2, 22, 22, 7.5, 2.6, primary);
        drawUnlockStar(g2, w - 22, 22, 7.5, 2.6, primary);
        drawUnlockStar(g2, 22, h - 22, 7.5, 2.6, primary);
        drawUnlockStar(g2, w - 22, h - 22, 7.5, 2.6, primary);

        int boxX = 30, boxY = 416, boxW = 740, boxH = 158;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 70));
        g2.setStroke(new BasicStroke(4.5f));
        g2.drawRoundRect(boxX - 2, boxY - 2, boxW + 4, boxH + 4, 20, 20);

        g2.setPaint(new GradientPaint(
            0, boxY, new Color(24, 26, 46, 238),
            0, boxY + boxH, new Color(10, 12, 24, 248)
        ));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 240));
        g2.setStroke(new BasicStroke(2.4f));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 75));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(boxX + 5, boxY + 5, boxW - 10, boxH - 10, 14, 14);

        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics titleFm = g2.getFontMetrics();
        int plateW = titleFm.stringWidth(VICTORY_TITLE) + 52;
        int plateH = 34;
        int plateX = boxX + 20;
        int plateY = boxY - 17;

        g2.setPaint(new GradientPaint(
            plateX, plateY, new Color(46, 42, 74, 250),
            plateX, plateY + plateH, new Color(26, 26, 48, 252)
        ));
        g2.fillRoundRect(plateX, plateY, plateW, plateH, 12, 12);
        g2.setColor(primary);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(plateX, plateY, plateW, plateH, 12, 12);

        drawUnlockStar(g2, plateX + 18, plateY + plateH / 2, 6.2, 2.2, primary);
        g2.setColor(new Color(255, 242, 180));
        g2.drawString(VICTORY_TITLE, plateX + 32, plateY + 22);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        LuminaTheme.drawWrappedTextPlain(g2, VICTORY_TEXT, boxX + 25, boxY + 44, boxW - 50, 23, new Color(250, 250, 255));

        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(255, 228, 138, 225));
        String hint = "Click chuột để quay lại khu vườn đã hồi sinh  >>";
        g2.drawString(hint, boxX + boxW - g2.getFontMetrics().stringWidth(hint) - 22, boxY + boxH - 13);

        g2.setPaint(oldPaint);
        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }

    private void drawMapUnlockOverlay(Graphics2D g2, int islandId, long unlockCutsceneStartMs) {
        if (islandId < 1 || islandId > 4) return;

        int w = GamePanel.WIDTH;
        int h = GamePanel.HEIGHT;

        Composite oldComp = g2.getComposite();
        Stroke oldStroke = g2.getStroke();
        Paint oldPaint = g2.getPaint();

        long elapsed = System.currentTimeMillis() - unlockCutsceneStartMs;
        float fadeAlpha = (float) Math.min(1.0, elapsed / 450.0);

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fadeAlpha));

        Color primary = MAP_UNLOCK_PRIMARY[islandId];
        Color secondary = MAP_UNLOCK_SECONDARY[islandId];
        Color tint = MAP_UNLOCK_TINT[islandId];

        g2.setColor(new Color(tint.getRed() / 2, tint.getGreen() / 2, tint.getBlue() / 2));
        g2.fillRect(0, 0, w, h);

        BufferedImage img = mapUnlockImages[islandId];
        if (img != null) {
            int drawW = w;
            int drawH = (int) Math.round(drawW * (double) img.getHeight() / img.getWidth());
            g2.drawImage(img, 0, 0, drawW, drawH, null);

            GradientPaint fade = new GradientPaint(
                0, Math.max(0, drawH - 115), new Color(tint.getRed() / 2, tint.getGreen() / 2, tint.getBlue() / 2, 0),
                0, drawH, new Color(tint.getRed() / 2, tint.getGreen() / 2, tint.getBlue() / 2, 255)
            );
            g2.setPaint(fade);
            g2.fillRect(0, Math.max(0, drawH - 115), w, 125);
        }

        int m = 10;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 85));
        g2.setStroke(new BasicStroke(5f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 210));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 80));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(m + 5, m + 5, w - (m + 5) * 2, h - (m + 5) * 2, 14, 14);

        drawUnlockStar(g2, 22, 22, 7, 2.5, primary);
        drawUnlockStar(g2, w - 22, 22, 7, 2.5, primary);
        drawUnlockStar(g2, 22, h - 22, 7, 2.5, primary);
        drawUnlockStar(g2, w - 22, h - 22, 7, 2.5, primary);

        int boxX = 34, boxY = 420, boxW = 732, boxH = 152;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 65));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRoundRect(boxX - 2, boxY - 2, boxW + 4, boxH + 4, 20, 20);

        g2.setPaint(new GradientPaint(
            0, boxY, new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 236),
            0, boxY + boxH, new Color(8, 10, 18, 246)
        ));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 235));
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 70));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(boxX + 5, boxY + 5, boxW - 10, boxH - 10, 14, 14);

        String title = MAP_UNLOCK_TITLES[islandId];
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        FontMetrics titleFm = g2.getFontMetrics();
        int plateW = titleFm.stringWidth(title) + 52;
        int plateH = 34;
        int plateX = boxX + 20;
        int plateY = boxY - 17;

        g2.setColor(new Color(
            Math.min(255, tint.getRed() + 18),
            Math.min(255, tint.getGreen() + 18),
            Math.min(255, tint.getBlue() + 24),
            248
        ));
        g2.fillRoundRect(plateX, plateY, plateW, plateH, 12, 12);
        g2.setColor(primary);
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawRoundRect(plateX, plateY, plateW, plateH, 12, 12);

        drawUnlockStar(g2, plateX + 18, plateY + plateH / 2, 6, 2.2, primary);
        g2.setColor(new Color(
            Math.min(255, primary.getRed() + 45),
            Math.min(255, primary.getGreen() + 45),
            Math.min(255, primary.getBlue() + 45)
        ));
        g2.drawString(title, plateX + 32, plateY + 22);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        LuminaTheme.drawWrappedTextPlain(g2, MAP_UNLOCK_DIALOGUES[islandId], boxX + 26, boxY + 45, boxW - 52, 24, new Color(244, 248, 255));

        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(
            Math.min(255, primary.getRed() + 35),
            Math.min(255, primary.getGreen() + 35),
            Math.min(255, primary.getBlue() + 35),
            215
        ));
        String hint = "Nhấn chuột để bước vào khu vườn  >>";
        g2.drawString(hint, boxX + boxW - g2.getFontMetrics().stringWidth(hint) - 22, boxY + boxH - 14);

        g2.setPaint(oldPaint);
        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }

    private void drawUnlockStar(Graphics2D g2, int cx, int cy, double outerR, double innerR, Color c) {
        Path2D.Double star = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4.0 - Math.PI / 2.0;
            double r = (i % 2 == 0) ? outerR : innerR;
            double px = cx + Math.cos(ang) * r;
            double py = cy + Math.sin(ang) * r;
            if (i == 0) star.moveTo(px, py);
            else star.lineTo(px, py);
        }
        star.closePath();
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 85));
        g2.fillOval((int) (cx - outerR * 1.3), (int) (cy - outerR * 1.3), (int) (outerR * 2.6), (int) (outerR * 2.6));
        g2.setColor(new Color(
            Math.min(255, c.getRed() + 65),
            Math.min(255, c.getGreen() + 65),
            Math.min(255, c.getBlue() + 65)
        ));
        g2.fill(star);
    }
}
