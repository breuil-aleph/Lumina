package state;

import audio.SoundManager;
import core.AssetPaths;
import core.GamePanel;
import data.PlayerProgress;
import data.SaveData;
import entity.Plant;
import map.FireArea;
import map.MapArea;
import map.MapGeometry;
import map.TempleArea;
import map.ThunderArea;
import map.WaterArea;
import map.WindArea;
import ui.AvatarDialogueBubble;
import ui.CutsceneRenderer;
import ui.IslandFogRenderer;
import ui.LuminaFeaturesUI;
import ui.PlayHUD;
import ui.SettingsModal;
import ui.TileActionPopup;
import util.ImageLoader;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/*
 * =============================================================================
 * LỚP: PlayState (Bộ não điều phối màn chơi chính của Lumina)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là trung tâm nhạc trưởng của toàn bộ gameplay — giữ tiến
 *   trình người chơi (PlayerProgress), dựng 5 hòn đảo bay, điều phối sản sinh năng
 *   lượng 60 lần/giây, vẽ thế giới 2.5D + giao diện HUD và phân luồng mọi cú click
 *   chuột từ cutscene, modal, HUD cho tới từng ô đất Isometric.
 * - Điểm sáng OOP: Minh họa hoàn hảo cho Kết hợp (Composition) & Đơn trách nhiệm
 *   (SRP) — thay vì viết 3000 dòng dồn vào 1 file, PlayState chỉ giữ vai trò điều
 *   phối và giao việc chuyên sâu cho 8 lớp cộng sự (PlayerProgress, PlayHUD,
 *   TileActionPopup, SettingsModal, IslandFogRenderer, LuminaFeaturesUI,
 *   CutsceneRenderer, AvatarDialogueBubble) và duyệt 4 đảo đa hình qua MapArea[].
 * - Thứ tự đọc tiếp theo: Mở ui/TileActionPopup.java (tương tác trồng/nâng/đào),
 *   ui/GachaSystem.java (quay thưởng mở đảo) và ui/LuminaFeaturesUI.java (Fever).
 * =============================================================================
 */
public class PlayState extends GameState {
    public static final int TILE_W = 240;
    public static final int TILE_H = 120;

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

    private final PlayerProgress progress = new PlayerProgress();
    private final MapArea[] islandAreas = new MapArea[5];
    private final BufferedImage[] barrenIslandImgs = new BufferedImage[5];

    private BufferedImage bgImage;
    private TempleArea templeArea;
    private PlayHUD playHUD;
    private SettingsModal settingsModal;
    private TileActionPopup tileActionPopup;
    private IslandFogRenderer islandFogRenderer;
    private AvatarDialogueBubble avatarDialogueBubble;
    private LuminaFeaturesUI featuresUI;
    private CutsceneRenderer cutsceneRenderer;

    private int selectedIsland = -1;
    private int selectedRow = -1;
    private int selectedCol = -1;
    private int lastMouseX = -1;
    private int lastMouseY = -1;

    private long lastSecondMillis;
    private long lastFloatingTextMs = 0;
    private int popCursor = 0;

    // === KHỞI TẠO MÀN CHƠI & 5 HÒN ĐẢO ===

    public PlayState(GameStateManager gsm) {
        super(gsm);
        init();
    }

    public void initDefaultNewGame() {
        progress.resetForNewGame();
        cutsceneRenderer.resetForNewGame();
    }

    @Override
    public void init() {
        playHUD = new PlayHUD();
        settingsModal = new SettingsModal();
        tileActionPopup = new TileActionPopup();
        islandFogRenderer = new IslandFogRenderer();
        avatarDialogueBubble = new AvatarDialogueBubble();
        featuresUI = new LuminaFeaturesUI();
        cutsceneRenderer = new CutsceneRenderer();

        progress.resetForNewGame();

        bgImage = ImageLoader.loadImage(AssetPaths.WORLD_BACKGROUND);
        for (int i = 1; i <= 4; i++) {
            barrenIslandImgs[i] = ImageLoader.getOrLoadAnyExt(AssetPaths.islandBarrenBase(i));
        }

        templeArea = new TempleArea();
        islandAreas[0] = templeArea;
        islandAreas[1] = new FireArea();
        islandAreas[2] = new WaterArea();
        islandAreas[3] = new ThunderArea();
        islandAreas[4] = new WindArea();

        gsm.getGamePanel().setZoom(0.07);
        gsm.getGamePanel().centerCameraOnMap();
        gsm.getGamePanel().clampCamera();

        resetStatsTimer();
        SoundManager.playGameBgm();
        SoundManager.setAmbientDesired(true);
    }

    // === VÒNG LẶP CẬP NHẬT LOGIC (60 FPS) ===

    @Override
    public void update() {
        // [Bước 1] Cộng dồn thời gian chơi thực tế vào PlayerStats mỗi khi đủ 1 giây
        long now = System.currentTimeMillis();
        if (now - lastSecondMillis >= 1000) {
            long passedSeconds = (now - lastSecondMillis) / 1000;
            progress.getStats().addPlayTimeSeconds(passedSeconds);
            lastSecondMillis += passedSeconds * 1000;
        }

        // [Bước 2] Tạo nhịp bật chữ nổi +NL trên ngọn cây cứ mỗi 0.65 giây
        boolean showPlantPop = (now - lastFloatingTextMs >= 650L);
        if (showPlantPop) {
            lastFloatingTextMs = now;
            popCursor++;
        }

        // [Bước 3] Lấy hệ số Fever (x1 hoặc x2) và cộng năng lượng 1/60s cho toàn bộ cây đang trồng
        double feverMult = (featuresUI != null) ? featuresUI.getFeverMultiplier() : 1.0;
        progress.produceEnergyTick(feverMult, showPlantPop, popCursor);

        // [Bước 4] Cập nhật các module vệ tinh: nền vũ trụ/Orb/Fever, bong bóng thoại Avatar và cutscene mở đảo mới
        if (featuresUI != null) featuresUI.update(now, this);
        if (avatarDialogueBubble != null) avatarDialogueBubble.update(now, progress.getActiveAvatar().getId());
        cutsceneRenderer.updateUnlockCutscenes(now, progress, isl -> {
            clearSelection();
            focusCameraOnIsland(isl);
        });
    }

    // === VẼ THẾ GIỚI (WORLD SPACE) & GIAO DIỆN TĨNH (SCREEN SPACE) ===

    @Override
    public void draw(Graphics2D g2) {
        // [Bước 1 - World Space] Lưu ma trận biến đổi gốc (AffineTransform), sau đó áp dụng Zoom & Camera
        // Tại sao phải lưu originalTransform? Để sau khi vẽ xong bản đồ thế giới khổng lồ (13000x10000),
        // ta khôi phục lại hệ trục 800x600 cho thanh HUD đứng yên trên màn hình không bị trôi/phóng theo camera.
        AffineTransform originalTransform = g2.getTransform();
        GamePanel gp = gsm.getGamePanel();
        g2.scale(gp.getZoom(), gp.getZoom());
        g2.translate(gp.getCameraX(), gp.getCameraY());

        cutsceneRenderer.drawWorldBackground(g2, bgImage);
        if (featuresUI != null) featuresUI.drawCosmicBackdrop(g2);
        drawFiveFloatingIslands(g2);
        if (featuresUI != null) featuresUI.drawWorldInteractiveEntities(g2);

        // [Bước 2] Trả hệ tọa độ về gốc 800x600 (Screen Space) trước khi vẽ giao diện cố định
        g2.setTransform(originalTransform);

        // [Bước 3] Nếu đang chiếu cutscene (Mở đảo / Ending / Chiến thắng) thì che HUD và vẽ cutscene toàn màn hình
        if (cutsceneRenderer.hasActiveOverlay()) {
            cutsceneRenderer.drawActiveOverlay(g2);
            return;
        }

        // [Bước 4 - Screen Space] Vẽ lớp giao diện tĩnh: Popup ô đất -> HUD -> Thanh Fever/Nav -> Thoại Avatar (hoặc Settings)
        boolean modalOpen = settingsModal.isOpen();
        if (!modalOpen) {
            tileActionPopup.draw(
                    g2, gp, progress, selectedIsland, selectedRow, selectedCol,
                    isTilePlantable(selectedIsland, selectedRow, selectedCol), lastMouseX, lastMouseY
            );
        }
        playHUD.draw(g2, progress, !modalOpen);
        if (!modalOpen) {
            if (featuresUI != null) featuresUI.drawStaticOverlays(g2, this, lastMouseX, lastMouseY);
            if (avatarDialogueBubble != null) {
                avatarDialogueBubble.draw(g2, playHUD.getAvatarBounds(), GamePanel.WIDTH, GamePanel.HEIGHT);
            }
        } else {
            settingsModal.draw(g2, lastMouseX, lastMouseY);
        }
    }

    /** Vẽ 5 hòn đảo bay theo đúng 5 tầng chiều sâu (Painter's Algorithm — vẽ lớp xa/dưới trước, lớp gần/trên sau). */
    private void drawFiveFloatingIslands(Graphics2D g2) {
        int[] plantCounts = new int[5];
        for (int i = 1; i <= 4; i++) plantCounts[i] = progress.getIslandPlantCount(i);

        cutsceneRenderer.drawTempleTiles(g2, templeArea);
        templeArea.drawLabel(g2, cutsceneRenderer.isEndingActive() || cutsceneRenderer.isEndingCompleted());

        // 1. Nền 4 đảo (vòng lặp đa hình duyệt MapArea[])
        for (int i = 1; i <= 4; i++) {
            if (islandAreas[i] != null) islandAreas[i].drawBaseLayer(g2, barrenIslandImgs[i], plantCounts[i]);
        }
        if (DEBUG_SHOW_GRID) MapGeometry.drawDebugAllGrids(g2, islandAreas);
        if (isTilePlantable(selectedIsland, selectedRow, selectedCol)) {
            MapGeometry.drawSelectedTileHighlight(g2, selectedIsland, selectedRow, selectedCol);
        }

        // 2. Vật thể lớp dưới & Cây Thế Giới
        for (int i = 1; i <= 4; i++) {
            if (islandAreas[i] != null) islandAreas[i].drawStageLayer(g2, plantCounts[i], false);
        }
        templeArea.drawObjects(g2);

        // 3. Hào quang tiến độ
        if (featuresUI != null) {
            for (int i = 1; i <= 4; i++) {
                if (progress.isIslandUnlocked(i)) featuresUI.drawIslandProgressionAura(g2, i, plantCounts[i]);
            }
        }

        // 4. Cây trồng
        for (int i = 1; i <= 4; i++) {
            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    Plant plant = progress.getPlant(i, r, c);
                    if (plant != null) plant.draw(g2);
                }
            }
        }

        // 5. Lớp phủ tầng trên & sương mù phong ấn
        for (int i = 1; i <= 4; i++) {
            if (islandAreas[i] != null) islandAreas[i].drawStageLayer(g2, plantCounts[i], true);
        }
        islandFogRenderer.drawLockedIslands(g2, progress);
    }

    // === XỬ LÝ TƯƠNG TÁC CHUỘT (THEO THỨ TỰ ƯU TIÊN TỪ TRÊN XUỐNG DƯỚI) ===

    @Override
    public void mousePressed(int x, int y) {
        recordPlayerActivity();
        // [Bước 1] Kiểm tra xem có đang chạy cutscene không — nếu có thì chỉ xử lý click cutscene và chặn thao tác bản đồ
        if (cutsceneRenderer.handleMousePressed(x, y)) return;

        // [Bước 2] Nếu hộp thoại Settings đang mở, mọi cú click chỉ dành cho Settings (Save / Load / Sound / Main Menu)
        if (settingsModal.isOpen()) {
            switch (settingsModal.handleClick(x, y)) {
                case SAVE -> gsm.openSaveMenu(this);
                case LOAD -> gsm.openLoadMenu(this);
                case MAIN_MENU -> gsm.setState(GameStateManager.MENU);
                default -> {}
            }
            return;
        }

        // [Bước 3] Xử lý click vào các thành phần UI nổi (thanh Fever, 5 nút dịch chuyển đảo, popup Trồng/Nâng/Đào)
        if (featuresUI != null && featuresUI.handleMousePressed(x, y, this)) return;
        if (tileActionPopup.handleClick(
                x, y, progress, selectedIsland, selectedRow, selectedCol,
                isTilePlantable(selectedIsland, selectedRow, selectedCol), featuresUI)) return;

        // [Bước 4] Xử lý click vào 4 nút cố định trên giao diện HUD (Avatar, Gacha, Settings, Sách Phép)
        if (playHUD.isAvatarClicked(x, y)) {
            SoundManager.playClick();
            gsm.openAvatarMenu(this);
            return;
        }
        if (playHUD.isGachaClicked(x, y)) {
            SoundManager.playClick();
            gsm.openGachaMenu(this);
            return;
        }
        if (playHUD.isSettingClicked(x, y)) {
            settingsModal.open();
            SoundManager.playClick();
            return;
        }
        if (playHUD.isMagicBookClicked(x, y)) {
            SoundManager.playBoom();
            triggerMagicBookEnding();
            return;
        }

        // [Bước 5] Không trúng nút UI nào -> Quy đổi tọa độ chuột từ Màn hình (Screen) sang Thế giới (World)
        // Tại sao phải đổi? Vì người chơi đã kéo camera và zoom, nên (x, y) trên màn hình 800x600 không khớp trực tiếp tọa độ đảo.
        GamePanel gp = gsm.getGamePanel();
        double worldX = gp.screenToWorldX(x);
        double worldY = gp.screenToWorldY(y);
        if (featuresUI != null && featuresUI.handleWorldClick(worldX, worldY, this)) return;

        // [Bước 6] Chiếu ngược Isometric từ (worldX, worldY) tìm đúng ô [đảo, hàng, cột] để đánh dấu chọn
        clearSelection();
        int[] hit = MapGeometry.findTileAtWorld(worldX, worldY, progress);
        if (hit != null) {
            selectedIsland = hit[0];
            selectedRow = hit[1];
            selectedCol = hit[2];
        }
    }

    @Override
    public void mouseMoved(int x, int y) {
        this.lastMouseX = x;
        this.lastMouseY = y;
        if (playHUD != null) playHUD.updateMousePos(x, y);
    }

    // === TIỆN ÍCH CAMERA, TÀI NGUYÊN & SAVE/LOAD ===

    private boolean isTilePlantable(int islandId, int r, int c) {
        return islandId >= 1 && islandId <= 4 && r >= 0 && c >= 0
                && progress.isIslandUnlocked(islandId)
                && islandAreas[islandId] != null && islandAreas[islandId].isPlantable(r, c);
    }

    private void clearSelection() {
        selectedIsland = -1;
        selectedRow = -1;
        selectedCol = -1;
        if (tileActionPopup != null) tileActionPopup.clearBounds();
    }

    private void triggerMagicBookEnding() {
        cutsceneRenderer.startEnding();
        clearSelection();
        gsm.getGamePanel().setZoom(0.062);
        gsm.getGamePanel().centerCameraOnMap();
        gsm.getGamePanel().clampCamera();
    }

    private void focusCameraOnIsland(int islandId) {
        GamePanel gp = gsm.getGamePanel();
        gp.setCameraPosition(
                (GamePanel.WIDTH / (2.0 * gp.getZoom())) - MapGeometry.getIslandCenterX(islandId),
                (GamePanel.HEIGHT / (2.0 * gp.getZoom())) - MapGeometry.getIslandCenterY(islandId)
        );
        gp.clampCamera();
    }

    public void smoothFocusIsland(int islandId) {
        if (islandId >= 1 && !progress.isIslandUnlocked(islandId)) return;
        clearSelection();
        int cx = MapGeometry.getIslandCenterX(islandId);
        int cy = MapGeometry.getIslandCenterY(islandId) - (islandId == 0 ? 700 : 450);
        gsm.getGamePanel().smoothPanAndZoomTo(cx, cy, (islandId == 0) ? 0.22 : 0.19);
    }

    public PlayerProgress getProgress() { return progress; }
    public String getActiveAvatarId() { return progress.getActiveAvatarId(); }
    public boolean isIslandUnlocked(int islandId) { return progress.isIslandUnlocked(islandId); }
    public void addEnergy(int elementId, double amount) { progress.addEnergy(elementId, amount); }
    public void addSeeds(int elementId, int amount) { progress.addSeeds(elementId, amount); }
    public void unlockMagicBook() { progress.unlockMagicBook(); }
    public boolean isEndingActive() { return cutsceneRenderer != null && cutsceneRenderer.isEndingActive(); }
    public void reopenSettingsModal() { settingsModal.open(); }
    public void resetStatsTimer() { this.lastSecondMillis = System.currentTimeMillis(); }
    public void recordPlayerActivity() { if (avatarDialogueBubble != null) avatarDialogueBubble.recordActivity(System.currentTimeMillis()); }
    public void resetDialogueIdleTimer() { if (avatarDialogueBubble != null) avatarDialogueBubble.resetIdleTimer(System.currentTimeMillis()); }
    public SaveData exportSaveData() { return progress.exportSaveData(); }

    public void importSaveData(SaveData d) {
        if (d == null) return;
        progress.importSaveData(d);
        cutsceneRenderer.syncUnlockedIslands(progress);
        resetStatsTimer();
    }
}
