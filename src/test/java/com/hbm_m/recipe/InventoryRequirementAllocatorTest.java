package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class InventoryRequirementAllocatorTest {
    @Test void overlappingRequirementsCannotDoubleSpend(){assertNull(InventoryRequirementAllocator.plan(new int[]{8},new int[]{8,8},new boolean[][]{{true,true}},1));}
    @Test void allocationReassignsBroadTagsToLeaveSpecificMaterial(){assertArrayEquals(new int[]{4,4},InventoryRequirementAllocator.plan(new int[]{4,4},new int[]{4,4},new boolean[][]{{true,true},{true,false}},1));}
    @Test void mixedAlternativesCombineWithoutRequiringOneStack(){assertArrayEquals(new int[]{2,2},InventoryRequirementAllocator.plan(new int[]{2,2},new int[]{4},new boolean[][]{{true},{true}},1));}
    @Test void maximumCraftCountUsesOneSharedSupply(){assertEquals(2,InventoryRequirementAllocator.maxCrafts(new int[]{10},new int[]{3,2},new boolean[][]{{true,true}},64));}
    @Test void zeroCraftsDoesNotWithdrawAnything(){assertArrayEquals(new int[]{0},InventoryRequirementAllocator.plan(new int[]{5},new int[]{3},new boolean[][]{{true}},0));}
    @Test void largeDemandDoesNotOverflow(){int[] bill=new int[64];java.util.Arrays.fill(bill,1_000_000);boolean[][] matches=new boolean[1][64];java.util.Arrays.fill(matches[0],true);assertNull(InventoryRequirementAllocator.plan(new int[]{Integer.MAX_VALUE},bill,matches,64));}
    @Test void malformedInputsFailClosed(){assertThrows(IllegalArgumentException.class,()->InventoryRequirementAllocator.plan(new int[]{1},new int[]{0},new boolean[][]{{true}},1));}
}
