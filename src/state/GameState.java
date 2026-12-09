package state;

import java.awt.Graphics2D;

/*
 * =============================================================================
 * LỚP TRỪU TƯỢNG: GameState (Hợp đồng chung cho mọi màn hình trong game)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "bộ khung tiêu chuẩn" mà mọi màn hình (Intro, Menu,
 *   Story, Play, Avatar, Gacha, SaveLoad) đều phải tuân theo với đúng 5 hàm:
 *   init (khởi tạo), update (cập nhật 60 FPS), draw (vẽ), mousePressed, mouseMoved.
 * - Điểm sáng OOP: Trừu tượng hóa (Abstraction) + Đa hình (Polymorphism) — cốt lõi
 *   của mẫu thiết kế State Pattern, giúp GamePanel và GameStateManager vận hành
 *   mọi màn hình đồng nhất mà không cần biết màn hình nào đang mở.
 * - Thứ tự đọc tiếp theo: Mở state/GameStateManager.java để xem người quản lý
 *   chuyển đổi qua lại giữa các lớp con của GameState.
 * =============================================================================
 */
public abstract class GameState {
    protected GameStateManager gsm;

    public GameState(GameStateManager gsm) {
        this.gsm = gsm;
    }

    public abstract void init();
    public abstract void update();
    public abstract void draw(Graphics2D g2);
    public abstract void mousePressed(int x, int y);
    public abstract void mouseMoved(int x, int y);
}