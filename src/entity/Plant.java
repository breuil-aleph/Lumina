package entity;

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

public class Plant {

    private final int row;
    private final int col;
    private final int elementId;
    private int level = 1;

    private BufferedImage imgLv1, imgLv2, imgLv3;

    // Animation
    private double animTick;
    private double spawnScale = 0.2;
    private double swayTimer = Math.random() * 10;

    // Cached badge text width (depends only on level), -1 = not measured yet
    private int badgeTextW = -1;

    // Index into ELEMENT_COLORS / per-element caches (0 = white fallback)
    private final int vfxIndex;

    // =========================================================
    // SHARED CONSTANTS
    // =========================================================

    private static final double DEG_TO_RAD = Math.PI / 180.0;

    private static final Font LEVEL_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font BADGE_FONT = new Font("Arial", Font.BOLD, 13);

    private static final Color[] ELEMENT_COLORS = {
            Color.WHITE,
            new Color(255, 140, 0),
            new Color(0, 191, 255),
            new Color(130, 110, 230),
            new Color(180, 255, 220)
    };

    private static final Color FIRE_FLY_COLOR = new Color(255, 120, 20);
    private static final Color FIREFLY_CORE_COLOR = new Color(255, 255, 220);
    private static final Color EARTH_COLOR = new Color(139, 69, 19);

    private static final Color BADGE_BG = new Color(15, 20, 30, 200);
    private static final Color BADGE_GOLD = new Color(255, 215, 0);
    private static final Color BADGE_GOLD_TEXT = new Color(255, 240, 120);

    private static final Color PARTICLE_CORE = new Color(255, 255, 255, 200);

    // Per-level lookup tables (index = level, 0 unused). Replaces per-frame switch/compute.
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

    // AlphaComposite cache: avoids allocating objects while rendering
    private static final AlphaComposite[] ALPHA_CACHE = new AlphaComposite[256];

    static {
        for (int i = 0; i < ALPHA_CACHE.length; i++) {
            ALPHA_CACHE[i] = AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER,
                    i / 255f
            );
        }
    }

    /** Alpha (0..1) -> 0..255 index, clamped. */
    private static int alphaIndex(float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha * 255)));
    }

    // =========================================================
    // UPGRADE VFX
    // =========================================================

    private static final int NUM_PARTICLES = 24;

    // Flash + particles keep their original timing.
    private static final long UPGRADE_VFX_DURATION_MS = 1200;

    // ---- Ellipse aura tuning (all the "small constants" live here) ----
    /** How long the ground ellipse aura lasts (was 1200 = same as the rest of the VFX). */
    private static final long AURA_DURATION_MS = 2000;
    /** Alpha at the centre of the aura (was 200). */
    private static final int AURA_CENTER_ALPHA = 240;
    /** Alpha at 60% of the radius (was 80). */
    private static final int AURA_MID_ALPHA = 120;
    /** Base aura radius in px before scaling (was 60). */
    private static final float AURA_RADIUS = 70f;
    /** Aura grows from AURA_START_SCALE to AURA_START_SCALE + AURA_GROWTH. */
    private static final float AURA_START_SCALE = 0.5f;
    private static final float AURA_GROWTH = 1.5f;

    // The whole VFX stays "active" until the longest part has finished
    private static final long VFX_TOTAL_MS =
            Math.max(UPGRADE_VFX_DURATION_MS, AURA_DURATION_MS);

    // Flash lives in the first 25% of UPGRADE_VFX_DURATION_MS
    private static final float FLASH_DURATION_MS = UPGRADE_VFX_DURATION_MS * 0.25f;
    private static final float FLASH_BASE_RADIUS = 70f;

    // Reference radius for the soft shadow gradient (scaled by transform at draw time)
    private static final float SHADOW_REF_RADIUS = 100f;

    // Gradients are built ONCE per element colour and reused every frame.
    // Fade-out is done with AlphaComposite, size changes with the graphics transform,
    // so no per-frame RadialGradientPaint / Color allocation is needed.
    private static final RadialGradientPaint[] AURA_PAINTS =
            new RadialGradientPaint[ELEMENT_COLORS.length];
    private static final RadialGradientPaint[] FLASH_PAINTS =
            new RadialGradientPaint[ELEMENT_COLORS.length];
    private static final Color[] PARTICLE_GLOW =
            new Color[ELEMENT_COLORS.length];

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
        for (int i = 0; i < ELEMENT_COLORS.length; i++) {
            Color c = ELEMENT_COLORS[i];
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

    // Pre-allocate particles once per plant
    private final UpgradeParticle[] upgradeParticles =
            new UpgradeParticle[NUM_PARTICLES];

    public Plant(int row, int col, int elementId) {
        this.row = row;
        this.col = col;
        this.elementId = elementId;
        this.vfxIndex = (elementId >= 1 && elementId <= 4) ? elementId : 0;

        this.animTick = row * 1.7 + col * 2.3;

        for (int i = 0; i < NUM_PARTICLES; i++) {
            upgradeParticles[i] = new UpgradeParticle();
        }

        loadImages();
    }

    // =========================================================
    // IMAGE LOADING
    // =========================================================

    private void loadImages() {
        String folder = switch (elementId) {
            case 1 -> "map1";
            case 2 -> "map2";
            case 3 -> "map3";
            default -> "map4";
        };

        imgLv1 = ImageHelper.getOrLoadImage("res/" + folder + "/plant_lv1.png");
        imgLv2 = ImageHelper.getOrLoadImage("res/" + folder + "/plant_lv2.png");
        imgLv3 = ImageHelper.getOrLoadImage("res/" + folder + "/plant_lv3.png");
    }

    private BufferedImage getCurrentImage() {
        return switch (level) {
            case 1 -> imgLv1;
            case 2 -> imgLv2;
            default -> imgLv3;
        };
    }

    private Color getVfxColor() {
        return ELEMENT_COLORS[vfxIndex];
    }

    // =========================================================
    // PLANT STATS
    // =========================================================

    public double getBaseEnergyPerSecond() {
        return switch (level) {
            case 1 -> 0.1;
            case 2 -> 0.2;
            default -> 0.5;
        };
    }

    public int getUpgradeCost() {
        return switch (level) {
            case 1 -> 3;
            case 2 -> 10;
            default -> 0;
        };
    }

    // =========================================================
    // UPGRADE
    // =========================================================

    public boolean upgrade() {
        if (level >= 3) {
            return false;
        }

        level++;
        badgeTextW = -1; // badge text changed -> re-measure on next draw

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

    // =========================================================
    // MAIN DRAW
    // =========================================================

    public void draw(Graphics2D g2) {

        int isoX = ImageHelper.getIslandIsoX(elementId, row, col);
        int isoY = ImageHelper.getIslandIsoY(elementId, row, col);
        int footY = isoY + (PlayState.TILE_H / 2);

        // Only read the clock while a VFX is running
        long vfxElapsed = 0;

        if (upgradeVfxActive) {
            vfxElapsed = System.currentTimeMillis() - upgradeVfxStartTime;

            if (vfxElapsed >= VFX_TOTAL_MS) {
                upgradeVfxActive = false;
            }
        }

        // Antialiasing is set once per draw instead of up to 3 times
        // (same condition as before: VFX running, or fire plant).
        if (upgradeVfxActive || elementId == 1) {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
        }

        // 1. Ground Aura and Flash
        if (upgradeVfxActive) {
            drawUpgradeVfxBackground(g2, isoX, footY, vfxElapsed);
        }

        // 2. Plant
        if (elementId == 1) {
            drawFirePlant(g2, isoX, footY);
        } else {
            drawOtherPlant(g2, isoX, isoY);
        }

        // 3. Upgrade particles (keep their original 1.2 s window)
        if (upgradeVfxActive && vfxElapsed < UPGRADE_VFX_DURATION_MS) {
            drawUpgradeParticles(g2, isoX, footY, vfxElapsed);
        }
    }

    // =========================================================
    // FIRE ISLAND PLANT
    // =========================================================

    private void drawFirePlant(Graphics2D g2, int isoX, int footY) {

        animTick += 0.055;

        if (spawnScale < 1.0) {
            spawnScale = Math.min(1.0, spawnScale + 0.06);
        }

        // sin(animTick * 2) is used by the breathing scale AND the badge bob
        double breathe = Math.sin(animTick * 2.0);

        int baseH = (int) (FIRE_TARGET_H[level] * spawnScale
                * (1.0 + breathe * 0.02));

        BufferedImage curImg = getCurrentImage();

        int baseW;

        if (curImg != null && curImg.getHeight() > 0) {
            double aspectRatio =
                    (double) curImg.getWidth() / curImg.getHeight();

            baseW = (int) Math.round(baseH * aspectRatio);
        } else {
            baseW = (int) (baseH * 0.85);
        }

        drawSoftNaturalShadow(g2, isoX, footY - 8, baseW);

        AffineTransform oldTransform = g2.getTransform();

        g2.rotate(
                Math.sin(animTick) * FIRE_SWAY_RAD[level],
                isoX,
                footY
        );

        if (curImg != null) {

            g2.drawImage(
                    curImg,
                    isoX - baseW / 2, footY - baseH,
                    baseW, baseH,
                    null
            );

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

        drawLevelBadge(
                g2,
                isoX,
                footY - baseH - 12,
                FIRE_FLY_COLOR,
                (int) (breathe * 3)
        );
    }

    // =========================================================
    // WATER / EARTH / WIND PLANTS
    // =========================================================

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

            // Fixed lower half
            g2.drawImage(
                    curImg,
                    drawX, drawY + splitDrawY,
                    right, drawY + drawH,
                    0, splitY,
                    imgW, imgH,
                    null
            );

            // Swaying upper half
            AffineTransform oldTransform = g2.getTransform();

            g2.rotate(
                    Math.sin(swayTimer) * SPLIT_MAX_ANGLE_RAD[level],
                    drawX + drawW / 2.0,
                    drawY + splitDrawY
            );

            int overlapDrawH =
                    (int) ((double) overlap / imgH * drawH);

            g2.drawImage(
                    curImg,
                    drawX, drawY,
                    right, drawY + splitDrawY + overlapDrawH,
                    0, 0,
                    imgW, splitY + overlap,
                    null
            );

            g2.setTransform(oldTransform);

        } else {

            int size = 30 + level * 20;
            int drawX = isoX - size / 2;
            int drawY = isoY - size + PlayState.TILE_H / 4;

            g2.setColor(switch (elementId) {
                case 2 -> Color.CYAN;
                case 3 -> EARTH_COLOR;
                default -> Color.GREEN;
            });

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

    // =========================================================
    // UPGRADE VFX BACKGROUND (ellipse aura + flash)
    // =========================================================

    private void drawUpgradeVfxBackground(
            Graphics2D g2,
            int isoX,
            int footY,
            long elapsed
    ) {

        AffineTransform oldTransform = g2.getTransform();
        Composite oldComposite = g2.getComposite();
        Paint oldPaint = g2.getPaint();

        // 1. Ground Ellipse Aura (runs on its own, longer timer)
        if (elapsed < AURA_DURATION_MS) {

            float t = (float) elapsed / AURA_DURATION_MS;
            int alphaIdx = alphaIndex(1.0f - t);

            if (alphaIdx > 0) {
                float auraScale = AURA_START_SCALE + t * AURA_GROWTH;

                g2.setComposite(ALPHA_CACHE[alphaIdx]);
                g2.setPaint(AURA_PAINTS[vfxIndex]);

                // Ellipse = circle scaled 1 : 0.5 vertically
                g2.translate(isoX, footY - 30);
                g2.scale(auraScale, auraScale * 0.5f);
                g2.fill(AURA_SHAPE);

                g2.setTransform(oldTransform);
            }
        }

        // 2. Flash (first 25% of the ORIGINAL 1.2 s window)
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

    // =========================================================
    // UPGRADE PARTICLES
    // =========================================================

    private void drawUpgradeParticles(
            Graphics2D g2,
            int isoX,
            int footY,
            long elapsed
    ) {

        Composite oldComposite = g2.getComposite();
        Color oldColor = g2.getColor();

        final Color glow = PARTICLE_GLOW[vfxIndex];
        final float elapsedF = elapsed;

        for (int i = 0; i < NUM_PARTICLES; i++) {

            UpgradeParticle p = upgradeParticles[i];

            float pProgress = elapsedF / p.maxLife;

            if (pProgress >= 1.0f) {
                continue;
            }

            int alphaIdx = alphaIndex(1.0f - pProgress);

            if (alphaIdx == 0) {
                continue; // fully transparent, nothing to draw
            }

            // Position (y factored: vy*t + 40*t*t = t*(vy + 40*t))
            float px = isoX + p.offsetX + p.vx * pProgress * 1.5f;
            float py = footY + p.offsetY + pProgress * (p.vy + 40f * pProgress);

            float size = p.size * (1.0f - pProgress * 0.5f);

            g2.setComposite(ALPHA_CACHE[alphaIdx]);

            // Outer glow
            g2.setColor(glow);
            g2.fillOval(
                    (int) (px - size),
                    (int) (py - size),
                    (int) (size * 2),
                    (int) (size * 2)
            );

            // Inner bright core
            g2.setColor(PARTICLE_CORE);
            g2.fillOval(
                    (int) (px - size * 0.4f),
                    (int) (py - size * 0.4f),
                    (int) (size * 0.8f),
                    (int) (size * 0.8f)
            );
        }

        g2.setComposite(oldComposite);
        g2.setColor(oldColor);
    }

    // =========================================================
    // NATURAL SHADOW
    // =========================================================

    private void drawSoftNaturalShadow(
            Graphics2D g2,
            int shadowCenterX,
            int shadowCenterY,
            int treeWidth
    ) {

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

    // =========================================================
    // ELEMENTAL FIREFLIES
    // =========================================================

    private void drawElementalFireflies(
            Graphics2D g2,
            int isoX,
            int footY,
            int treeHeight,
            Color elemColor
    ) {

        Composite oldComposite = g2.getComposite();
        Color oldColor = g2.getColor();

        final int particleCount = 2 + level * 2;

        // Everything that does not depend on the particle index is hoisted
        final double phaseBase = animTick * 1.3;
        final double phaseStep = (Math.PI * 2) / particleCount;
        final double heightBase = animTick * 0.4;
        final double orbitMax = 28 + level * 12;
        final double heightScale = treeHeight * 0.92;

        for (int i = 0; i < particleCount; i++) {

            // x % 1.0 == x - floor(x) for x >= 0, but cheaper
            double heightRatio = heightBase + i * 0.27;
            heightRatio -= Math.floor(heightRatio);

            // sin(heightRatio * PI) used for both orbit radius and alpha
            double s = Math.sin(heightRatio * Math.PI);

            int alphaIdx = alphaIndex((float) s);

            if (alphaIdx == 0) {
                continue; // invisible at the very bottom/top of the rise
            }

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

    // =========================================================
    // LEVEL BADGE
    // =========================================================

    private void drawLevelBadge(
            Graphics2D g2,
            int centerX,
            int badgeY,
            Color elemColor,
            int bob
    ) {

        final boolean max = (level == 3);
        final String text = BADGE_TEXTS[level];

        Font oldFont = g2.getFont();

        g2.setFont(BADGE_FONT);

        // Measure once per level instead of every frame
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

    // =========================================================
    // GETTERS
    // =========================================================

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getLevel() {
        return level;
    }

    public int getElementId() {
        return elementId;
    }

    // =========================================================
    // PARTICLE DATA
    // =========================================================

    private static class UpgradeParticle {

        float offsetX;
        float offsetY;

        float vx;
        float vy;

        float maxLife;
        float size;
    }
}