package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.telegram.ui.ActionBar.Theme;

/**
 * Своё оформление у каждого аккаунта. Клиент хранит одно общее оформление; здесь запоминается,
 * чьё оно сейчас ("owner"), и при смене аккаунта оно сохраняется и заменяется на оформление нового.
 */
public class PikmiTheme {

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("pikmi_theme", Context.MODE_PRIVATE);
    }

    public static boolean isEnabled() {
        return prefs().getBoolean("enabled", true);
    }

    public static void setEnabled(boolean value) {
        // при выключении сохранённые профили забываются: все аккаунты получают текущее оформление
        SharedPreferences.Editor editor = prefs().edit();
        if (!value) {
            editor.clear();
        }
        editor.putBoolean("enabled", value).commit();
        sync();
    }

    /** Приводит оформление в соответствие с открытым аккаунтом. true — оно поменялось. */
    public static boolean sync() {
        try {
            if (!isEnabled()) {
                return false;
            }
            long user = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
            long owner = prefs().getLong("owner", 0);
            if (user == 0 || owner == user) {
                return false;
            }
            if (owner == 0) {
                prefs().edit().putLong("owner", user).commit();
                return false;
            }
            JSONObject current = Theme.pgCapture();
            if (current == null) {
                return false; // открыт предпросмотр темы, попробуем позже
            }
            prefs().edit().putString("p_" + owner, current.toString()).commit();
            String saved = prefs().getString("p_" + user, null);
            if (saved == null) {
                // новый аккаунт начинает с того оформления, что сейчас на экране
                prefs().edit().putString("p_" + user, current.toString()).putLong("owner", user).commit();
                return false;
            }
            prefs().edit().putLong("owner", user).commit();
            Theme.pgRestore(new JSONObject(saved));
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    /** Файл обоев нельзя удалять, пока он стоит у другого аккаунта. */
    public static boolean isWallpaperUsedElsewhere(String fileName) {
        if (fileName == null || fileName.length() == 0) {
            return false;
        }
        String own = "p_" + prefs().getLong("owner", 0);
        for (String key : prefs().getAll().keySet()) {
            if (key.startsWith("p_") && !key.equals(own) && prefs().getString(key, "").contains(fileName)) {
                return true;
            }
        }
        return false;
    }
}
