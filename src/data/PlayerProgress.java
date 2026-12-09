package data;

import entity.Plant;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/*
 * =============================================================================
 * LỚP: PlayerProgress (Chiếc ví trung tâm lưu toàn bộ tài sản & tiến trình chơi)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Quản lý mọi thứ thuộc về người chơi trong 1 phiên chơi:
 *   số hạt giống, lượng năng lượng 4 hệ, đảo nào đã mở khóa, đã có Sách Phép chưa,
 *   toàn bộ cây đang trồng trên lưới 12x12 của 4 đảo, Avatar đang đeo và thống kê.
 * - Điểm sáng OOP: Đóng gói chặt (Encapsulation) và Đơn trách nhiệm (SRP) — mọi
 *   mảng tài nguyên đều là private; bên ngoài chỉ được cộng/trừ qua hàm có kiểm tra
 *   điều kiện (không âm, không NaN, không vượt chỉ số đảo).
 * - Thứ tự đọc tiếp theo: Mở data/SaveData.java và data/SaveManager.java để xem
 *   cách đóng gói toàn bộ dữ liệu này lưu an toàn xuống ổ cứng.
 * =============================================================================
 */
public class PlayerProgress {
    public static final int ISLAND_COUNT = 4;
    public static final int ISLAND_SIZE = 12;
    public static final String DEFAULT_AVATAR_ID = AvatarType.LUMI.getId();

    private final int[] seeds = new int[5];
    private final double[] energies = new double[5];
    private final boolean[] mapUnlocked = new boolean[5];
    private final Plant[][][] plants = new Plant[5][ISLAND_SIZE][ISLAND_SIZE];

    private boolean hasMagicBook;
    private PlayerStats stats = new PlayerStats();
    private String activeAvatarId = DEFAULT_AVATAR_ID;
    private List<String> unlockedAvatarIds = new ArrayList<>();

    // === KHỞI TẠO & LÀM MỚI TIẾN TRÌNH ===

    public PlayerProgress() {
        resetForNewGame();
    }

    /** Đặt lại toàn bộ tiến trình về trạng thái New Game (5 hạt Lửa, mở Đền Thờ & Đảo Lửa, Avatar Lumi). */
    public void resetForNewGame() {
        for (int i = 0; i < seeds.length; i++) {
            seeds[i] = 0;
            energies[i] = 0.0;
            mapUnlocked[i] = false;
        }
        seeds[ElementType.FIRE.getId()] = 5;
        mapUnlocked[0] = true;
        mapUnlocked[ElementType.FIRE.getId()] = true;

        clearAllPlants();
        hasMagicBook = false;
        stats = new PlayerStats();
        activeAvatarId = DEFAULT_AVATAR_ID;
        unlockedAvatarIds = new ArrayList<>();
        unlockedAvatarIds.add(DEFAULT_AVATAR_ID);
    }

    // =========================================================================
    // ENERGY & SEEDS
    // =========================================================================

    public double getEnergy(int elementId) {
        return isValidElementId(elementId) ? energies[elementId] : 0.0;
    }

    public void addEnergy(int elementId, double amount) {
        if (isValidElementId(elementId) && amount > 0 && !Double.isNaN(amount) && !Double.isInfinite(amount)) {
            energies[elementId] += amount;
        }
    }

    public boolean consumeEnergy(int elementId, double amount) {
        if (isValidElementId(elementId) && amount > 0 && !Double.isNaN(amount) && !Double.isInfinite(amount)
                && energies[elementId] >= amount) {
            energies[elementId] -= amount;
            return true;
        }
        return false;
    }

    public int getSeeds(int elementId) {
        return isValidElementId(elementId) ? seeds[elementId] : 0;
    }

    public void addSeeds(int elementId, int amount) {
        if (isValidElementId(elementId) && amount > 0) {
            seeds[elementId] += amount;
        }
    }

    public boolean consumeSeeds(int elementId, int amount) {
        if (isValidElementId(elementId) && amount > 0 && seeds[elementId] >= amount) {
            seeds[elementId] -= amount;
            return true;
        }
        return false;
    }

    // =========================================================================
    // ISLANDS & MAGIC BOOK
    // =========================================================================

    public boolean isIslandUnlocked(int islandId) {
        return islandId >= 0 && islandId < mapUnlocked.length && mapUnlocked[islandId];
    }

    public void unlockIsland(int islandId) {
        if (islandId >= 0 && islandId < mapUnlocked.length) {
            mapUnlocked[islandId] = true;
        }
    }

    public boolean hasMagicBook() {
        return hasMagicBook;
    }

    public void unlockMagicBook() {
        this.hasMagicBook = true;
    }

    // === QUẢN LÝ CÂY TRỒNG & SẢN LƯỢNG NĂNG LƯỢNG ===

    public Plant getPlant(int islandId, int row, int col) {
        return isValidPlantCoord(islandId, row, col) ? plants[islandId][row][col] : null;
    }

    public void setPlant(int islandId, int row, int col, Plant plant) {
        if (isValidPlantCoord(islandId, row, col)) {
            plants[islandId][row][col] = plant;
        }
    }

    public int getIslandPlantCount(int islandId) {
        if (!isValidElementId(islandId)) return 0;
        int count = 0;
        for (int r = 0; r < ISLAND_SIZE; r++) {
            for (int c = 0; c < ISLAND_SIZE; c++) {
                if (plants[islandId][r][c] != null) count++;
            }
        }
        return count;
    }

    /*
     * Cập nhật sản lượng năng lượng mỗi frame (1/60 giây) cho toàn bộ cây trên các đảo đã mở.
     * Công thức sản lượng thực tế của 1 cây:
     *   NL/giây = (Sản lượng gốc Lv1:0.1 / Lv2:0.2 / Lv3:0.5)
     *             x Thưởng mốc số cây trên đảo (10 cây: x1.07, 15 cây: x1.15)
     *             x Nội tại Avatar đang trang bị (x1.12 -> x1.30)
     *             x Hệ số Fever (bình thường x1.0, khi bùng nổ x2.0)
     * Vì game chạy 60 FPS nên mỗi frame ta cộng (perSec / 60.0) để đúng số năng lượng mỗi giây.
     */
    public void produceEnergyTick(double feverMultiplier, boolean showPlantPop, int popCursor) {
        // [Bước 1] Lấy Avatar đang trang bị để tính hệ số cộng thưởng theo nguyên tố
        AvatarType activeAvatar = getActiveAvatar();
        for (int i = 1; i <= ISLAND_COUNT; i++) {
            if (!isIslandUnlocked(i)) continue;
            // [Bước 2] Tính hệ số cộng hưởng toàn đảo theo mốc 10 cây (+7%) và 15 cây (+15%)
            int count = getIslandPlantCount(i);
            double harmonyBonus = (count >= 15) ? 1.15 : (count >= 10 ? 1.07 : 1.0);
            double avatarBonus = activeAvatar.getEnergyMultiplierForElement(i);

            // [Bước 3] Duyệt từng ô 12x12, cộng năng lượng cho kho & thống kê, đồng thời bật chữ nổi +NL luân phiên
            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    Plant p = plants[i][r][c];
                    if (p == null) continue;

                    double perSec = p.getBaseEnergyPerSecond() * harmonyBonus * avatarBonus * feverMultiplier;
                    double gainPerTick = perSec / 60.0;
                    int elemId = p.getElementId();
                    addEnergy(elemId, gainPerTick);
                    getStats().addEnergyCollected(elemId, gainPerTick);

                    // Luân phiên hiển thị chữ +NL nổi trên ngọn cây để tránh rối mắt khi nhiều cây cùng lúc
                    if (showPlantPop && ((r * ISLAND_SIZE + c + popCursor) % 2 == 0 || p.getLevel() >= 2)) {
                        p.spawnEnergyPopup(perSec * 0.65);
                    }
                }
            }
        }
    }

    // === THỐNG KÊ & QUẢN LÝ AVATAR ===

    public PlayerStats getStats() {
        if (stats == null) {
            stats = new PlayerStats();
        }
        return stats;
    }

    private static boolean isKnownAvatarId(String id) {
        return AvatarType.isKnownId(id);
    }

    /** Chuẩn hóa danh sách Avatar: loại bỏ ID lạ, luôn đảm bảo Lumi được mở và Avatar đang đeo hợp lệ. */
    public void normalizeAvatarData() {
        if (unlockedAvatarIds == null) {
            unlockedAvatarIds = new ArrayList<>();
        }
        unlockedAvatarIds.removeIf(id -> !isKnownAvatarId(id));
        if (!unlockedAvatarIds.contains(DEFAULT_AVATAR_ID)) {
            unlockedAvatarIds.add(DEFAULT_AVATAR_ID);
        }
        if (!isKnownAvatarId(activeAvatarId) || !unlockedAvatarIds.contains(activeAvatarId)) {
            activeAvatarId = DEFAULT_AVATAR_ID;
        }
    }

    public String getActiveAvatarId() {
        normalizeAvatarData();
        return activeAvatarId;
    }

    public AvatarType getActiveAvatar() {
        return AvatarType.fromIdOrDefault(getActiveAvatarId());
    }

    public boolean isAvatarUnlocked(String id) {
        normalizeAvatarData();
        return isKnownAvatarId(id) && unlockedAvatarIds.contains(id);
    }

    public boolean unlockAvatar(String id) {
        if (!isKnownAvatarId(id)) return false;
        normalizeAvatarData();
        if (!unlockedAvatarIds.contains(id)) {
            unlockedAvatarIds.add(id);
        }
        return true;
    }

    public boolean equipAvatar(String id) {
        normalizeAvatarData();
        if (!isKnownAvatarId(id) || !unlockedAvatarIds.contains(id)) return false;
        activeAvatarId = id;
        return true;
    }

    // === XUẤT / NHẬP DỮ LIỆU SAVE & LOAD AN TOÀN ===

    /*
     * Đóng gói ảnh chụp toàn bộ tiến trình hiện tại sang SaveData để lưu xuống đĩa.
     * Tại sao không lưu thẳng mảng Plant[][][]?
     * Vì mỗi đối tượng Plant chứa BufferedImage (ảnh PNG) không thể tuần tự hóa (Serializable).
     * Thay vào đó, ta chỉ lưu 2 mảng số nguyên gọn nhẹ: plantElement (hệ) và plantLevel (cấp độ).
     */
    public SaveData exportSaveData() {
        SaveData d = new SaveData();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        d.setSaveTime(sdf.format(new Date()));

        d.setSeeds(this.seeds);
        d.setEnergies(this.energies);
        d.setMapUnlocked(this.mapUnlocked);
        d.setHasMagicBook(this.hasMagicBook);

        int[][][] elemGrid = new int[5][ISLAND_SIZE][ISLAND_SIZE];
        int[][][] levelGrid = new int[5][ISLAND_SIZE][ISLAND_SIZE];
        for (int isl = 1; isl <= ISLAND_COUNT; isl++) {
            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    Plant p = plants[isl][r][c];
                    if (p != null) {
                        elemGrid[isl][r][c] = p.getElementId();
                        levelGrid[isl][r][c] = p.getLevel();
                    }
                }
            }
        }
        d.setPlantElement(elemGrid);
        d.setPlantLevel(levelGrid);

        d.setStats(getStats());

        normalizeAvatarData();
        d.setActiveAvatarId(this.activeAvatarId);
        d.setUnlockedAvatarIds(this.unlockedAvatarIds);

        return d;
    }

    /** Khôi phục tiến trình từ SaveData, tự kiểm tra mảng null và dựng lại toàn bộ đối tượng Plant. */
    public void importSaveData(SaveData d) {
        if (d == null) return;

        int[] savedSeeds = d.getSeeds();
        if (savedSeeds != null && savedSeeds.length >= 5) {
            System.arraycopy(savedSeeds, 0, this.seeds, 0, 5);
        }
        double[] savedEnergies = d.getEnergies();
        if (savedEnergies != null && savedEnergies.length >= 5) {
            System.arraycopy(savedEnergies, 0, this.energies, 0, 5);
        }
        boolean[] savedMaps = d.getMapUnlocked();
        if (savedMaps != null && savedMaps.length >= 5) {
            System.arraycopy(savedMaps, 0, this.mapUnlocked, 0, 5);
        }
        this.hasMagicBook = d.isHasMagicBook();

        this.activeAvatarId = d.getActiveAvatarId();
        List<String> savedAvatars = d.getUnlockedAvatarIds();
        this.unlockedAvatarIds = (savedAvatars == null) ? new ArrayList<>() : new ArrayList<>(savedAvatars);
        normalizeAvatarData();

        this.stats = (d.getStats() != null) ? d.getStats() : new PlayerStats();

        int[][][] elemGrid = d.getPlantElement();
        int[][][] levelGrid = d.getPlantLevel();
        clearAllPlants();
        if (elemGrid != null && levelGrid != null) {
            for (int isl = 1; isl <= ISLAND_COUNT; isl++) {
                for (int r = 0; r < ISLAND_SIZE; r++) {
                    for (int c = 0; c < ISLAND_SIZE; c++) {
                        int elem = elemGrid[isl][r][c];
                        int level = levelGrid[isl][r][c];
                        if (elem > 0) {
                            Plant p = new Plant(r, c, elem);
                            p.setLevelDirect(level);
                            plants[isl][r][c] = p;
                        }
                    }
                }
            }
        }
    }

    // === HÀM HỖ TRỢ NỘI BỘ ===

    private void clearAllPlants() {
        for (int isl = 0; isl < plants.length; isl++) {
            for (int r = 0; r < ISLAND_SIZE; r++) {
                for (int c = 0; c < ISLAND_SIZE; c++) {
                    plants[isl][r][c] = null;
                }
            }
        }
    }

    private static boolean isValidElementId(int elementId) {
        return elementId >= 1 && elementId <= ISLAND_COUNT;
    }

    private static boolean isValidPlantCoord(int islandId, int row, int col) {
        return isValidElementId(islandId) && row >= 0 && row < ISLAND_SIZE && col >= 0 && col < ISLAND_SIZE;
    }
}
