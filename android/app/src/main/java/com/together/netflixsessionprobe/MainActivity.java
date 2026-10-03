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
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Diagnostic harness for playback plus Milestone 4 LAN transport. */
public class MainActivity extends Activity {
    private static final long COMMAND_OBSERVE_DELAY_MS=1200, SEEK_SAMPLE_INTERVAL_MS=500, SEEK_TOLERANCE_MS=2500;
    private static final int SEEK_SAMPLE_COUNT=6;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private long lastRemoteSequence=0;
    private LinearLayout body; private TextView status,details,last,lanState,remoteSnapshot; private EditText lanHost;
    private Button play,pause,minus,plus,refresh; private NetflixPlaybackController controller; private LanWebSocketClient lanClient;
    private final Runnable tick=new Runnable(){public void run(){refresh();handler.postDelayed(this,2000);}};

    @Override public void onCreate(Bundle state){
        super.onCreate(state); controller=new NetflixPlaybackController(this);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(28),dp(20),dp(32));scroll.addView(body);setContentView(scroll);
        TextView heading=label("Together · Netflix Playback Controller 0.2");heading.setTextSize(24);
        label("Milestone 4 LAN transport gate. Receiving a laptop snapshot is diagnostic only and will NOT control Netflix yet.");
        button("Media access settings",this::openSettings); button("Open Netflix",this::openNetflix); refresh=button("Refresh",this::refresh);
        status=label(""); details=label("");details.setTextIsSelectable(true);
        play=button("Play",()->runCommand("PLAY",()->controller.play(),null)); pause=button("Pause",()->runCommand("PAUSE",()->controller.pause(),null));
        minus=button("Seek -10s",()->seekBy(-10000)); plus=button("Seek +10s",()->seekBy(10000)); last=label("Last command: none");last.setTextIsSelectable(true);

        label("Laptop LAN IPv4 address (same Wi-Fi):"); lanHost=new EditText(this);lanHost.setHint("e.g. 192.168.1.20");lanHost.setSingleLine(true);body.addView(lanHost);
        button("Connect to laptop relay",this::connectLan); button("Disconnect LAN",()->{if(lanClient!=null)lanClient.close();lanState.setText("LAN: DISCONNECTED");});
        lanState=label("LAN: DISCONNECTED"); remoteSnapshot=label("Laptop snapshot: none");remoteSnapshot.setTextIsSelectable(true);
        label("First gate: start tools/lan-relay/server.js on the laptop, connect here using the laptop IPv4 address, then press SEND SNAPSHOT in the Netflix browser adapter. A received JSON envelope proves real laptop → Android transport.");
    }
    private void connectLan(){String host=lanHost.getText().toString().trim();if(host.isEmpty()){lanState.setText("LAN: enter laptop IPv4 first");return;}if(lanClient!=null)lanClient.close();lastRemoteSequence=0;lanClient=new LanWebSocketClient(new LanWebSocketClient.Listener(){public void onState(String s){handler.post(()->lanState.setText("LAN: "+s));}public void onText(String text){handler.post(()->receiveRemote(text));}});lanClient.connect(host,8765);}
    private void receiveRemote(String text){
        try{
            RemotePlaybackState remote=RemotePlaybackState.parse(text,"local-party-v0.1");
            if(remote.sequenceNumber<=lastRemoteSequence){lanState.setText("LAN: ignored duplicate/older snapshot");return;}
            lastRemoteSequence=remote.sequenceNumber;
            remoteSnapshot.setText("Laptop snapshot received:\n"+remote.diagnostic());
        }catch(Exception e){lanState.setText("LAN: rejected message - "+e.getMessage());}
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
    private interface CommandCall{CommandResult run();}
    private void seekBy(long delta){PlaybackSnapshot before=controller.getSnapshot();if(before==null){last.setText("SEEK: NO_SESSION");return;}long target=Math.max(0,before.positionMs+delta);final long requested=target;runCommand("SEEK → "+fmt(requested),()->controller.seekTo(requested),requested);}
    private void runCommand(String name,CommandCall call,Long seekTarget){final PlaybackSnapshot before=controller.getSnapshot();final CommandResult result;try{result=call.run();}catch(RuntimeException e){last.setText(name+"\nCommand exception: "+e.getClass().getSimpleName());return;}last.setText(name+"\nDispatch: "+result+"\nBefore: "+summary(before)+"\nObserved: pending...");refresh();if(result!=CommandResult.DISPATCHED)return;if(seekTarget!=null){sampleSeek(name,result,before,seekTarget,new ArrayList<>(),0);return;}handler.postDelayed(()->{PlaybackSnapshot after=controller.getSnapshot();boolean success=observed(name,after);last.setText(name+"\nDispatch: "+result+"\nBefore: "+summary(before)+"\nAfter: "+summary(after)+"\nObserved: "+(success?"OBSERVED_SUCCESS":"OBSERVED_NO_CHANGE"));refresh();},COMMAND_OBSERVE_DELAY_MS);}
    private void sampleSeek(String name,CommandResult result,PlaybackSnapshot before,long target,List<String> samples,int index){handler.postDelayed(()->{PlaybackSnapshot current=controller.getSnapshot();long error=current==null||current.positionMs<0?Long.MAX_VALUE:Math.abs(current.positionMs-target);samples.add((index+1)+": "+summary(current)+(error==Long.MAX_VALUE?"":" (target error "+fmt(error)+")"));boolean success=error<=SEEK_TOLERANCE_MS;if(success||index+1>=SEEK_SAMPLE_COUNT){last.setText(name+"\nDispatch: "+result+"\nBefore: "+summary(before)+"\nTarget: "+fmt(target)+"\nSamples:\n"+join(samples)+"\nObserved: "+(success?"OBSERVED_SUCCESS":"OBSERVED_NO_CHANGE"));refresh();}else sampleSeek(name,result,before,target,samples,index+1);},SEEK_SAMPLE_INTERVAL_MS);}
    private String join(List<String> values){StringBuilder b=new StringBuilder();for(String value:values){if(b.length()>0)b.append('\n');b.append(value);}return b.toString();}
    private boolean observed(String name,PlaybackSnapshot after){if(after==null)return false;if(name.startsWith("PLAY"))return after.state==PlaybackStatus.PLAYING;if(name.startsWith("PAUSE"))return after.state==PlaybackStatus.PAUSED;return true;}
    private String summary(PlaybackSnapshot s){return s==null?"unavailable":s.state+" @ "+fmt(s.positionMs);}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){if(lanClient!=null)lanClient.close();super.onDestroy();}
}

