package com.hbm_m.recipe;

/** Source ash mass ratios, with bounded exact integer residues and no random creation or overflowing counters. */
public final class AshCaptureMath {
    public static final int FLY_THRESHOLD=2000,SOOT_THRESHOLD=8000,MAX_BATCH=1000000;
    public record Capture(int accepted,int flyItems,int sootItems,int flyRemainder,int sootRemainder){}
    private AshCaptureMath(){}
    public static boolean validResidues(long fly,long soot){return fly>=0&&fly<FLY_THRESHOLD&&soot>=0&&soot<SOOT_THRESHOLD;}
    public static Capture quote(int fly,int soot,int accepted){
        if(!validResidues(fly,soot)||accepted<0||accepted>MAX_BATCH)throw new IllegalArgumentException("Invalid bounded ash capture");
        return new Capture(accepted,(fly+accepted)/FLY_THRESHOLD,(soot+accepted)/SOOT_THRESHOLD,(fly+accepted)%FLY_THRESHOLD,(soot+accepted)%SOOT_THRESHOLD);
    }
}

