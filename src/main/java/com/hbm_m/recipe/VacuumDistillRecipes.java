package com.hbm_m.recipe;
import java.util.List;
import com.hbm_m.inventory.fluid.ModFluids;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
/** Both original VacuumRefineryRecipes rows, per100mB pressure-two feed. */
public final class VacuumDistillRecipes {
    public static final int INPUT_AMOUNT=100,INPUT_PRESSURE=2,DURATION=1;public static final long POWER_PER_BATCH=10000;
    private VacuumDistillRecipes(){}
    public record Output(Fluid fluid,int amount,int pressure){public Output{if(!CompressorRecipes.validFluid(fluid)||amount<1||amount>24000||pressure!=0)throw new IllegalArgumentException("Invalid vacuum product");}}
    public record Entry(ResourceLocation id,Fluid input,int inputPressure,List<Output> outputs){public Entry{if(id==null||!id.getNamespace().equals("hbm_m")||!CompressorRecipes.validFluid(input)||inputPressure!=2||outputs.size()!=4)throw new IllegalArgumentException("Invalid source vacuum row");outputs=List.copyOf(outputs);}}
    private static Entry row(String name,Fluid input,Fluid gas){return new Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","vacuum_distill/"+name),input,2,List.of(new Output(ModFluids.HEAVYOIL_VACUUM.getSource(),40,0),new Output(ModFluids.REFORMATE.getSource(),25,0),new Output(ModFluids.LIGHTOIL_VACUUM.getSource(),20,0),new Output(gas,15,0)));}
    private static final class Defaults{static final List<Entry> ROWS=List.of(row("crude_oil",ModFluids.CRUDE_OIL.getSource(),ModFluids.SOURGAS.getSource()),row("oil_ds",ModFluids.OIL_DS.getSource(),ModFluids.REFORMGAS.getSource()));}
    public static List<Entry> all(){return Defaults.ROWS;}public static @Nullable Entry resolve(Fluid input){for(var row:all())if(row.input()==input)return row;return null;}public static @Nullable Entry get(Fluid input){return resolve(input);}
}
