package state;

import audio.SoundManager;
import core.GamePanel;
import data.PlayerStats;
import data.SaveData;
import entity.Plant;
import map.ThunderArea;
import map.FireArea;
import map.ImageHelper;
import map.MapArea;
import map.TempleArea;
import map.WaterArea;
import map.WindArea;
import ui.AvatarDialogueBubble;
import ui.LuminaFeaturesUI;
import ui.PlayHUD;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.imageio.ImageIO;

public class PlayState extends GameState {
    public static final int TILE_W = 240;
    public static final int TILE_H = 120;

    public static final int ISLAND_GAP = 600;
    private static final double WIND_ISLAND_SCALE = 1.1;

    public static final int TEMPLE_CENTER_X = 5000;
    public static final int TEMPLE_CENTER_Y = 2000;
    public static final int TEMPLE_SIZE = 8;
    public static final int ISLAND_SIZE = 12;

    public static final boolean DEBUG_SHOW_GRID = false;

    public static final double MAP_TOTAL_WIDTH = 13000;
    public static final double MAP_TOTAL_HEIGHT = 10000;
    public static final double MAP_BOUND_LEFT = TEMPLE_CENTER_X - (MAP_TOTAL_WIDTH / 2.0);
    public static final double MAP_BOUND_RIGHT = TEMPLE_CENTER_X + (MAP_TOTAL_WIDTH / 2.0);
    public static final double MAP_BOUND_TOP = TEMPLE_CENTER_Y - (MAP_TOTAL_HEIGHT / 2.0);
    public static final double MAP_BOUND_BOTTOM = TEMPLE_CENTER_Y + (MAP_TOTAL_HEIGHT / 2.0);
    public static final double MAP_CENTER_X = TEMPLE_CENTER_X;
    public static final double MAP_CENTER_Y = TEMPLE_CENTER_Y;

    private BufferedImage bgImage;
    private FireArea fireArea;
    private WaterArea waterArea;
    private ThunderArea thunderArea;
    private WindArea windArea;
    private TempleArea templeArea;
    private MapArea[] islandAreas = new MapArea[5];
    private AvatarDialogueBubble avatarDialogueBubble;
    private LuminaFeaturesUI featuresUI;

    private BufferedImage[] barrenIslandImgs = new BufferedImage[5];
    private Plant[][][] plants = new Plant[5][ISLAND_SIZE][ISLAND_SIZE];

    private int[] seeds = new int[5];
    private double[] energies = new double[5];
    private boolean[] mapUnlocked = { true, true, false, false, false };

    private boolean hasMagicBook = false;
    private boolean isReadingBook = false;

    private boolean isEndingActive = false;
    private boolean isEndingCompleted = false;
    private int endingStage = -1;
    private long endingStageChangedAt = 0;
    private BufferedImage[] endingBgImages = new BufferedImage[5];
    private int endingDialogueIndex = 0;

    private BufferedImage victoryEndingImg;
    private boolean isVictoryScreenActive = false;
    private long victoryScreenStartMs = 0;
    private static final String VICTORY_TITLE = "CỤ BẢO HỘ LUMOS  •  CHÚC MỪNG PHÁ ĐẢO LUMINA!";
    private static final String VICTORY_TEXT = "Tuyệt vời quá, Lữ Khách huyền thoại! Cả bốn hòn đảo Lửa – Băng – Sấm – Gió đã trọn vẹn thức giấc, cuốn Sách Thánh thất lạc đã trở về và Cây Thần Ánh Sáng nay bừng nở rực rỡ hơn bao giờ hết! Chúc mừng bạn đã hồi sinh Đảo Thần và chính thức PHÁ ĐẢO GAME LUMINA!";

    private BufferedImage[] mapUnlockImages = new BufferedImage[5];
    private boolean[] mapUnlockShown = { true, false, false, false, false };
    private int activeUnlockCutsceneId = -1;
    private long unlockCutsceneStartMs = 0;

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

    private final String[][] endingDialogues = {
        { "Sách Phép Cổ", "Trang sách cổ phát sáng rực rỡ! Phong ấn ngàn năm bao phủ Đền Trung Tâm đang bắt đầu rung chuyển..." },
        { "Sách Phép Cổ", "Dòng chảy năng lượng từ Đảo Lửa và Đảo Nước đang hội tụ về trung tâm khu vườn!" },
        { "Cụ Bảo Hộ Lumos", "Nhìn kìa! Sức mạnh của Đất và Gió cũng đã hòa vào luồng ánh sáng thiêng liêng!" },
        { "Lữ Khách Lumi", "Mặt đất đang chuyển mình... những vết nứt phong ấn trên ngôi đền dần tan biến!" },
        { "Cụ Bảo Hộ Lumos", "Cây Thần Ánh Sáng đang vươn mình thức giấc! Nguồn sinh khí bất tận đã trở lại với Lumina!" },
        { "Cụ Bảo Hộ Lumos", "Chúc mừng con, người bảo hộ vĩ đại! Thế giới Lumina đã hoàn toàn hồi sinh rực rỡ!" }
    };

    private int selectedIsland = -1;
    private int selectedRow = -1;
    private int selectedCol = -1;

    private Rectangle btnAvatar, btnGacha, btnReadBook;
    private static final int AVATAR_BOX_SIZE = 103;
    private static final int GACHA_BTN_SIZE = 130;
    private static final int TILE_POPUP_BTN_SIZE = 100;
    private static final int GACHA_MARGIN_RIGHT = 8;
    private static final int GACHA_MARGIN_BOTTOM = 8;
    private static final int AVATAR_OFFSET_X = 0;
    private BufferedImage avatarFrameImg;
    private BufferedImage gachaBtnImg;
    private int lastMouseX = -1;
    private int lastMouseY = -1;
    private Rectangle avatarFrameBounds = new Rectangle();
    private float gachaHoverAnim = 0f;

    private boolean isSettingsModalOpen = false;
    private Rectangle settingsModalBox;
    private Rectangle btnModalSave, btnModalLoad, btnModalSetting, btnModalMainMenu, btnModalClose;

    private BufferedImage iconPlantImg, iconUpgradeImg, iconDigImg;
    private Rectangle popupPlantBounds = new Rectangle();
    private Rectangle popupUpgradeBounds = new Rectangle();
    private Rectangle popupDigBounds = new Rectangle();
    private PlayHUD playHUD;

    private boolean avatarHovered = false;
    private float avatarHoverAnim = 0f;

    private static final float AVATAR_HOVER_SPEED = 0.25f;
    private static final double AVATAR_HOVER_SCALE = 0.10;
    private static final int AVATAR_HOVER_LIFT = 6;

    private PlayerStats playerStats = new PlayerStats();
    private long lastSecondMillis;
    private long lastFloatingTextMs = 0;
    private int popCursor = 0;

    private String activeAvatarId = "lumi";
    private BufferedImage[] avatarChibiImages = new BufferedImage[6];
    private java.util.List<String> unlockedAvatarIds = new java.util.ArrayList<>();

    private static final String[] AVATAR_IDS = {
            "lumi", "fire_spirit", "aqua_spirit", "terra_guard", "zephyr", "sage_ancient"
    };

    public PlayState(GameStateManager gsm) {
        super(gsm);
        init();
    }

    public void initDefaultNewGame() {
        this.activeAvatarId = "lumi";
        this.mapUnlocked = new boolean[]{ true, true, false, false, false };
        this.seeds = new int[]{ 0, 5, 0, 0, 0 };
        this.energies = new double[]{ 0, 0, 0, 0, 0 };
        this.hasMagicBook = false;
        this.isEndingCompleted = false;
        this.isVictoryScreenActive = false;
        this.mapUnlockShown = new boolean[]{ true, false, false, false, false };
        this.activeUnlockCutsceneId = -1;
    }

    @Override
    public void init() {
        int pad = 15;
        int frameTotalSize = AVATAR_BOX_SIZE + pad * 2;
        int frameMarginLeft = 8;
        int frameMarginBottom = 8;
        gachaBtnImg = ImageHelper.getOrLoadImage("res/gachasystem/button.png");
        avatarFrameBounds = new Rectangle(
                frameMarginLeft,
                GamePanel.HEIGHT - frameTotalSize - frameMarginBottom,
                frameTotalSize,
                frameTotalSize
        );
        btnAvatar = new Rectangle(
                avatarFrameBounds.x + pad + AVATAR_OFFSET_X,
                avatarFrameBounds.y + pad,
                AVATAR_BOX_SIZE,
                AVATAR_BOX_SIZE
        );
        btnGacha = new Rectangle(
                GamePanel.WIDTH - GACHA_BTN_SIZE - GACHA_MARGIN_RIGHT,
                GamePanel.HEIGHT - GACHA_BTN_SIZE - GACHA_MARGIN_BOTTOM,
                GACHA_BTN_SIZE,
                GACHA_BTN_SIZE
        );
        avatarFrameImg = ImageHelper.getOrLoadImage("res/ui/avatarFrame.png");

        int mw = 320, mh = 440;
        int mx = (GamePanel.WIDTH - mw) / 2;
        int my = (GamePanel.HEIGHT - mh) / 2;
        settingsModalBox = new Rectangle(mx, my, mw, mh);

        int bW = 230, bH = 46, bX = mx + (mw - bW) / 2;
        btnModalSave     = new Rectangle(bX, my + 70, bW, bH);
        btnModalLoad     = new Rectangle(bX, my + 128, bW, bH);
        btnModalSetting  = new Rectangle(bX, my + 186, bW, bH);
        btnModalMainMenu = new Rectangle(bX, my + 244, bW, bH);
        btnModalClose    = new Rectangle(mx + mw - 42, my + 12, 30, 30);
        btnReadBook      = new Rectangle(GamePanel.WIDTH - 240, GamePanel.HEIGHT - 90, 110, 70);

        playHUD = new PlayHUD();
        avatarDialogueBubble = new AvatarDialogueBubble();
        featuresUI = new LuminaFeaturesUI();

        seeds = new int[]{ 0, 5, 0, 0, 0 };
        energies = new double[]{ 0, 0, 0, 0, 0 };
        mapUnlocked = new boolean[]{ true, true, false, false, false };

        if (!unlockedAvatarIds.contains("lumi")) {
            unlockedAvatarIds.add("lumi");
        }

        bgImage = ImageHelper.loadImage("res/general/background.png");
        for (int i = 0; i < 5; i++) {
            endingBgImages[i] = ImageHelper.getOrLoadImage("res/ending/end" + (i + 1) + ".png");
        }
        for (int i = 1; i <= 4; i++) {
            mapUnlockImages[i] = ImageHelper.getOrLoadImage("res/story/unlock_map" + i + ".jpg");
            barrenIslandImgs[i] = ImageHelper.getOrLoadImage("res/map" + i + "/map" + i + "_island_barren.png");
            if (barrenIslandImgs[i] == null) {
                barrenIslandImgs[i] = ImageHelper.getOrLoadImage("res/map" + i + "/map" + i + "_island_barren.jpg");
            }
        }
        victoryEndingImg = ImageHelper.getOrLoadImage("res/story/ending_victory.jpg");
        iconPlantImg = ImageHelper.getOrLoadImage("res/ui/btnPlant.png");
        iconUpgradeImg = ImageHelper.getOrLoadImage("res/ui/btnUpgrade.png");
        iconDigImg = ImageHelper.getOrLoadImage("res/ui/btnDig.png");

        fireArea = new FireArea();
        waterArea = new WaterArea();
        thunderArea = new ThunderArea();
        windArea = new WindArea();
        templeArea = new TempleArea();

        islandAreas[0] = templeArea;
        islandAreas[1] = fireArea;
        islandAreas[2] = waterArea;
        islandAreas[3] = thunderArea;
        islandAreas[4] = windArea;

        gsm.getGamePanel().zoom = 0.07;
        gsm.getGamePanel().centerCameraOnMap();
        gsm.getGamePanel().clampCamera();

        resetStatsTimer();
        loadChibiAvatarAssets();
        SoundManager.playGameBgm();
        SoundManager.setAmbientDesired(true);
    }

    public int getIslandPlantCount(int islandId) {
        if (islandId < 1 || islandId > 4) return 0;
        int count = 0;
        for (int r = 0; r < ISLAND_SIZE; r++) {
            for (int c = 0; c < ISLAND_SIZE; c++) {
                if (plants[islandId][r][c] != null) count++;
            }
        }
        return count;
    }

    public int getTotalPlantsAllIslands() {
        int total = 0;
        for (int i = 1; i <= 4; i++) total += getIslandPlantCount(i);
        return total;
    }

    public void addEnergy(int elementId, double amount) {
        if (elementId >= 1 && elementId <= 4) energies[elementId] += amount;
    }

    public void addSeeds(int elementId, int amount) {
        if (elementId >= 1 && elementId <= 4) seeds[elementId] += amount;
    }

    public void smoothFocusIsland(int islandId) {
        if (islandId >= 1 && !mapUnlocked[islandId]) return;
        selectedIsland = -1;
        int cx = ImageHelper.getIslandCenterX(islandId);
        int cy = ImageHelper.getIslandCenterY(islandId);
        if (islandId == 0) {
            cy -= 700;
        }
        if (islandId != 0) {
            cy -= 450;
        }
        double fitZoom = (islandId == 0) ? 0.22 : 0.19;
        gsm.getGamePanel().smoothPanAndZoomTo(cx, cy, fitZoom);
    }

    public void resetStatsTimer() {
        this.lastSecondMillis = System.currentTimeMillis();
    }

    public void recordPlayerActivity() {
        if (avatarDialogueBubble != null) {
            avatarDialogueBubble.recordActivity(System.currentTimeMillis());
        }
    }

    public void resetDialogueIdleTimer() {
        if (avatarDialogueBubble != null) {
            avatarDialogueBubble.resetIdleTimer(System.currentTimeMillis());
        }
    }

    @Override
    public void update() {
        long now = System.currentTimeMillis();
        if (now - lastSecondMillis >= 1000) {
            long passedSeconds = (now - lastSecondMillis) / 1000;
            playerStats.addPlayTimeSeconds(passedSeconds);
            lastSecondMillis += passedSeconds * 1000;
        }

        boolean showPlantPop = (now - lastFloatingTextMs >= 650L);
        if (showPlantPop) {
            lastFloatingTextMs = now;
            popCursor++;
        }
        double feverMult = (featuresUI != null) ? featuresUI.getFeverMultiplier() : 1.0;

        for (int i = 1; i <= 4; i++) {
            if (!mapUnlocked[i]) continue;
            int count = getIslandPlantCount(i);
            double islandHarmonyBonus = (count >= 15) ? 1.15 : (count >= 10 ? 1.07 : 1.0);
            double avatarBonus = LuminaFeaturesUI.getAvatarEnergyMultiplier(getActiveAvatarId(), i);

            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    Plant p = plants[i][r][c];
                    if (p != null) {
                        double perSec = p.getBaseEnergyPerSecond() * islandHarmonyBonus * avatarBonus * feverMult;
                        double gainPerTick = perSec / 60.0;
                        int elemId = p.getElementId();
                        energies[elemId] += gainPerTick;
                        playerStats.addEnergyCollected(elemId, gainPerTick);

                        if (showPlantPop && ((r * ISLAND_SIZE + c + popCursor) % 2 == 0 || p.getLevel() >= 2)) {
                            p.spawnEnergyPopup(perSec * 0.65);
                        }
                    }
                }
            }
        }

        if (featuresUI != null) {
            featuresUI.update(now, this);
        }

        if (!isReadingBook && avatarDialogueBubble != null) {
            avatarDialogueBubble.update(now, getActiveAvatarId());
        }

        if (activeUnlockCutsceneId == -1 && !isEndingActive) {
            for (int isl = 1; isl <= 4; isl++) {
                if (mapUnlocked[isl] && !mapUnlockShown[isl]) {
                    mapUnlockShown[isl] = true;
                    activeUnlockCutsceneId = isl;
                    unlockCutsceneStartMs = now;
                    selectedIsland = -1;
                    focusCameraOnIsland(isl);
                    break;
                }
            }
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        AffineTransform originalTransform = g2.getTransform();
        g2.scale(gsm.getGamePanel().zoom, gsm.getGamePanel().zoom);
        g2.translate(gsm.getGamePanel().cameraX, gsm.getGamePanel().cameraY);

        drawWorldBackground(g2);
        if (featuresUI != null) {
            featuresUI.drawCosmicBackdrop(g2);
        }
        drawFiveFloatingIslands(g2);
        if (featuresUI != null) {
            featuresUI.drawWorldInteractiveEntities(g2);
        }

        g2.setTransform(originalTransform);

        if (isVictoryScreenActive) {
            drawVictoryEndingOverlay(g2);
        } else if (activeUnlockCutsceneId >= 1 && activeUnlockCutsceneId <= 4) {
            drawMapUnlockOverlay(g2, activeUnlockCutsceneId);
        } else if (isEndingActive) {
            drawEndingStoryOverlay(g2);
        } else {
            if (!isSettingsModalOpen) {
                drawTileActionPopup(g2);
            }
            drawStaticUI(g2);
            if (featuresUI != null && !isSettingsModalOpen) {
                featuresUI.drawStaticOverlays(g2, this, lastMouseX, lastMouseY);
            }
            if (avatarDialogueBubble != null && !isSettingsModalOpen) {
                avatarDialogueBubble.draw(g2, btnAvatar, GamePanel.WIDTH, GamePanel.HEIGHT);
            }
            if (isSettingsModalOpen) {
                drawSettingsModal(g2);
            }
        }
    }

    private void drawSettingsModal(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 175));
        g2.fillRect(0, 0, GamePanel.WIDTH, GamePanel.HEIGHT);

        BufferedImage sBg = ImageHelper.getOrLoadImage("res/ui/settings_bg.png");
        if (sBg == null) sBg = ImageHelper.getOrLoadImage("res/ui/settings_bg.jpg");
        if (sBg != null) {
            g2.drawImage(sBg, settingsModalBox.x, settingsModalBox.y, settingsModalBox.width, settingsModalBox.height, null);
        } else {
            g2.setColor(new Color(14, 34, 28, 242));
            g2.fillRoundRect(settingsModalBox.x, settingsModalBox.y, settingsModalBox.width, settingsModalBox.height, 22, 22);
            g2.setColor(new Color(255, 215, 110));
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawRoundRect(settingsModalBox.x, settingsModalBox.y, settingsModalBox.width, settingsModalBox.height, 22, 22);
            g2.setStroke(new java.awt.BasicStroke(1f));
        }

        BufferedImage closeImg = ImageHelper.getOrLoadImage("res/ui/btn_close.png");
        if (closeImg == null) closeImg = ImageHelper.getOrLoadImage("res/ui/btn_close.jpg");
        if (closeImg != null) {
            g2.drawImage(closeImg, btnModalClose.x, btnModalClose.y, btnModalClose.width, btnModalClose.height, null);
        } else {
            g2.setColor(new Color(175, 50, 50));
            g2.fillRoundRect(btnModalClose.x, btnModalClose.y, btnModalClose.width, btnModalClose.height, 10, 10);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 14));
            g2.drawString("X", btnModalClose.x + 10, btnModalClose.y + 20);
        }

        drawModalMenuButton(g2, btnModalSave, "res/ui/btn_save", "Save Game");
        drawModalMenuButton(g2, btnModalLoad, "res/ui/btn_load", "Load Game");

        boolean isSoundOn = SoundManager.isEnabled();
        drawModalMenuButton(
                g2,
                btnModalSetting,
                isSoundOn ? "res/ui/btn_sound_on" : "res/ui/btn_sound_off",
                isSoundOn ? "Sound: On" : "Sound: Off"
        );

        drawModalMenuButton(g2, btnModalMainMenu, "res/ui/btn_mainmenu", "Main Menu");
    }

    public void reopenSettingsModal() {
        this.isSettingsModalOpen = true;
    }

    private void drawModalMenuButton(Graphics2D g2, Rectangle r, String baseImgPath, String text) {
        boolean hovered = r.contains(lastMouseX, lastMouseY);
        int exp = hovered ? 8 : 0;
        int x = r.x - exp;
        int y = r.y - exp / 2;
        int w = r.width + exp * 2;
        int h = r.height + exp;

        BufferedImage btnImg = ImageHelper.getOrLoadImage(baseImgPath + ".png");
        if (btnImg == null) btnImg = ImageHelper.getOrLoadImage(baseImgPath + ".jpg");
        if (btnImg != null) {
            g2.drawImage(btnImg, x, y, w, h, null);
            return;
        }

        if (hovered) {
            g2.setColor(new Color(255, 248, 220));
            g2.fillRoundRect(x, y, w, h, 20, 20);
            g2.setColor(new Color(255, 170, 0));
            g2.drawRoundRect(x, y, w, h, 20, 20);
            g2.drawRoundRect(x - 1, y - 1, w + 2, h + 2, 22, 22);
            g2.setFont(new Font("Arial", Font.BOLD, 20));
            g2.setColor(new Color(60, 30, 0));
        } else {
            g2.setColor(new Color(20, 45, 35, 210));
            g2.fillRoundRect(x, y, w, h, 16, 16);
            g2.setColor(new Color(90, 160, 130));
            g2.drawRoundRect(x, y, w, h, 16, 16);
            g2.setFont(new Font("Arial", Font.BOLD, 18));
            g2.setColor(new Color(230, 245, 235));
        }

        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + ((h - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(text, tx, ty);
    }

    private static boolean isKnownAvatarId(String id) {
        if (id == null) return false;
        for (String knownId : AVATAR_IDS) {
            if (knownId.equals(id)) return true;
        }
        return false;
    }

    private void normalizeAvatarData() {
        if (unlockedAvatarIds == null)
            unlockedAvatarIds = new java.util.ArrayList<>();
        unlockedAvatarIds.removeIf(id -> !isKnownAvatarId(id));
        if (!unlockedAvatarIds.contains("lumi"))
            unlockedAvatarIds.add("lumi");
        if (!isKnownAvatarId(activeAvatarId) || !unlockedAvatarIds.contains(activeAvatarId)) {
            activeAvatarId = "lumi";
        }
    }

    private void loadChibiAvatarAssets() {
        for (int i = 0; i < AVATAR_IDS.length; i++) {
            String path = "res/avt/" + AVATAR_IDS[i] + "_chibi.png";
            try {
                BufferedImage img = ImageIO.read(new File(path));
                avatarChibiImages[i] = img;
            } catch (IOException | SecurityException e) {
                avatarChibiImages[i] = null;
            }
        }
    }

    private int getActiveAvatarIndex() {
        normalizeAvatarData();
        for (int i = 0; i < AVATAR_IDS.length; i++) {
            if (AVATAR_IDS[i].equals(activeAvatarId)) return i;
        }
        return 0;
    }

    public String getActiveAvatarId() {
        normalizeAvatarData();
        return activeAvatarId;
    }

    public boolean isAvatarUnlocked(String id) {
        normalizeAvatarData();
        return isKnownAvatarId(id) && unlockedAvatarIds.contains(id);
    }

    public boolean unlockAvatar(String id) {
        if (!isKnownAvatarId(id)) return false;
        normalizeAvatarData();
        if (!unlockedAvatarIds.contains(id)) unlockedAvatarIds.add(id);
        return true;
    }

    public boolean equipAvatar(String id) {
        normalizeAvatarData();
        if (!isKnownAvatarId(id) || !unlockedAvatarIds.contains(id)) return false;
        activeAvatarId = id;
        return true;
    }

    private void drawBarrenIslandIfNeeded(Graphics2D g2, int islandId, int plantCount) {
        if (plantCount >= 5 || barrenIslandImgs[islandId] == null) return;
        int cx = ImageHelper.getIslandCenterX(islandId);
        int cy = ImageHelper.getIslandCenterY(islandId);
        int w = (islandId == 2) ? WaterArea.MAP2_WIDTH : (ISLAND_SIZE * TILE_W);
        int h = (islandId == 2) ? WaterArea.MAP2_HEIGHT : (int) (ISLAND_SIZE * TILE_H * (islandId == 1 ? 1.7 : 1.0));
        int offsetY = (islandId == 1) ? 120 : 0;
        g2.drawImage(barrenIslandImgs[islandId], cx - w / 2, cy - h / 2 + offsetY, w, h, null);
    }

    private void drawFiveFloatingIslands(Graphics2D g2) {
        int fireCount = getIslandPlantCount(1);
        int waterCount = getIslandPlantCount(2);
        int thunderCount = getIslandPlantCount(3);
        int windCount = getIslandPlantCount(4);

        if (isEndingActive) {
            templeArea.drawSteppedTemple(g2, endingStage, endingStageChangedAt);
        } else if (isEndingCompleted) {
            templeArea.drawSteppedTemple(g2, 4, endingStageChangedAt);
        } else {
            templeArea.drawTiles(g2);
        }
        String templeText = (isEndingActive || isEndingCompleted) ? "ĐỀN THỜ TRUNG TÂM [ĐÃ HỒI SINH]" : "ĐỀN THỜ TRUNG TÂM [NIÊM PHONG]";
        drawIslandLabel(g2, templeText, TEMPLE_CENTER_X, TEMPLE_CENTER_Y + 520, new Color(255, 215, 0));

        if (fireCount < 5 && barrenIslandImgs[1] != null) drawBarrenIslandIfNeeded(g2, 1, fireCount);
        else fireArea.drawTiles(g2);

        if (waterCount < 5 && barrenIslandImgs[2] != null) drawBarrenIslandIfNeeded(g2, 2, waterCount);
        else waterArea.drawTiles(g2);

        if (thunderCount < 5 && barrenIslandImgs[3] != null) drawBarrenIslandIfNeeded(g2, 3, thunderCount);
        else thunderArea.drawTiles(g2);

        int windCx = ImageHelper.getIslandCenterX(4);
        int windCy = ImageHelper.getIslandCenterY(4);
        AffineTransform oldTransform = g2.getTransform();
        g2.translate(windCx, windCy);
        g2.scale(WIND_ISLAND_SCALE, WIND_ISLAND_SCALE);
        g2.translate(-windCx, -windCy);

        if (windCount < 5 && barrenIslandImgs[4] != null) drawBarrenIslandIfNeeded(g2, 4, windCount);
        else windArea.drawTiles(g2);
        g2.setTransform(oldTransform);

        if (DEBUG_SHOW_GRID) {
            drawDebugAllGrids(g2);
        }

        if (selectedIsland >= 0 && selectedRow >= 0 && selectedCol >= 0) {
            if (isTilePlantable(selectedIsland, selectedRow, selectedCol)) {
                int isoX = ImageHelper.getIslandIsoX(selectedIsland, selectedRow, selectedCol);
                int isoY = ImageHelper.getIslandIsoY(selectedIsland, selectedRow, selectedCol);
                Polygon poly = getDiamondPolygon(isoX, isoY, TILE_W, TILE_H);

                g2.setColor(new Color(255, 255, 255, 120));
                g2.fillPolygon(poly);
                g2.setColor(Color.YELLOW);
                g2.drawPolygon(poly);
            }
        }

        drawIslandObjectsWithStage(g2, 1, fireCount);
        drawIslandObjectsWithStage(g2, 2, waterCount);
        drawIslandObjectsWithStage(g2, 3, thunderCount);
        drawIslandObjectsWithStage(g2, 4, windCount);

        if (templeArea != null) {
            templeArea.drawObjects(g2);
        }

        if (featuresUI != null) {
            featuresUI.drawIslandProgressionAura(g2, 1, fireCount);
            if (mapUnlocked[2]) featuresUI.drawIslandProgressionAura(g2, 2, waterCount);
            if (mapUnlocked[3]) featuresUI.drawIslandProgressionAura(g2, 3, thunderCount);
            if (mapUnlocked[4]) featuresUI.drawIslandProgressionAura(g2, 4, windCount);
        }

        for (int i = 1; i <= 4; i++) {
            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    if (plants[i][r][c] != null)
                        plants[i][r][c].draw(g2);
                }
            }
        }

        if (thunderCount >= 10) {
            java.awt.Composite oldC = g2.getComposite();
            if (thunderCount < 15) g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
            thunderArea.drawOverlay(g2);
            g2.setComposite(oldC);
        }
        if (windCount >= 10) {
            java.awt.Composite oldC = g2.getComposite();
            if (windCount < 15) g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
            windArea.drawOverlay(g2);
            g2.setComposite(oldC);
        }

        for (int isl = 2; isl <= 4; isl++) {
            drawLockedIslandFog(g2, isl);
        }
    }

    private void drawIslandObjectsWithStage(Graphics2D g2, int islandId, int plantCount) {
        if (plantCount < 10) return;
        java.awt.Composite oldC = g2.getComposite();
        if (plantCount < 15) {
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.5f));
        }
        switch (islandId) {
            case 1 -> fireArea.drawObjects(g2);
            case 2 -> waterArea.drawObjects(g2);
            case 3 -> thunderArea.drawObjects(g2);
            case 4 -> windArea.drawObjects(g2);
        }
        g2.setComposite(oldC);
    }

    private void drawLockedIslandFog(Graphics2D g2, int islandId) {
        if (islandId < 2 || islandId > 4 || mapUnlocked[islandId]) return;

        int centerX = ImageHelper.getIslandCenterX(islandId);
        int centerY = ImageHelper.getIslandCenterY(islandId);
        double sec = System.currentTimeMillis() / 1000.0;

        Color auraColor = switch (islandId) {
            case 2 -> new Color(85, 185, 255);
            case 3 -> new Color(185, 115, 255);
            default -> new Color(85, 240, 190);
        };
        Color deepMistColor = switch (islandId) {
            case 2 -> new Color(14, 24, 44);
            case 3 -> new Color(24, 15, 42);
            default -> new Color(12, 30, 32);
        };

        java.awt.Composite oldComp = g2.getComposite();
        java.awt.Stroke oldStroke = g2.getStroke();
        java.awt.Paint oldPaint = g2.getPaint();

        int coreRx = 2050;
        int coreRy = 1150;
        java.awt.geom.AffineTransform oldTx = g2.getTransform();
        g2.translate(centerX, centerY);
        g2.scale(1.0, (double) coreRy / coreRx);

        java.awt.RadialGradientPaint coreMist = new java.awt.RadialGradientPaint(
                new java.awt.geom.Point2D.Float(0, 0),
                coreRx,
                new float[]{ 0.0f, 0.56f, 0.78f, 1.0f },
                new Color[]{
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 255),
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 248),
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 150),
                    new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 0)
                }
        );
        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 1.0f));
        g2.setPaint(coreMist);
        g2.fillOval(-coreRx, -coreRx, coreRx * 2, coreRx * 2);
        g2.setTransform(oldTx);

        int cloudCount = 42;
        for (int i = 0; i < cloudCount; i++) {
            double ringRatio = (i < 14) ? 0.32 : ((i < 28) ? 0.68 : 0.96);
            double baseAng = (i * 2.39996) + sec * (i % 2 == 0 ? 0.05 : -0.04);
            double driftX = Math.sin(sec * 0.42 + i * 1.1) * 95.0;
            double driftY = Math.cos(sec * 0.35 + i * 0.9) * 55.0;

            double distX = ringRatio * 1360.0;
            double distY = ringRatio * 740.0;
            int cx = (int) (centerX + Math.cos(baseAng) * distX + driftX);
            int cy = (int) (centerY + Math.sin(baseAng) * distY + driftY);

            int cRx = (i < 14) ? 740 : (540 + (i % 5) * 70);
            int cRy = (int) (cRx * 0.62);

            boolean brightWisp = (i % 3 == 0);
            Color cCore = brightWisp
                    ? new Color(
                        Math.min(255, deepMistColor.getRed() + auraColor.getRed() / 3),
                        Math.min(255, deepMistColor.getGreen() + auraColor.getGreen() / 3),
                        Math.min(255, deepMistColor.getBlue() + auraColor.getBlue() / 3),
                        190
                    )
                    : new Color(deepMistColor.getRed(), deepMistColor.getGreen(), deepMistColor.getBlue(), 235);

            java.awt.geom.AffineTransform cloudTx = g2.getTransform();
            g2.translate(cx, cy);
            g2.scale(1.0, (double) cRy / cRx);
            java.awt.RadialGradientPaint cloudPaint = new java.awt.RadialGradientPaint(
                    new java.awt.geom.Point2D.Float(0, 0),
                    cRx,
                    new float[]{ 0.0f, 0.50f, 1.0f },
                    new Color[]{
                        cCore,
                        new Color(cCore.getRed(), cCore.getGreen(), cCore.getBlue(), cCore.getAlpha() / 2),
                        new Color(cCore.getRed(), cCore.getGreen(), cCore.getBlue(), 0)
                    }
            );
            g2.setPaint(cloudPaint);
            g2.fillOval(-cRx, -cRx, cRx * 2, cRx * 2);
            g2.setTransform(cloudTx);
        }

        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.72f));
        g2.setColor(auraColor);
        g2.setStroke(new java.awt.BasicStroke(8f));
        g2.drawOval(centerX - 1160, centerY - 580, 2320, 1160);

        float dashOuter = (float) ((sec * 50.0) % 140.0);
        g2.setStroke(new java.awt.BasicStroke(12f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND,
                1f, new float[]{ 70f, 70f }, dashOuter));
        g2.drawOval(centerX - 1040, centerY - 520, 2080, 1040);

        float dashInner = (float) (120.0 - ((sec * 40.0) % 120.0));
        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.52f));
        g2.setStroke(new java.awt.BasicStroke(7f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND,
                1f, new float[]{ 40f, 80f }, dashInner));
        g2.drawOval(centerX - 840, centerY - 420, 1680, 840);

        for (int i = 0; i < 12; i++) {
            double ang = (i * Math.PI * 2.0 / 12.0) + sec * 0.18;
            int rx = (int) (centerX + Math.cos(ang) * 1160);
            int ry = (int) (centerY + Math.sin(ang) * 580);
            float pulse = (float) (0.45 + 0.45 * Math.sin(sec * 2.5 + i));
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, pulse));
            g2.setColor(auraColor);
            g2.fillOval(rx - 22, ry - 22, 44, 44);
            g2.setColor(Color.WHITE);
            g2.fillOval(rx - 9, ry - 9, 18, 18);
        }

        int badgeW = 920, badgeH = 224;
        int bx = centerX - badgeW / 2;
        int by = centerY - badgeH / 2;

        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.92f));
        g2.setColor(new Color(12, 16, 28));
        g2.fillRoundRect(bx, by, badgeW, badgeH, 54, 54);

        g2.setStroke(new java.awt.BasicStroke(12f));
        g2.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 75));
        g2.drawRoundRect(bx - 4, by - 4, badgeW + 8, badgeH + 8, 58, 58);

        g2.setStroke(new java.awt.BasicStroke(6f));
        g2.setColor(auraColor);
        g2.drawRoundRect(bx, by, badgeW, badgeH, 54, 54);

        drawUnlockStar(g2, bx + 78, by + 76, 24, 9, auraColor);
        drawUnlockStar(g2, bx + badgeW - 78, by + 76, 24, 9, auraColor);

        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 1.0f));
        g2.setFont(new Font("Arial", Font.BOLD, 56));
        g2.setColor(Color.WHITE);
        String lockTitle = "KHU VỰC PHONG ẤN";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(lockTitle, centerX - fm.stringWidth(lockTitle) / 2, by + 94);

        g2.setFont(new Font("Arial", Font.PLAIN, 44));
        g2.setColor(new Color(255, 228, 130));
        String reqText = "Mở khóa tại Gacha Banner " + (islandId - 1);
        fm = g2.getFontMetrics();
        g2.drawString(reqText, centerX - fm.stringWidth(reqText) / 2, by + 172);

        g2.setPaint(oldPaint);
        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }

    private boolean isTilePlantable(int islandId, int r, int c) {
        if (islandId < 1 || islandId > 4) return false;
        if (!mapUnlocked[islandId]) return false;

        MapArea area = islandAreas[islandId];
        return area != null && area.isPlantable(r, c);
    }

    private Polygon getDiamondPolygon(int centerX, int centerY, int w, int h) {
        return new Polygon(
                new int[] { centerX, centerX + w / 2, centerX, centerX - w / 2 },
                new int[] { centerY - h / 2, centerY, centerY + h / 2, centerY }, 4);
    }

    private void drawDebugAllGrids(Graphics2D g2) {
        java.awt.Stroke oldStroke = g2.getStroke();
        Font oldFont = g2.getFont();

        g2.setStroke(new java.awt.BasicStroke(2f));
        g2.setFont(new Font("Arial", Font.BOLD, 22));

        for (int isl = 1; isl <= 4; isl++) {
            MapArea area = islandAreas[isl];
            if (area == null) continue;

            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    int isoX = ImageHelper.getIslandIsoX(isl, r, c);
                    int isoY = ImageHelper.getIslandIsoY(isl, r, c);
                    Polygon poly = getDiamondPolygon(isoX, isoY, TILE_W, TILE_H);

                    boolean canPlant = area.isPlantable(r, c);

                    if (canPlant) {
                        g2.setColor(new Color(0, 255, 100, 45));
                        g2.fillPolygon(poly);
                        g2.setColor(new Color(0, 255, 100, 200));
                        g2.drawPolygon(poly);
                    } else {
                        g2.setColor(new Color(255, 50, 50, 55));
                        g2.fillPolygon(poly);
                        g2.setColor(new Color(255, 80, 80, 180));
                        g2.drawPolygon(poly);
                        g2.drawLine(isoX - TILE_W / 4, isoY, isoX + TILE_W / 4, isoY);
                    }

                    String coord = r + "," + c;
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = isoX - fm.stringWidth(coord) / 2;
                    int ty = isoY + fm.getAscent() / 2 - 2;

                    g2.setColor(Color.BLACK);
                    g2.drawString(coord, tx + 2, ty + 2);
                    g2.setColor(canPlant ? Color.WHITE : new Color(255, 160, 160));
                    g2.drawString(coord, tx, ty);
                }
            }
        }

        g2.setStroke(oldStroke);
        g2.setFont(oldFont);
    }

    private void drawIslandLabel(Graphics2D g2, String text, int x, int y, Color c) {
        g2.setFont(new Font("Arial", Font.BOLD, 28));
        g2.setColor(Color.BLACK);
        g2.drawString(text, x - 180 + 2, y + 2);
        g2.setColor(c);
        g2.drawString(text, x - 180, y);
    }

    private void drawTileActionPopup(Graphics2D g2) {
        popupPlantBounds.setBounds(0, 0, 0, 0);
        popupUpgradeBounds.setBounds(0, 0, 0, 0);
        popupDigBounds.setBounds(0, 0, 0, 0);

        if (selectedIsland < 1 || selectedIsland > 4 || selectedRow < 0 || selectedCol < 0) return;
        if (!isTilePlantable(selectedIsland, selectedRow, selectedCol)) return;

        int isoX = ImageHelper.getIslandIsoX(selectedIsland, selectedRow, selectedCol);
        int isoY = ImageHelper.getIslandIsoY(selectedIsland, selectedRow, selectedCol);

        double zoom = gsm.getGamePanel().zoom;
        int screenX = (int) Math.round((isoX + gsm.getGamePanel().cameraX) * zoom);
        int screenY = (int) Math.round((isoY + gsm.getGamePanel().cameraY) * zoom);

        double popupScale = Math.max(0.50, Math.min(1.0, zoom * 2.2));
        int btnSize = (int) Math.round(TILE_POPUP_BTN_SIZE * popupScale);
        int fontSizeMain = Math.max(8, (int) Math.round(12 * popupScale));
        int fontSizeSub = Math.max(7, (int) Math.round(10 * popupScale));

        Plant existingPlant = plants[selectedIsland][selectedRow][selectedCol];

        if (existingPlant == null) {
            int bx = screenX - btnSize / 2;
            int by = screenY - btnSize - (int) Math.round(8 * popupScale);
            popupPlantBounds.setBounds(bx, by, btnSize, btnSize);

            int drawSize = btnSize;
            int drawX = bx, drawY = by;
            if (popupPlantBounds.contains(lastMouseX, lastMouseY)) {
                drawX -= 4; drawY -= 4; drawSize += 8;
            }

            boolean hasSeed = seeds[selectedIsland] > 0;
            if (iconPlantImg != null) {
                g2.drawImage(iconPlantImg, drawX, drawY, drawSize, drawSize, null);
            } else {
                g2.setColor(hasSeed ? new Color(34, 150, 75, 235) : new Color(90, 90, 90, 220));
                g2.fillRoundRect(drawX, drawY, drawSize, drawSize, (int) (14 * popupScale), (int) (14 * popupScale));
                g2.setColor(hasSeed ? new Color(160, 255, 180) : Color.LIGHT_GRAY);
                g2.drawRoundRect(drawX, drawY, drawSize, drawSize, (int) (14 * popupScale), (int) (14 * popupScale));

                g2.setFont(new Font("Arial", Font.BOLD, fontSizeMain));
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                String txt = "TRỒNG";
                g2.drawString(txt, drawX + (drawSize - fm.stringWidth(txt)) / 2, drawY + (int) (drawSize * 0.46));

                g2.setFont(new Font("Arial", Font.PLAIN, fontSizeSub));
                String sub = "(" + seeds[selectedIsland] + ")";
                fm = g2.getFontMetrics();
                g2.drawString(sub, drawX + (drawSize - fm.stringWidth(sub)) / 2, drawY + (int) (drawSize * 0.78));
            }
        } else {
            boolean canUpgrade = existingPlant.getLevel() < 3;
            int cost = existingPlant.getUpgradeCost();
            boolean enoughEnergy = energies[existingPlant.getElementId()] >= cost;

            int gap = Math.max(6, (int) Math.round(10 * popupScale));
            int anchorY = screenY - (int) Math.round(65 * popupScale) - btnSize;
            anchorY = Math.max(58, anchorY);

            if (canUpgrade) {
                int totalW = btnSize * 2 + gap;
                int startX = screenX - totalW / 2;

                popupUpgradeBounds.setBounds(startX, anchorY, btnSize, btnSize);
                int upX = startX, upY = anchorY, upSize = btnSize;
                if (popupUpgradeBounds.contains(lastMouseX, lastMouseY)) {
                    upX -= 4; upY -= 4; upSize += 8;
                }

                if (iconUpgradeImg != null) {
                    g2.drawImage(iconUpgradeImg, upX, upY, upSize, upSize, null);
                } else {
                    g2.setColor(enoughEnergy ? new Color(35, 135, 65, 240) : new Color(80, 85, 95, 230));
                    g2.fillRoundRect(upX, upY, upSize, upSize, (int) (14 * popupScale), (int) (14 * popupScale));
                    g2.setColor(enoughEnergy ? Color.YELLOW : Color.GRAY);
                    g2.drawRoundRect(upX, upY, upSize, upSize, (int) (14 * popupScale), (int) (14 * popupScale));

                    g2.setFont(new Font("Arial", Font.BOLD, fontSizeMain));
                    g2.setColor(Color.WHITE);
                    FontMetrics fm = g2.getFontMetrics();
                    String upLabel = "UP";
                    g2.drawString(upLabel, upX + (upSize - fm.stringWidth(upLabel)) / 2, upY + (int) (upSize * 0.44));
                }
                g2.setFont(new Font("Arial", Font.BOLD, fontSizeSub));
                g2.setColor(Color.YELLOW);
                String upTxt = "Lv." + (existingPlant.getLevel() + 1) + " (" + cost + ")";
                FontMetrics fmUp = g2.getFontMetrics();
                g2.drawString(upTxt, upX + (upSize - fmUp.stringWidth(upTxt)) / 2, upY + upSize - (int) (6 * popupScale));

                int digX = startX + btnSize + gap;
                popupDigBounds.setBounds(digX, anchorY, btnSize, btnSize);
                drawDigButton(g2, digX, anchorY, btnSize, fontSizeMain, popupScale);
            } else {
                int digX = screenX - btnSize / 2;
                popupDigBounds.setBounds(digX, anchorY, btnSize, btnSize);
                drawDigButton(g2, digX, anchorY, btnSize, fontSizeMain, popupScale);
            }
        }
    }

    private void drawDigButton(Graphics2D g2, int x, int y, int size, int fontSize, double scale) {
        if (popupDigBounds.contains(lastMouseX, lastMouseY)) {
            x -= 4; y -= 4; size += 8;
        }
        if (iconDigImg != null) {
            g2.drawImage(iconDigImg, x, y, size, size, null);
        } else {
            g2.setColor(new Color(175, 45, 45, 240));
            g2.fillRoundRect(x, y, size, size, (int) (14 * scale), (int) (14 * scale));
            g2.setColor(new Color(255, 160, 160));
            g2.drawRoundRect(x, y, size, size, (int) (14 * scale), (int) (14 * scale));

            g2.setFont(new Font("Arial", Font.BOLD, fontSize));
            g2.setColor(Color.WHITE);
            String txt = "ĐÀO";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, x + (size - fm.stringWidth(txt)) / 2, y + (size + fm.getAscent()) / 2 - 2);
        }
    }

    private void drawStaticUI(Graphics2D g2) {
        float targetAvt = avatarHovered ? 1f : 0f;
        avatarHoverAnim += (targetAvt - avatarHoverAnim) * AVATAR_HOVER_SPEED;
        if (Math.abs(targetAvt - avatarHoverAnim) < 0.005f) avatarHoverAnim = targetAvt;

        float a = avatarHoverAnim;
        int lift = (int) (AVATAR_HOVER_LIFT * a);

        int fdw = (int) (avatarFrameBounds.width * AVATAR_HOVER_SCALE * a);
        int fdh = (int) (avatarFrameBounds.height * AVATAR_HOVER_SCALE * a);
        Rectangle frameDrawRect = new Rectangle(
                avatarFrameBounds.x - fdw / 2,
                avatarFrameBounds.y - fdh / 2 - lift,
                avatarFrameBounds.width + fdw,
                avatarFrameBounds.height + fdh
        );
        if (avatarFrameImg != null) {
            g2.drawImage(avatarFrameImg, frameDrawRect.x, frameDrawRect.y, frameDrawRect.width, frameDrawRect.height, null);
        } else {
            java.awt.Stroke oldS = g2.getStroke();
            g2.setStroke(new java.awt.BasicStroke(a > 0.1f ? 4f : 3f));
            g2.setColor(a > 0.1f ? new Color(255, 240, 130) : new Color(255, 215, 0, 210));
            g2.drawRoundRect(frameDrawRect.x, frameDrawRect.y, frameDrawRect.width, frameDrawRect.height, 14, 14);
            g2.setStroke(oldS);
        }

        int dw = (int) (btnAvatar.width * AVATAR_HOVER_SCALE * a);
        int dh = (int) (btnAvatar.height * AVATAR_HOVER_SCALE * a);
        Rectangle avatarDrawRect = new Rectangle(
                btnAvatar.x - dw / 2,
                btnAvatar.y - dh / 2 - lift,
                btnAvatar.width + dw,
                btnAvatar.height + dh
        );
        int activeIndex = getActiveAvatarIndex();
        BufferedImage chibiImg = avatarChibiImages[activeIndex];
        if (chibiImg != null) {
            g2.drawImage(chibiImg, avatarDrawRect.x, avatarDrawRect.y, avatarDrawRect.width, avatarDrawRect.height, null);
        } else {
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 30));
            String initial = activeAvatarId.isEmpty() ? "L" : activeAvatarId.substring(0, 1).toUpperCase();
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initial,
                    avatarDrawRect.x + (avatarDrawRect.width - fm.stringWidth(initial)) / 2,
                    avatarDrawRect.y + (avatarDrawRect.height + fm.getAscent()) / 2);
        }

        boolean gachaHovered = !isVictoryScreenActive && activeUnlockCutsceneId == -1 && !isEndingActive && !isSettingsModalOpen && btnGacha.contains(lastMouseX, lastMouseY);
        float targetGacha = gachaHovered ? 1f : 0f;
        gachaHoverAnim += (targetGacha - gachaHoverAnim) * AVATAR_HOVER_SPEED;
        if (Math.abs(targetGacha - gachaHoverAnim) < 0.005f) gachaHoverAnim = targetGacha;

        int gdw = (int) (btnGacha.width * AVATAR_HOVER_SCALE * gachaHoverAnim);
        int gdh = (int) (btnGacha.height * AVATAR_HOVER_SCALE * gachaHoverAnim);
        int gLift = (int) (AVATAR_HOVER_LIFT * gachaHoverAnim);

        Rectangle gachaDrawRect = new Rectangle(
                btnGacha.x - gdw / 2,
                btnGacha.y - gdh / 2 - gLift,
                btnGacha.width + gdw,
                btnGacha.height + gdh
        );

        if (gachaBtnImg != null && gachaBtnImg.getWidth() > 0 && gachaBtnImg.getHeight() > 0) {
            double scale = Math.min(
                    (double) gachaDrawRect.width / gachaBtnImg.getWidth(),
                    (double) gachaDrawRect.height / gachaBtnImg.getHeight()
            );
            int drawW = (int) Math.round(gachaBtnImg.getWidth() * scale);
            int drawH = (int) Math.round(gachaBtnImg.getHeight() * scale);
            int drawX = gachaDrawRect.x + (gachaDrawRect.width - drawW) / 2;
            int drawY = gachaDrawRect.y + (gachaDrawRect.height - drawH) / 2;

            g2.drawImage(gachaBtnImg, drawX, drawY, drawW, drawH, null);
        } else {
            g2.setColor(gachaHovered ? new Color(115, 75, 30, 245) : new Color(80, 50, 20, 230));
            g2.fillRoundRect(gachaDrawRect.x, gachaDrawRect.y, gachaDrawRect.width, gachaDrawRect.height, 15, 15);
            g2.setColor(gachaHovered ? Color.WHITE : new Color(255, 215, 0));
            g2.drawRoundRect(gachaDrawRect.x, gachaDrawRect.y, gachaDrawRect.width, gachaDrawRect.height, 15, 15);
            g2.setFont(new Font("Arial", Font.BOLD, 16));
            g2.setColor(Color.YELLOW);
            FontMetrics fm = g2.getFontMetrics();
            String txt = "GACHA";
            g2.drawString(txt, gachaDrawRect.x + (gachaDrawRect.width - fm.stringWidth(txt)) / 2,
                    gachaDrawRect.y + (gachaDrawRect.height + fm.getAscent()) / 2 - 2);
        }

        if (playHUD != null) {
            playHUD.draw(g2, energies, seeds, hasMagicBook);
        }
    }

    @Override
    public void mousePressed(int x, int y) {
        recordPlayerActivity();

        if (isVictoryScreenActive) {
            if (System.currentTimeMillis() - victoryScreenStartMs >= 300) {
                isVictoryScreenActive = false;
            }
            return;
        }

        if (activeUnlockCutsceneId != -1) {
            if (System.currentTimeMillis() - unlockCutsceneStartMs >= 250) {
                activeUnlockCutsceneId = -1;
            }
            return;
        }

        if (isEndingActive) {
            if (x >= 690 && x <= 780 && y >= 18 && y <= 54) {
                isEndingActive = false;
                isEndingCompleted = true;
                endingStage = 4;
                endingStageChangedAt = System.currentTimeMillis() - 2000;
                endingDialogueIndex = 0;
                return;
            }

            endingDialogueIndex++;
            endingStage++;
            endingStageChangedAt = System.currentTimeMillis();

            if (endingDialogueIndex >= endingDialogues.length) {
                isEndingActive = false;
                isEndingCompleted = true;
                endingStage = 4;
                endingDialogueIndex = 0;
                isVictoryScreenActive = true;
                victoryScreenStartMs = System.currentTimeMillis();
            }
            return;
        }

        if (isSettingsModalOpen) {
            if (btnModalClose.contains(x, y) || !settingsModalBox.contains(x, y)) {
                isSettingsModalOpen = false;
                SoundManager.playClick();
            } else if (btnModalSave.contains(x, y)) {
                isSettingsModalOpen = false;
                SoundManager.playClick();
                gsm.openSaveMenu(this);
            } else if (btnModalLoad.contains(x, y)) {
                isSettingsModalOpen = false;
                SoundManager.playClick();
                gsm.openLoadMenu(this);
            } else if (btnModalSetting.contains(x, y)) {
                SoundManager.toggle();
                SoundManager.playClick();
            } else if (btnModalMainMenu.contains(x, y)) {
                isSettingsModalOpen = false;
                SoundManager.setAmbientDesired(false);
                SoundManager.playClick();
                gsm.setState(GameStateManager.MENU);
            }
            return;
        }

        if (featuresUI != null && featuresUI.handleMousePressed(x, y, this)) {
            return;
        }

        if (selectedIsland >= 1 && selectedIsland <= 4 && selectedRow >= 0 && selectedCol >= 0) {
            Plant currentPlant = plants[selectedIsland][selectedRow][selectedCol];

            if (currentPlant == null && popupPlantBounds.contains(x, y)) {
                if (isTilePlantable(selectedIsland, selectedRow, selectedCol) && seeds[selectedIsland] > 0) {
                    plants[selectedIsland][selectedRow][selectedCol] = new Plant(selectedRow, selectedCol, selectedIsland);
                    seeds[selectedIsland]--;
                    playerStats.incrementPlantsPlanted();
                    SoundManager.playPlantSeed();

                    int newCount = getIslandPlantCount(selectedIsland);
                    if (featuresUI != null) {
                        featuresUI.addFeverCharge(1);
                        featuresUI.checkIslandMilestone(selectedIsland, newCount);
                    }
                }
                return;
            }

            if (currentPlant != null && popupUpgradeBounds.contains(x, y) && currentPlant.getLevel() < 3) {
                int cost = currentPlant.getUpgradeCost();
                if (energies[currentPlant.getElementId()] >= cost) {
                    energies[currentPlant.getElementId()] -= cost;
                    currentPlant.upgrade();
                    playerStats.incrementPlantsUpgraded();
                    SoundManager.playPlantUpgrade();
                    if (featuresUI != null) featuresUI.addFeverCharge(1);
                }
                return;
            }

            if (currentPlant != null && popupDigBounds.contains(x, y)) {
                plants[selectedIsland][selectedRow][selectedCol] = null;
                SoundManager.playPlantDig();
                return;
            }
        }

        if (avatarFrameBounds.contains(x, y)) {
            SoundManager.playClick();
            gsm.openAvatarMenu(this);
            return;
        }

        if (btnGacha.contains(x, y)) {
            SoundManager.playClick();
            gsm.openGachaMenu(this);
            return;
        }

        if (playHUD != null) {
            if (playHUD.isSettingClicked(x, y)) {
                isSettingsModalOpen = true;
                SoundManager.playClick();
                return;
            }
            if (playHUD.isMagicBookClicked(x, y)) {
                SoundManager.playBoom();
                triggerMagicBookEnding();
                return;
            }
        }

        double worldX = (x / gsm.getGamePanel().zoom) - gsm.getGamePanel().cameraX;
        double worldY = (y / gsm.getGamePanel().zoom) - gsm.getGamePanel().cameraY;

        if (featuresUI != null && featuresUI.handleWorldClick(worldX, worldY, this)) {
            return;
        }

        selectedIsland = -1;
        selectedRow = -1;
        selectedCol = -1;

        for (int isl = 0; isl <= 4; isl++) {
            if (isl >= 1 && !mapUnlocked[isl]) continue;

            int size = (isl == 0) ? TEMPLE_SIZE : ISLAND_SIZE;
            int islandCenterX = ImageHelper.getIslandCenterX(isl);
            int islandCenterY = ImageHelper.getIslandCenterY(isl);

            double dx = worldX - islandCenterX;
            double dy = worldY - islandCenterY;

            double clickColDec = (dy / TILE_H) + (dx / TILE_W) + ((size - 1) / 2.0);
            double clickRowDec = (dy / TILE_H) - (dx / TILE_W) + ((size - 1) / 2.0);

            int clickedCol = (int) Math.round(clickColDec);
            int clickedRow = (int) Math.round(clickRowDec);

            if (clickedRow >= 0 && clickedRow < size && clickedCol >= 0 && clickedCol < size) {
                selectedIsland = isl;
                selectedRow = clickedRow;
                selectedCol = clickedCol;
                break;
            }
        }
    }

    public SaveData exportSaveData() {
        SaveData d = new SaveData();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        d.saveTime = sdf.format(new Date());

        System.arraycopy(this.seeds, 0, d.seeds, 0, 5);
        System.arraycopy(this.energies, 0, d.energies, 0, 5);
        System.arraycopy(this.mapUnlocked, 0, d.mapUnlocked, 0, 5);
        d.hasMagicBook = this.hasMagicBook;

        for (int isl = 1; isl <= 4; isl++) {
            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    Plant p = plants[isl][r][c];
                    if (p != null) {
                        d.plantElement[isl][r][c] = p.getElementId();
                        d.plantLevel[isl][r][c] = p.getLevel();
                    } else {
                        d.plantElement[isl][r][c] = 0;
                        d.plantLevel[isl][r][c] = 0;
                    }
                }
            }
        }

        d.stats = this.playerStats;

        normalizeAvatarData();
        d.activeAvatarId = this.activeAvatarId;
        d.unlockedAvatarIds = new java.util.ArrayList<>(this.unlockedAvatarIds);

        return d;
    }

    private void triggerMagicBookEnding() {
        isEndingActive = true;
        endingDialogueIndex = 0;
        endingStage = -1;
        endingStageChangedAt = System.currentTimeMillis();
        selectedIsland = -1;

        gsm.getGamePanel().zoom = 0.062;
        gsm.getGamePanel().centerCameraOnMap();
        gsm.getGamePanel().clampCamera();
    }

    private void drawWorldBackground(Graphics2D g2) {
        if (!isEndingActive && isEndingCompleted) {
            drawBgLayer(g2, endingBgImages[4], 1.0f);
            return;
        }

        if (!isEndingActive || endingStage < 0) {
            drawBgLayer(g2, bgImage, 1.0f);
            return;
        }

        int curIdx = Math.min(endingStage, endingBgImages.length - 1);
        int prevIdx = curIdx - 1;

        long elapsed = System.currentTimeMillis() - endingStageChangedAt;
        double fadeDurationMs = 1500.0;
        float alpha = (float) Math.min(1.0, elapsed / fadeDurationMs);

        java.awt.Composite oldComp = g2.getComposite();

        if (alpha < 1.0f) {
            if (prevIdx < 0) {
                drawBgLayer(g2, bgImage, 1.0f);
            } else {
                drawBgLayer(g2, endingBgImages[prevIdx], 1.0f);
            }
        }

        drawBgLayer(g2, endingBgImages[curIdx], alpha);
        g2.setComposite(oldComp);
    }

    private void drawBgLayer(Graphics2D g2, BufferedImage img, float alpha) {
        if (img == null || alpha <= 0.01f) return;

        int bh = (int) MAP_TOTAL_HEIGHT;
        int by = (int) MAP_BOUND_TOP;
        double aspect = (double) img.getWidth() / img.getHeight();
        int bw = (int) Math.max(MAP_TOTAL_WIDTH, Math.round(bh * aspect));
        int bx = (int) Math.round(MAP_CENTER_X - bw / 2.0);

        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
        g2.drawImage(img, bx, by, bw, bh, null);
    }

    private void drawEndingStoryOverlay(Graphics2D g2) {
        int boxX = 40, boxY = 425, boxW = 720, boxH = 145;

        BufferedImage endBoxImg = ImageHelper.getOrLoadImage("res/ending/dialogue_box.png");
        if (endBoxImg == null) endBoxImg = ImageHelper.getOrLoadImage("res/ending/dialogue_box.jpg");
        if (endBoxImg == null) endBoxImg = ImageHelper.getOrLoadImage("res/story/dialogue_box.png");
        if (endBoxImg == null) endBoxImg = ImageHelper.getOrLoadImage("res/story/dialogue_box.jpg");

        if (endBoxImg != null) {
            g2.drawImage(endBoxImg, boxX, boxY, boxW, boxH, null);
        } else {
            g2.setColor(new Color(16, 20, 34, 215));
            g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);
            g2.setColor(new Color(255, 215, 0, 220));
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);
        }

        String speaker = endingDialogues[endingDialogueIndex][0];
        String content = endingDialogues[endingDialogueIndex][1];

        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.setColor(new Color(255, 225, 120));
        g2.drawString(speaker, boxX + 28, boxY + 34);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        String[] words = content.split(" ");
        StringBuilder line = new StringBuilder();
        int drawY = boxY + 62;
        int maxW = boxW - 56;

        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g2.drawString(line.toString(), boxX + 28, drawY);
                drawY += 24;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g2.drawString(line.toString(), boxX + 28, drawY);
        }

        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(200, 215, 240));
        String hint = (endingDialogueIndex < endingDialogues.length - 1)
                ? "Click chuột để tiếp tục (" + (endingDialogueIndex + 1) + "/" + endingDialogues.length + ") >>"
                : "Click chuột để hoàn tất & quay lại khu vườn >>";
        g2.drawString(hint, boxX + boxW - g2.getFontMetrics().stringWidth(hint) - 26, boxY + boxH - 16);
    }

    public void importSaveData(SaveData d) {
        if (d == null) return;

        if (d.seeds != null && d.seeds.length >= 5)
            System.arraycopy(d.seeds, 0, this.seeds, 0, 5);
        if (d.energies != null && d.energies.length >= 5)
            System.arraycopy(d.energies, 0, this.energies, 0, 5);
        if (d.mapUnlocked != null && d.mapUnlocked.length >= 5)
            System.arraycopy(d.mapUnlocked, 0, this.mapUnlocked, 0, 5);
        for (int i = 1; i <= 4; i++) {
            this.mapUnlockShown[i] = this.mapUnlocked[i];
        }
        this.activeUnlockCutsceneId = -1;
        this.hasMagicBook = d.hasMagicBook;

        this.activeAvatarId = d.activeAvatarId;
        this.unlockedAvatarIds = (d.unlockedAvatarIds == null)
                ? new java.util.ArrayList<>()
                : new java.util.ArrayList<>(d.unlockedAvatarIds);
        normalizeAvatarData();

        this.playerStats = (d.stats != null) ? d.stats : new PlayerStats();
        resetStatsTimer();

        if (d.plantElement != null && d.plantLevel != null) {
            for (int isl = 1; isl <= 4; isl++) {
                for (int r = 0; r < ISLAND_SIZE; r++) {
                    for (int c = 0; c < ISLAND_SIZE; c++) {
                        plants[isl][r][c] = null;

                        int elem = d.plantElement[isl][r][c];
                        int level = d.plantLevel[isl][r][c];

                        if (elem > 0) {
                            Plant p = new Plant(r, c, elem);
                            while (p.getLevel() < level && p.getLevel() < 3) {
                                p.upgrade();
                            }
                            plants[isl][r][c] = p;
                        }
                    }
                }
            }
        }
    }

    public int[] getSeedsArray() { return seeds; }
    public double[] getEnergiesArray() { return energies; }
    public boolean[] getMapUnlockedArray() { return mapUnlocked; }
    public void unlockMagicBook() { this.hasMagicBook = true; }
    public PlayerStats getPlayerStats() { return playerStats; }

    public double getEnergy(int elementId) {
        if (elementId < 1 || elementId > 4) return 0.0;
        return energies[elementId];
    }

    public int getSeeds(int elementId) {
        if (elementId < 1 || elementId > 4) return 0;
        return seeds[elementId];
    }

    public boolean isIslandUnlocked(int islandId) {
        return islandId >= 0 && islandId < mapUnlocked.length && mapUnlocked[islandId];
    }

    public boolean consumeEnergy(int elementId, double amount) {
        if (elementId >= 1 && elementId <= 4 && amount > 0 && !Double.isInfinite(amount)
                && energies[elementId] >= amount) {
            energies[elementId] -= amount;
            return true;
        }
        return false;
    }

    public boolean consumeSeeds(int elementId, int amount) {
        if (elementId >= 1 && elementId <= 4 && amount > 0 && seeds[elementId] >= amount) {
            seeds[elementId] -= amount;
            return true;
        }
        return false;
    }

    @Override
    public void mouseMoved(int x, int y) {
        this.lastMouseX = x;
        this.lastMouseY = y;

        if (playHUD != null) {
            playHUD.updateMousePos(x, y);
        }

        avatarHovered = !isVictoryScreenActive && activeUnlockCutsceneId == -1 && !isEndingActive && !isSettingsModalOpen && avatarFrameBounds.contains(x, y);
    }

    private void drawVictoryEndingOverlay(Graphics2D g2) {
        int w = GamePanel.WIDTH;
        int h = GamePanel.HEIGHT;

        java.awt.Composite oldComp = g2.getComposite();
        java.awt.Stroke oldStroke = g2.getStroke();
        java.awt.Paint oldPaint = g2.getPaint();

        long elapsed = System.currentTimeMillis() - victoryScreenStartMs;
        float fadeAlpha = (float) Math.min(1.0, elapsed / 500.0);

        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, fadeAlpha));

        Color primary = new Color(255, 222, 110);
        Color secondary = new Color(255, 160, 45);

        g2.setColor(new Color(12, 14, 28));
        g2.fillRect(0, 0, w, h);

        if (victoryEndingImg != null) {
            int drawW = w;
            int drawH = (int) Math.round(drawW * (double) victoryEndingImg.getHeight() / victoryEndingImg.getWidth());
            g2.drawImage(victoryEndingImg, 0, 0, drawW, drawH, null);

            g2.setPaint(new java.awt.GradientPaint(
                0, Math.max(0, drawH - 115), new Color(12, 14, 28, 0),
                0, drawH, new Color(12, 14, 28, 255)
            ));
            g2.fillRect(0, Math.max(0, drawH - 115), w, 125);
        }

        int m = 10;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 95));
        g2.setStroke(new java.awt.BasicStroke(5.5f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 225));
        g2.setStroke(new java.awt.BasicStroke(2.2f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 90));
        g2.setStroke(new java.awt.BasicStroke(1f));
        g2.drawRoundRect(m + 5, m + 5, w - (m + 5) * 2, h - (m + 5) * 2, 14, 14);

        drawUnlockStar(g2, 22, 22, 7.5, 2.6, primary);
        drawUnlockStar(g2, w - 22, 22, 7.5, 2.6, primary);
        drawUnlockStar(g2, 22, h - 22, 7.5, 2.6, primary);
        drawUnlockStar(g2, w - 22, h - 22, 7.5, 2.6, primary);

        int boxX = 30, boxY = 416, boxW = 740, boxH = 158;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 70));
        g2.setStroke(new java.awt.BasicStroke(4.5f));
        g2.drawRoundRect(boxX - 2, boxY - 2, boxW + 4, boxH + 4, 20, 20);

        g2.setPaint(new java.awt.GradientPaint(
            0, boxY, new Color(24, 26, 46, 238),
            0, boxY + boxH, new Color(10, 12, 24, 248)
        ));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 240));
        g2.setStroke(new java.awt.BasicStroke(2.4f));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 75));
        g2.setStroke(new java.awt.BasicStroke(1f));
        g2.drawRoundRect(boxX + 5, boxY + 5, boxW - 10, boxH - 10, 14, 14);

        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        FontMetrics titleFm = g2.getFontMetrics();
        int plateW = titleFm.stringWidth(VICTORY_TITLE) + 52;
        int plateH = 34;
        int plateX = boxX + 20;
        int plateY = boxY - 17;

        g2.setPaint(new java.awt.GradientPaint(
            plateX, plateY, new Color(46, 42, 74, 250),
            plateX, plateY + plateH, new Color(26, 26, 48, 252)
        ));
        g2.fillRoundRect(plateX, plateY, plateW, plateH, 12, 12);
        g2.setColor(primary);
        g2.setStroke(new java.awt.BasicStroke(2f));
        g2.drawRoundRect(plateX, plateY, plateW, plateH, 12, 12);

        drawUnlockStar(g2, plateX + 18, plateY + plateH / 2, 6.2, 2.2, primary);
        g2.setColor(new Color(255, 242, 180));
        g2.drawString(VICTORY_TITLE, plateX + 32, plateY + 22);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(new Color(250, 250, 255));
        FontMetrics fm = g2.getFontMetrics();
        String[] words = VICTORY_TEXT.split(" ");
        StringBuilder line = new StringBuilder();
        int drawY = boxY + 44;
        int maxW = boxW - 50;
        for (String word : words) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g2.drawString(line.toString(), boxX + 25, drawY);
                drawY += 23;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g2.drawString(line.toString(), boxX + 25, drawY);
        }

        g2.setFont(new Font("SansSerif", Font.ITALIC, 12));
        g2.setColor(new Color(255, 228, 138, 225));
        String hint = "Click chuột để quay lại khu vườn đã hồi sinh  >>";
        g2.drawString(hint, boxX + boxW - g2.getFontMetrics().stringWidth(hint) - 22, boxY + boxH - 13);

        g2.setPaint(oldPaint);
        g2.setStroke(oldStroke);
        g2.setComposite(oldComp);
    }

    private void focusCameraOnIsland(int islandId) {
        GamePanel gp = gsm.getGamePanel();
        int cx = ImageHelper.getIslandCenterX(islandId);
        int cy = ImageHelper.getIslandCenterY(islandId);
        gp.cameraX = (GamePanel.WIDTH / (2.0 * gp.zoom)) - cx;
        gp.cameraY = (GamePanel.HEIGHT / (2.0 * gp.zoom)) - cy;
        gp.clampCamera();
    }

    private void drawMapUnlockOverlay(Graphics2D g2, int islandId) {
        int w = GamePanel.WIDTH;
        int h = GamePanel.HEIGHT;

        java.awt.Composite oldComp = g2.getComposite();
        java.awt.Stroke oldStroke = g2.getStroke();
        java.awt.Paint oldPaint = g2.getPaint();

        long elapsed = System.currentTimeMillis() - unlockCutsceneStartMs;
        float fadeAlpha = (float) Math.min(1.0, elapsed / 450.0);

        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, fadeAlpha));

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

            java.awt.GradientPaint fade = new java.awt.GradientPaint(
                0, Math.max(0, drawH - 115), new Color(tint.getRed() / 2, tint.getGreen() / 2, tint.getBlue() / 2, 0),
                0, drawH, new Color(tint.getRed() / 2, tint.getGreen() / 2, tint.getBlue() / 2, 255)
            );
            g2.setPaint(fade);
            g2.fillRect(0, Math.max(0, drawH - 115), w, 125);
        }

        int m = 10;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 85));
        g2.setStroke(new java.awt.BasicStroke(5f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 210));
        g2.setStroke(new java.awt.BasicStroke(2f));
        g2.drawRoundRect(m, m, w - m * 2, h - m * 2, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 80));
        g2.setStroke(new java.awt.BasicStroke(1f));
        g2.drawRoundRect(m + 5, m + 5, w - (m + 5) * 2, h - (m + 5) * 2, 14, 14);

        drawUnlockStar(g2, 22, 22, 7, 2.5, primary);
        drawUnlockStar(g2, w - 22, 22, 7, 2.5, primary);
        drawUnlockStar(g2, 22, h - 22, 7, 2.5, primary);
        drawUnlockStar(g2, w - 22, h - 22, 7, 2.5, primary);

        int boxX = 34, boxY = 420, boxW = 732, boxH = 152;
        g2.setColor(new Color(secondary.getRed(), secondary.getGreen(), secondary.getBlue(), 65));
        g2.setStroke(new java.awt.BasicStroke(4f));
        g2.drawRoundRect(boxX - 2, boxY - 2, boxW + 4, boxH + 4, 20, 20);

        g2.setPaint(new java.awt.GradientPaint(
            0, boxY, new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 236),
            0, boxY + boxH, new Color(8, 10, 18, 246)
        ));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 235));
        g2.setStroke(new java.awt.BasicStroke(2.2f));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 18, 18);

        g2.setColor(new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 70));
        g2.setStroke(new java.awt.BasicStroke(1f));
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
        g2.setStroke(new java.awt.BasicStroke(1.8f));
        g2.drawRoundRect(plateX, plateY, plateW, plateH, 12, 12);

        drawUnlockStar(g2, plateX + 18, plateY + plateH / 2, 6, 2.2, primary);
        g2.setColor(new Color(
            Math.min(255, primary.getRed() + 45),
            Math.min(255, primary.getGreen() + 45),
            Math.min(255, primary.getBlue() + 45)
        ));
        g2.drawString(title, plateX + 32, plateY + 22);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(new Color(244, 248, 255));
        FontMetrics fm = g2.getFontMetrics();
        String[] words = MAP_UNLOCK_DIALOGUES[islandId].split(" ");
        StringBuilder line = new StringBuilder();
        int drawY = boxY + 45;
        int maxW = boxW - 52;
        for (String word : words) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g2.drawString(line.toString(), boxX + 26, drawY);
                drawY += 24;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g2.drawString(line.toString(), boxX + 26, drawY);
        }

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
        java.awt.geom.Path2D.Double star = new java.awt.geom.Path2D.Double();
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
        g2.fillOval((int)(cx - outerR * 1.3), (int)(cy - outerR * 1.3), (int)(outerR * 2.6), (int)(outerR * 2.6));
        g2.setColor(new Color(
            Math.min(255, c.getRed() + 65),
            Math.min(255, c.getGreen() + 65),
            Math.min(255, c.getBlue() + 65)
        ));
        g2.fill(star);
    }

    public boolean isEndingActive() { return isEndingActive; }
    public boolean isEndingCompleted() { return isEndingCompleted; }
}