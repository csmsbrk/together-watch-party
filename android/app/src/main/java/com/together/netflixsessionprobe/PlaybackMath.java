package com.together.netflixsessionprobe;
/** Pure calculation. An estimate is never treated as a measured Netflix position. */
public final class PlaybackMath {
    private PlaybackMath() {}
    public static long estimate(long raw,long updated,long now,float speed,boolean playing,long duration) {
        if(raw<0)return -1;
        double result=raw;
        if(playing && updated>0 && updated<=now && Float.isFinite(speed))result+=(now-updated)*(double)speed;
        result=Math.max(0,result);
        if(duration>0)result=Math.min(duration,result);
        return (long)Math.min(Long.MAX_VALUE,result);
    }
    public static long clampSeek(long requested,long duration) {
        if(requested<0)return -1;
        return duration>=0?Math.min(requested,duration):requested;
    }
    public static long seekForward(long position,long duration) {
        if(position<0)return -1;
        long target=position>Long.MAX_VALUE-10000?Long.MAX_VALUE:position+10000;
        return duration>0?Math.max(position,Math.min(Math.max(0,duration-1000),target)):target;
    }
    public static boolean supports(long actions,long required) { return (actions&required)==required; }
}
