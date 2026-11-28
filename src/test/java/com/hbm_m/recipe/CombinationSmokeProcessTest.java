package com.hbm_m.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class CombinationSmokeProcessTest {
    @Test void distinctPaidEpochsNotWorldPhaseControlTheSourceRate(){
        var state=CombinationSmokeProcess.empty();
        for(int i=0;i<19;i++){state=CombinationSmokeProcess.paidEpoch(state,3L+i*23);assertEquals(0,state.buffered());}
        assertEquals(19,state.workTicks());
        var previous=state;assertSame(state,CombinationSmokeProcess.paidEpoch(state,state.lastEpoch()));
        assertSame(state,CombinationSmokeProcess.paidEpoch(state,state.lastEpoch()-1));
        state=CombinationSmokeProcess.paidEpoch(state,1000);
        assertEquals(12,state.buffered());assertEquals(12,state.generated());assertEquals(0,state.workTicks());
        assertEquals(19,previous.workTicks());
    }
    @Test void finiteBufferVentsOnlyExactOverflowWithoutCreatingExtraRecoverableSmoke(){
        var state=CombinationSmokeProcess.empty();for(int i=0;i<100;i++)state=CombinationSmokeProcess.paidEpoch(state,i);
        assertEquals(60,state.generated());assertEquals(50,state.buffered());assertEquals(10,state.vented());
        state=CombinationSmokeProcess.extract(state,17);assertEquals(33,state.buffered());assertEquals(17,state.extracted());
        assertEquals(state.generated(),state.buffered()+state.extracted()+state.vented());
        var before=state;assertThrows(IllegalArgumentException.class,()->CombinationSmokeProcess.extract(before,34));
        assertThrows(IllegalArgumentException.class,()->CombinationSmokeProcess.extract(before,-1));
    }
    @Test void malformedAndOverflowedSnapshotsCannotBecomeFreshSmoke(){
        assertThrows(IllegalArgumentException.class,()->new CombinationSmokeProcess.State(51,0,51,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new CombinationSmokeProcess.State(0,20,0,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new CombinationSmokeProcess.State(1,0,0,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new CombinationSmokeProcess.State(1,0,Long.MAX_VALUE,Long.MAX_VALUE,1,0));
    }
}
