package com.together.netflixsessionprobe;

import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.List;

/** User-enabled system binding for media sessions. Notification payloads are ignored. */
public class MediaAccessService extends NotificationListenerService {
    static MediaAccessService connected;
    static boolean running;
    static String testStatus="Timed test has not run";
    static final List<String> report=new ArrayList<>();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private MediaSession.Token pinnedToken;
    private long started;
    private static void note(String value){report.add(value);while(report.size()>40)report.remove(0);}
    @Override public void onListenerConnected(){connected=this;}
    @Override public void onListenerDisconnected(){cancel("Access disconnected; pending commands cancelled");if(connected==this)connected=null;}
    @Override public void onNotificationPosted(StatusBarNotification notification) { /* Do not read notification contents. */ }
    @Override public void onNotificationRemoved(StatusBarNotification notification) { /* Do not read notification contents. */ }
    public void startTest(MediaController c) {
        if(running)return;
        if(c==null||!SessionTools.NETFLIX.equals(c.getPackageName())||!SessionTools.local(c))return;
        handler.removeCallbacksAndMessages(null);report.clear();pinnedToken=c.getSessionToken();started=SystemClock.elapsedRealtime();running=true;
        testStatus="Scheduled: Pause at 8s, Play at 11s, Seek +10s at 14s. Return to Netflix now.";
        note("Explicitly started 18-second test on one local Netflix session");
        sample("Initial");
        handler.postDelayed(()->perform("pause",8000),8000);
        handler.postDelayed(()->sample("After pause"),9500);
        handler.postDelayed(()->perform("play",11000),11000);
        handler.postDelayed(()->sample("After play"),12500);
        handler.postDelayed(()->perform("seek",14000),14000);
        handler.postDelayed(()->sample("After seek"),16000);
        handler.postDelayed(()->{if(running){running=false;pinnedToken=null;testStatus="Test ended. Check what happened in Netflix and copy the report.";note("Test completed; delivery is not proof of playback response");}},18000);
    }
    private MediaController pinned() {
        for(MediaController c:SessionTools.sessions(this))if(c.getSessionToken().equals(pinnedToken)&&SessionTools.local(c))return c;
        return null;
    }
    private void perform(String action,long expected) {
        if(!running)return;
        long elapsed=SystemClock.elapsedRealtime()-started;
        if(elapsed>expected+2000){cancel("Test expired; delayed commands cancelled");return;}
        try {MediaController c=pinned();if(c==null){cancel("Netflix session ended or changed; test cancelled");return;}
            String result=SessionTools.command(c,action);testStatus=result;note(elapsed+"ms: "+result);
        }catch(SecurityException e){cancel("Media access revoked; test cancelled");}catch(RuntimeException e){cancel("Media command failed: "+e.getClass().getSimpleName());}
    }
    private void sample(String label) {
        if(!running)return;
        try{MediaController c=pinned();if(c==null){cancel("Netflix session ended or changed; test cancelled");return;}note(label+"\n"+SessionTools.snapshot(c));}
        catch(RuntimeException e){cancel("Session inspection unavailable: "+e.getClass().getSimpleName());}
    }
    public void cancel(String reason){handler.removeCallbacksAndMessages(null);if(running)note(reason);running=false;pinnedToken=null;testStatus=reason;}
    @Override public void onDestroy(){cancel("Listener stopped; pending commands cancelled");if(connected==this)connected=null;super.onDestroy();}
}
