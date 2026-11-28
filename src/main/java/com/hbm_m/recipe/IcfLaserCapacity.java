package com.hbm_m.recipe;

/** Original square-root capacitor/turbo scaling, without unbounded or negative counts. */
public final class IcfLaserCapacity {
    public static final int MAX_MEMBERS=1023;
    public static final long MAX_BUFFER=100_000_000_000L;
    private IcfLaserCapacity(){}
    public static long calculate(int capacitors,int turbochargers,long capacitorPower,long turboPower){
        if(capacitors<0||turbochargers<0||capacitors>MAX_MEMBERS||turbochargers>MAX_MEMBERS
                ||capacitors+turbochargers>MAX_MEMBERS||capacitorPower<1||capacitorPower>1_000_000_000L
                ||turboPower<1||turboPower>1_000_000_000L)throw new IllegalArgumentException("Invalid bounded ICF laser capacity");
        return Math.min(MAX_BUFFER,(long)(Math.sqrt(capacitors)*capacitorPower
                +Math.sqrt(Math.min(turbochargers,capacitors))*turboPower));
    }
}
