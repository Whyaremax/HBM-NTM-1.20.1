package com.hbm_m.recipe;
public final class HydrotreatingProcess {
    private HydrotreatingProcess(){}
    public static boolean isDue(long epoch,long previous){return epoch>=0&&epoch>previous&&epoch%2==0;}
    public static int capacity(int tank){return tank==0||tank==1?64000:tank==2||tank==3?24000:0;}
}
