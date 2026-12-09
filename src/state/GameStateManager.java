package state;

import core.GamePanel;
import java.awt.Graphics2D;

/*
 * =============================================================================
 * LỚP: GameStateManager (Người điều phối sân khấu — chuyển cảnh toàn bộ game)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Giống như "đạo diễn sân khấu" cầm 1 biến duy nhất
 *   currentState. Khi người chơi bấm New Game, mở Gacha, xem Avatar hay Lưu game,
 *   đạo diễn sẽ thay đúng màn hình tương ứng lên sân khấu và chuyển tiếp mọi
 *   nhịp update/draw/click từ GamePanel xuống màn hình đó.
 * - Điểm sáng OOP: Đa hình (Polymorphism) theo State Pattern: biến currentState
 *   kiểu lớp cha GameState tự động gọi đúng hàm của lớp con đang hoạt động,
 *   loại bỏ hoàn toàn câu lệnh if-else khổng lồ trong GamePanel.
 * - Thứ tự đọc tiếp theo: Mở state/IntroState.java -> state/MenuState.java ->
 *   state/StoryState.java -> state/PlayState.java theo đúng luồng chạy game.
 * =============================================================================
 */
public class GameStateManager {
    // === HẰNG SỐ MÃ TRẠNG THÁI GỐC ===

    public static final int INTRO = 0;
    public static final int MENU = 1;
    public static final int PLAY = 4;

    // === TRẠNG THÁI HIỆN HÀNH ===

    private GameState currentState;
    private GamePanel gamePanel;

    // === KHỞI TẠO ===

    public GameStateManager(GamePanel gamePanel) {
        this.gamePanel = gamePanel;
        setState(INTRO);
    }

    // === CHUYỂN TRẠNG THÁI CHÍNH ===

    // [Chuyển trạng thái gốc] Dựng mới Intro / Menu / Play theo mã hằng số
    public void setState(int state) {
        if (state == INTRO)
            currentState = new IntroState(this);
        else if (state == MENU)
            currentState = new MenuState(this);
        else if (state == PLAY)
            currentState = new PlayState(this);
    }

    // [Luồng New Game - Bước 1] Từ Menu chuyển sang màn cốt truyện mở đầu StoryState
    public void startNewGameDirectly() {
        currentState = new StoryState(this);
    }

    // [Luồng New Game - Bước 2] Kết thúc StoryState -> tạo PlayState mới với 5 hạt Lửa & Đảo Lửa mở sẵn
    public void startPlay() {
        PlayState newPlay = new PlayState(this);
        newPlay.initDefaultNewGame();
        currentState = newPlay;
    }

    // === MỞ MÀN HÌNH PHỤ & QUAY LẠI MÀN CHƠI ===
    // Tại sao truyền đối tượng PlayState hiện tại vào AvatarState / GachaState / SaveLoadState?
    // Để màn hình phụ vừa vẽ nền game mờ phía sau, vừa trả về đúng phiên chơi đang dở khi đóng lại.

    public void openAvatarMenu(PlayState currentPlay) {
        currentPlay.recordPlayerActivity();
        currentState = new AvatarState(this, currentPlay);
    }

    public void openGachaMenu(PlayState playState) {
        playState.recordPlayerActivity();
        currentState = new GachaState(this, playState);
    }

    public void openSaveMenu(PlayState currentPlay) {
        currentPlay.recordPlayerActivity();
        currentState = new SaveLoadState(this, SaveLoadState.MODE_SAVE, currentPlay);
    }

    public void openLoadMenu() {
        currentState = new SaveLoadState(this, SaveLoadState.MODE_LOAD, null);
    }

    public void openLoadMenu(PlayState currentPlay) {
        currentPlay.recordPlayerActivity();
        currentState = new SaveLoadState(this, SaveLoadState.MODE_LOAD, currentPlay);
    }

    // Khôi phục lại đúng đối tượng PlayState đang tạm dừng (không new mới nên giữ nguyên camera, cây và hiệu ứng)
    public void resumePlayState(PlayState playState) {
        playState.resetDialogueIdleTimer();
        currentState = playState;
    }

    // Tạo PlayState mới và nạp toàn bộ dữ liệu đã lưu từ SaveData (khi người chơi chọn Load một slot)
    public void loadGameFromSave(data.SaveData data) {
        PlayState loadedPlay = new PlayState(this);
        loadedPlay.importSaveData(data);
        currentState = loadedPlay;
    }

    // === ỦY QUYỀN VÒNG LẶP & SỰ KIỆN CHO STATE HIỆN TẠI ===

    public void update() {
        if (currentState != null)
            currentState.update();
    }

    public void draw(Graphics2D g2) {
        if (currentState != null)
            currentState.draw(g2);
    }

    public void mousePressed(int x, int y) {
        if (currentState != null)
            currentState.mousePressed(x, y);
    }

    public void mouseMoved(int x, int y) {
        if (currentState != null)
            currentState.mouseMoved(x, y);
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public void recordPlayerActivity() {
        if (currentState instanceof PlayState) {
            ((PlayState) currentState).recordPlayerActivity();
        }
    }

    public boolean isEndingActive() {
        if (currentState instanceof PlayState) {
            return ((PlayState) currentState).isEndingActive();
        }
        return false;
    }
}