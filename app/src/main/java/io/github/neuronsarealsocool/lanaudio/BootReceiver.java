package io.github.neuronsarealsocool.lanaudio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent) {
        if(intent==null)return;
        String action=intent.getAction();
        if(!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action))return;
        SharedPreferences preferences=StartupPreferences.get(context);
        int boot=-1;
        if(Build.VERSION.SDK_INT>=24) {
            boot=Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
        }
        if(!BootPolicy.shouldStart(preferences.getBoolean("enabled",false),Build.VERSION.SDK_INT,
                boot,preferences.getInt("last_started_boot",-1)))return;
        Intent service=new Intent(context,PlaybackService.class)
            .setAction("BOOT_START").putExtra("sender",preferences.getString("sender",""));
        try {
            if(Build.VERSION.SDK_INT>=26)context.startForegroundService(service);
            else context.startService(service);
            // LOCKED_BOOT_COMPLETED and BOOT_COMPLETED belong to the same boot.
            // A later unlock must not undo Stop or start a duplicate session.
            if(boot>=0)preferences.edit().putInt("last_started_boot",boot).apply();
            Log.i("LanAudio","BOOT_START_REQUESTED action="+action);
        } catch(IllegalStateException | SecurityException e) {
            // OEM policy can still reject a background start. Opening the app remains available.
            Log.w("LanAudio","BOOT_START_BLOCKED",e);
        }
    }
}
