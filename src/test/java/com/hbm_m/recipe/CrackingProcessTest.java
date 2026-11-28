package com.hbm_m.recipe;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class CrackingProcessTest {
    @Test void exactOriginalFeedSteamAndCoproductTiming(){assertEquals(100,CrackingRecipes.INPUT_AMOUNT);assertEquals(200,CrackingRecipes.STEAM_AMOUNT);assertEquals(2,CrackingRecipes.SPENT_AMOUNT);assertEquals(2,CrackingRecipes.MAX_BATCHES);assertEquals(5,CrackingRecipes.DURATION);}
    @Test void allTwelveRegistryIndependentSourceRowsPreserveTheirDistinctFractions(){assertEquals(12,CrackingRecipes.SourceRow.values().length);assertEquals(80,CrackingRecipes.SourceRow.OIL.leftAmount());assertEquals(20,CrackingRecipes.SourceRow.OIL.rightAmount());assertEquals(0,CrackingRecipes.SourceRow.KEROSENE.rightAmount());assertEquals("hbm_m:none",CrackingRecipes.SourceRow.KEROSENE.rightId());assertEquals(40,CrackingRecipes.SourceRow.REFORMATE.leftAmount());assertEquals(60,CrackingRecipes.SourceRow.REFORMATE.rightAmount());}
    @Test void distinctWorldEpochFenceCannotReplayOrOverflow(){assertTrue(CrackingProcess.isDue(0,Long.MIN_VALUE));assertFalse(CrackingProcess.isDue(0,0));assertFalse(CrackingProcess.isDue(5,10));assertFalse(CrackingProcess.isDue(6,5));assertTrue(CrackingProcess.isDue(10,5));assertFalse(CrackingProcess.isDue(-5,Long.MIN_VALUE));assertFalse(CrackingProcess.isDue(Long.MAX_VALUE,Long.MAX_VALUE));}
    @Test void realFiveTankCapacitiesRemainSourceBounded(){assertEquals(4000,CrackingProcess.capacity(0));assertEquals(8000,CrackingProcess.capacity(1));assertEquals(4000,CrackingProcess.capacity(2));assertEquals(4000,CrackingProcess.capacity(3));assertEquals(800,CrackingProcess.capacity(4));assertEquals(0,CrackingProcess.capacity(-1));assertEquals(0,CrackingProcess.capacity(Integer.MAX_VALUE));}
}
