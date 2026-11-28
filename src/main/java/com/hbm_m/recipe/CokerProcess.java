package com.hbm_m.recipe;
/** Registry-independent source heat and fuel arithmetic. */
public final class CokerProcess {
    public static final int PROCESS_TIME=20000,MAX_HEAT=100000;
    private CokerProcess(){}
    public static boolean isNewEpoch(long now,long previous){return now>=0&&now>previous;}
    public static int fuelAmount(long target,long energyPerBucket){
        if(target<=0||target>Long.MAX_VALUE/1000||energyPerBucket<=0)return 0;long n=target*1000/energyPerBucket;
        if(n>10000)n-=n%1000;else if(n>1000)n-=n%100;else if(n>100)n-=n%10;
        return n>0&&n<=16000?(int)n:0;
    }
    public static int pullRequest(int heat,long source){if(heat<0||heat>=MAX_HEAT||source<=heat)return 0;return (int)Math.min(MAX_HEAT-heat,(source-heat)/4+((source-heat)%4==0?0:1));}
    public static int idleHeat(int heat){return Math.max(0,heat-Math.max(heat/1000,1));}
    public static int burn(int heat){return Math.max(0,Math.min(MAX_HEAT,heat))/100;}
}
