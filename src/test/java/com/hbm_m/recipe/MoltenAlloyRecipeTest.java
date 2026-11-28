package com.hbm_m.recipe;

import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MoltenAlloyRecipeTest {
    private static MaterialStack[] one(MaterialType material,int amount){return new MaterialStack[]{new MaterialStack(material,amount)};}
    @Test void nuggetsRetainTheirNinthRatherThanFlooringTo111Mb(){
        var row=MoltenAlloyRecipe.nuggets("test",3,one(MaterialType.COPPER,1),one(MaterialType.BSCCO,9));
        assertEquals(1000L,row.inputNinths().get(MaterialType.COPPER));
        assertEquals(9000L,row.outputNinths().get(MaterialType.BSCCO));
        assertEquals(9,row.displayBatch());
        assertEquals(1000,row.displayInputs()[0].amount);
        assertEquals(9000,row.displayOutputs()[0].amount);
    }
    @Test void oldWholeMbConstructorKeepsItsExactContract(){
        var row=new MoltenAlloyRecipe("legacy",1,one(MaterialType.COPPER,111),one(MaterialType.BSCCO,222));
        assertEquals(999L,row.inputNinths().get(MaterialType.COPPER));assertEquals(1,row.displayBatch());
        assertEquals(111,row.displayInputs()[0].amount);
    }
    @Test void duplicateInputsMergeAndPublishedSnapshotsCannotRewriteTransactions(){
        var row=MoltenAlloyRecipe.nuggets("test",3,new MaterialStack[]{new MaterialStack(MaterialType.COPPER,1),new MaterialStack(MaterialType.COPPER,2)},one(MaterialType.BSCCO,9));
        assertEquals(3000L,row.inputNinths().get(MaterialType.COPPER));
        row.inputs[0].amount=1;row.outputs[0].amount=1;row.displayInputs()[0].amount=7;
        assertEquals(3000L,row.inputNinths().get(MaterialType.COPPER));assertEquals(3,row.displayBatch());assertEquals(1000,row.displayInputs()[0].amount);
        assertThrows(UnsupportedOperationException.class,()->row.inputNinths().put(MaterialType.COPPER,0L));
    }
    @Test void invalidDefinitionsCannotBecomeFreeOrSilentReactions(){
        assertThrows(IllegalArgumentException.class,()->MoltenAlloyRecipe.nuggets("",1,one(MaterialType.COPPER,1),one(MaterialType.BSCCO,9)));
        assertThrows(IllegalArgumentException.class,()->MoltenAlloyRecipe.nuggets("a",0,one(MaterialType.COPPER,1),one(MaterialType.BSCCO,9)));
        assertThrows(IllegalArgumentException.class,()->MoltenAlloyRecipe.nuggets("a",1,new MaterialStack[0],one(MaterialType.BSCCO,9)));
        assertThrows(IllegalArgumentException.class,()->MoltenAlloyRecipe.nuggets("a",1,one(MaterialType.COPPER,0),one(MaterialType.BSCCO,9)));
    }
}
