package com.hbm_m.item.tool;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BlowtorchItemTest {
    @Test void sourceCapacitiesAndSingleExactPaidWeldCreditAreBounded(){
        assertDoesNotThrow(()->new BlowtorchItem.State(4000,8000,16000,3000));
        assertDoesNotThrow(()->new BlowtorchItem.State(0,0,0,0));
        for(int credit:new int[]{Integer.MIN_VALUE,-1,1,2999,3001,Integer.MAX_VALUE})assertThrows(IllegalArgumentException.class,()->new BlowtorchItem.State(0,0,0,credit));
        assertThrows(IllegalArgumentException.class,()->new BlowtorchItem.State(4001,0,0,0));
        assertThrows(IllegalArgumentException.class,()->new BlowtorchItem.State(0,8001,0,0));
        assertThrows(IllegalArgumentException.class,()->new BlowtorchItem.State(0,0,16001,0));
    }
}
