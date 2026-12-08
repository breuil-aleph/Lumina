package entity;

import core.AssetPaths;
import data.ElementType;
import map.ImageHelper;
import state.PlayState;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/*
 * =============================================================================
 * LỚP: Plant (Thực thể cây nguyên tố tự sản sinh năng lượng trên từng ô đất)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Đại diện cho 1 cái cây cụ thể mà người chơi trồng trên
 *   ô (row, col) của một hòn đảo. Mỗi cây tự biết cấp độ (Lv.1 - Lv.3), lượng
 *   năng lượng sinh ra mỗi giây, hoạt ảnh đung đưa theo gió, hào quang nổ bùng
 *   khi nâng cấp và các chữ số +NL bay lên trên ngọn.
 * - Điểm sáng OOP: Đóng gói (Encapsulation) toàn bộ vòng đời & hiệu ứng của từng
 *   cây vào 1 đối tượng độc lập; đồng thời chia sẻ bộ đệm đồ họa static (ALPHA_CACHE,
 *   AURA_PAINTS) cho mọi đối tượng Plant để vẽ hàng trăm cây vẫn mượt 60 FPS.
 * - Thứ tự đọc tiếp theo: Mở map/ImageHelper.java để hiểu cách cây biết được
 *   chính xác tọa độ (isoX, isoY) của mình trên bản đồ 2.5D Isometric.
 * =============================================================================
 */
public class Plant {

    private final int row;
    private final int col;
    private final int elementId;
    private final ElementType elementType;
    private int level = 1;

    private BufferedImage imgLv1, imgLv2, imgLv3;

    private double animTick;
    private double spawnScale = 0.2;
    private double swayTimer = Math.random() * 10;

    private int badgeTextW = -1;
    private final int vfxIndex;

    // =========================================================
    // FLOATING +ENERGY POPUPS (DÀY ĐẶC & SINH ĐỘNG)
    // =========================================================

    private static class EnergyPopText {
        final String label;
        final double driftX;
        final double bobPhase;
        double offsetX;
        double offsetY;
        float alpha;
        final long createdAt;
        static final long DURATION_MS = 1300L;

        EnergyPopText(double amount, long now, int seq) {
            this.label = (amount >= 10.0)
                    ? String.format("+%.1f", amount)
                    : String.format("+%.2f", amount);
            int dir = (seq % 2 == 0) ? 1 : -1;
            this.driftX = dir * (8.0 + ((seq * 7) % 13));
            this.bobPhase = seq * 1.15;
            this.offsetX = 0;
            this.offsetY = 0;
            this.alpha = 1.0f;
            this.createdAt = now;
        }
    }

    private final List<EnergyPopText> energyPopups = new ArrayList<>();
    private int popupSeq = 0;
    private static final Font POPUP_ENERGY_FONT = new Font("Arial", Font.BOLD, 15);

    // =========================================================
    // SHARED CONSTANTS
    // =========================================================

    private static final double DEG_TO_RAD = Math.PI / 180.0;

    private static final Font LEVEL_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font BADGE_FONT = new Font("Arial", Font.BOLD, 13);

    private static final int VFX_SLOTS = ElementType.values().length + 1;

    private static final Color FIRE_FLY_COLOR = new Color(255, 120, 20);
    private static final Color FIREFLY_CORE_COLOR = new Color(255, 255, 220);

    private static final Color BADGE_BG = new Color(15, 20, 30, 200);
    private static final Color BADGE_GOLD = new Color(255, 215, 0);
    private static final Color BADGE_GOLD_TEXT = new Color(255, 240, 120);

    private static final Color PARTICLE_CORE = new Color(255, 255, 255, 200);

    private static final String[] LEVEL_LABELS = {"", "Lv.1", "Lv.2", "Lv.3"};
    private static final String[] BADGE_TEXTS = {"", "Lv.1", "Lv.2", "\u2605 MAX Lv.3"};
    private static final int[] FIRE_TARGET_H = {0, 135, 180, 245};
    private static final double[] FIRE_SWAY_RAD = new double[4];

    private static final double[] SPLIT_RATIO = {0, 0.50, 0.55, 0.60};
    private static final int[] SPLIT_OVERLAP = {0, 12, 16, 20};
    private static final double[] SPLIT_MAX_ANGLE_RAD = new double[4];

    static {
        double[] deg = {0, 3.5, 3.0, 2.5};
        for (int lv = 1; lv <= 3; lv++) {
            FIRE_SWAY_RAD[lv] = (1.8 + lv * 0.3) * DEG_TO_RAD;
            SPLIT_MAX_ANGLE_RAD[lv] = deg[lv] * DEG_TO_RAD;
        }
    }

    private static final AlphaComposite[] ALPHA_CACHE = new AlphaComposite[256];

    static {
        for (int i = 0; i < ALPHA_CACHE.length; i++) {
            ALPHA_CACHE[i] = AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER,
                    i / 255f
            );
        }
    }

    private static int alphaIndex(float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha * 255)));
    }

    // =========================================================
    // UPGRADE VFX
    // =========================================================

    private static final int NUM_PARTICLES = 24;
    private static final long UPGRADE_VFX_DURATION_MS = 1200;
    private static final long AURA_DURATION_MS = 2000;
    private static final int AURA_CENTER_ALPHA = 240;
    private static final int AURA_MID_ALPHA = 120;
    private static final float AURA_RADIUS = 70f;
    private static final float AURA_START_SCALE = 0.5f;
    private static final float AURA_GROWTH = 1.5f;

    private static final long VFX_TOTAL_MS =
            Math.max(UPGRADE_VFX_DURATION_MS, AURA_DURATION_MS);

    private static final float FLASH_DURATION_MS = UPGRADE_VFX_DURATION_MS * 0.25f;
    private static final float FLASH_BASE_RADIUS = 70f;
    private static final float SHADOW_REF_RADIUS = 100f;

    private static final RadialGradientPaint[] AURA_PAINTS =
            new RadialGradientPaint[VFX_SLOTS];
    private static final RadialGradientPaint[] FLASH_PAINTS =
            new RadialGradientPaint[VFX_SLOTS];
    private static final Color[] PARTICLE_GLOW =
            new Color[VFX_SLOTS];

    private static final Shape AURA_SHAPE = new Ellipse2D.Float(
            -AURA_RADIUS, -AURA_RADIUS, AURA_RADIUS * 2, AURA_RADIUS * 2);
    private static final Shape FLASH_SHAPE = new Ellipse2D.Float(
            -FLASH_BASE_RADIUS, -FLASH_BASE_RADIUS,
            FLASH_BASE_RADIUS * 2, FLASH_BASE_RADIUS * 2);
    private static final Shape SHADOW_SHAPE = new Ellipse2D.Float(
            -SHADOW_REF_RADIUS, -SHADOW_REF_RADIUS,
            SHADOW_REF_RADIUS * 2, SHADOW_REF_RADIUS * 2);

    private static final RadialGradientPaint SHADOW_PAINT = new RadialGradientPaint(
            new Point2D.Float(0, 0),
            SHADOW_REF_RADIUS,
            new float[]{0.0f, 0.5f, 1.0f},
            new Color[]{
                    new Color(0, 0, 0, 125),
                    new Color(0, 0, 0, 50),
                    new Color(0, 0, 0, 0)
            }
    );

    static {
        for (int i = 0; i < VFX_SLOTS; i++) {
            ElementType type = ElementType.fromId(i);
            Color c = (type != null) ? type.getPrimaryColor() : Color.WHITE;
            int r = c.getRed(), g = c.getGreen(), b = c.getBlue();

            AURA_PAINTS[i] = new RadialGradientPaint(
                    new Point2D.Float(0, 0),
                    AURA_RADIUS,
                    new float[]{0.0f, 0.6f, 1.0f},
                    new Color[]{
                            new Color(r, g, b, AURA_CENTER_ALPHA),
                            new Color(r, g, b, AURA_MID_ALPHA),
                            new Color(r, g, b, 0)
                    }
            );

            FLASH_PAINTS[i] = new RadialGradientPaint(
                    new Point2D.Float(0, 0),
                    FLASH_BASE_RADIUS,
                    new float[]{0.0f, 0.4f, 1.0f},
                    new Color[]{
                            new Color(255, 255, 255, 200),
                            new Color(r, g, b, 120),
                            new Color(r, g, b, 0)
                    }
            );

            PARTICLE_GLOW[i] = new Color(r, g, b, 150);
        }
    }

    private boolean upgradeVfxActive = false;
    private long upgradeVfxStartTime = 0;

    private final UpgradeParticle[] upgradeParticles =
            new UpgradeParticle[NUM_PARTICLES];

    public Plant(int row, int col, int elementId) {
        this.row = row;
        this.col = col;
        this.elementId = elementId;
        this.elementType = ElementType.fromId(elementId);
        this.vfxIndex = (this.elementType != null) ? this.elementType.getId() : 0;

        this.animTick = row * 1.7 + col * 2.3;

        for (int i = 0; i < NUM_PARTICLES; i++) {
            upgradeParticles[i] = new UpgradeParticle();
        }

        loadImages();
    }

    public void spawnEnergyPopup(double amount) {
        if (amount <= 0.0001) return;
        if (energyPopups.size() >= 8) {
            energyPopups.remove(0);
        }
        energyPopups.add(new EnergyPopText(amount, System.currentTimeMillis(), popupSeq++));
    }

    private void loadImages() {
        if (elementType != null) {
            imgLv1 = ImageHelper.getOrLoadImage(elementType.getPlantImagePath(1));
            imgLv2 = ImageHelper.getOrLoadImage(elementType.getPlantImagePath(2));
            imgLv3 = ImageHelper.getOrLoadImage(elementType.getPlantImagePath(3));
        } else {
            imgLv1 = ImageHelper.getOrLoadImage(AssetPaths.plant(elementId, 1));
            imgLv2 = ImageHelper.getOrLoadImage(AssetPaths.plant(elementId, 2));
            imgLv3 = ImageHelper.getOrLoadImage(AssetPaths.plant(elementId, 3));
        }
    }

    private BufferedImage getCurrentImage() {
        return switch (level) {
            case 1 -> imgLv1;
            case 2 -> imgLv2;
            default -> imgLv3;
        };
    }

    private Color getVfxColor() {
        return elementType != null ? elementType.getPrimaryColor() : Color.WHITE;
    }

    // === CƠ CHẾ SẢN LƯỢNG, NÂNG CẤP & HIỆU ỨNG NỔ CẤP ===

    /** Sản lượng năng lượng gốc mỗi giây theo cấp độ (trước khi nhân thưởng mốc đảo, Avatar và Fever x2). */
    public double getBaseEnergyPerSecond() {
        return switch (level) {
            case 1 -> 0.1;
            case 2 -> 0.2;
            default -> 0.5;
        };
    }

    /** Chi phí năng lượng để nâng lên cấp tiếp theo (Lv1->2: 3 NL, Lv2->3: 10 NL, Lv3: tối đa). */
    public int getUpgradeCost() {
        return switch (level) {
            case 1 -> 3;
            case 2 -> 10;
            default -> 0;
        };
    }

    /** Đặt thẳng cấp độ khi tải dữ liệu từ file Save (không kích hoạt hiệu ứng nổ nâng cấp). */
    public void setLevelDirect(int targetLevel) {
        this.level = Math.max(1, Math.min(3, targetLevel));
        this.badgeTextW = -1;
        this.spawnScale = 1.0;
        this.upgradeVfxActive = false;

        if ((this.level == 2 && imgLv2 == null)
                || (this.level == 3 && imgLv3 == null)) {
            loadImages();
        }
    }

    /** Tăng 1 cấp độ (tối đa Lv.3), đặt hiệu ứng nảy mầm và kích hoạt VFX hào quang/hạt nâng cấp. */
    public boolean upgrade() {
        if (level >= 3) {
            return false;
        }

        level++;
        badgeTextW = -1;
        spawnScale = 0.55;

        if ((level == 2 && imgLv2 == null)
                || (level == 3 && imgLv3 == null)) {
            loadImages();
        }

        triggerUpgradeVfx();
        return true;
    }

    private void triggerUpgradeVfx() {
        upgradeVfxActive = true;
        upgradeVfxStartTime = System.currentTimeMillis();
        initUpgradeParticles();
    }

    private void initUpgradeParticles() {
        for (int i = 0; i < NUM_PARTICLES; i++) {
            UpgradeParticle p = upgradeParticles[i];
            p.offsetX = (float) (Math.random() * 40 - 20);
            p.offsetY = -40;
            p.vx = (float) (Math.random() * 40 - 20);
            p.vy = -(float) (Math.random() * 100 + 60);
            p.maxLife = 600 + (float) Math.random() * 800;
            p.size = 2.0f + (float) Math.random() * 5.0f;
        }
    }

    // === VẼ CÂY, BÓNG ĐỔ, HIỆU ỨNG NÂNG CẤP & POPUP +NL ===

    public void draw(Graphics2D g2) {
        // [Bước 1] Chuyển vị trí lưới (row, col) của cây sang tọa độ pixel Isometric trên bản đồ
        int isoX = ImageHelper.getIslandIsoX(elementId, row, col);
        int isoY = ImageHelper.getIslandIsoY(elementId, row, col);
        int footY = isoY + (PlayState.TILE_H / 2); // Điểm gốc rễ chạm mặt ô đất

        // [Bước 2] Tính thời gian đã trôi qua nếu cây đang phát hiệu ứng nâng cấp (tối đa 2 giây)
        long vfxElapsed = 0;
        if (upgradeVfxActive) {
            vfxElapsed = System.currentTimeMillis() - upgradeVfxStartTime;
            if (vfxElapsed >= VFX_TOTAL_MS) {
                upgradeVfxActive = false;
            }
        }

        if (upgradeVfxActive || elementType == ElementType.FIRE) {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
        }

        // [Bước 3] Vẽ lớp hào quang & tia chớp nâng cấp nằm PHÍA SAU thân cây
        if (upgradeVfxActive) {
            drawUpgradeVfxBackground(g2, isoX, footY, vfxElapsed);
        }

        // [Bước 4] Vẽ thân cây theo phong cách riêng (cây Lửa có đom đóm & badge; các hệ khác tách gốc/tán đung đưa)
        if (elementType == ElementType.FIRE) {
            drawFirePlant(g2, isoX, footY);
        } else {
            drawOtherPlant(g2, isoX, isoY);
        }

        // [Bước 5] Vẽ 24 hạt năng lượng bắn tung lên phía TRƯỚC thân cây khi vừa nâng cấp
        if (upgradeVfxActive && vfxElapsed < UPGRADE_VFX_DURATION_MS) {
            drawUpgradeParticles(g2, isoX, footY, vfxElapsed);
        }

        // [Bước 6] Vẽ các chữ số +NL bay lên trên ngọn cây
        int popupAnchorY = (elementType == ElementType.FIRE)
                ? (footY - FIRE_TARGET_H[level] - 26)
                : (isoY - 84 - level * 15);
        drawEnergyPopups(g2, isoX, popupAnchorY);
    }

    private void drawEnergyPopups(Graphics2D g2, int anchorX, int anchorY) {
        if (energyPopups.isEmpty()) return;

        long now = System.currentTimeMillis();
        Composite oldComp = g2.getComposite();
        Font oldFont = g2.getFont();
        Color oldColor = g2.getColor();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(POPUP_ENERGY_FONT);
        FontMetrics fm = g2.getFontMetrics();

        Color elemBright = getVfxColor().brighter();
        Color elemGlow = new Color(elemBright.getRed(), elemBright.getGreen(), elemBright.getBlue(), 110);

        Iterator<EnergyPopText> it = energyPopups.iterator();
        while (it.hasNext()) {
            EnergyPopText pop = it.next();
            long elapsed = now - pop.createdAt;
            if (elapsed >= EnergyPopText.DURATION_MS) {
                it.remove();
                continue;
            }

            double p = elapsed / (double) EnergyPopText.DURATION_MS;
            double easedRise = 1.0 - Math.pow(1.0 - p, 1.6);
            pop.offsetX = pop.driftX * Math.sin(p * Math.PI * 0.85) + Math.sin(p * Math.PI * 3.0 + pop.bobPhase) * 3.5;
            pop.offsetY = -easedRise * 54.0;

            float popIn = Math.min(1.0f, (float) (p / 0.14));
            float fadeOut = (float) Math.max(0.0, 1.0 - Math.pow(Math.max(0.0, (p - 0.35) / 0.65), 1.35));
            pop.alpha = popIn * fadeOut;

            int textW = fm.stringWidth(pop.label);
            int x = (int) Math.round(anchorX + pop.offsetX - textW / 2.0);
            int y = (int) Math.round(anchorY + pop.offsetY);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pop.alpha));

            // Quầng sáng dịu sau chữ năng lượng
            g2.setColor(elemGlow);
            g2.fillRoundRect(x - 6, y - fm.getAscent() - 2, textW + 12, fm.getHeight() + 4, 12, 12);

            // Hạt năng lượng nhỏ bay kèm bên trái chữ
            int dotR = Math.max(3, (int) Math.round(6.0 * (1.0 - p * 0.4)));
            int dotX = x - 11;
            int dotY = y - fm.getAscent() / 2 - 2;
            g2.setColor(elemBright);
            g2.fillOval(dotX - dotR, dotY - dotR, dotR * 2, dotR * 2);
            g2.setColor(Color.WHITE);
            g2.fillOval(dotX - dotR / 2, dotY - dotR / 2, dotR, dotR);

            // Viền tối rõ nét
            g2.setColor(new Color(10, 14, 24));
            g2.drawString(pop.label, x + 1, y + 1);
            g2.drawString(pop.label, x - 1, y);
            g2.drawString(pop.label, x + 1, y);
            g2.drawString(pop.label, x, y - 1);

            // Chữ chính sáng nổi bật
            g2.setColor(elemBright);
            g2.drawString(pop.label, x, y);
        }

        g2.setColor(oldColor);
        g2.setFont(oldFont);
        g2.setComposite(oldComp);
    }

    private void drawFirePlant(Graphics2D g2, int isoX, int footY) {
        animTick += 0.055;

        if (spawnScale < 1.0) {
            spawnScale = Math.min(1.0, spawnScale + 0.06);
        }

        // Sóng sin dao động mượt trong đoạn [-1, +1]: tạo hiệu ứng "thở" (phình/co 2%) và đung đưa qua lại
        double breathe = Math.sin(animTick * 2.0);
        int baseH = (int) (FIRE_TARGET_H[level] * spawnScale * (1.0 + breathe * 0.02));
        BufferedImage curImg = getCurrentImage();

        int baseW;
        if (curImg != null && curImg.getHeight() > 0) {
            double aspectRatio = (double) curImg.getWidth() / curImg.getHeight();
            baseW = (int) Math.round(baseH * aspectRatio);
        } else {
            baseW = (int) (baseH * 0.85);
        }

        drawSoftNaturalShadow(g2, isoX, footY - 8, baseW);

        // Lưu AffineTransform trước khi xoay quanh gốc rễ (isoX, footY) và khôi phục ngay sau khi vẽ xong.
        // Tại sao cần lưu & khôi phục? Vì g2.rotate() xoay toàn bộ hệ trục vẽ; nếu không trả lại, mọi cây vẽ sau sẽ bị xoay lệch theo!
        AffineTransform oldTransform = g2.getTransform();
        g2.rotate(Math.sin(animTick) * FIRE_SWAY_RAD[level], isoX, footY);

        if (curImg != null) {
            g2.drawImage(curImg, isoX - baseW / 2, footY - baseH, baseW, baseH, null);
        } else {
            int size = (int) ((40 + level * 22) * spawnScale);
            int drawX = isoX - size / 2;
            int drawY = footY - size;
            g2.setColor(getVfxColor());
            g2.fillOval(drawX, drawY, size, size);
            g2.setColor(Color.WHITE);
            g2.drawOval(drawX, drawY, size, size);
        }

        g2.setTransform(oldTransform);

        drawElementalFireflies(g2, isoX, footY, baseH, FIRE_FLY_COLOR);
        drawLevelBadge(g2, isoX, footY - baseH - 12, FIRE_FLY_COLOR, (int) (breathe * 3));
    }

    private void drawOtherPlant(Graphics2D g2, int isoX, int isoY) {
        swayTimer += 0.04;
        BufferedImage curImg = getCurrentImage();

        if (curImg != null) {
            int drawW = 100 + level * 25;
            int drawH = 120 + level * 30;
            int drawX = isoX - drawW / 2;
            int drawY = isoY - drawH + PlayState.TILE_H / 2;

            int imgW = curImg.getWidth();
            int imgH = curImg.getHeight();
            double splitRatio = SPLIT_RATIO[level];
            int overlap = SPLIT_OVERLAP[level];
            int splitY = (int) (imgH * splitRatio);
            int splitDrawY = (int) (drawH * splitRatio);
            int right = drawX + drawW;

            // Phần gốc cây (nửa dưới) vẽ cố định bám chặt vào mặt đất
            g2.drawImage(curImg, drawX, drawY + splitDrawY, right, drawY + drawH, 0, splitY, imgW, imgH, null);

            // Phần tán cây (nửa trên) xoay nhẹ qua lại quanh khớp nối nhờ sóng sin(swayTimer) rồi khôi phục AffineTransform
            AffineTransform oldTransform = g2.getTransform();
            g2.rotate(Math.sin(swayTimer) * SPLIT_MAX_ANGLE_RAD[level], drawX + drawW / 2.0, drawY + splitDrawY);
            int overlapDrawH = (int) ((double) overlap / imgH * drawH);
            g2.drawImage(curImg, drawX, drawY, right, drawY + splitDrawY + overlapDrawH, 0, 0, imgW, splitY + overlap, null);
            g2.setTransform(oldTransform);
        } else {
            int size = 30 + level * 20;
            int drawX = isoX - size / 2;
            int drawY = isoY - size + PlayState.TILE_H / 4;
            g2.setColor(elementType != null ? elementType.getPrimaryColor() : Color.GREEN);
            g2.fillOval(drawX, drawY, size, size);
            g2.setColor(Color.WHITE);
            g2.drawOval(drawX, drawY, size, size);
        }

        String label = LEVEL_LABELS[level];
        int labelY = isoY - 70 - level * 15;
        g2.setFont(LEVEL_FONT);
        g2.setColor(Color.BLACK);
        g2.drawString(label, isoX - 12, labelY + 1);
        g2.setColor(Color.YELLOW);
        g2.drawString(label, isoX - 13, labelY);
    }

    private void drawUpgradeVfxBackground(Graphics2D g2, int isoX, int footY, long elapsed) {
        AffineTransform oldTransform = g2.getTransform();
        Composite oldComposite = g2.getComposite();
        Paint oldPaint = g2.getPaint();

        if (elapsed < AURA_DURATION_MS) {
            float t = (float) elapsed / AURA_DURATION_MS;
            int alphaIdx = alphaIndex(1.0f - t);
            if (alphaIdx > 0) {
                float auraScale = AURA_START_SCALE + t * AURA_GROWTH;
                g2.setComposite(ALPHA_CACHE[alphaIdx]);
                g2.setPaint(AURA_PAINTS[vfxIndex]);
                g2.translate(isoX, footY - 30);
                g2.scale(auraScale, auraScale * 0.5f);
                g2.fill(AURA_SHAPE);
                g2.setTransform(oldTransform);
            }
        }

        if (elapsed < FLASH_DURATION_MS) {
            float flash = 1.0f - elapsed / FLASH_DURATION_MS;
            int alphaIdx = alphaIndex(flash);
            if (alphaIdx > 0) {
                int flashRadius = 70 + (int) (50f * elapsed / UPGRADE_VFX_DURATION_MS);
                float s = flashRadius / FLASH_BASE_RADIUS;
                g2.setComposite(ALPHA_CACHE[alphaIdx]);
                g2.setPaint(FLASH_PAINTS[vfxIndex]);
                g2.translate(isoX, footY - 50);
                g2.scale(s, s);
                g2.fill(FLASH_SHAPE);
                g2.setTransform(oldTransform);
            }
        }

        g2.setComposite(oldComposite);
        g2.setPaint(oldPaint);
    }

    private void drawUpgradeParticles(Graphics2D g2, int isoX, int footY, long elapsed) {
        Composite oldComposite = g2.getComposite();
        Color oldColor = g2.getColor();
        final Color glow = PARTICLE_GLOW[vfxIndex];
        final float elapsedF = elapsed;

        for (int i = 0; i < NUM_PARTICLES; i++) {
            UpgradeParticle p = upgradeParticles[i];
            float pProgress = elapsedF / p.maxLife;
            if (pProgress >= 1.0f) continue;

            int alphaIdx = alphaIndex(1.0f - pProgress);
            if (alphaIdx == 0) continue;

            float px = isoX + p.offsetX + p.vx * pProgress * 1.5f;
            float py = footY + p.offsetY + pProgress * (p.vy + 40f * pProgress);
            float size = p.size * (1.0f - pProgress * 0.5f);

            g2.setComposite(ALPHA_CACHE[alphaIdx]);
            g2.setColor(glow);
            g2.fillOval((int) (px - size), (int) (py - size), (int) (size * 2), (int) (size * 2));

            g2.setColor(PARTICLE_CORE);
            g2.fillOval((int) (px - size * 0.4f), (int) (py - size * 0.4f), (int) (size * 0.8f), (int) (size * 0.8f));
        }

        g2.setComposite(oldComposite);
        g2.setColor(oldColor);
    }

    private void drawSoftNaturalShadow(Graphics2D g2, int shadowCenterX, int shadowCenterY, int treeWidth) {
        int radius = Math.max(10, (int) (treeWidth * 0.36));
        float s = radius / SHADOW_REF_RADIUS;

        AffineTransform oldTransform = g2.getTransform();
        Paint oldPaint = g2.getPaint();

        g2.translate(shadowCenterX, shadowCenterY);
        g2.scale(s, s * 0.5f);
        g2.setPaint(SHADOW_PAINT);
        g2.fill(SHADOW_SHAPE);

        g2.setPaint(oldPaint);
        g2.setTransform(oldTransform);
    }

    private void drawElementalFireflies(Graphics2D g2, int isoX, int footY, int treeHeight, Color elemColor) {
        Composite oldComposite = g2.getComposite();
        Color oldColor = g2.getColor();

        final int particleCount = 2 + level * 2;
        final double phaseBase = animTick * 1.3;
        final double phaseStep = (Math.PI * 2) / particleCount;
        final double heightBase = animTick * 0.4;
        final double orbitMax = 28 + level * 12;
        final double heightScale = treeHeight * 0.92;

        for (int i = 0; i < particleCount; i++) {
            double heightRatio = heightBase + i * 0.27;
            heightRatio -= Math.floor(heightRatio);
            double s = Math.sin(heightRatio * Math.PI);
            int alphaIdx = alphaIndex((float) s);
            if (alphaIdx == 0) continue;

            double phase = phaseBase + i * phaseStep;
            int px = (int) (isoX + Math.cos(phase) * (orbitMax * s));
            int py = (int) (footY - heightRatio * heightScale);

            g2.setComposite(ALPHA_CACHE[alphaIdx]);
            g2.setColor(elemColor);
            g2.fillOval(px - 6, py - 6, 12, 12);

            g2.setColor(FIREFLY_CORE_COLOR);
            g2.fillOval(px - 2, py - 2, 5, 5);
        }

        g2.setComposite(oldComposite);
        g2.setColor(oldColor);
    }

    private void drawLevelBadge(Graphics2D g2, int centerX, int badgeY, Color elemColor, int bob) {
        final boolean max = (level == 3);
        final String text = BADGE_TEXTS[level];

        Font oldFont = g2.getFont();
        g2.setFont(BADGE_FONT);

        if (badgeTextW < 0) {
            FontMetrics fm = g2.getFontMetrics();
            badgeTextW = fm.stringWidth(text);
        }

        int boxW = badgeTextW + 16;
        int boxH = 22;
        int boxX = centerX - boxW / 2;
        int boxY = badgeY - boxH / 2 + bob;

        g2.setColor(BADGE_BG);
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 10, 10);

        g2.setColor(max ? BADGE_GOLD : elemColor);
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 10, 10);

        g2.setColor(max ? BADGE_GOLD_TEXT : Color.WHITE);
        g2.drawString(text, boxX + 8, boxY + 15);

        g2.setFont(oldFont);
    }

    public int getRow() { return row; }
    public int getCol() { return col; }
    public int getLevel() { return level; }
    public int getElementId() { return elementId; }
    public ElementType getElementType() { return elementType; }

    private static class UpgradeParticle {
        float offsetX, offsetY, vx, vy, maxLife, size;
    }
}