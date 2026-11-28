package com.hbm_m.recipe;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class AshCaptureMathTest {
    @Test void bothSourceProductsComeFromTheSameEightThousandSmoke(){var result=AshCaptureMath.quote(0,0,8000);assertEquals(4,result.flyItems());assertEquals(1,result.sootItems());assertEquals(0,result.flyRemainder());assertEquals(0,result.sootRemainder());}
    @Test void splitInputAndReloadedRemaindersHaveTheSameExactInvoice(){var first=AshCaptureMath.quote(0,0,3333);var second=AshCaptureMath.quote(first.flyRemainder(),first.sootRemainder(),4667);assertEquals(4,first.flyItems()+second.flyItems());assertEquals(1,first.sootItems()+second.sootItems());assertEquals(0,second.flyRemainder());assertEquals(0,second.sootRemainder());}
    @Test void maxBatchAndResiduesRemainBoundedWithoutCounterOverflow(){var quote=AshCaptureMath.quote(1999,7999,AshCaptureMath.MAX_BATCH);assertTrue(quote.flyRemainder()<2000&&quote.sootRemainder()<8000);assertEquals(500,quote.flyItems());assertEquals(125,quote.sootItems());}
    @Test void malformedOrUnboundedAmountsNeverBecomeFreeCurrentCredits(){assertThrows(IllegalArgumentException.class,()->AshCaptureMath.quote(-1,0,1));assertThrows(IllegalArgumentException.class,()->AshCaptureMath.quote(0,8000,1));assertThrows(IllegalArgumentException.class,()->AshCaptureMath.quote(0,0,Integer.MAX_VALUE));}
}

