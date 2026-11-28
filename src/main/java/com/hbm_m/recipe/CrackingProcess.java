package com.hbm_m.recipe;
/** Epoch arithmetic is independent of callback count and survives disk reload. */
public final class CrackingProcess {
    private CrackingProcess(){}
    public static boolean isDue(long epoch,long previous){return epoch>=0&&epoch>previous&&epoch%CrackingRecipes.DURATION==0;}
    public static int capacity(int tank){return switch(tank){case 0,2,3->4000;case 1->8000;case 4->800;default->0;};}
}
