package state;

import core.GamePanel;
import java.awt.Graphics2D;

public class GameStateManager {
    private GameState currentState;
    private GamePanel gamePanel;

    public static final int INTRO = 0;
    public static final int MENU = 1;
    public static final int STORY = 3;
    public static final int PLAY = 4;
    public static final int AVATAR = 5;
    public static final int GACHA = 6;

    public GameStateManager(GamePanel gamePanel) {
        this.gamePanel = gamePanel;
        setState(INTRO);
    }

    public void setState(int state) {
        if (state == INTRO)
            currentState = new IntroState(this);
        else if (state == MENU)
            currentState = new MenuState(this);
        else if (state == PLAY)
            currentState = new PlayState(this);
    }

    public void startNewGameDirectly() {
        currentState = new StoryState(this);
    }

    public void startPlay() {
        PlayState newPlay = new PlayState(this, 1.0);
        newPlay.initDefaultNewGame();
        currentState = newPlay;
    }

    public void update() {
        if (currentState != null)
            currentState.update();
    }

    public void openAvatarMenu(PlayState currentPlay) {
        currentPlay.recordPlayerActivity();
        currentState = new AvatarState(this, currentPlay);
    }

    public void openGachaMenu(PlayState playState) {
        playState.recordPlayerActivity();
        currentState = new GachaState(this, playState);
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

    public void resumePlayState(PlayState playState) {
        playState.resetDialogueIdleTimer();
        currentState = playState;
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

    public void loadGameFromSave(data.SaveData data) {
        PlayState loadedPlay = new PlayState(this, data.difficultyMultiplier);
        loadedPlay.importSaveData(data);
        currentState = loadedPlay;
    }
}