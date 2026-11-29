package io.github.neuronsarealsocool.lanaudio;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.*;
import android.os.Build;
import android.os.Bundle;
import java.util.Map;

/** Receiver dispatch contract on the real device without rebooting or starting audio. */
public final class BootStartupInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Context target=getTargetContext();SharedPreferences prefs=StartupPreferences.get(target);
        Map<String,?> saved=prefs.getAll();Bundle result=new Bundle();int resultCode=Activity.RESULT_OK;
        try {
            prefs.edit().clear().commit();
            check(!StartupPreferences.enabled(target),"Fresh boot opt-in must be off");
            if(Build.VERSION.SDK_INT>=24)check(StartupPreferences.storageContext(target).isDeviceProtectedStorage(),"Boot prefs must be available before unlock");
            RecordingContext recording=new RecordingContext(target);BootReceiver receiver=new BootReceiver();
            receiver.onReceive(recording,new Intent(Intent.ACTION_BOOT_COMPLETED));
            check(recording.calls==0,"Disabled receiver started a service");
            StartupPreferences.setEnabled(target,true,"192.0.2.10");
            receiver.onReceive(recording,new Intent("unrelated.action"));
            check(recording.calls==0,"Unrelated broadcast started a service");
            receiver.onReceive(recording,new Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED));
            if(BootPolicy.supported(Build.VERSION.SDK_INT)) {
                check(recording.calls==1,"Enabled boot did not dispatch exactly one service start");
                check("192.0.2.10".equals(recording.last.getStringExtra("sender")),"Sender restriction was not preserved");
                check("BOOT_START".equals(recording.last.getAction()),"Missing boot start action");
                receiver.onReceive(recording,new Intent(Intent.ACTION_BOOT_COMPLETED));
                if(Build.VERSION.SDK_INT>=24)check(recording.calls==1,"Unlock duplicated a boot start");
            }else check(recording.calls==0,"Unsupported Android version attempted a boot start");
            StartupPreferences.setEnabled(target,false,"");
            int previous=recording.calls;receiver.onReceive(recording,new Intent(Intent.ACTION_BOOT_COMPLETED));
            check(recording.calls==previous,"Disabling opt-in was ignored");
            result.putString("stream","PASS: opt-in default, direct-boot storage, sender filter, service dispatch, duplicate boot and disable checks\n");
        }catch(Throwable failure){resultCode=Activity.RESULT_CANCELED;result.putString("stream","FAIL: "+failure+"\n");}
        finally {
            SharedPreferences.Editor restore=prefs.edit().clear();
            for(Map.Entry<String,?> item:saved.entrySet()) {
                Object value=item.getValue();
                if(value instanceof Boolean)restore.putBoolean(item.getKey(),(Boolean)value);
                else if(value instanceof Integer)restore.putInt(item.getKey(),(Integer)value);
                else if(value instanceof String)restore.putString(item.getKey(),(String)value);
            }
            restore.commit();
        }
        finish(resultCode,result);
    }
    private void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static final class RecordingContext extends ContextWrapper {
        int calls;Intent last;
        RecordingContext(Context context){super(context);}
        @Override public ComponentName startForegroundService(Intent service){calls++;last=service;return new ComponentName(this,PlaybackService.class);}
        @Override public ComponentName startService(Intent service){calls++;last=service;return new ComponentName(this,PlaybackService.class);}
    }
}
