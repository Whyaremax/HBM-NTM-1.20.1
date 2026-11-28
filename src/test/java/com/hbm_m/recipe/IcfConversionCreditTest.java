package com.hbm_m.recipe;

import com.hbm_m.item.tool.IcfComponentConversions.Credit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class IcfConversionCreditTest {
    @Test void onlyTheExactUnspentHalfBatchIsAValidCredit(){
        for(String material:new String[]{"steel","bismoid_bronze"}){
            assertEquals(0,new Credit(material,0).milliIngots());
            assertEquals(3000,new Credit(material,3000).milliIngots());
            for(int invalid:new int[]{Integer.MIN_VALUE,-1,1,2999,3001,6000,Integer.MAX_VALUE})
                assertThrows(IllegalArgumentException.class,()->new Credit(material,invalid));
        }
    }
    @Test void similarlyNamedOrForeignMaterialsCannotAcquireTypedCredit(){
        for(String invalid:new String[]{"bronze","bismuth","hbm_m:steel","STEEL","","carbon"})
            assertThrows(IllegalArgumentException.class,()->new Credit(invalid,3000));
        assertNotEquals(new Credit("steel",3000),new Credit("bismoid_bronze",3000));
    }
}
