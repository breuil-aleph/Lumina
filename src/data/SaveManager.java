package data;

import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/*
 * =============================================================================
 * LỚP: SaveManager (Người thủ kho ghi/đọc an toàn các file saves/slotX.dat)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Chịu trách nhiệm duy nhất là nhận đối tượng SaveData để
 *   ghi xuống ổ cứng (save) và đọc từ ổ cứng trả về SaveData (load) theo số slot 1..3.
 * - Điểm sáng OOP: Đơn trách nhiệm (SRP) — tách rời hoàn toàn thao tác I/O ổ đĩa
 *   (Files, ObjectOutputStream) khỏi logic game và màn hình giao diện SaveLoadState.
 * - Thứ tự đọc tiếp theo: Mở entity/Plant.java để xem cấu trúc thực thể cây trồng
 *   trên từng hòn đảo.
 * =============================================================================
 */
public class SaveManager {
    private static final String DIR = "saves/";

    // === GHI FILE SAVE AN TOÀN (ATOMIC TEMP + REPLACE) ===

    /*
     * Lưu game an toàn theo kỹ thuật "Ghi tệp tạm (.tmp) -> Đổi tên nguyên tử (Atomic Move)".
     * Tại sao KHÔNG ghi đè trực tiếp lên slotX.dat?
     * Vì nếu máy tắt nguồn hoặc game crash đúng lúc đang ghi dở 50%, file slotX.dat cũ sẽ bị
     * hỏng hoàn toàn và người chơi mất trắng dữ liệu. Khi ghi ra file .tmp trước rồi mới tráo tên,
     * file save gốc luôn còn nguyên vẹn cho tới khi file mới ghi xong 100%.
     */
    public static boolean save(SaveData data, int slot) {
        if (data == null) {
            System.err.println("Cannot save slot " + slot + ": save data is null");
            return false;
        }

        Path tempFile = null;
        try {
            // [Bước 1] Đảm bảo thư mục saves/ tồn tại và tạo tệp tạm cùng thư mục để hỗ trợ Atomic Move
            Path directory = Paths.get(DIR);
            Files.createDirectories(directory);
            Path saveFile = directory.resolve("slot" + slot + ".dat");
            tempFile = Files.createTempFile(directory, "slot" + slot + "-", ".tmp");

            // [Bước 2] Tuần tự hóa (Serialize) toàn bộ SaveData sang tệp tạm
            try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(tempFile))) {
                output.writeObject(data);
            }

            // [Bước 3] Tráo tệp tạm thành tệp chính thức slotX.dat trong 1 thao tác nguyên tử
            try {
                Files.move(tempFile, saveFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                // Fallback nếu ổ đĩa/hệ điều hành không hỗ trợ ATOMIC_MOVE
                Files.move(tempFile, saveFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            System.err.println("Cannot save slot " + slot + ": " + describe(e));
            return false;
        } finally {
            // [Bước 4] Dọn dẹp tệp tạm nếu quá trình lưu gặp sự cố giữa chừng
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    System.err.println("Cannot remove temporary save file " + tempFile + ": " + e.getMessage());
                }
            }
        }
    }

    // === ĐỌC & KIỂM TRA FILE SAVE ===

    /**
     * Tải và kiểm tra kiểu dữ liệu lưu từ file slotX.dat; trả về null nếu thiếu hoặc hỏng.
     */
    public static SaveData load(int slot) {
        // [Bước 1] Kiểm tra tệp tồn tại trước khi mở luồng đọc
        File file = new File(DIR + "slot" + slot + ".dat");
        try {
            if (!file.exists()) return null;

            // [Bước 2] Giải tuần tự hóa (Deserialize) và kiểm tra instanceof SaveData để chống file giả/hỏng
            try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(file.toPath()))) {
                Object saved = input.readObject();
                if (!(saved instanceof SaveData)) {
                    System.err.println("Cannot load save " + file + ": file does not contain SaveData");
                    return null;
                }
                return (SaveData) saved;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Cannot load save " + file + ": " + describe(e));
            return null;
        }
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        return message == null || message.isEmpty() ? e.getClass().getSimpleName() : message;
    }

    public static boolean hasSave(int slot) {
        return new File(DIR + "slot" + slot + ".dat").exists();
    }
}