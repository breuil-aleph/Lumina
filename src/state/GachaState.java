package state;

import ui.GachaSystem;
import java.awt.Graphics2D;

/*
 * =============================================================================
 * LỚP: GachaState (Lớp bọc chuyển đổi GachaSystem thành một GameState)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "chiếc cầu nối" mở cửa sổ Gacha đè lên trên nền mờ
 *   của PlayState; khi người chơi bấm nút X đóng Gacha thì tự động đưa người chơi
 *   trở về đúng phiên PlayState trước đó.
 * - Điểm sáng OOP: Áp dụng mẫu Ủy quyền (Delegation / Adapter) + Kế thừa GameState,
 *   giúp GachaSystem tập trung hoàn toàn vào nghiệp vụ quay thưởng mà không cần phụ
 *   thuộc trực tiếp vào GameStateManager.
 * - Thứ tự đọc tiếp theo: Mở ui/GachaSystem.java để xem bảng tỉ lệ rơi CUT/DROP
 *   và hiệu ứng nổ SSR 1%.
 * =============================================================================
 */
public class GachaState extends GameState {
    private PlayState playStateRef;
    private GachaSystem gachaSystem;
    
    public GachaState(GameStateManager gsm, PlayState playStateRef) {
        super(gsm);
        this.playStateRef = playStateRef;
        init();
    }

    @Override
    public void init() {
        if (playStateRef != null) {
            this.gachaSystem = new GachaSystem(
                    playStateRef.getProgress(),
                    () -> playStateRef.unlockMagicBook()
            );
            this.gachaSystem.setOpen(true);
        }
    }

    @Override
    public void update() {
    }

    @Override
    public void draw(Graphics2D g2) {
        // Vẽ game bên dưới làm nền
        if (playStateRef != null) {
            playStateRef.draw(g2);
        }

        if (gachaSystem != null) {
            gachaSystem.drawModal(g2);
        }
    }

    @Override
    public void mousePressed(int x, int y) {
        if (gachaSystem != null) {
            boolean handled = gachaSystem.handleClick(x, y);
            // Khi người chơi bấm nút X đóng hoặc thoát gacha
            if (!gachaSystem.isOpen() || !handled) {
                closeGacha();
            }
        } else {
            closeGacha();
        }
    }

    private void closeGacha() {
        if (playStateRef != null) {
            playStateRef.resetStatsTimer();
            gsm.resumePlayState(playStateRef);
        } else {
            gsm.setState(GameStateManager.MENU);
        }
    }

    @Override
    public void mouseMoved(int x, int y) {
        if (gachaSystem != null) gachaSystem.mouseMoved(x, y);
    }
}