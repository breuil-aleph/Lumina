package data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/*
 * =============================================================================
 * LỚP: SaveData (Chiếc hộp đóng gói dữ liệu Save để ghi thành file nhị phân)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Là "bản chụp nhanh" (Snapshot/DTO) chứa dữ liệu thuần túy
 *   (số, chuỗi, mảng) của 1 khe lưu game để Java ObjectOutputStream có thể ghi
 *   thành file saves/slotX.dat và đọc lại nguyên vẹn ở lần mở game sau.
 * - Điểm sáng OOP: Đóng gói kèm sao chép phòng vệ (Defensive Copy bằng clone())
 *   để tránh bên ngoài sửa nhầm mảng gốc, và dùng hàm đặc biệt readResolve()
 *   đảm bảo file save từ phiên bản cũ không bị lỗi NullPointerException.
 * - Thứ tự đọc tiếp theo: Mở data/SaveManager.java để xem kỹ thuật ghi file tạm
 *   (.tmp) rồi đổi tên nguyên tử (atomic move) chống hỏng file save.
 * =============================================================================
 */
public class SaveData implements Serializable {
    private static final long serialVersionUID = 1L;

    private String saveTime;

    // Kho hạt & năng lượng (index 1..4: 1=Lửa, 2=Nước, 3=Sét, 4=Gió)
    private int[] seeds = new int[5];
    private double[] energies = new double[5];

    // Trạng thái mở khóa bản đồ (index 1..4)
    private boolean[] mapUnlocked = new boolean[5];

    // Sách phép bí truyền
    private boolean hasMagicBook;

    // Dữ liệu cây trồng trên 4 đảo: [islandId 1..4][row 0..11][col 0..11]
    private int[][][] plantElement = new int[5][12][12];
    private int[][][] plantLevel = new int[5][12][12];

    private PlayerStats stats = new PlayerStats();
    private String activeAvatarId = AvatarType.LUMI.getId();
    private List<String> unlockedAvatarIds = new ArrayList<>();

    public SaveData() {
        unlockedAvatarIds.add(AvatarType.LUMI.getId());
    }

    public String getSaveTime() {
        return saveTime;
    }

    public void setSaveTime(String saveTime) {
        this.saveTime = saveTime;
    }

    public int[] getSeeds() {
        return (seeds != null) ? seeds.clone() : new int[5];
    }

    public void setSeeds(int[] seeds) {
        this.seeds = (seeds != null) ? seeds.clone() : new int[5];
    }

    public int getSeedCount(int elementId) {
        return (seeds != null && elementId >= 0 && elementId < seeds.length) ? seeds[elementId] : 0;
    }

    public double[] getEnergies() {
        return (energies != null) ? energies.clone() : new double[5];
    }

    public void setEnergies(double[] energies) {
        this.energies = (energies != null) ? energies.clone() : new double[5];
    }

    public double getEnergyAmount(int elementId) {
        return (energies != null && elementId >= 0 && elementId < energies.length) ? energies[elementId] : 0.0;
    }

    public boolean[] getMapUnlocked() {
        return (mapUnlocked != null) ? mapUnlocked.clone() : new boolean[5];
    }

    public void setMapUnlocked(boolean[] mapUnlocked) {
        this.mapUnlocked = (mapUnlocked != null) ? mapUnlocked.clone() : new boolean[5];
    }

    public boolean isMapUnlocked(int islandId) {
        return mapUnlocked != null && islandId >= 0 && islandId < mapUnlocked.length && mapUnlocked[islandId];
    }

    public boolean isHasMagicBook() {
        return hasMagicBook;
    }

    public void setHasMagicBook(boolean hasMagicBook) {
        this.hasMagicBook = hasMagicBook;
    }

    public int[][][] getPlantElement() {
        return plantElement;
    }

    public void setPlantElement(int[][][] plantElement) {
        this.plantElement = (plantElement != null) ? plantElement : new int[5][12][12];
    }

    public int[][][] getPlantLevel() {
        return plantLevel;
    }

    public void setPlantLevel(int[][][] plantLevel) {
        this.plantLevel = (plantLevel != null) ? plantLevel : new int[5][12][12];
    }

    public PlayerStats getStats() {
        return stats;
    }

    public void setStats(PlayerStats stats) {
        this.stats = (stats != null) ? stats : new PlayerStats();
    }

    public String getActiveAvatarId() {
        return activeAvatarId;
    }

    public void setActiveAvatarId(String activeAvatarId) {
        this.activeAvatarId = (activeAvatarId != null && !activeAvatarId.isEmpty()) ? activeAvatarId : AvatarType.LUMI.getId();
    }

    public List<String> getUnlockedAvatarIds() {
        return (unlockedAvatarIds != null) ? new ArrayList<>(unlockedAvatarIds) : new ArrayList<>();
    }

    public void setUnlockedAvatarIds(List<String> unlockedAvatarIds) {
        this.unlockedAvatarIds = (unlockedAvatarIds != null)
                ? new ArrayList<>(unlockedAvatarIds)
                : new ArrayList<>();
        if (!this.unlockedAvatarIds.contains(AvatarType.LUMI.getId())) {
            this.unlockedAvatarIds.add(AvatarType.LUMI.getId());
        }
    }

    // === TƯƠNG THÍCH NGƯỢC KHI DESERIALIZE ===

    /**
     * Tự động khởi tạo giá trị mặc định cho các trường bị null nếu đọc file save từ phiên bản cũ.
     */
    private Object readResolve() {
        if (seeds == null) seeds = new int[5];
        if (energies == null) energies = new double[5];
        if (mapUnlocked == null) mapUnlocked = new boolean[5];
        if (plantElement == null) plantElement = new int[5][12][12];
        if (plantLevel == null) plantLevel = new int[5][12][12];
        if (stats == null) stats = new PlayerStats();
        if (activeAvatarId == null) activeAvatarId = AvatarType.LUMI.getId();
        if (unlockedAvatarIds == null) unlockedAvatarIds = new ArrayList<>();
        if (!unlockedAvatarIds.contains(AvatarType.LUMI.getId())) unlockedAvatarIds.add(AvatarType.LUMI.getId());
        return this;
    }
}
