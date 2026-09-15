package com.together.netflixsessionprobe;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Diagnostic harness for PlaybackController v0.1. */
public class MainActivity extends Activity {
    private static final long COMMAND_OBSERVE_DELAY_MS=1200;
    private static final long SEEK_SAMPLE_INTERVAL_MS=500;
    private static final int SEEK_SAMPLE_COUNT=6;
    private static final long SEEK_TOLERANCE_MS=2500;

    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout body; private TextView status,details,last;
    private Button play,pause,minus,plus,refresh;
    private NetflixPlaybackController controller;
    private final Runnable tick=new Runnable(){public void run(){refresh();handler.postDelayed(this,2000);}};

    @Override public void onCreate(Bundle state){
        super.onCreate(state); controller=new NetflixPlaybackController(this);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(28),dp(20),dp(32));scroll.addView(body);setContentView(scroll);
        TextView heading=label("Together · Netflix Playback Controller 0.1");heading.setTextSize(24);
        label("Milestone 1 diagnostic harness. Netflix remains the video/login/DRM app; Together only uses Android's public media-session controls. No networking or sync yet.");
        button("Media access settings",this::openSettings); button("Open Netflix",this::openNetflix);
        refresh=button("Refresh",this::refresh); status=label(""); details=label("");details.setTextIsSelectable(true);
        play=button("Play",()->runCommand("PLAY",()->controller.play(),null));
        pause=button("Pause",()->runCommand("PAUSE",()->controller.pause(),null));
        minus=button("Seek -10s",()->seekBy(-10000)); plus=button("Seek +10s",()->seekBy(10000));
        last=label("Last command: none");last.setTextIsSelectable(true);
        label("DISPATCHED means Android accepted the request; it does not prove Netflix changed. Play/pause are checked after a short delay. Seek is sampled for up to 3 seconds so delayed MediaSession position updates do not create a false failure.");
    }
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(15);t.setTextColor(Color.rgb(35,35,42));t.setPadding(0,dp(8),0,dp(8));body.addView(t);return t;}
    private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());body.addView(b);return b;}
    private boolean enabled(){ComponentName component=new ComponentName(this,MediaAccessService.class);if(Build.VERSION.SDK_INT>=27)return ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).isNotificationListenerAccessGranted(component);String raw=Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");return raw!=null&&raw.contains(component.flattenToString());}
    private void openSettings(){try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(RuntimeException e){last.setText("Could not open settings: "+e.getClass().getSimpleName());}}
    private void openNetflix(){Intent i=getPackageManager().getLaunchIntentForPackage(SessionTools.NETFLIX);if(i==null){last.setText("Netflix app not found");return;}startActivity(i);}
    private String fmt(long ms){return ms<0?"unknown":String.format(Locale.ROOT,"%.3f s",ms/1000.0);}
    private String snapshotText(PlaybackSnapshot s){if(s==null)return "Playback state unavailable";return "State: "+s.state+"\nPosition: "+fmt(s.positionMs)+"\nDuration: "+(s.durationMs==null?"unknown":fmt(s.durationMs))+"\nSpeed: "+String.format(Locale.ROOT,"%.2f",s.playbackSpeed)+"\nCan Play: "+s.capabilities.canPlay+"\nCan Pause: "+s.capabilities.canPause+"\nCan Seek: "+s.capabilities.canSeek;}
    private void refresh(){if(status==null)return;boolean access=enabled();PlaybackSnapshot s=null;try{if(access)s=controller.getSnapshot();}catch(RuntimeException ignored){}status.setText(!access?"Session: Media access off":s==null?"Session: Not connected":"Session: Connected");details.setText(!access?"Enable notification access first.":snapshotText(s));boolean idle=s!=null;play.setEnabled(idle&&s.capabilities.canPlay);pause.setEnabled(idle&&s.capabilities.canPause);minus.setEnabled(idle&&s.capabilities.canSeek&&s.positionMs>=0);plus.setEnabled(idle&&s.capabilities.canSeek&&s.positionMs>=0);}
    private interface CommandCall { CommandResult run(); }
    private void seekBy(long delta){PlaybackSnapshot before=controller.getSnapshot();if(before==null){last.setText("SEEK: NO_SESSION");return;}long target=before.positionMs+delta;if(target<0)target=0;final long requested=target;runCommand("SEEK → "+fmt(requested),()->controller.seekTo(requested),requested);}
    private void runCommand(String name,CommandCall call,Long seekTarget){
        final PlaybackSnapshot before=controller.getSnapshot();final CommandResult result;
        try{result=call.run();}catch(RuntimeException e){last.setText(name+"\nCommand exception: "+e.getClass().getSimpleName());return;}
        last.setText(name+"\nDispatch: "+result+"\nBefore: "+summary(before)+"\nObserved: pending...");refresh();
        if(result!=CommandResult.DISPATCHED)return;
        if(seekTarget!=null){observeSeek(name,result,before,seekTarget);return;}
        handler.postDelayed(()->{PlaybackSnapshot after=controller.getSnapshot();boolean success=observed(name,before,after,null);last.setText(name+"\nDispatch: "+result+"\nBefore: "+summary(before)+"\nAfter: "+summary(after)+"\nObserved: "+(success?"OBSERVED_SUCCESS":"OBSERVED_NO_CHANGE"));refresh();},COMMAND_OBSERVE_DELAY_MS);
    }
    private void observeSeek(String name,CommandResult result,PlaybackSnapshot before,long target){
        List<String> samples=new ArrayList<>();
        sampleSeek(name,result,before,target,samples,0);
    }
    private void sampleSeek(String name,CommandResult result,PlaybackSnapshot before,long target,List<String> samples,int index){
        handler.postDelayed(()->{
            PlaybackSnapshot current=controller.getSnapshot();
            long error=current==null||current.positionMs<0?Long.MAX_VALUE:Math.abs(current.positionMs-target);
            samples.add((index+1)+": "+summary(current)+(error==Long.MAX_VALUE?"":" (target error "+fmt(error)+")"));
            boolean success=error<=SEEK_TOLERANCE_MS;
            if(success||index+1>=SEEK_SAMPLE_COUNT){
                last.setText(name+"\nDispatch: "+result+"\nBefore: "+summary(before)+"\nTarget: "+fmt(target)+"\nSamples:\n"+join(samples)+"\nObserved: "+(success?"OBSERVED_SUCCESS":"OBSERVED_NO_CHANGE"));
                refresh();
            }else sampleSeek(name,result,before,target,samples,index+1);
        },SEEK_SAMPLE_INTERVAL_MS);
    }
    private String join(List<String> values){StringBuilder b=new StringBuilder();for(String value:values){if(b.length()>0)b.append('\n');b.append(value);}return b.toString();}
    private boolean observed(String name,PlaybackSnapshot before,PlaybackSnapshot after,Long target){if(after==null)return false;if(name.startsWith("PLAY"))return after.state==PlaybackStatus.PLAYING;if(name.startsWith("PAUSE"))return after.state==PlaybackStatus.PAUSED;if(target!=null&&after.positionMs>=0)return Math.abs(after.positionMs-target)<=SEEK_TOLERANCE_MS;return before!=null&&after.positionMs!=before.positionMs;}
    private String summary(PlaybackSnapshot s){return s==null?"unavailable":s.state+" @ "+fmt(s.positionMs);}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
}
