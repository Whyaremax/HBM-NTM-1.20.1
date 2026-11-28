package com.hbm_m.recipe;
public final class ReformingProcess {
    private ReformingProcess(){}
    public static boolean isNewEpoch(long now,long previous){return now>=0&&now>previous;}
    public static int capacity(int tank){return tank==0?64000:tank>0&&tank<4?24000:0;}
}
