package data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class SaveData implements Serializable {
    private static final long serialVersionUID = 1L;

    public String saveTime;

    // Kho hạt & năng lượng (index 1..4: 1=Lửa, 2=Nước, 3=Đất, 4=Gió)
    public int[] seeds = new int[5];
    public double[] energies = new double[5];

    // Trạng thái mở khóa bản đồ (index 1..4)
    public boolean[] mapUnlocked = new boolean[5];

    // Sách phép bí truyền
    public boolean hasMagicBook;

    // Dữ liệu cây trồng trên 4 đảo: [islandId 1..4][row 0..11][col 0..11]
    public int[][][] plantElement = new int[5][12][12];
    public int[][][] plantLevel = new int[5][12][12];

    public PlayerStats stats = new PlayerStats();
    public String activeAvatarId = "lumi";
    public List<String> unlockedAvatarIds = new ArrayList<>();

    public SaveData() {
        unlockedAvatarIds.add("lumi");
    }

    private Object readResolve() {
        if (seeds == null) seeds = new int[5];
        if (energies == null) energies = new double[5];
        if (mapUnlocked == null) mapUnlocked = new boolean[5];
        if (plantElement == null) plantElement = new int[5][12][12];
        if (plantLevel == null) plantLevel = new int[5][12][12];
        if (stats == null) stats = new PlayerStats();
        if (activeAvatarId == null) activeAvatarId = "lumi";
        if (unlockedAvatarIds == null) unlockedAvatarIds = new ArrayList<>();
        if (!unlockedAvatarIds.contains("lumi")) unlockedAvatarIds.add("lumi");
        return this;
    }
}