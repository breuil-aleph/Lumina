package core;

import data.ElementType;

/*
 * =============================================================================
 * LỚP: AssetPaths (Danh bạ đường dẫn toàn bộ hình ảnh & âm thanh trong res/)
 * -----------------------------------------------------------------------------
 * - Vai trò trong game: Giống như "cuốn sổ địa chỉ" tập trung mọi đường dẫn
 *   tới ảnh bản đồ, nút bấm, avatar, cutscene và file nhạc. Khi đổi tên hay
 *   sắp xếp lại thư mục res/, lập trình viên chỉ cần sửa đúng 1 chỗ ở đây.
 * - Điểm sáng OOP: Nguyên lý DRY (Don't Repeat Yourself) kết hợp lớp tiện ích
 *   final với constructor private (ngăn tạo đối tượng thừa).
 * - Thứ tự đọc tiếp theo: Mở data/ElementType.java để xem cách 4 nguyên tố
 *   liên kết trực tiếp với thư mục ảnh trong lớp này.
 * =============================================================================
 */
public final class AssetPaths {

    private AssetPaths() {}

    // =========================================================================
    // ROOT & DIRECTORY PREFIXES
    // =========================================================================
    public static final String RES_ROOT            = "res/";

    public static final String DIR_AUDIO_BGM       = RES_ROOT + "audio/bgm/";
    public static final String DIR_AUDIO_SFX       = RES_ROOT + "audio/sfx/";
    public static final String DIR_AVATARS         = RES_ROOT + "avatars/";

    public static final String DIR_MAPS            = RES_ROOT + "maps/";
    public static final String DIR_MAP_TEMPLE      = DIR_MAPS + "temple/";
    public static final String DIR_MAP_FIRE        = DIR_MAPS + "fire/";
    public static final String DIR_MAP_WATER       = DIR_MAPS + "water/";
    public static final String DIR_MAP_THUNDER     = DIR_MAPS + "thunder/";
    public static final String DIR_MAP_WIND        = DIR_MAPS + "wind/";

    public static final String DIR_SCENES_INTRO    = RES_ROOT + "scenes/intro/";
    public static final String DIR_SCENES_STORY    = RES_ROOT + "scenes/story/";
    public static final String DIR_SCENES_ENDING   = RES_ROOT + "scenes/ending/";

    public static final String DIR_UI_COMMON       = RES_ROOT + "ui/common/";
    public static final String DIR_UI_MENU         = RES_ROOT + "ui/menu/";
    public static final String DIR_UI_HUD          = RES_ROOT + "ui/hud/";
    public static final String DIR_UI_GACHA        = RES_ROOT + "ui/gacha/";
    public static final String DIR_UI_AVATAR_MENU  = RES_ROOT + "ui/avatar_menu/";
    public static final String DIR_UI_SAVELOAD     = RES_ROOT + "ui/saveload/";
    public static final String DIR_UI_FEATURES     = RES_ROOT + "ui/features/";

    // =========================================================================
    // AUDIO
    // =========================================================================
    public static final String BGM_MENU            = DIR_AUDIO_BGM + "bgm_menu.wav";
    public static final String BGM_GAME            = DIR_AUDIO_BGM + "bgm_game.wav";
    public static final String BGM_FALLBACK        = DIR_AUDIO_BGM + "bgm.wav";
    public static final String AMB_LEAVES          = DIR_AUDIO_BGM + "amb_leaves.wav";

    public static final String SFX_CLICK           = DIR_AUDIO_SFX + "sfx_click.wav";
    public static final String SFX_BOOM            = DIR_AUDIO_SFX + "sfx_boom.wav";
    public static final String SFX_PLANT           = DIR_AUDIO_SFX + "sfx_plant.wav";
    public static final String SFX_UPGRADE         = DIR_AUDIO_SFX + "sfx_upgrade.wav";
    public static final String SFX_DIG             = DIR_AUDIO_SFX + "sfx_dig.wav";
    public static final String SFX_GACHA_ROLL      = DIR_AUDIO_SFX + "sfx_gacha_roll.wav";

    // =========================================================================
    // MAPS
    // =========================================================================
    public static final String TEMPLE_ISLAND       = DIR_MAP_TEMPLE + "temple_island.png";
    public static final String TEMPLE_WORLD_TREE   = DIR_MAP_TEMPLE + "world_tree.png";

    public static final String FIRE_ISLAND         = DIR_MAP_FIRE + "map1_island.png";
    public static final String FIRE_RING_GIF       = DIR_MAP_FIRE + "fire_ring.gif";
    public static final String FIRE_AURA_GIF       = DIR_MAP_FIRE + "fire_aura.gif";

    public static final String WATER_ISLAND        = DIR_MAP_WATER + "map2_island.png";
    public static final String WATER_SNOWFLAKE     = DIR_MAP_WATER + "snowflake.png";
    public static final String WATER_REINDEER_SHEET = DIR_MAP_WATER + "reindeer_sheet.png";
    public static final String WATER_REINDEER      = DIR_MAP_WATER + "reindeer.png";

    public static final String THUNDER_ISLAND      = DIR_MAP_THUNDER + "map3_island.png";
    public static final String THUNDER_GATE        = DIR_MAP_THUNDER + "gate.png";
    public static final String THUNDER_CENTER_ORB  = DIR_MAP_THUNDER + "center_orb.png";
    public static final String THUNDER_LAKE        = DIR_MAP_THUNDER + "lake.png";
    public static final String THUNDER_RING_BACK   = DIR_MAP_THUNDER + "ring_back.png";
    public static final String THUNDER_RING_FRONT  = DIR_MAP_THUNDER + "ring_front.png";

    public static final String WIND_ISLAND         = DIR_MAP_WIND + "map4_island.png";
    public static final String WIND_ZEPHYR_CORE    = DIR_MAP_WIND + "zephyr_core.png";

    // =========================================================================
    // SCENES (INTRO / STORY / ENDING)
    // =========================================================================
    public static final String INTRO_BG_GIF        = DIR_SCENES_INTRO + "bg_intro.gif";

    public static final String STORY_DIALOGUE_BOX  = DIR_SCENES_STORY + "dialogue_box";
    public static final String STORY_NAMEPLATE     = DIR_SCENES_STORY + "nameplate";
    public static final String STORY_VICTORY       = DIR_SCENES_STORY + "ending_victory.jpg";

    public static final String ENDING_DIALOGUE_BOX = DIR_SCENES_ENDING + "dialogue_box";

    // =========================================================================
    // UI - COMMON
    // =========================================================================
    public static final String APP_ICON            = DIR_UI_COMMON + "icon.png";
    public static final String CURSOR_DEFAULT      = DIR_UI_COMMON + "cursor";
    public static final String CURSOR_CLICK        = DIR_UI_COMMON + "cursor_click";
    public static final String WORLD_BACKGROUND    = DIR_UI_COMMON + "background.png";
    public static final String NEBULA_LAYER        = DIR_UI_COMMON + "nebula_layer.png";
    public static final String SHOOTING_STAR       = DIR_UI_COMMON + "shooting_star.png";

    public static final String SETTINGS_BG         = DIR_UI_COMMON + "settings_bg";
    public static final String BTN_CLOSE           = DIR_UI_COMMON + "btn_close";
    public static final String BTN_LOAD            = DIR_UI_COMMON + "btn_load";
    public static final String BTN_SAVE            = DIR_UI_COMMON + "btn_save";
    public static final String BTN_SOUND_ON        = DIR_UI_COMMON + "btn_sound_on";
    public static final String BTN_SOUND_OFF       = DIR_UI_COMMON + "btn_sound_off";
    public static final String BTN_SHAKE_ON        = DIR_UI_COMMON + "btn_shake_on";
    public static final String BTN_SHAKE_OFF       = DIR_UI_COMMON + "btn_shake_off";
    public static final String BTN_LANGUAGE_VI     = DIR_UI_COMMON + "btn_language_vi";
    public static final String BTN_FULLSCREEN      = DIR_UI_COMMON + "btn_fullscreen";
    public static final String BTN_MAINMENU        = DIR_UI_COMMON + "btn_mainmenu";

    // =========================================================================
    // UI - MENU
    // =========================================================================
    public static final String MENU_BG             = DIR_UI_MENU + "bg_menu.png";
    public static final String MENU_BTN_NEWGAME    = DIR_UI_MENU + "btn_newgame";
    public static final String MENU_BTN_SETTING    = DIR_UI_MENU + "btn_setting";
    public static final String MENU_BTN_EXIT       = DIR_UI_MENU + "btn_exit";

    // =========================================================================
    // UI - HUD
    // =========================================================================
    public static final String HUD_RESOURCES       = DIR_UI_HUD + "resources_hud.png";
    public static final String HUD_BTN_SETTING     = DIR_UI_HUD + "btn_setting.png";
    public static final String HUD_BTN_MAGIC_BOOK  = DIR_UI_HUD + "btn_magic_book.png";
    public static final String HUD_AVATAR_FRAME    = DIR_UI_HUD + "avatar_frame.png";
    public static final String HUD_BTN_PLANT       = DIR_UI_HUD + "btn_plant.png";
    public static final String HUD_BTN_UPGRADE     = DIR_UI_HUD + "btn_upgrade.png";
    public static final String HUD_BTN_DIG         = DIR_UI_HUD + "btn_dig.png";

    // =========================================================================
    // UI - GACHA
    // =========================================================================
    public static final String GACHA_BUTTON        = DIR_UI_GACHA + "button.png";

    // =========================================================================
    // UI - SAVELOAD (base paths without ext)
    // =========================================================================
    public static final String SAVELOAD_BG         = DIR_UI_SAVELOAD + "bg_saveload";
    public static final String SAVELOAD_TITLE_SAVE = DIR_UI_SAVELOAD + "title_save";
    public static final String SAVELOAD_TITLE_LOAD = DIR_UI_SAVELOAD + "title_load";
    public static final String SAVELOAD_SLOT_CARD  = DIR_UI_SAVELOAD + "slot_card";
    public static final String SAVELOAD_SLOT_EMPTY = DIR_UI_SAVELOAD + "slot_empty";
    public static final String SAVELOAD_BTN_BACK   = DIR_UI_SAVELOAD + "btn_back";

    // =========================================================================
    // HELPER METHODS FOR PARAMETERIZED ASSETS
    // =========================================================================
    public static String mapDir(int elementId) {
        if (elementId == 0) return DIR_MAP_TEMPLE;
        ElementType element = ElementType.fromId(elementId);
        return element != null ? element.getMapFolder() : DIR_MAP_WIND;
    }

    public static String plant(int elementId, int level) {
        return mapDir(elementId) + "plant_lv" + level + ".png";
    }

    public static String islandBarrenBase(int islandId) {
        return mapDir(islandId) + "map" + islandId + "_island_barren";
    }

    public static String templeEnd(int stage) {
        return DIR_MAP_TEMPLE + "temple_end" + stage + ".png";
    }

    public static String avatarFull(String avatarId) {
        return DIR_AVATARS + avatarId + ".png";
    }

    public static String avatarChibi(String avatarId) {
        return DIR_AVATARS + avatarId + "_chibi.png";
    }

    public static String seed(int elementId) {
        return DIR_UI_GACHA + "seed_" + elementId + ".png";
    }

    public static String storyScene(int index) {
        return DIR_SCENES_STORY + "scene" + index + ".jpg";
    }

    public static String unlockMapScene(int islandId) {
        return DIR_SCENES_STORY + "unlock_map" + islandId + ".jpg";
    }

    public static String endingBg(int stage) {
        return DIR_SCENES_ENDING + "end" + stage + ".png";
    }

    public static String planet(int index) {
        return DIR_UI_COMMON + "planet_" + index + ".png";
    }

    public static String avatarMenuBase(String baseName) {
        return DIR_UI_AVATAR_MENU + baseName;
    }
}
