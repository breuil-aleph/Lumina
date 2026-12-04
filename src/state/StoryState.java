package state;

import map.ImageHelper;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class StoryState extends GameState {
    private Rectangle btnSkip;
    private String gender;
    private String difficulty;

    private String[][] dialogues;
    private int[] dialogueSceneMap;
    private String[] scenePaths;
    private BufferedImage[] sceneImages;
    private int currentDialogueIndex = 0;

    public StoryState(GameStateManager gsm, String gender, String difficulty) {
        super(gsm);
        this.gender = gender;
        this.difficulty = difficulty;
        init();
    }

    @Override
    public void init() {
        btnSkip = new Rectangle(680, 18, 96, 34);

        String heroTitle = gender.equals("Nam") ? "chàng trai" : "cô gái";

        dialogues = new String[][] {
            {
                "Lời dẫn",
                "Từ xa xưa, Đảo Thần nằm ở trung tâm được nuôi dưỡng bởi Cây Thần Ánh Sáng rực rỡ và nguồn sinh khí từ 4 hòn đảo bí ẩn xung quanh..."
            },
            {
                "Lời dẫn",
                "Cho đến một ngày, Cụ Bảo Hộ lỡ tay bấm nhầm nút 'Ngủ Đông'! 3 hòn đảo lập tức chìm vào làn sương phong ấn, còn Cây Thần ở Đảo Thần vì thiếu năng lượng mà héo úa..."
            },
            {
                "Cụ Bảo Hộ Lumos",
                "Chào " + heroTitle + " được chọn dũng cảm! Ánh sáng định mệnh đã triệu hồi bạn đến đây để gánh vác sứ mệnh giải cứu Đảo Thần Lumina!"
            },
            {
                "Cụ Bảo Hộ Lumos",
                "À thì... nói ngắn gọn là ta lỡ quên mật khẩu mở khóa rồi! Muốn nạp lại sinh khí cho Cây Thần, bạn phải trồng cây để mở khóa toàn bộ cả 4 hòn đảo..."
            },
            {
                "Cụ Bảo Hộ Lumos",
                "...và đừng quên: sau khi nạp đủ năng lượng 4 đảo, ta vẫn cần thêm 'Giọt Sương Thánh Tinh Tú' — thứ nước thánh kết tinh từ tinh hoa khu vườn mới tưới hồi sinh được Cây Thần đang héo kia!"
            },
            {
                "Lời dẫn",
                "Hiện chỉ còn khu vườn đầu tiên là còn sáng đèn. Bạn nhận được 5 Hạt Giống khởi đầu (kèm bản hợp đồng làm vườn không lương). Hành trình Nông Dân Cứu Thế bắt đầu!"
            }
        };

        // Ánh xạ mỗi trang thoại tới ảnh cutscene tương ứng (0..4)
        dialogueSceneMap = new int[] { 0, 1, 2, 3, 3, 4 };

        scenePaths = new String[] {
            "res/story/scene1.jpg",
            "res/story/scene2.jpg",
            "res/story/scene3.jpg",
            "res/story/scene4.jpg",
            "res/story/scene5.jpg"
        };

        sceneImages = new BufferedImage[scenePaths.length];
        for (int i = 0; i < scenePaths.length; i++) {
            sceneImages[i] = ImageHelper.getOrLoadImage(scenePaths[i]);
        }
    }

    @Override
    public void update() {}

    @Override
    public void draw(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // Nền tối mặc định
        g2.setColor(new Color(12, 16, 26));
        g2.fillRect(0, 0, 800, 600);

        // 1. Vẽ ảnh Cutscene 16:9 (800x450) ở phần trên màn hình để giữ đúng tỉ lệ & không che nhân vật
        int sceneIdx = dialogueSceneMap[currentDialogueIndex];
        BufferedImage sceneImg = (sceneIdx >= 0 && sceneIdx < sceneImages.length) ? sceneImages[sceneIdx] : null;
        if (sceneImg != null) {
            int drawW = 800;
            int drawH = (int) Math.round(drawW * (double) sceneImg.getHeight() / sceneImg.getWidth());
            g2.drawImage(sceneImg, 0, 0, drawW, drawH, null);

            // Chuyển sắc mượt từ mép dưới ảnh xuống nền khung thoại
            GradientPaint fade = new GradientPaint(
                0, Math.max(0, drawH - 110), new Color(12, 16, 26, 0),
                0, drawH, new Color(12, 16, 26, 255)
            );
            g2.setPaint(fade);
            g2.fillRect(0, Math.max(0, drawH - 110), 800, 120);
        }

        // 2. Nút Skip
        g2.setColor(new Color(20, 26, 40, 200));
        g2.fillRoundRect(btnSkip.x, btnSkip.y, btnSkip.width, btnSkip.height, 10, 10);
        g2.setColor(new Color(240, 200, 90));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(btnSkip.x, btnSkip.y, btnSkip.width, btnSkip.height, 10, 10);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(Color.WHITE);
        g2.drawString("SKIP >>", btnSkip.x + 21, btnSkip.y + 22);

        // 3. Khung thoại (Dialogue Box)
        int boxX = 36, boxY = 420, boxW = 728, boxH = 152;
        g2.setColor(new Color(18, 24, 38, 232));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(245, 205, 95, 220));
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        // Viền trang trí mảnh bên trong
        g2.setColor(new Color(245, 205, 95, 65));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(boxX + 5, boxY + 5, boxW - 10, boxH - 10, 14, 14);

        // 4. Thẻ tên nhân vật (Speaker Nameplate)
        String speaker = dialogues[currentDialogueIndex][0];
        Font nameFont = new Font("SansSerif", Font.BOLD, 16);
        g2.setFont(nameFont);
        FontMetrics nameFm = g2.getFontMetrics();
        int plateW = Math.max(150, nameFm.stringWidth(speaker) + 36);
        int plateH = 34;
        int plateX = boxX + 20;
        int plateY = boxY - 18;

        g2.setColor(new Color(34, 44, 72, 245));
        g2.fillRoundRect(plateX, plateY, plateW, plateH, 12, 12);
        g2.setColor(new Color(245, 205, 95));
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawRoundRect(plateX, plateY, plateW, plateH, 12, 12);

        g2.setColor(new Color(255, 226, 130));
        g2.drawString(speaker, plateX + 18, plateY + 23);

        // 5. Nội dung lời thoại (tự động xuống dòng tiếng Việt)
        String text = dialogues[currentDialogueIndex][1];
        Font textFont = new Font("SansSerif", Font.PLAIN, 16);
        g2.setFont(textFont);
        g2.setColor(new Color(242, 246, 255));
        drawWrappedText(g2, text, boxX + 26, boxY + 46, boxW - 52, 25);

        // 6. Gợi ý click tiếp tục
        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(185, 198, 220));
        String hint = "Click chuột bất kỳ để tiếp tục (" + (currentDialogueIndex + 1) + "/" + dialogues.length + ")  >>";
        FontMetrics hintFm = g2.getFontMetrics();
        g2.drawString(hint, boxX + boxW - hintFm.stringWidth(hint) - 22, boxY + boxH - 16);
    }

    private void drawWrappedText(Graphics2D g2, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g2.getFontMetrics();
        String[] words = text.split(" ");
        List<String> lines = new ArrayList<>();
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            String test = currentLine.length() == 0 ? word : currentLine + " " + word;
            if (fm.stringWidth(test) > maxWidth && currentLine.length() > 0) {
                lines.add(currentLine.toString());
                currentLine = new StringBuilder(word);
            } else {
                currentLine = new StringBuilder(test);
            }
        }
        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }

        int drawY = y;
        for (String line : lines) {
            g2.drawString(line, x, drawY);
            drawY += lineHeight;
        }
    }

    private void enterGame() {
        gsm.startPlay(difficulty);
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
