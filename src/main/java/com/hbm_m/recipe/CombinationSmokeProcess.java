package com.hbm_m.recipe;

/** Source50mB/12mB-per-active-second emission, with a persisted paid-work clock.
 * Unlike the legacy world%20 gate, pausing cannot farm phase-aligned bursts. */
public final class CombinationSmokeProcess {
    public static final int CAPACITY=50,PER_INTERVAL=12,WORK_INTERVAL=20;
    public record State(int buffered,int workTicks,long generated,long extracted,long vented,long lastEpoch){
        public State {
            if(buffered<0||buffered>CAPACITY||workTicks<0||workTicks>=WORK_INTERVAL
                    ||generated<0||extracted<0||vented<0)
                throw new IllegalArgumentException("Invalid combination smoke ledger");
            try{if(Math.addExact(Math.addExact(extracted,vented),buffered)!=generated)
                throw new IllegalArgumentException("Unbalanced combination smoke ledger");}
            catch(ArithmeticException overflow){throw new IllegalArgumentException("Overflowed smoke ledger",overflow);}
        }
    }
    public static State empty(){return new State(0,0,0,0,0,Long.MIN_VALUE);}
    public static State paidEpoch(State state,long epoch){
        if(epoch<=state.lastEpoch())return state;
        int ticks=state.workTicks()+1;
        if(ticks<WORK_INTERVAL)return new State(state.buffered(),ticks,state.generated(),state.extracted(),state.vented(),epoch);
        int accepted=Math.min(PER_INTERVAL,CAPACITY-state.buffered());
        return new State(state.buffered()+accepted,0,Math.addExact(state.generated(),PER_INTERVAL),state.extracted(),
                Math.addExact(state.vented(),PER_INTERVAL-accepted),epoch);
    }
    public static State extract(State state,int amount){
        if(amount<0||amount>state.buffered())throw new IllegalArgumentException("Unpaid smoke extraction");
        return new State(state.buffered()-amount,state.workTicks(),state.generated(),Math.addExact(state.extracted(),amount),state.vented(),state.lastEpoch());
    }
    private CombinationSmokeProcess(){}
}
