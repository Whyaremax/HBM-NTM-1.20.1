package com.hbm_m.recipe;
public final class VacuumDistillProcess {
    private VacuumDistillProcess(){}
    public static boolean isDue(long epoch,long previous){return epoch>=0&&epoch>previous;}
    public static int capacity(int tank){return tank==0?64000:tank>0&&tank<5?24000:0;}
}
