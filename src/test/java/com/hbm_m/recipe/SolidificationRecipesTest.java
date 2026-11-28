package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SolidificationRecipesTest {
    @Test void staticSourceRowsRetainActualFluidQuantitiesAndOutputCounts(){
        assertEquals(20,SolidificationRecipes.SourceRow.values().length);
        assertEquals(100,SolidificationRecipes.BASE_DURATION);assertEquals(250,SolidificationRecipes.BASE_POWER);assertEquals(24000,SolidificationRecipes.TANK_CAPACITY);
        String[] inputs={"minecraft:water","minecraft:lava","hbm_m:mercury","hbm_m:biogas","hbm_m:salient","hbm_m:enderjuice","hbm_m:watz","hbm_m:redmud","hbm_m:sodium","hbm_m:lead","hbm_m:slop","hbm_m:crude_oil","hbm_m:crackoil","hbm_m:coaloil","hbm_m:heavyoil","hbm_m:heavyoil_vacuum","hbm_m:bitumen","hbm_m:coalcreosote","hbm_m:woodoil","hbm_m:lubricant"};
        int[] quantities={1000,1000,125,250,1280,100,1000,450,100,100,250,200,200,200,150,150,100,200,1000,100};
        int[] counts={1,1,1,4,8,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1};
        for(var row:SolidificationRecipes.SourceRow.values()){
            assertEquals(inputs[row.ordinal()],row.inputId());assertEquals(quantities[row.ordinal()],row.inputAmount());assertEquals(counts[row.ordinal()],row.outputCount());
        }
        assertEquals("hbm_m:mud_ingot",SolidificationRecipes.SourceRow.WATZ.outputId());
        assertEquals("hbm_m:powder_sodium",SolidificationRecipes.SourceRow.SODIUM.outputId());
    }
    @Test void finalSourceFuelAllowlistOverwritesBalefireAndNeverSubstitutesTarOrTinyMercury(){
        assertTrue(java.util.Arrays.stream(SolidificationRecipes.SourceRow.values()).noneMatch(row->row.inputId().equals("hbm_m:balefire")));
        assertEquals(27,SolidificationRecipes.FuelRow.values().length);
        assertEquals("hbm_m:nugget_mercury",SolidificationRecipes.SourceRow.MERCURY.outputId());
        assertEquals("hbm_m:crack_tar",SolidificationRecipes.SourceRow.CRACKOIL.outputId());
        assertEquals("hbm_m:paraffin_tar",SolidificationRecipes.SourceRow.LUBRICANT.outputId());
        assertEquals(24_000_000,SolidificationRecipes.FuelRow.BALEFIRE.targetTu());
        assertEquals("hbm_m:solid_fuel_bf",SolidificationRecipes.FuelRow.BALEFIRE.outputId());
        for(var row:SolidificationRecipes.FuelRow.values())if(row!=SolidificationRecipes.FuelRow.BALEFIRE){
            assertEquals(1_440_000,row.targetTu());assertEquals("hbm_m:solid_fuel",row.outputId());
        }
    }
    @Test void genuineCmbUsesExactSourceMagnetizedTungstenAndMudNotDurasteel(){
        MoltenAlloyRecipes.registerDefaults();
        var recipe=MoltenAlloyRecipes.getRecipes().stream().filter(row->row.name.equals("crucible.cmb")).findFirst().orElseThrow();
        assertEquals(3,recipe.frequency);assertEquals(2,recipe.inputNinths().size());
        assertEquals(6000L,recipe.inputNinths().get(com.hbm_m.inventory.material.MaterialType.MAGNETIZED_TUNGSTEN));
        assertEquals(3000L,recipe.inputNinths().get(com.hbm_m.inventory.material.MaterialType.MUD));
        assertEquals(9000L,recipe.outputNinths().get(com.hbm_m.inventory.material.MaterialType.CMB));
        assertFalse(recipe.inputNinths().containsKey(com.hbm_m.inventory.material.MaterialType.DURA_STEEL));
        assertEquals(44,com.hbm_m.inventory.material.MaterialType.MUD.id);
    }
}
