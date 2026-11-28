package com.hbm_m.recipe;

import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * A crucible alloying reaction: combines several molten materials held
 * simultaneously in the crucible's pool into one or more different molten
 * outputs. Direct port of the 1.7.10 {@code CrucibleRecipe} concept
 * (input MaterialStack[] + output MaterialStack[]), minus the item-based
 * icon/JEI bookkeeping which lives in {@link CrucibleAlloyingRecipe} instead.
 */
public class MoltenAlloyRecipe {

    public final String name;
    /** Ticks between processing attempts — mirrors legacy {@code CrucibleRecipe.frequency}. */
    public final int frequency;
    public final MaterialStack[] inputs;
    public final MaterialStack[] outputs;
    private final Map<MaterialType,Long> inputNinths,outputNinths;
    private final int displayBatch;

    public MoltenAlloyRecipe(String name, int frequency, MaterialStack[] inputs, MaterialStack[] outputs) {
        this(name,frequency,quantities(inputs,9),quantities(outputs,9));
    }

    private MoltenAlloyRecipe(String name,int frequency,Map<MaterialType,Long> inputs,Map<MaterialType,Long> outputs) {
        if(name==null||name.isBlank()||frequency<1||inputs.isEmpty()||outputs.isEmpty())throw new IllegalArgumentException("Invalid alloy definition");
        this.name = name;
        this.frequency = frequency;
        this.inputNinths=Collections.unmodifiableMap(new EnumMap<>(inputs));
        this.outputNinths=Collections.unmodifiableMap(new EnumMap<>(outputs));
        long divisor=9;
        for(long value:inputs.values())divisor=gcd(divisor,value);
        for(long value:outputs.values())divisor=gcd(divisor,value);
        displayBatch=(int)(9/divisor);
        this.inputs=display(this.inputNinths);this.outputs=display(this.outputNinths);
    }

    /** One source nugget is exactly1000 ninth-mB, never the rounded111mB. */
    public static MoltenAlloyRecipe nuggets(String name,int frequency,MaterialStack[] inputs,MaterialStack[] outputs){
        return new MoltenAlloyRecipe(name,frequency,quantities(inputs,1000),quantities(outputs,1000));
    }
    private static Map<MaterialType,Long> quantities(MaterialStack[] values,long scale){
        var result=new EnumMap<MaterialType,Long>(MaterialType.class);
        if(values==null)throw new IllegalArgumentException("Missing alloy quantities");
        for(var value:values){if(value==null||value.type==null||value.amount<=0)throw new IllegalArgumentException("Invalid alloy quantity");result.merge(value.type,Math.multiplyExact(value.amount,scale),Math::addExact);}
        return result;
    }
    private MaterialStack[] display(Map<MaterialType,Long> values){return values.entrySet().stream().map(entry->new MaterialStack(entry.getKey(),Math.toIntExact(Math.multiplyExact(entry.getValue(),displayBatch)/9))).toArray(MaterialStack[]::new);}
    private static long gcd(long a,long b){while(b!=0){long c=a%b;a=b;b=c;}return a;}
    public Map<MaterialType,Long> inputNinths(){return inputNinths;}
    public Map<MaterialType,Long> outputNinths(){return outputNinths;}
    public int displayBatch(){return displayBatch;}
    public MaterialStack[] displayInputs(){return display(inputNinths);}
    public MaterialStack[] displayOutputs(){return display(outputNinths);}
}
