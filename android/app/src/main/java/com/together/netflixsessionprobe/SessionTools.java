package com.together.netflixsessionprobe;

import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SessionTools {
    public static final String NETFLIX="com.netflix.mediaclient";
    private SessionTools() {}
    public static List<MediaController> sessions(Context context) {
        MediaSessionManager manager=(MediaSessionManager)context.getSystemService(Context.MEDIA_SESSION_SERVICE);
        List<MediaController> found=new ArrayList<>();
        if(manager==null)return found;
        for(MediaController c:manager.getActiveSessions(new ComponentName(context,MediaAccessService.class))) {
            if(NETFLIX.equals(c.getPackageName()))found.add(c);
        }
        return found;
    }
    public static MediaController singleLocal(Context context) {
        List<MediaController> list=sessions(context);
        if(list.size()!=1)return null;
        MediaController c=list.get(0);
        return local(c)?c:null;
    }
    public static boolean local(MediaController c) {
        return c!=null && c.getPlaybackInfo()!=null && c.getPlaybackInfo().getPlaybackType()==MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL;
    }
    public static long duration(MediaController c) {
        MediaMetadata m=c.getMetadata();return m!=null && m.containsKey(MediaMetadata.METADATA_KEY_DURATION)?m.getLong(MediaMetadata.METADATA_KEY_DURATION):-1;
    }
    public static long estimated(MediaController c) {
        PlaybackState p=c.getPlaybackState();if(p==null)return -1;
        return PlaybackMath.estimate(p.getPosition(),p.getLastPositionUpdateTime(),SystemClock.elapsedRealtime(),p.getPlaybackSpeed(),p.getState()==PlaybackState.STATE_PLAYING,duration(c));
    }
    public static String snapshot(MediaController c) {
        if(c==null)return "No unique local Netflix session";
        PlaybackState p=c.getPlaybackState();if(p==null)return "Netflix session present; playback state unavailable";
        long now=SystemClock.elapsedRealtime();long age=p.getLastPositionUpdateTime()>0?now-p.getLastPositionUpdateTime():-1;
        return String.format(Locale.ROOT,"State: %s\nRaw position: %s\nEstimated position: %s\nReported-state age: %s\nSpeed: %.2f · duration: %s\nAdvertised controls — Play: %s · Pause: %s · Seek: %s\nActions mask: %d",stateName(p.getState()),seconds(p.getPosition()),seconds(estimated(c)),age>=0?seconds(age):"unknown",p.getPlaybackSpeed(),seconds(duration(c)),yes(p.getActions(),PlaybackState.ACTION_PLAY),yes(p.getActions(),PlaybackState.ACTION_PAUSE),yes(p.getActions(),PlaybackState.ACTION_SEEK_TO),p.getActions());
    }
    private static String yes(long actions,long flag){return PlaybackMath.supports(actions,flag)?"yes":"no";}
    public static String seconds(long ms){return ms<0?"unknown":String.format(Locale.ROOT,"%.1f s",ms/1000.0);}
    public static String stateName(int n) {
        switch(n){case PlaybackState.STATE_PLAYING:return "playing";case PlaybackState.STATE_PAUSED:return "paused";case PlaybackState.STATE_BUFFERING:return "buffering";case PlaybackState.STATE_STOPPED:return "stopped";case PlaybackState.STATE_ERROR:return "error";case PlaybackState.STATE_CONNECTING:return "connecting";default:return "other ("+n+")";}
    }
    public static String command(MediaController c,String action) {
        if(c==null||!NETFLIX.equals(c.getPackageName())||!local(c))return "Not sent: no unique local Netflix session";
        PlaybackState p=c.getPlaybackState();if(p==null)return "Not sent: playback state unavailable";
        long required;
        switch(action){case "play":required=PlaybackState.ACTION_PLAY;break;case "pause":required=PlaybackState.ACTION_PAUSE;break;case "seek":required=PlaybackState.ACTION_SEEK_TO;break;default:return "Not sent: unknown command";}
        if(!PlaybackMath.supports(p.getActions(),required))return "Not sent: Netflix does not advertise "+action;
        if("play".equals(action))c.getTransportControls().play();
        else if("pause".equals(action))c.getTransportControls().pause();
        else {
            if(p.getState()==PlaybackState.STATE_PLAYING && (p.getLastPositionUpdateTime()<=0 || p.getLastPositionUpdateTime()>SystemClock.elapsedRealtime() || !Float.isFinite(p.getPlaybackSpeed())))return "Not sent: playback clock unavailable";
            long target=PlaybackMath.seekForward(estimated(c),duration(c));if(target<0)return "Not sent: position unknown";
            c.getTransportControls().seekTo(target);return "Requested seek to "+seconds(target)+"; check the episode";
        }
        return "Requested "+action+"; check the episode";
    }
}
