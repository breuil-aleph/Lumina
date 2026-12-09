package data;

import core.AssetPaths;
import java.awt.Color;

/*
 * =============================================================================
 * ENUM: AvatarType (Hồ sơ & Nội tại của 6 nhân vật đồng hành trong Lumina)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Lưu toàn bộ "lý lịch" của 6 nhân vật (Lumi, Hỏa Linh,
 *   Tinh Linh Nước, Hộ Vệ Lôi Đình, Zephyr, Hiền Giả Cổ Đạo) gồm mô tả, điều kiện
 *   mở khóa, hào quang và nội tại nhân sản lượng năng lượng (+12% đến +30%).
 * - Điểm sáng OOP: Đóng gói dữ liệu đi kèm nghiệp vụ ngay trong Enum (ví dụ hàm
 *   getEnergyMultiplierForElement() và autoCollectsOrbs()), giúp mã gọi bên ngoài
 *   không phải viết các chuỗi if-else dài dòng theo tên nhân vật.
 * - Thứ tự đọc tiếp theo: Mở data/PlayerProgress.java để xem chiếc ví trung tâm
 *   lưu trữ toàn bộ tài sản và tiến trình người chơi.
 * =============================================================================
 */
public enum AvatarType {
    LUMI(
            "lumi",
            "Lữ Khách Lumi",
            "Người Khởi Hành Ánh Sáng",
            "Nhà thám hiểm trẻ mang trong mình hạt giống hy vọng đánh thức khu vườn Lumina.",
            UnlockType.DEFAULT,
            1,
            0.0,
            0,
            1.12,
            true,
            new Color(255, 145, 75),
            "Hệ Lửa"
    ),
    FIRE_SPIRIT(
            "fire_spirit",
            "Hỏa Linh Viêm Hộ",
            "Linh Hồn Ngọn Lửa Nguyên Sơ",
            "Bảo hộ ngọn lửa bất diệt của Đảo Lửa, truyền hơi ấm nuôi dưỡng những mầm cây rực rỡ.",
            UnlockType.ENERGY,
            1,
            10.0,
            0,
            1.30,
            false,
            new Color(255, 145, 75),
            "Hệ Lửa"
    ),
    AQUA_SPIRIT(
            "aqua_spirit",
            "Tinh Linh Nước",
            "Người Gác Suối Nguồn Băng Giá",
            "Bảo hộ dòng chảy tinh khiết của Đảo Nước, mang lại sự thanh lọc và sinh khí dồi dào.",
            UnlockType.ENERGY,
            2,
            10.0,
            0,
            1.30,
            false,
            new Color(95, 205, 255),
            "Hệ Nước"
    ),
    TERRA_GUARD(
            "terra_guard",
            "Hộ Vệ Lôi Đình",
            "Chiến Binh Sấm Sét Cổ Xưa",
            "Hộ vệ cổ xưa của Đảo Sét, nắm giữ nguồn lôi lực mãnh liệt và những tia chớp xé toạc màn sương phong ấn.",
            UnlockType.SEEDS,
            3,
            5.0,
            0,
            1.30,
            false,
            new Color(205, 145, 255),
            "Hệ Sét"
    ),
    ZEPHYR(
            "zephyr",
            "Zephyr Phong Kỵ",
            "Kỵ Sĩ Của Những Cơn Gió Tự Do",
            "Lãng khách cưỡi gió trên tầng không Đảo Gió, gieo rắc hạt mầm đi khắp bốn phương trời.",
            UnlockType.ENERGY,
            4,
            15.0,
            0,
            1.30,
            false,
            new Color(105, 248, 195),
            "Hệ Gió"
    ),
    SAGE_ANCIENT(
            "sage_ancient",
            "Hiền Giả Cổ Đạo",
            "Bậc Thầy Tri Thức Đền Trung Tâm",
            "Người nắm giữ bí mật cổ thư phong ấn và nguồn linh lực tối thượng của Cây Thần.",
            UnlockType.STATS,
            0,
            0.0,
            10,
            1.20,
            true,
            new Color(255, 220, 110),
            "Hệ Cổ Đạo"
    );

    public enum UnlockType {
        DEFAULT,
        ENERGY,
        SEEDS,
        STATS
    }

    private final String id;
    private final String name;
    private final String title;
    private final String description;
    private final UnlockType unlockType;
    private final int elementId;
    private final double costValue;
    private final int reqStatValue;
    private final double energyBonusMultiplier;
    private final boolean bonusForAllElements;
    private final Color auraColor;
    private final String elementBadgeText;

    AvatarType(
            String id,
            String name,
            String title,
            String description,
            UnlockType unlockType,
            int elementId,
            double costValue,
            int reqStatValue,
            double energyBonusMultiplier,
            boolean bonusForAllElements,
            Color auraColor,
            String elementBadgeText
    ) {
        this.id = id;
        this.name = name;
        this.title = title;
        this.description = description;
        this.unlockType = unlockType;
        this.elementId = elementId;
        this.costValue = costValue;
        this.reqStatValue = reqStatValue;
        this.energyBonusMultiplier = energyBonusMultiplier;
        this.bonusForAllElements = bonusForAllElements;
        this.auraColor = auraColor;
        this.elementBadgeText = elementBadgeText;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public UnlockType getUnlockType() {
        return unlockType;
    }

    public int getElementId() {
        return elementId;
    }

    public double getCostValue() {
        return costValue;
    }

    public int getReqStatValue() {
        return reqStatValue;
    }

    public double getEnergyBonusMultiplier() {
        return energyBonusMultiplier;
    }

    public Color getAuraColor() {
        return auraColor;
    }

    public String getElementBadgeText() {
        return elementBadgeText;
    }

    // === NGHIỆP VỤ NỘI TẠI & ĐƯỜNG DẪN ẢNH ===

    public boolean isDefaultUnlocked() {
        return unlockType == UnlockType.DEFAULT;
    }

    /** Hiền Giả Cổ Đạo tự động hút Tinh Hoa Rơi (Spirit Orb) trên bản đồ. */
    public boolean autoCollectsOrbs() {
        return this == SAGE_ANCIENT;
    }

    /** Tính hệ số nhân sản lượng năng lượng mà Avatar cộng cho nguyên tố đích. */
    public double getEnergyMultiplierForElement(int targetElementId) {
        if (bonusForAllElements || this.elementId == targetElementId) {
            return energyBonusMultiplier;
        }
        return 1.0;
    }

    public String getFullImagePath() {
        return AssetPaths.avatarFull(id);
    }

    public String getChibiImagePath() {
        return AssetPaths.avatarChibi(id);
    }

    // === TRA CỨU TĨNH THEO ID ===

    public static AvatarType fromId(String id) {
        if (id == null) return null;
        for (AvatarType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }

    public static AvatarType fromIdOrDefault(String id) {
        AvatarType type = fromId(id);
        return (type != null) ? type : LUMI;
    }

    public static boolean isKnownId(String id) {
        return fromId(id) != null;
    }
}
