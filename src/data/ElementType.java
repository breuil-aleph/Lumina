package data;

import core.AssetPaths;

import java.awt.Color;

/*
 * =============================================================================
 * ENUM: ElementType (Từ điển chuẩn cho 4 nguyên tố Lửa - Nước - Sét - Gió)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "nguồn chân lý duy nhất" định nghĩa toàn bộ thông tin
 *   cố định của 4 nguyên tố: mã số (1..4), tên hiển thị, tên hòn đảo, thư mục ảnh,
 *   ảnh hạt giống và bộ màu sắc chủ đạo/phụ.
 * - Điểm sáng OOP: Dùng Enum giàu thuộc tính và hành vi thay vì rải mảng int/String/Color
 *   khắp nơi (nguyên lý DRY & Đóng gói). Khi đổi màu hoặc đổi tên 1 nguyên tố ở đây,
 *   toàn bộ HUD, Gacha, SaveLoad, Cây và Hiệu ứng tự động đồng bộ theo.
 * - Thứ tự đọc tiếp theo: Mở data/AvatarType.java để xem cách tương tự dùng Enum
 *   quản lý 6 nhân vật kèm nội tại cộng thưởng năng lượng.
 * =============================================================================
 */
public enum ElementType {
    FIRE(
            1,
            "Lửa",
            "Đảo Lửa",
            AssetPaths.DIR_MAP_FIRE,
            AssetPaths.seed(1),
            new Color(255, 140, 0),
            new Color(180, 50, 40)
    ),
    WATER(
            2,
            "Nước",
            "Đảo Nước",
            AssetPaths.DIR_MAP_WATER,
            AssetPaths.seed(2),
            new Color(0, 191, 255),
            new Color(30, 100, 180)
    ),
    THUNDER(
            3,
            "Sét",
            "Đảo Sét",
            AssetPaths.DIR_MAP_THUNDER,
            AssetPaths.seed(3),
            new Color(130, 110, 230),
            new Color(139, 85, 40)
    ),
    WIND(
            4,
            "Gió",
            "Đảo Gió",
            AssetPaths.DIR_MAP_WIND,
            AssetPaths.seed(4),
            new Color(180, 255, 220),
            new Color(40, 140, 90)
    );

    private final int id;
    private final String displayName;
    private final String islandName;
    private final String mapFolder;
    private final String seedPath;
    private final Color primaryColor;
    private final Color secondaryColor;

    ElementType(
            int id,
            String displayName,
            String islandName,
            String mapFolder,
            String seedPath,
            Color primaryColor,
            Color secondaryColor
    ) {
        this.id = id;
        this.displayName = displayName;
        this.islandName = islandName;
        this.mapFolder = mapFolder;
        this.seedPath = seedPath;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
    }

    public int getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getIslandName() {
        return islandName;
    }

    public String getMapFolder() {
        return mapFolder;
    }

    public String getSeedPath() {
        return seedPath;
    }

    public Color getPrimaryColor() {
        return primaryColor;
    }

    public Color getSecondaryColor() {
        return secondaryColor;
    }

    public String getPlantImagePath(int level) {
        return mapFolder + "plant_lv" + level + ".png";
    }

    // === TRA CỨU TĨNH THEO ID (1..4) ===

    /**
     * Tra cứu nguyên tố theo id (1..4). Trả về null nếu id không thuộc 4 nguyên tố (ví dụ 0 - Đền Thờ).
     */
    public static ElementType fromId(int id) {
        for (ElementType e : values()) {
            if (e.id == id) {
                return e;
            }
        }
        return null;
    }

    /** Trả về tên nguyên tố theo id, dùng fallback nếu không hợp lệ. */
    public static String getDisplayNameById(int id, String fallback) {
        ElementType type = fromId(id);
        return type != null ? type.displayName : fallback;
    }

    /** Trả về tên hòn đảo theo id, dùng fallback nếu không hợp lệ. */
    public static String getIslandNameById(int id, String fallback) {
        ElementType type = fromId(id);
        return type != null ? type.islandName : fallback;
    }

    /** Trả về màu chủ đạo theo id, dùng fallback nếu không thuộc 4 nguyên tố. */
    public static Color getPrimaryColorById(int id, Color fallback) {
        ElementType type = fromId(id);
        return type != null ? type.primaryColor : fallback;
    }
}
