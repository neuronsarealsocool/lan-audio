package io.github.neuronsarealsocool.lanaudio;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

/** Only the opt-in and saved sender filter need to be available before first unlock. */
public final class StartupPreferences {
    private StartupPreferences() { }
    public static Context storageContext(Context context) {
        return Build.VERSION.SDK_INT>=24?context.createDeviceProtectedStorageContext():context;
    }
    public static SharedPreferences get(Context context) {
        return storageContext(context).getSharedPreferences("boot_startup",Context.MODE_PRIVATE);
    }
    public static boolean enabled(Context context) { return get(context).getBoolean("enabled",false); }
    public static void setEnabled(Context context,boolean enabled,String sender) {
        get(context).edit().putBoolean("enabled",enabled).putString("sender",sender).apply();
    }
    public static void saveSender(Context context,String sender) {
        get(context).edit().putString("sender",sender).apply();
    }
}
