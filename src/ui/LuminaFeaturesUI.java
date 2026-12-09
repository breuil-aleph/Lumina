package ui;

import audio.SoundManager;
import core.AssetPaths;
import core.GamePanel;
import core.GameSettings;
import data.AvatarType;
import data.ElementType;
import map.MapGeometry;
import state.PlayState;
import util.ImageLoader;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/*
 * =============================================================================
 * LỚP: LuminaFeaturesUI (Bộ tính năng tương tác & Hiệu ứng nâng cao của Lumina)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Biến khu vườn trở nên sống động với 5 tính năng lớn:
 *     (1) Nền vũ trụ động (tinh vân, hành tinh, thiên thạch, sao băng);
 *     (2) Tinh Hoa Rơi (Spirit Orb) xuất hiện ngẫu nhiên để bấm nhặt thưởng;
 *     (3) Thanh Bùng Nổ Linh Khí (Fever): tích 10 điểm -> nhân đôi x2 năng lượng 30s;
 *     (4) Hiệu ứng ăn mừng mốc 5 / 10 / 15 cây trên từng hòn đảo;
 *     (5) Cột 5 nút dịch chuyển nhanh camera tới từng đảo.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) & đồng bộ 100% bảng màu/tên đảo qua
 *   ElementType — loại bỏ hoàn toàn các mảng màu hardcode trùng lặp.
 * - Thứ tự đọc tiếp theo: Mở ui/CutsceneRenderer.java để xem cơ chế cutscene mở đảo
 *   và chuỗi Ending hồi sinh Đền Thờ.
 * =============================================================================
 */
public class LuminaFeaturesUI {
    // === HẰNG SỐ CẤU HÌNH FEVER & BANNER MỐC ĐẢO ===

    private static final String DIR = AssetPaths.DIR_UI_FEATURES;
    private static final int FEVER_MAX_CHARGE = 10;
    private static final long FEVER_DURATION_MS = 30_000L;
    private static final long MILESTONE_DURATION_MS = 3400L;

    // === THUỘC TÍNH VŨ TRỤ, TINH HOA RƠI, FEVER & GIAO DIỆN PHỤ ===

    private final Random random = new Random();

    // 1. Vũ trụ sống động (sao băng, sao nền, tinh vân, hành tinh, thiên thạch)
    private final List<ShootingStar> shootingStars = new CopyOnWriteArrayList<>();
    private final List<SpaceRock> spaceRocks = new ArrayList<>();
    private final double[][] bgStars = new double[150][4];
    private BufferedImage nebulaImg, shootingStarImg;
    private final BufferedImage[] planetImgs = new BufferedImage[3];

    // 2. Số bay +NL & Tinh Hoa Rơi (Spirit Orb)
    private final List<FloatingText> floatingTexts = new CopyOnWriteArrayList<>();
    private final List<SpiritOrb> activeOrbs = new CopyOnWriteArrayList<>();
    private long nextOrbSpawnMs = System.currentTimeMillis() + 10000;

    // 3. Cơ chế Bùng Nổ Linh Khí (Elemental Fever - x2 sản lượng 30s)
    private int feverCharge = 0; // Tích 0 -> 10
    private boolean feverActive = false;
    private long feverEndMs = 0;
    private long feverTriggeredAtMs = 0;

    // 4. Thông báo mốc 5 / 10 / 15 cây & Hiệu ứng hồi sinh đảo 5 giây
    private String milestoneTitle = "";
    private String milestoneSub = "";
    private Color milestoneColor = new Color(255, 225, 110);
    private long milestoneStartMs = 0;
    private boolean milestoneIsFever10 = false;
    private final List<IslandRevivalAnim> islandRevivals = new CopyOnWriteArrayList<>();

    // 5. Nút dịch chuyển nhanh 5 đảo & Thanh Linh Khí Bùng Nổ
    private final Rectangle[] navIslandBtns = new Rectangle[5];
    private final BufferedImage[] navIslandImgs = new BufferedImage[5];
    private final BufferedImage[] navIslandLockedImgs = new BufferedImage[5];
    private BufferedImage navLockedFallbackImg;

    private final Rectangle feverBarRect = new Rectangle(382, 6, 266, 62);
    private final BufferedImage[] feverStageImgs = new BufferedImage[6];
    private boolean feverGuideOpen = false;
    private BufferedImage milestoneBannerImg, fever10PopupImg, feverGuideImg;
    private final BufferedImage[] orbImgs = new BufferedImage[5];

    // === KHỞI TẠO ===

    public LuminaFeaturesUI() {
        Color[] rockTints = {
            new Color(145, 165, 215),
            new Color(190, 150, 235),
            new Color(120, 215, 225),
            new Color(235, 185, 120)
        };
        for (int i = 0; i < 16; i++) {
            SpaceRock r = new SpaceRock();
            r.x = PlayState.MAP_BOUND_LEFT + random.nextDouble() * PlayState.MAP_TOTAL_WIDTH;
            r.y = PlayState.MAP_BOUND_TOP + random.nextDouble() * PlayState.MAP_TOTAL_HEIGHT;
            r.vx = (random.nextDouble() - 0.5) * 0.45;
            r.vy = (random.nextDouble() - 0.5) * 0.35;
            r.size = 45 + random.nextDouble() * 75;
            r.angle = random.nextDouble() * Math.PI * 2;
            r.vAngle = (random.nextDouble() - 0.5) * 0.004;
            r.alpha = 0.25 + random.nextDouble() * 0.35;
            r.tint = rockTints[i % rockTints.length];
            spaceRocks.add(r);
        }
        milestoneBannerImg = ImageLoader.getOrLoadAnyExt(DIR + "milestone_banner");
        fever10PopupImg    = ImageLoader.getOrLoadAnyExt(DIR + "fever_10_popup");
        feverGuideImg      = ImageLoader.getOrLoadAnyExt(DIR + "fever_guide");
        for (int i = 0; i < bgStars.length; i++) {
            bgStars[i][0] = PlayState.MAP_BOUND_LEFT + random.nextDouble() * PlayState.MAP_TOTAL_WIDTH;
            bgStars[i][1] = PlayState.MAP_BOUND_TOP + random.nextDouble() * PlayState.MAP_TOTAL_HEIGHT;
            bgStars[i][2] = 14 + random.nextDouble() * 24;
            bgStars[i][3] = random.nextDouble() * Math.PI * 2;
        }

        nebulaImg = ImageLoader.getOrLoadImage(AssetPaths.NEBULA_LAYER);
        shootingStarImg = ImageLoader.getOrLoadImage(AssetPaths.SHOOTING_STAR);
        for (int i = 0; i < 3; i++) {
            planetImgs[i] = ImageLoader.getOrLoadImage(AssetPaths.planet(i + 1));
        }

        String[] navNames = { "nav_temple", "nav_fire", "nav_water", "nav_thunder", "nav_wind" };
        int navSize = (int) Math.round(44 * 1.5); // 66
        int navX = GamePanel.WIDTH - navSize - 8;
        int topLimit = 78;
        int bottomLimit = 456;
        int spanHeight = bottomLimit - topLimit - navSize;
        int navStepY = spanHeight / 4;
        int totalActualHeight = navStepY * 4 + navSize;
        int navStartY = topLimit + (bottomLimit - topLimit - totalActualHeight) / 2;

        navLockedFallbackImg = ImageLoader.getOrLoadAnyExt(DIR + "nav_locked");
        for (int i = 0; i < 5; i++) {
            navIslandBtns[i] = new Rectangle(navX, navStartY + i * navStepY, navSize, navSize);
            navIslandImgs[i] = ImageLoader.getOrLoadAnyExt(DIR + navNames[i]);
            if (i >= 2) {
                navIslandLockedImgs[i] = ImageLoader.getOrLoadAnyExt(DIR + navNames[i] + "_locked");
            }
        }

        int[] stages = { 0, 2, 4, 6, 8, 10 };
        for (int i = 0; i < stages.length; i++) {
            feverStageImgs[i] = ImageLoader.getOrLoadAnyExt(DIR + "fever_" + stages[i]);
        }

        for (int i = 1; i <= 4; i++) {
            orbImgs[i] = ImageLoader.getOrLoadAnyExt(DIR + "orb_" + i);
        }
    }

    // === CƠ CHẾ BÙNG NỔ LINH KHÍ (FEVER x2 SẢN LƯỢNG TRONG 30 GIÂY) ===

    public double getFeverMultiplier() {
        return feverActive ? 2.0 : 1.0;
    }

    /** Cộng điểm tích lũy Fever (0 -> 10); khi đầy tự kích hoạt x2 năng lượng toàn khu vườn trong 30 giây. */
    public void addFeverCharge(int amount) {
        if (feverActive) return;
        feverCharge += amount;
        if (feverCharge >= FEVER_MAX_CHARGE) {
            feverCharge = 0;
            feverActive = true;
            feverTriggeredAtMs = System.currentTimeMillis();
            feverEndMs = feverTriggeredAtMs + FEVER_DURATION_MS;
            triggerFever10CenterBanner(
                    "BÙNG NỔ LINH KHÍ (x2 SẢN LƯỢNG)!",
                    "Toàn bộ khu vườn nhận gấp đôi tốc độ sinh Năng Lượng trong 30 giây!",
                    new Color(255, 225, 95)
            );
            SoundManager.playBoom();
            GameSettings.triggerScreenShake(12.0, 550L);
        }
    }

    public void triggerFever10CenterBanner(String title, String sub, Color color) {
        this.milestoneTitle = title;
        this.milestoneSub = sub;
        this.milestoneColor = color;
        this.milestoneStartMs = System.currentTimeMillis();
        this.milestoneIsFever10 = true;
    }

    public void triggerMilestoneBanner(String title, String sub, Color color) {
        this.milestoneTitle = title;
        this.milestoneSub = sub;
        this.milestoneColor = color;
        this.milestoneStartMs = System.currentTimeMillis();
        this.milestoneIsFever10 = false;
    }

    // === KIỂM TRA MỐC PHÁT TRIỂN ĐẢO (5 / 10 / 15 CÂY) ===

    public void checkIslandMilestone(int islandId, int newPlantCount) {
        String islandName = ElementType.getIslandNameById(islandId, "Đảo " + islandId);
        Color elemColor = ElementType.getPrimaryColorById(islandId, Color.WHITE);
        if (newPlantCount == 5) {
            islandRevivals.removeIf(a -> a.islandId == islandId);
            islandRevivals.add(new IslandRevivalAnim(islandId, System.currentTimeMillis()));
            triggerMilestoneBanner(
                    islandName.toUpperCase() + " ĐÃ HỒI SINH (5/15 CÂY)!",
                    "Vùng đất khô cằn đang thức tỉnh sức sống suốt!",
                    elemColor
            );
            SoundManager.playBoom();
            GameSettings.triggerScreenShake(11.0, 500L);
        } else if (newPlantCount == 10) {
            triggerMilestoneBanner(
                    islandName.toUpperCase() + " THỨC TỈNH 50% HIỆU ỨNG (10/15 CÂY)!",
                    "Linh khí nguyên tố đang lan tỏa khắp hòn đảo (+7% sản lượng)!",
                    elemColor
            );
            SoundManager.playBoom();
            GameSettings.triggerScreenShake(9.0, 420L);
        } else if (newPlantCount == 15) {
            triggerMilestoneBanner(
                    islandName.toUpperCase() + " ĐẠT TRẠNG THÁI HOÀN MỸ (15/15 CÂY)!",
                    "Mở khóa 100% hiệu ứng nguyên tố & truyền linh lực về Đền Thần (+15% sản lượng)!",
                    elemColor
            );
            SoundManager.playBoom();
            GameSettings.triggerScreenShake(12.0, 550L);
        }
    }

    // === CẬP NHẬT TRẠNG THÁI VŨ TRỤ, TINH HOA RƠI & FEVER ===

    public void update(long now, PlayState playState) {
        if (feverActive && now >= feverEndMs) {
            feverActive = false;
        }
        for (SpaceRock r : spaceRocks) {
            r.x += r.vx;
            r.y += r.vy;
            r.angle += r.vAngle;
            if (r.x < PlayState.MAP_BOUND_LEFT) r.x = PlayState.MAP_BOUND_RIGHT;
            if (r.x > PlayState.MAP_BOUND_RIGHT) r.x = PlayState.MAP_BOUND_LEFT;
            if (r.y < PlayState.MAP_BOUND_TOP) r.y = PlayState.MAP_BOUND_BOTTOM;
            if (r.y > PlayState.MAP_BOUND_BOTTOM) r.y = PlayState.MAP_BOUND_TOP;
        }
        if (random.nextDouble() < 0.045 && shootingStars.size() < 4) {
            ShootingStar s = new ShootingStar();
            s.x = PlayState.MAP_BOUND_LEFT + random.nextDouble() * (PlayState.MAP_TOTAL_WIDTH * 0.7);
            s.y = PlayState.MAP_BOUND_TOP + random.nextDouble() * (PlayState.MAP_TOTAL_HEIGHT * 0.4);
            s.vx = 55 + random.nextDouble() * 35;
            s.vy = 28 + random.nextDouble() * 20;
            s.length = 280 + random.nextDouble() * 190;
            s.life = s.maxLife = 1.6 + random.nextDouble() * 1.0;
            shootingStars.add(s);
        }
        for (ShootingStar s : shootingStars) {
            s.x += s.vx;
            s.y += s.vy;
            s.life -= 0.016;
            if (s.life <= 0) shootingStars.remove(s);
        }
        islandRevivals.removeIf(a -> (now - a.startMs) > IslandRevivalAnim.DURATION_MS);
        for (FloatingText ft : floatingTexts) {
            ft.worldY -= ft.vy;
            ft.life -= 0.016;
            if (ft.life <= 0) floatingTexts.remove(ft);
        }

        if (playState != null && now >= nextOrbSpawnMs && activeOrbs.size() < 3) {
            nextOrbSpawnMs = now + 15000 + random.nextInt(10000);
            List<Integer> unlocked = new ArrayList<>();
            for (int i = 1; i <= 4; i++) {
                if (playState.isIslandUnlocked(i)) unlocked.add(i);
            }
            if (!unlocked.isEmpty()) {
                int isl = unlocked.get(random.nextInt(unlocked.size()));
                SpiritOrb orb = new SpiritOrb();
                orb.islandId = isl;
                orb.worldX = MapGeometry.getIslandCenterX(isl) + (random.nextDouble() - 0.5) * 1400;
                orb.worldY = MapGeometry.getIslandCenterY(isl) + (random.nextDouble() - 0.5) * 700;
                orb.spawnTimeSec = now / 1000.0;
                orb.rewardEnergy = 3.0 + random.nextInt(5);
                orb.rewardSeed = (random.nextDouble() < 0.35) ? 1 : 0;
                activeOrbs.add(orb);
            }
        }

        if (playState != null && AvatarType.fromIdOrDefault(playState.getActiveAvatarId()).autoCollectsOrbs()) {
            for (SpiritOrb orb : activeOrbs) {
                if (activeOrbs.remove(orb)) {
                    collectOrb(orb, playState);
                    break;
                }
            }
        }
    }

    public void spawnFloatingGain(double worldX, double worldY, double amount, int elementId) {
        if (floatingTexts.size() > 28) return;
        Color elemColor = ElementType.getPrimaryColorById(elementId, Color.WHITE);
        FloatingText ft = new FloatingText();
        ft.worldX = worldX + (random.nextDouble() - 0.5) * 60;
        ft.worldY = worldY - 40;
        ft.vy = 2.2;
        ft.life = ft.maxLife = 1.25;
        ft.text = String.format("+%.1f NL", amount);
        ft.color = feverActive ? new Color(255, 235, 95) : elemColor;
        floatingTexts.add(ft);
    }

    // === VẼ NỀN VŨ TRỤ, HÀO QUANG ĐẢO & THỰC THỂ THẾ GIỚI ===

    public void drawCosmicBackdrop(Graphics2D g2) {
        double sec = System.currentTimeMillis() / 1000.0;
        Composite oldComp = g2.getComposite();
        Paint oldPaint = g2.getPaint();
        Stroke oldStroke = g2.getStroke();

        // 1. Lớp tinh vân nền lớn trôi chậm
        if (nebulaImg != null) {
            int offsetX = (int) (Math.sin(sec * 0.07) * 240);
            int offsetY = (int) (Math.cos(sec * 0.05) * 150);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, feverActive ? 0.72f : 0.52f));
            g2.drawImage(nebulaImg,
                    (int) PlayState.MAP_BOUND_LEFT + offsetX,
                    (int) PlayState.MAP_BOUND_TOP + offsetY,
                    (int) PlayState.MAP_TOTAL_WIDTH,
                    (int) PlayState.MAP_TOTAL_HEIGHT, null);
        }

        // 2. Các cụm ánh sáng tinh vân mềm tạo chiều sâu màu sắc khắp bản đồ
        int[][] cloudCenters = {
            { (int) PlayState.MAP_CENTER_X - 2400, (int) PlayState.MAP_CENTER_Y - 1200, 2200, 88, 65, 165 },
            { (int) PlayState.MAP_CENTER_X + 2500, (int) PlayState.MAP_CENTER_Y - 900,  2400, 55, 145, 195 },
            { (int) PlayState.MAP_CENTER_X,        (int) PlayState.MAP_CENTER_Y + 1700, 2600, 125, 75, 175 }
        };
        for (int i = 0; i < cloudCenters.length; i++) {
            int cx = cloudCenters[i][0] + (int) (Math.sin(sec * 0.12 + i * 2) * 140);
            int cy = cloudCenters[i][1] + (int) (Math.cos(sec * 0.10 + i * 1.7) * 90);
            int rad = cloudCenters[i][2];
            int cr = feverActive ? 255 : cloudCenters[i][3];
            int cg = feverActive ? 195 : cloudCenters[i][4];
            int cb = feverActive ? 90  : cloudCenters[i][5];

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, feverActive ? 0.34f : 0.24f));
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), rad,
                    new float[]{ 0.0f, 0.55f, 1.0f },
                    new Color[]{
                        new Color(cr, cg, cb, 95),
                        new Color(cr, cg, cb, 35),
                        new Color(cr, cg, cb, 0)
                    }
            ));
            g2.fillOval(cx - rad, cy - rad, rad * 2, rad * 2);
        }

        // 3. Dải sáng ngân hà / cực quang uốn lượn nhẹ
        g2.setStroke(new BasicStroke(48f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int band = 0; band < 2; band++) {
            Color bCol = feverActive
                    ? new Color(255, 225, 110)
                    : (band == 0 ? new Color(110, 195, 255) : new Color(185, 125, 255));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.13f));
            g2.setColor(bCol);

            int prevX = 0, prevY = 0;
            boolean hasPrev = false;
            for (double x = PlayState.MAP_BOUND_LEFT; x <= PlayState.MAP_BOUND_RIGHT; x += 260) {
                double wave = Math.sin(x * 0.0008 + sec * (0.35 + band * 0.12) + band * 2.1) * 420;
                int y = (int) (PlayState.MAP_CENTER_Y + (band == 0 ? -900 : 850) + wave);
                int ix = (int) x;
                if (hasPrev) {
                    g2.drawLine(prevX, prevY, ix, y);
                }
                prevX = ix;
                prevY = y;
                hasPrev = true;
            }
        }

        // 4. Hành tinh + quầng sáng + đốm vệ tinh quay quanh
        int[][] planetPos = {
            { (int) PlayState.MAP_BOUND_LEFT + 1400, (int) PlayState.MAP_BOUND_TOP + 1300, 950 },
            { (int) PlayState.MAP_BOUND_RIGHT - 1600, (int) PlayState.MAP_BOUND_TOP + 1500, 820 },
            { (int) PlayState.MAP_BOUND_LEFT + 1800, (int) PlayState.MAP_BOUND_BOTTOM - 1400, 1100 }
        };
        Color[] planetGlows = {
            new Color(255, 195, 85),
            new Color(95, 215, 255),
            new Color(205, 130, 255)
        };

        for (int i = 0; i < 3; i++) {
            int px = planetPos[i][0];
            int py = planetPos[i][1] + (int) (Math.sin(sec * 0.4 + i) * 55);
            int sz = planetPos[i][2];
            int pcx = px + sz / 2;
            int pcy = py + sz / 2;
            Color pg = planetGlows[i];

            int haloR = (int) (sz * 0.72);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.38f));
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(pcx, pcy), haloR,
                    new float[]{ 0.35f, 0.75f, 1.0f },
                    new Color[]{
                        new Color(pg.getRed(), pg.getGreen(), pg.getBlue(), 115),
                        new Color(pg.getRed(), pg.getGreen(), pg.getBlue(), 40),
                        new Color(pg.getRed(), pg.getGreen(), pg.getBlue(), 0)
                    }
            ));
            g2.fillOval(pcx - haloR, pcy - haloR, haloR * 2, haloR * 2);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.88f));
            if (planetImgs[i] != null) {
                g2.drawImage(planetImgs[i], px, py, sz, sz, null);
            }

            for (int m = 0; m < 6; m++) {
                double ang = sec * (0.22 + i * 0.04) + m * (Math.PI * 2.0 / 6.0);
                double orbRx = sz * 0.58;
                double orbRy = sz * 0.22;
                int mx = (int) (pcx + Math.cos(ang) * orbRx);
                int my = (int) (pcy + Math.sin(ang) * orbRy);
                float tw = (float) (0.4 + 0.6 * Math.sin(sec * 3.0 + m + i));
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.15f, Math.min(1f, tw))));
                g2.setColor(m % 2 == 0 ? pg : Color.WHITE);
                g2.fillOval(mx - 12, my - 12, 24, 24);
            }
        }

        // 5. Thiên thạch / mảnh pha lê trôi chậm và xoay nhẹ
        g2.setStroke(new BasicStroke(3f));
        for (SpaceRock r : spaceRocks) {
            AffineTransform oldT = g2.getTransform();
            g2.translate(r.x, r.y);
            g2.rotate(r.angle);

            int hs = (int) (r.size / 2);
            int[] polyX = { -hs, -hs / 3, hs / 2, hs, hs / 4, -hs / 2 };
            int[] polyY = { -hs / 4, -hs, -hs / 2, hs / 5, hs, hs / 2 };

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) r.alpha));
            g2.setColor(new Color(28, 34, 54));
            g2.fillPolygon(polyX, polyY, 6);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(0.85, r.alpha + 0.25)));
            g2.setColor(r.tint);
            g2.drawPolygon(polyX, polyY, 6);

            g2.setTransform(oldT);
        }

        // 6. Các lớp sao lấp lánh nhiều kích thước + tia chéo 4 cánh ở vài ngôi sao sáng
        for (int i = 0; i < bgStars.length; i++) {
            double[] st = bgStars[i];
            float alpha = (float) (0.22 + 0.68 * (0.5 + 0.5 * Math.sin(sec * 2.2 + st[3])));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(feverActive ? new Color(255, 235, 140) : new Color(225, 242, 255));
            int sz = (int) st[2];
            int sx = (int) st[0];
            int sy = (int) st[1];
            g2.fillOval(sx, sy, sz, sz);

            if (i % 12 == 0) {
                int arm = sz + 14;
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(sx + sz / 2 - arm, sy + sz / 2, sx + sz / 2 + arm, sy + sz / 2);
                g2.drawLine(sx + sz / 2, sy + sz / 2 - arm, sx + sz / 2, sy + sz / 2 + arm);
            }
        }

        // 7. Sao băng xẹt ngang + hạt sáng dọc đuôi
        for (ShootingStar s : shootingStars) {
            float a = (float) Math.max(0.0, Math.min(1.0, s.life / s.maxLife));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));

            double tailX = s.x - s.length;
            double tailY = s.y - s.length * 0.5;

            if (shootingStarImg != null) {
                AffineTransform oldT = g2.getTransform();
                double angle = Math.atan2(s.vy, s.vx);
                int sw = 320, sh = 150;
                g2.translate(s.x, s.y);
                g2.rotate(angle);
                g2.drawImage(shootingStarImg, -sw + 30, -sh / 2, sw, sh, null);
                g2.setTransform(oldT);
            } else {
                g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(255, 245, 190));
                g2.drawLine((int) s.x, (int) s.y, (int) tailX, (int) tailY);
            }

            g2.setColor(new Color(255, 250, 210));
            for (int k = 1; k <= 5; k++) {
                double t = k / 6.0;
                int spX = (int) (s.x + (tailX - s.x) * t + Math.sin(sec * 12 + k) * 14);
                int spY = (int) (s.y + (tailY - s.y) * t + Math.cos(sec * 12 + k) * 14);
                int rSp = (int) ((1.0 - t) * 14 + 4);
                g2.fillOval(spX - rSp / 2, spY - rSp / 2, rSp, rSp);
            }
        }

        g2.setStroke(oldStroke);
        g2.setPaint(oldPaint);
        g2.setComposite(oldComp);
    }

    public void drawIslandProgressionAura(Graphics2D g2, int islandId, int plantCount) {
        if (islandId < 1 || islandId > 4) return;
        int cx = MapGeometry.getIslandCenterX(islandId);
        int cy = MapGeometry.getIslandCenterY(islandId);
        long now = System.currentTimeMillis();
        double sec = now / 1000.0;

        Composite oldComp = g2.getComposite();
        Paint oldPaint = g2.getPaint();
        Stroke oldStroke = g2.getStroke();

        Color elemCol = ElementType.getPrimaryColorById(islandId, Color.WHITE);

        // Tìm hiệu ứng chuyển tiếp 5 giây nếu đang chạy cho đảo này
        IslandRevivalAnim activeRevival = null;
        for (IslandRevivalAnim a : islandRevivals) {
            if (a.islandId == islandId) {
                long elapsed = now - a.startMs;
                if (elapsed <= IslandRevivalAnim.DURATION_MS) {
                    activeRevival = a;
                }
                break;
            }
        }

        // 1. Khi chưa đạt 5 cây: giữ đảo hơi trầm nhẹ; nếu đang trong 5s chuyển tiếp thì tan dần lớp trầm này
        if (plantCount < 5 || activeRevival != null) {
            float fade = 1.0f;
            if (activeRevival != null) {
                double p = Math.max(0.0, Math.min(1.0, (now - activeRevival.startMs) / (double) IslandRevivalAnim.DURATION_MS));
                fade = (float) (1.0 - p);
            }
            if (fade > 0.01f) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.26f * fade));
                g2.setColor(new Color(18, 22, 32));
                g2.fillOval(cx - 1350, cy - 680, 2700, 1360);
            }
        }

        // 2. Hiệu ứng chuyển đảo đồ sộ kéo dài 5 giây khi đạt mốc 5 cây
        if (activeRevival != null) {
            double p = Math.max(0.0, Math.min(1.0, (now - activeRevival.startMs) / (double) IslandRevivalAnim.DURATION_MS));
            // Đường cong cường độ: dâng mạnh ở nửa đầu rồi lắng dịu mượt mà ở cuối 5s
            double intensity = Math.sin(p * Math.PI);
            float baseAlpha = (float) Math.max(0.0, Math.min(0.95, 0.25 + intensity * 0.70));

            // Quầng ánh sáng nguyên tố khổng lồ bừng lên từ tâm đảo
            int bigGlowR = (int) (1100 + p * 1200);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, baseAlpha * 0.65f));
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(cx, cy), bigGlowR,
                    new float[]{ 0.0f, 0.55f, 1.0f },
                    new Color[]{
                        new Color(255, 248, 210, 210),
                        new Color(elemCol.getRed(), elemCol.getGreen(), elemCol.getBlue(), 125),
                        new Color(elemCol.getRed(), elemCol.getGreen(), elemCol.getBlue(), 0)
                    }
            ));
            g2.fillOval(cx - bigGlowR, cy - bigGlowR / 2, bigGlowR * 2, bigGlowR);

            // Cột ánh sáng thần thánh vươn cao từ đảo
            int beamW = (int) (420 + intensity * 380);
            int beamH = (int) (2400 * Math.min(1.0, p * 1.6));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, baseAlpha * 0.42f));
            g2.setColor(elemCol);
            g2.fillRoundRect(cx - beamW / 2, cy - beamH, beamW, beamH, 160, 160);

            // 16 tia sáng đồ sộ tỏa đều quanh tâm đảo và xoay chậm
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, baseAlpha * 0.55f));
            for (int rIdx = 0; rIdx < 16; rIdx++) {
                double a1 = sec * 0.45 + rIdx * (Math.PI * 2.0 / 16.0);
                double a2 = a1 + 0.085;
                int rayLen = (int) (1400 + intensity * 950);
                int[] rx = { cx, (int) (cx + Math.cos(a1) * rayLen), (int) (cx + Math.cos(a2) * rayLen) };
                int[] ry = { cy, (int) (cy + Math.sin(a1) * rayLen * 0.65), (int) (cy + Math.sin(a2) * rayLen * 0.65) };
                g2.fillPolygon(rx, ry, 3);
            }

            // 4 lớp sóng xung kích lan rộng liên tục trong 5 giây
            g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int wave = 0; wave < 4; wave++) {
                double waveProg = ((p * 2.4 + wave * 0.25) % 1.0);
                int wrx = (int) (280 + waveProg * 1950);
                int wry = (int) (wrx * 0.52);
                float wa = (float) ((1.0 - waveProg) * baseAlpha * 0.85f);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, wa))));
                g2.setColor(wave % 2 == 0 ? elemCol : new Color(255, 245, 180));
                g2.drawOval(cx - wrx, cy - wry, wrx * 2, wry * 2);
            }

            // 60 hạt tinh linh & tia sáng bốc lên mạnh mẽ quanh đảo
            for (int i = 0; i < 60; i++) {
                double ang = (i * 2.39996) + sec * 0.8;
                double dist = 160 + ((i * 37) % 1250) * (0.4 + 0.6 * p);
                double lift = ((sec * 240 + i * 53) % 750);
                int px = (int) (cx + Math.cos(ang) * dist);
                int py = (int) (cy + Math.sin(ang) * dist * 0.52 - lift);
                float pa = (float) (baseAlpha * (0.45 + 0.55 * Math.sin(sec * 7 + i)));
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.05f, Math.min(1f, pa))));
                g2.setColor(i % 3 == 0 ? Color.WHITE : elemCol);
                int pSize = (i % 4 == 0) ? 34 : 22;
                g2.fillOval(px - pSize / 2, py - pSize / 2, pSize, pSize);
            }
        }

        // 3. Hào quang & hạt nguyên tố khi đạt >= 10 / 15 cây
        if (plantCount >= 10) {
            boolean fullEffect = (plantCount >= 15);
            int glowR = fullEffect ? 1550 : 1250;
            RadialGradientPaint glow = new RadialGradientPaint(
                    new Point2D.Float(cx, cy),
                    glowR,
                    new float[]{ 0.0f, 0.65f, 1.0f },
                    new Color[]{
                        new Color(elemCol.getRed(), elemCol.getGreen(), elemCol.getBlue(), fullEffect ? 85 : 42),
                        new Color(elemCol.getRed(), elemCol.getGreen(), elemCol.getBlue(), fullEffect ? 30 : 14),
                        new Color(elemCol.getRed(), elemCol.getGreen(), elemCol.getBlue(), 0)
                    }
            );
            g2.setPaint(glow);
            g2.fillOval(cx - glowR, cy - glowR / 2, glowR * 2, glowR);

            int orbParticles = fullEffect ? 28 : 12;
            for (int i = 0; i < orbParticles; i++) {
                double ang = (i * Math.PI * 2.0 / orbParticles) + sec * (fullEffect ? 0.55 : 0.30);
                double rx = 550 + (i % 4) * 240;
                double ry = rx * 0.52;
                int px = (int) (cx + Math.cos(ang) * rx);
                int py = (int) (cy + Math.sin(ang) * ry - ((sec * 90 + i * 35) % 260));
                float a = (float) (0.35 + 0.55 * Math.sin(sec * 2.8 + i));
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.1f, Math.min(0.95f, a))));
                g2.setColor(i % 2 == 0 ? elemCol : Color.WHITE);
                int sz = fullEffect ? 24 : 16;
                g2.fillOval(px - sz / 2, py - sz / 2, sz, sz);
            }

            if (fullEffect) {
                int tx = MapGeometry.getIslandCenterX(0);
                int ty = MapGeometry.getIslandCenterY(0);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.65f));
                g2.setColor(elemCol);

                for (int k = 0; k < 10; k++) {
                    double prog = (sec * 0.35 + k * 0.1) % 1.0;
                    int lx = (int) (cx + (tx - cx) * prog);
                    int ly = (int) (cy + (ty - cy) * prog - Math.sin(prog * Math.PI) * 260);
                    g2.fillOval(lx - 16, ly - 16, 32, 32);
                }
            }
        }

        g2.setStroke(oldStroke);
        g2.setPaint(oldPaint);
        g2.setComposite(oldComp);
    }

    public void drawWorldInteractiveEntities(Graphics2D g2) {
        double sec = System.currentTimeMillis() / 1000.0;
        Composite oldComp = g2.getComposite();
        Paint oldPaint = g2.getPaint();

        for (SpiritOrb orb : activeOrbs) {
            int bob = (int) (Math.sin(sec * 3.5 + orb.spawnTimeSec) * 24);
            int ox = (int) orb.worldX;
            int oy = (int) orb.worldY + bob;
            int size = 140;

            Color c = ElementType.getPrimaryColorById(orb.islandId, Color.WHITE);

            int pulseR = (int) (size * (1.05 + 0.12 * Math.sin(sec * 5.0 + orb.spawnTimeSec)));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.65f));
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(ox, oy), pulseR,
                    new float[]{ 0.0f, 0.55f, 1.0f },
                    new Color[]{
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), 175),
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), 75),
                        new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)
                    }
            ));
            g2.fillOval(ox - pulseR, oy - pulseR, pulseR * 2, pulseR * 2);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            if (orbImgs[orb.islandId] != null) {
                g2.drawImage(orbImgs[orb.islandId], ox - size / 2, oy - size / 2, size, size, null);
            } else {
                g2.setColor(Color.WHITE);
                g2.fillOval(ox - size / 2, oy - size / 2, size, size);
            }

            for (int k = 0; k < 5; k++) {
                double ang = sec * 3.2 + k * (Math.PI * 2.0 / 5.0);
                int sx = (int) (ox + Math.cos(ang) * 78);
                int sy = (int) (oy + Math.sin(ang) * 52);
                g2.setColor(k % 2 == 0 ? Color.WHITE : c);
                g2.fillOval(sx - 8, sy - 8, 16, 16);
            }
        }

        g2.setFont(new Font("Arial", Font.BOLD, 34));
        for (FloatingText ft : floatingTexts) {
            float a = (float) Math.max(0.0, Math.min(1.0, ft.life / ft.maxLife));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            g2.setColor(Color.BLACK);
            g2.drawString(ft.text, (int) ft.worldX + 2, (int) ft.worldY + 2);
            g2.setColor(ft.color);
            g2.drawString(ft.text, (int) ft.worldX, (int) ft.worldY);
        }

        g2.setPaint(oldPaint);
        g2.setComposite(oldComp);
    }

    // === VẼ OVERLAY TĨNH (THANH FEVER, DỊCH CHUYỂN NHANH, BANNER MỐC CÂY) ===

    public void drawStaticOverlays(Graphics2D g2, PlayState playState, int mouseX, int mouseY) {
        drawFeverBar(g2);

        Color templeColor = new Color(255, 215, 100);
        for (int i = 0; i < 5; i++) {
            Rectangle r = navIslandBtns[i];
            boolean unlocked = (i <= 1) || playState.isIslandUnlocked(i);
            boolean hov = unlocked && r.contains(mouseX, mouseY);
            int exp = hov ? 3 : 0;
            Rectangle dr = new Rectangle(r.x - exp, r.y - exp, r.width + exp * 2, r.height + exp * 2);

            if (!unlocked) {
                BufferedImage lockedImg = (navIslandLockedImgs[i] != null)
                        ? navIslandLockedImgs[i]
                        : navLockedFallbackImg;
                if (lockedImg != null) {
                    g2.drawImage(lockedImg, dr.x, dr.y, dr.width, dr.height, null);
                } else {
                    Composite oldComp = g2.getComposite();
                    if (navIslandImgs[i] != null) {
                        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                        g2.drawImage(navIslandImgs[i], dr.x, dr.y, dr.width, dr.height, null);
                        g2.setComposite(oldComp);
                    } else {
                        g2.setColor(new Color(22, 24, 30, 190));
                        g2.fillOval(dr.x, dr.y, dr.width, dr.height);
                        g2.setColor(Color.GRAY);
                        g2.drawOval(dr.x, dr.y, dr.width, dr.height);
                    }
                    // Vẽ biểu tượng ổ khóa dự phòng khi chưa thêm ảnh khóa riêng
                    int cx = dr.x + dr.width / 2;
                    int cy = dr.y + dr.height / 2;
                    Stroke oldStroke = g2.getStroke();
                    g2.setColor(new Color(18, 22, 32, 210));
                    g2.fillOval(cx - 14, cy - 14, 28, 28);
                    g2.setColor(new Color(210, 215, 228));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.drawArc(cx - 5, cy - 9, 10, 10, 0, 180);
                    g2.fillRoundRect(cx - 7, cy - 2, 14, 11, 4, 4);
                    g2.setStroke(oldStroke);
                }
            } else if (navIslandImgs[i] != null) {
                g2.drawImage(navIslandImgs[i], dr.x, dr.y, dr.width, dr.height, null);
            } else {
                String shortName = ElementType.getDisplayNameById(i, "ĐỀN").toUpperCase();
                Color navColor = ElementType.getPrimaryColorById(i, templeColor);
                g2.setColor(new Color(18, 32, 46, 225));
                g2.fillOval(dr.x, dr.y, dr.width, dr.height);
                g2.setColor(navColor);
                g2.drawOval(dr.x, dr.y, dr.width, dr.height);
                g2.setFont(new Font("Arial", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(shortName, dr.x + (dr.width - fm.stringWidth(shortName)) / 2,
                        dr.y + (dr.height - fm.getHeight()) / 2 + fm.getAscent());
            }
        }

        drawMilestoneBanner(g2);

        // 4. Ảnh hướng dẫn kiếm linh khí khi bấm vào thanh Fever
        if (feverGuideOpen) {
            drawFeverGuideModal(g2);
        }
    }
    private void drawFeverGuideModal(Graphics2D g2) {
        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.65f));
        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);
        g2.setComposite(oldComp);

        int gw = 560, gh = 360;
        int gx = (GamePanel.WIDTH - gw) / 2;
        int gy = (GamePanel.HEIGHT - gh) / 2;

        if (feverGuideImg != null && feverGuideImg.getWidth() > 0 && feverGuideImg.getHeight() > 0) {
            double scale = Math.min((double) gw / feverGuideImg.getWidth(), (double) gh / feverGuideImg.getHeight());
            int dw = (int) Math.round(feverGuideImg.getWidth() * scale);
            int dh = (int) Math.round(feverGuideImg.getHeight() * scale);
            int dx = (GamePanel.WIDTH - dw) / 2;
            int dy = (GamePanel.HEIGHT - dh) / 2;
            g2.drawImage(feverGuideImg, dx, dy, dw, dh, null);
        } else {
            g2.setColor(new Color(16, 26, 42, 245));
            g2.fillRoundRect(gx, gy, gw, gh, 20, 20);
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(new Color(255, 220, 110));
            g2.drawRoundRect(gx, gy, gw, gh, 20, 20);
            g2.setStroke(new BasicStroke(1f));

            g2.setFont(new Font("Arial", Font.BOLD, 18));
            g2.setColor(new Color(255, 225, 110));
            String title = "HƯỚNG DẪN KIẾM LINH KHÍ";
            FontMetrics fm1 = g2.getFontMetrics();
            g2.drawString(title, gx + (gw - fm1.stringWidth(title)) / 2, gy + 48);

            g2.setFont(new Font("Arial", Font.PLAIN, 14));
            g2.setColor(Color.WHITE);
            String[] lines = {
                "• Thu thập Tinh Hoa Rơi xuất hiện trên các đảo đã mở khóa.",
                "• Tích đủ thanh Linh Khí để kích hoạt Bùng Nổ (x2 sản lượng trong 30s).",
                "• Nâng cấp cây và mở rộng nhiều đảo để tăng tốc độ thu thập.",
                "",
                "[Chưa có ảnh: res/ui/features/fever_guide.png] — Bấm để đóng"
            };
            for (int i = 0; i < lines.length; i++) {
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(lines[i], gx + (gw - fm.stringWidth(lines[i])) / 2, gy + 100 + i * 38);
            }
        }
    }
    
    private void drawFeverBar(Graphics2D g2) {
        long now = System.currentTimeMillis();
        double sec = now / 1000.0;
        int levelStep = feverActive ? 5 : Math.max(0, Math.min(5, feverCharge / 2));
        BufferedImage stageImg = feverStageImgs[levelStep];

        Composite oldComp = g2.getComposite();
        Paint oldPaint = g2.getPaint();

        int shakeX = 0, shakeY = 0;
        if (GameSettings.isScreenShakeEnabled()) {
            if (feverActive && (now - feverTriggeredAtMs) < 900) {
                shakeX = (int) Math.round(Math.sin(sec * 55) * 3);
                shakeY = (int) Math.round(Math.cos(sec * 48) * 2);
            } else if (levelStep >= 4 || feverActive) {
                shakeY = (int) Math.round(Math.sin(sec * (feverActive ? 16 : 9)) * 1.5);
            }
        }

        Rectangle dr = new Rectangle(feverBarRect.x + shakeX, feverBarRect.y + shakeY,
                feverBarRect.width, feverBarRect.height);

        if (levelStep >= 2 || feverActive) {
            float glowStrength = feverActive ? 0.65f : (0.14f * levelStep);
            int gx = dr.x + dr.width / 2;
            int gy = dr.y + dr.height / 2;
            int gr = (int) (150 + 16 * Math.sin(sec * 6));
            Color gCol = feverActive ? new Color(255, 200, 60) : new Color(95, 215, 255);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(0.75f, glowStrength)));
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Float(gx, gy), gr,
                    new float[]{ 0.0f, 0.65f, 1.0f },
                    new Color[]{
                        new Color(gCol.getRed(), gCol.getGreen(), gCol.getBlue(), 160),
                        new Color(gCol.getRed(), gCol.getGreen(), gCol.getBlue(), 55),
                        new Color(gCol.getRed(), gCol.getGreen(), gCol.getBlue(), 0)
                    }
            ));
            g2.fillOval(gx - gr, gy - gr / 2, gr * 2, gr);
            g2.setComposite(oldComp);
        }

        if (stageImg != null) {
            g2.drawImage(stageImg, dr.x, dr.y, dr.width, dr.height, null);
        } else {
            g2.setColor(new Color(14, 24, 36, 215));
            g2.fillRoundRect(dr.x, dr.y, dr.width, dr.height, 14, 14);
            g2.setColor(feverActive ? new Color(255, 225, 95) : new Color(110, 145, 180));
            g2.drawRoundRect(dr.x, dr.y, dr.width, dr.height, 14, 14);

            double ratio = feverActive
                    ? Math.max(0.0, (feverEndMs - now) / (double) FEVER_DURATION_MS)
                    : Math.min(1.0, (double) feverCharge / FEVER_MAX_CHARGE);

            int padX = 12, padY = 10;
            int innerW = dr.width - padX * 2;
            int innerH = dr.height - padY * 2;
            int fillW = (int) Math.round(innerW * ratio);
            if (fillW > 0) {
                g2.setColor(feverActive ? new Color(255, 185, 45, 185) : new Color(75, 195, 255, 155));
                g2.fillRoundRect(dr.x + padX, dr.y + padY, fillW, innerH, 10, 10);
            }
        }

        int sparkCount = feverActive ? 10 : (levelStep * 2);
        for (int i = 0; i < sparkCount; i++) {
            double prog = ((sec * (0.45 + levelStep * 0.14) + i * 0.17) % 1.0);
            int sx = dr.x + 14 + (int) ((dr.width - 28) * prog);
            int sy = dr.y + 10 + (int) ((dr.height - 20) * (0.25 + 0.5 * Math.sin(sec * 5 + i * 1.9)));
            float sa = (float) (0.35 + 0.65 * Math.sin(sec * 8 + i * 2.3));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.1f, Math.min(1f, sa))));
            g2.setColor(feverActive || levelStep >= 4 ? new Color(255, 245, 150) : new Color(165, 240, 255));
            int rDot = feverActive ? 5 : 4;
            g2.fillOval(sx - rDot / 2, sy - rDot / 2, rDot, rDot);
        }

        g2.setComposite(oldComp);
        // Khi có ảnh thanh Fever thì không vẽ chữ đè lên ảnh (kể cả khi Fever 10 / x2)
        if (stageImg == null) {
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.setColor(Color.WHITE);
            String txt = feverActive
                    ? "BÙNG NỔ x2 NL (" + Math.max(1, (feverEndMs - now) / 1000) + "s)"
                    : "Linh Khí Bùng Nổ: " + feverCharge + "/" + FEVER_MAX_CHARGE;
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt,
                    dr.x + (dr.width - fm.stringWidth(txt)) / 2,
                    dr.y + (dr.height - fm.getHeight()) / 2 + fm.getAscent());
        }

        g2.setPaint(oldPaint);
    }

    private void drawMilestoneBanner(Graphics2D g2) {
        if (milestoneTitle.isEmpty()) return;
        long elapsed = System.currentTimeMillis() - milestoneStartMs;
        if (elapsed > MILESTONE_DURATION_MS) {
            milestoneTitle = "";
            milestoneIsFever10 = false;
            return;
        }

        float alpha = 1.0f;
        if (elapsed < 300) alpha = elapsed / 300f;
        else if (elapsed > MILESTONE_DURATION_MS - 500) alpha = (MILESTONE_DURATION_MS - elapsed) / 500f;

        Composite oldComp = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));

        if (milestoneIsFever10) {
            int bw = 520, bh = 130;
            int bx = (GamePanel.WIDTH - bw) / 2;
            int by = (GamePanel.HEIGHT - bh) / 2;

            if (fever10PopupImg != null) {
                g2.drawImage(fever10PopupImg, bx, by, bw, bh, null);
            } else {
                g2.setColor(new Color(22, 18, 42, 242));
                g2.fillRoundRect(bx, by, bw, bh, 20, 20);
                g2.setStroke(new BasicStroke(2.5f));
                g2.setColor(new Color(255, 225, 95));
                g2.drawRoundRect(bx, by, bw, bh, 20, 20);
                g2.setStroke(new BasicStroke(1f));

                g2.setFont(new Font("Arial", Font.BOLD, 18));
                g2.setColor(milestoneColor);
                FontMetrics fm1 = g2.getFontMetrics();
                g2.drawString(milestoneTitle, bx + (bw - fm1.stringWidth(milestoneTitle)) / 2, by + 54);

                g2.setFont(new Font("Arial", Font.PLAIN, 13));
                g2.setColor(Color.WHITE);
                FontMetrics fm2 = g2.getFontMetrics();
                g2.drawString(milestoneSub, bx + (bw - fm2.stringWidth(milestoneSub)) / 2, by + 84);
            }

            g2.setComposite(oldComp);
            return;
        }

        int bw = 480, bh = 76;
        int bx = (GamePanel.WIDTH - bw) / 2;
        int by = (GamePanel.HEIGHT - bh) / 2;

        if (milestoneBannerImg != null) {
            g2.drawImage(milestoneBannerImg, bx, by, bw, bh, null);
        } else {
            g2.setColor(new Color(14, 22, 36, 238));
            g2.fillRoundRect(bx, by, bw, bh, 18, 18);
            g2.setStroke(new BasicStroke(2.2f));
            g2.setColor(milestoneColor);
            g2.drawRoundRect(bx, by, bw, bh, 18, 18);
            g2.setStroke(new BasicStroke(1f));
        }

        g2.setFont(new Font("Arial", Font.BOLD, 16));
        g2.setColor(milestoneColor);
        FontMetrics fm1 = g2.getFontMetrics();
        g2.drawString(milestoneTitle, bx + (bw - fm1.stringWidth(milestoneTitle)) / 2, by + 33);

        g2.setFont(new Font("Arial", Font.PLAIN, 13));
        g2.setColor(Color.WHITE);
        FontMetrics fm2 = g2.getFontMetrics();
        g2.drawString(milestoneSub, bx + (bw - fm2.stringWidth(milestoneSub)) / 2, by + 56);

        g2.setComposite(oldComp);
    }

    // === XỬ LÝ TƯƠNG TÁC CHUỘT (FEVER, NAV ĐẢO, NHẶT TINH HOA RƠI) ===

    public boolean handleMousePressed(int x, int y, PlayState ps) {
        if (feverGuideOpen) {
            feverGuideOpen = false;
            SoundManager.playClick();
            return true;
        }

        if (feverBarRect.contains(x, y)) {
            feverGuideOpen = true;
            SoundManager.playClick();
            return true;
        }

        for (int i = 0; i < 5; i++) {
            if (navIslandBtns[i].contains(x, y)) {
                boolean unlocked = (i <= 1) || ps.isIslandUnlocked(i);
                if (unlocked) {
                    ps.smoothFocusIsland(i);
                    SoundManager.playClick();
                }
                return true;
            }
        }
        return false;
    }

    public boolean handleWorldClick(double worldX, double worldY, PlayState ps) {
        for (SpiritOrb orb : activeOrbs) {
            if (Math.hypot(worldX - orb.worldX, worldY - orb.worldY) <= 180) {
                if (activeOrbs.remove(orb)) {
                    collectOrb(orb, ps);
                    SoundManager.playClick();
                    return true;
                }
            }
        }
        return false;
    }

    private void collectOrb(SpiritOrb orb, PlayState ps) {
        ps.addEnergy(orb.islandId, orb.rewardEnergy);
        if (orb.rewardSeed > 0) ps.addSeeds(orb.islandId, orb.rewardSeed);
        spawnFloatingGain(orb.worldX, orb.worldY, orb.rewardEnergy, orb.islandId);
        addFeverCharge(2);
    }

    // === LỚP NỘI BỘ CHO HIỆU ỨNG VŨ TRỤ, TINH HOA RƠI & MỐC ĐẢO ===

    public static class SpiritOrb {
        public int islandId;
        public double worldX, worldY, spawnTimeSec, rewardEnergy;
        public int rewardSeed;
    }

    private static class ShootingStar {
        double x, y, vx, vy, length, life, maxLife;
    }

    private static class FloatingText {
        double worldX, worldY, vy, life, maxLife;
        String text;
        Color color;
    }

    private static class IslandRevivalAnim {
        static final long DURATION_MS = 5000L;
        final int islandId;
        final long startMs;

        IslandRevivalAnim(int islandId, long startMs) {
            this.islandId = islandId;
            this.startMs = startMs;
        }
    }

    private static class SpaceRock {
        double x, y, vx, vy, size, angle, vAngle, alpha;
        Color tint;
    }
}