package com.hbm_m.recipe;
/** Exact source Solidifier upgrade costs, bounded to the two installed upgrade types. */
public final class SolidifierProcess {
    private SolidifierProcess(){}
    public static int duration(int speed){return 100-25*Math.max(0,Math.min(3,speed));}
    public static long power(int speed,int power){return 250L*(Math.max(0,Math.min(3,speed))+1)/(Math.max(0,Math.min(3,power))+1);}
}

