package com.hbm_m.blockentity.machines.icf;
/** Bounded exact integer source quantities; no registry/client initialization. */
public final class IcfThermalProcess {
    public static final long MAX_HEAT=1_000_000_000_000L,MAX_RAW_HEAT=10*MAX_HEAT;
    private IcfThermalProcess(){}
    public static int stellarForHeat(long heat){if(heat<=0)return 0;long safe=Math.min(MAX_RAW_HEAT,heat);return(int)((safe*10+MAX_HEAT-1)/MAX_HEAT);}
    public static long passive(long heat){return Math.min(MAX_HEAT,Math.max(0,Math.min(MAX_RAW_HEAT,heat))*999/1000);}
    public static long heatLimitedCycles(long heat,int heatPerCycle,double efficiency){if(heat<=0||heatPerCycle<=0||!Double.isFinite(efficiency)||efficiency<=0)return 0;double cycles=Math.min(heat/4D/heatPerCycle*efficiency,(double)heat/heatPerCycle);return(long)Math.max(0,Math.min(Long.MAX_VALUE,cycles));}
}
