package state;

import core.AssetPaths;
import util.ImageLoader;
import ui.LuminaTheme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: StoryState (Màn hình dẫn chuyện mở đầu 5 cảnh khi bấm New Game)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Kể lại truyền thuyết Cây Thần bị phong ấn và giao nhiệm vụ
 *   cho người chơi qua 5 tranh minh họa cùng 6 câu thoại (có nút SKIP >> góc phải
 *   để vào thẳng khu vườn).
 * - Điểm sáng OOP: Kế thừa GameState; tách riêng dữ liệu lời thoại/cảnh (dialogues,
 *   dialogueSceneMap) khỏi logic vẽ để dễ chỉnh sửa kịch bản mà không đụng code đồ họa.
 * - Thứ tự đọc tiếp theo: Mở state/PlayState.java — "bộ não trung tâm" của toàn bộ gameplay.
 * =============================================================================
 */
public class StoryState extends GameState {
    private Rectangle btnSkip;

    private String[][] dialogues;
    private int[] dialogueSceneMap;
    private String[] scenePaths;
    private BufferedImage[] sceneImages;
    private BufferedImage dialogueBoxImg;
    private BufferedImage nameplateImg;
    private int currentDialogueIndex = 0;

    public StoryState(GameStateManager gsm) {
        super(gsm);
        init();
    }

    @Override
    public void init() {
        btnSkip = new Rectangle(680, 18, 96, 34);

        dialogueBoxImg = ImageLoader.getOrLoadAnyExt(AssetPaths.STORY_DIALOGUE_BOX);
        nameplateImg = ImageLoader.getOrLoadAnyExt(AssetPaths.STORY_NAMEPLATE);

        dialogues = new String[][] {
            {
                "Lời dẫn",
                "Từ thuở xa xưa, Đảo Thần ở trung tâm Lumina luôn bừng sáng nhờ Cây Thần vĩ đại, được tiếp truyền sinh khí từ bốn hòn đảo cổ xưa xung quanh..."
            },
            {
                "Lời dẫn",
                "Cho đến một ngày, biến cố ập tới: Cụ Bảo Hộ Lumos lỡ tay kích hoạt nhầm ấn chú 'Ngủ Đông'! Ba hòn đảo lập tức chìm vào sương mù phong ấn, khiến Cây Thần cạn kiệt linh lực mà khô héo..."
            },
            {
                "Cụ Bảo Hộ Lumos",
                "Chào mừng Lữ Khách được chọn! Ánh sao định mệnh đã dẫn lối bạn vượt qua màn sương để đến cứu giúp Đảo Thần Lumina!"
            },
            {
                "Cụ Bảo Hộ Lumos",
                "Khụ... thú thật là ta trót quên béng thần chú giải ấn mất rồi! Để tiếp lại linh khí cho Cây Thần, trước hết bạn hãy gieo trồng và đánh thức trọn vẹn cả bốn hòn đảo..."
            },
            {
                "Cụ Bảo Hộ Lumos",
                "...nhưng chỉ linh khí thôi thì chưa đủ! Bạn còn phải tìm lại cuốn 'Sách Thánh' thất lạc — cổ thư duy nhất lưu giữ mật chú tối thượng để hồi sinh Cây Thần và Đảo Thần!"
            },
            {
                "Cụ Bảo Hộ Lumos",
                "May sao khu vườn đầu tiên vẫn còn giữ được chút sinh khí. Hãy nhận lấy 5 Hạt Giống khởi đầu này nhé — hành trình khôi phục Lumina trông cậy cả vào bạn!"
            }
        };

        dialogueSceneMap = new int[] { 0, 1, 2, 3, 3, 4 };

        scenePaths = new String[] {
            AssetPaths.storyScene(1),
            AssetPaths.storyScene(2),
            AssetPaths.storyScene(3),
            AssetPaths.storyScene(4),
            AssetPaths.storyScene(5)
        };

        sceneImages = new BufferedImage[scenePaths.length];
        for (int i = 0; i < scenePaths.length; i++) {
            sceneImages[i] = ImageLoader.getOrLoadImage(scenePaths[i]);
        }
    }

    @Override
    public void update() {}

    // === VẼ CẢNH MINH HỌA, HỘP THOẠI & THẺ TÊN ===

    @Override
    public void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2.setColor(new Color(12, 16, 26));
        g2.fillRect(0, 0, 800, 600);

        int sceneIdx = dialogueSceneMap[currentDialogueIndex];
        BufferedImage sceneImg = (sceneIdx >= 0 && sceneIdx < sceneImages.length) ? sceneImages[sceneIdx] : null;
        if (sceneImg != null) {
            int drawW = 800;
            int drawH = (int) Math.round(drawW * (double) sceneImg.getHeight() / sceneImg.getWidth());
            g2.drawImage(sceneImg, 0, 0, drawW, drawH, null);

            GradientPaint fade = new GradientPaint(
                0, Math.max(0, drawH - 110), new Color(12, 16, 26, 0),
                0, drawH, new Color(12, 16, 26, 255)
            );
            g2.setPaint(fade);
            g2.fillRect(0, Math.max(0, drawH - 110), 800, 120);
        }

        g2.setColor(new Color(20, 26, 40, 200));
        g2.fillRoundRect(btnSkip.x, btnSkip.y, btnSkip.width, btnSkip.height, 10, 10);
        g2.setColor(new Color(240, 200, 90));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(btnSkip.x, btnSkip.y, btnSkip.width, btnSkip.height, 10, 10);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(Color.WHITE);
        g2.drawString("SKIP >>", btnSkip.x + 21, btnSkip.y + 22);

        // Khung hội thoại: Ưu tiên ảnh res/scenes/story/dialogue_box.png
        int boxX = 36, boxY = 420, boxW = 728, boxH = 152;
        if (dialogueBoxImg != null) {
            g2.drawImage(dialogueBoxImg, boxX, boxY, boxW, boxH, null);
        } else {
            g2.setColor(new Color(18, 24, 38, 232));
            g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);

            g2.setColor(new Color(245, 205, 95, 220));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);

            g2.setColor(new Color(245, 205, 95, 65));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(boxX + 5, boxY + 5, boxW - 10, boxH - 10, 14, 14);
        }

        // Thẻ tên nhân vật: Ưu tiên ảnh res/scenes/story/nameplate.png
        String speaker = dialogues[currentDialogueIndex][0];
        Font nameFont = new Font("SansSerif", Font.BOLD, 16);
        g2.setFont(nameFont);
        FontMetrics nameFm = g2.getFontMetrics();
        int plateW = Math.max(160, nameFm.stringWidth(speaker) + 40);
        int plateH = 36;
        int plateX = boxX + 20;
        int plateY = boxY - 19;

        if (nameplateImg != null) {
            g2.drawImage(nameplateImg, plateX, plateY, plateW, plateH, null);
        } else {
            g2.setColor(new Color(34, 44, 72, 245));
            g2.fillRoundRect(plateX, plateY, plateW, plateH, 12, 12);
            g2.setColor(new Color(245, 205, 95));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawRoundRect(plateX, plateY, plateW, plateH, 12, 12);
        }

        g2.setColor(new Color(255, 226, 130));
        g2.drawString(speaker, plateX + (plateW - nameFm.stringWidth(speaker)) / 2, plateY + 24);

        String text = dialogues[currentDialogueIndex][1];
        Font textFont = new Font("SansSerif", Font.PLAIN, 16);
        g2.setFont(textFont);
        LuminaTheme.drawWrappedTextPlain(g2, text, boxX + 32, boxY + 46, boxW - 64, 25, new Color(242, 246, 255));

        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(185, 198, 220));
        String hint = "Click chuột bất kỳ để tiếp tục (" + (currentDialogueIndex + 1) + "/" + dialogues.length + ")  >>";
        FontMetrics hintFm = g2.getFontMetrics();
        g2.drawString(hint, boxX + boxW - hintFm.stringWidth(hint) - 26, boxY + boxH - 16);
    }

    private void enterGame() {
        gsm.startPlay();
    }

    @Override
    public void mousePressed(int x, int y) {
        if (btnSkip.contains(x, y)) {
            enterGame();
            return;
        }

        currentDialogueIndex++;
        if (currentDialogueIndex >= dialogues.length) {
            enterGame();
        }
    }

    @Override
    public void mouseMoved(int x, int y) {}
}