package com.together.netflixsessionprobe;
public class PlaybackMathTest {
    static int checks;
    static void equal(long want,long got){checks++;if(want!=got)throw new AssertionError("Expected "+want+", got "+got);}
    public static void main(String[] args){
        equal(-1,PlaybackMath.estimate(-1,1000,4000,1,true,100000));
        equal(13000,PlaybackMath.estimate(10000,1000,4000,1,true,100000));
        equal(10000,PlaybackMath.estimate(10000,1000,4000,1,false,100000));
        equal(11500,PlaybackMath.estimate(10000,1000,4000,.5f,true,100000));
        equal(10000,PlaybackMath.estimate(10000,5000,4000,1,true,100000));
        equal(10000,PlaybackMath.estimate(10000,1000,4000,Float.NaN,true,100000));
        equal(11000,PlaybackMath.estimate(10000,1000,4000,1,true,11000));
        equal(-1,PlaybackMath.clampSeek(-1,100000));
        equal(0,PlaybackMath.clampSeek(0,100000));
        equal(50000,PlaybackMath.clampSeek(50000,100000));
        equal(100000,PlaybackMath.clampSeek(150000,100000));
        equal(150000,PlaybackMath.clampSeek(150000,-1));
        equal(-1,PlaybackMath.seekForward(-1,100000));
        equal(30000,PlaybackMath.seekForward(20000,100000));
        equal(99000,PlaybackMath.seekForward(95000,100000));
        equal(99500,PlaybackMath.seekForward(99500,100000));
        equal(Long.MAX_VALUE,PlaybackMath.seekForward(Long.MAX_VALUE-5,-1));
        equal(1,PlaybackMath.supports(4|8,8)?1:0);
        equal(0,PlaybackMath.supports(4,8)?1:0);
        System.out.println(checks+" playback calculation checks passed");
    }
}
