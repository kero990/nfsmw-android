package com.nfsmw.android;

import android.content.Context;

import java.util.HashMap;
import java.util.Map;

/**
 * Text for the classes that hold no Context.
 *
 * SaveArchive and DriverArchive only touch files, so the host tests in tools/tests compile them without
 * Android; instead of a sentence they throw a stable token ("msg_save_too_big"), which the launcher turns
 * into the player's language here. Any other message is returned unchanged, so text that is already
 * localized (or a plain failure from the platform) is never touched.
 */
final class Text {
    /** Token → string resource. Kept explicit (not getIdentifier) so the resources cannot be shrunk away. */
    private static final Map<String, Integer> TOKENS = new HashMap<>();
    static {
        add("msg_save_bad_path", R.string.msg_save_bad_path);
        add("msg_save_zip_foreign", R.string.msg_save_zip_foreign);
        add("msg_save_zip_resources", R.string.msg_save_zip_resources);
        add("msg_save_read_folder", R.string.msg_save_read_folder);
        add("msg_save_no_links", R.string.msg_save_no_links);
        add("msg_save_too_big", R.string.msg_save_too_big);
        add("msg_save_zip_entries", R.string.msg_save_zip_entries);
        add("msg_save_zip_big", R.string.msg_save_zip_big);
        add("msg_save_folder_deep", R.string.msg_save_folder_deep);
        add("msg_save_too_many", R.string.msg_save_too_many);
        add("msg_save_too_large", R.string.msg_save_too_large);
        add("msg_save_no_dirs", R.string.msg_save_no_dirs);
        add("msg_save_unknown_format", R.string.msg_save_unknown_format);
        add("msg_save_bad_table", R.string.msg_save_bad_table);
        add("msg_save_dup_table", R.string.msg_save_dup_table);
        add("msg_save_outside", R.string.msg_save_outside);
        add("msg_save_integrity", R.string.msg_save_integrity);
        add("msg_save_bad_user", R.string.msg_save_bad_user);
        add("msg_save_bad_recovery", R.string.msg_save_bad_recovery);
        add("msg_save_pending", R.string.msg_save_pending);
        add("msg_save_user_deep", R.string.msg_save_user_deep);
        add("msg_save_empty", R.string.msg_save_empty);
        add("msg_save_no_space", R.string.msg_save_no_space);
        add("msg_drv_zip_many", R.string.msg_drv_zip_many);
        add("msg_drv_zip_paths", R.string.msg_drv_zip_paths);
        add("msg_drv_mkdir", R.string.msg_drv_mkdir);
        add("msg_drv_zip_big", R.string.msg_drv_zip_big);
        add("msg_drv_not_arm64", R.string.msg_drv_not_arm64);
        add("msg_drv_link", R.string.msg_drv_link);
        add("msg_drv_delete", R.string.msg_drv_delete);
        add("msg_edition_not_compiled", R.string.msg_edition_not_compiled);
    }

    private static Context application;

    private Text() {}

    /** Called once, from DiagnosticsApplication, before any activity can ask for text. */
    static void install(Context context) {
        application = context.getApplicationContext();
    }

    static String get(int id) {
        Context context = application;
        return context == null ? "" : context.getString(id);
    }

    /**
     * A token thrown by the archive tools becomes text ("msg_drv_delete:libvulkan.so" passes the file name
     * on); everything else, including null and any message from the platform, is left alone.
     */
    static String message(String token) {
        if (token == null) return null;
        int split = token.indexOf(':');
        Integer id = TOKENS.get(split < 0 ? token : token.substring(0, split));
        Context context = application;
        if (id == null || context == null) return token;
        return split < 0 ? context.getString(id) : context.getString(id, token.substring(split + 1));
    }

    private static void add(String token, int id) {
        TOKENS.put(token, id);
    }
}
