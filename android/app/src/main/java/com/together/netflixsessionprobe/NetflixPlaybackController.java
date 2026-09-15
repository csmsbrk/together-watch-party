package com.together.netflixsessionprobe;

import android.content.Context;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.SystemClock;

/** Production playback boundary. Netflix/Android details stop here. */
public final class NetflixPlaybackController implements PlaybackController {
    private final Context context;
    public NetflixPlaybackController(Context context){this.context=context.getApplicationContext();}
    private MediaController session(){return SessionTools.singleLocal(context);}

    @Override public PlaybackSnapshot getSnapshot(){
        MediaController c=session(); if(c==null)return null;
        PlaybackState p=c.getPlaybackState(); if(p==null)return null;
        long duration=SessionTools.duration(c), now=SystemClock.elapsedRealtime();
        long position=PlaybackMath.estimate(p.getPosition(),p.getLastPositionUpdateTime(),now,p.getPlaybackSpeed(),p.getState()==PlaybackState.STATE_PLAYING,duration);
        long actions=p.getActions();
        return new PlaybackSnapshot(mapState(p.getState()),position,duration>=0?duration:null,p.getPlaybackSpeed(),now,
            new PlaybackCapabilities(PlaybackMath.supports(actions,PlaybackState.ACTION_PLAY),PlaybackMath.supports(actions,PlaybackState.ACTION_PAUSE),PlaybackMath.supports(actions,PlaybackState.ACTION_SEEK_TO)));
    }
    @Override public CommandResult play(){return simple(PlaybackState.ACTION_PLAY,true);}
    @Override public CommandResult pause(){return simple(PlaybackState.ACTION_PAUSE,false);}
    private CommandResult simple(long required,boolean play){
        MediaController c=session(); if(c==null)return CommandResult.NO_SESSION;
        PlaybackState p=c.getPlaybackState(); if(p==null)return CommandResult.NO_SESSION;
        if(!PlaybackMath.supports(p.getActions(),required))return CommandResult.UNSUPPORTED;
        if(play)c.getTransportControls().play();else c.getTransportControls().pause();
        return CommandResult.DISPATCHED;
    }
    @Override public CommandResult seekTo(long requested){
        MediaController c=session(); if(c==null)return CommandResult.NO_SESSION;
        PlaybackState p=c.getPlaybackState(); if(p==null)return CommandResult.NO_SESSION;
        if(!PlaybackMath.supports(p.getActions(),PlaybackState.ACTION_SEEK_TO))return CommandResult.UNSUPPORTED;
        if(requested<0)return CommandResult.INVALID_POSITION;
        long duration=SessionTools.duration(c); long target=PlaybackMath.clampSeek(requested,duration);
        c.getTransportControls().seekTo(target); return CommandResult.DISPATCHED;
    }
    public static PlaybackStatus mapState(int state){
        switch(state){case PlaybackState.STATE_PLAYING:return PlaybackStatus.PLAYING;case PlaybackState.STATE_PAUSED:return PlaybackStatus.PAUSED;case PlaybackState.STATE_BUFFERING:case PlaybackState.STATE_CONNECTING:return PlaybackStatus.BUFFERING;case PlaybackState.STATE_STOPPED:return PlaybackStatus.STOPPED;default:return PlaybackStatus.UNKNOWN;}
    }
}
