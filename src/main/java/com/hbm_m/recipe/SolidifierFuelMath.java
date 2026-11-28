package com.hbm_m.recipe;

/** Registry-independent original SolidificationRecipes.registerSFAuto arithmetic. */
public final class SolidifierFuelMath {
    public static final long NORMAL_TARGET_TU=1_440_000L, BALEFIRE_TARGET_TU=24_000_000L;
    private SolidifierFuelMath(){}
    /** Original 25% penalty and decimal rounding; zero for invalid/unprocessable traits.
     * Rejects extremely dense custom fuels when sub-mB rounding would create heat. */
    public static int inputAmount(long targetTu,long energyPerBucket,int tankCapacity){
        if(targetTu<=0||energyPerBucket<=0||tankCapacity<1||targetTu>Long.MAX_VALUE/1250L)return 0;
        long amount=targetTu*1250L/energyPerBucket;
        if(amount>10_000)amount-=amount%1000;
        else if(amount>1000)amount-=amount%100;
        else if(amount>100)amount-=amount%10;
        amount=Math.max(amount,1);
        if(amount>tankCapacity)return 0;
        long required=targetTu*1000L/energyPerBucket;
        if(targetTu*1000L%energyPerBucket!=0)required++;
        return amount<required?0:(int)amount;
    }
}
