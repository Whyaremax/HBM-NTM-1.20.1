package com.hbm_m.recipe;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Exact immutable ItemICFPellet.EnumICFFuel source definitions; no inferred third-party hazards. */
public enum IcfFuel {
    HYDROGEN(0x4040FF,1,.85,1),
    DEUTERIUM(0x2828CB,1.25,1,1),
    TRITIUM(0x000092,1.5,1,1.05),
    HELIUM3(0xFFF09F,1.75,1,1.25),
    HELIUM4(0xFF9B60,2,1,1.5),
    LITHIUM(0xE9E9E9,1.25,.85,2),
    BERYLLIUM(0xA79D80,2,1,2.5),
    BORON(0x697F89,3,.5,3.5),
    CARBON(0x454545,2,1,5),
    OXYGEN(0xB4E2FF,1.25,1.5,7.5),
    SODIUM(0xDFE4E7,3,.75,8.75),
    CHLORINE(0xDAE598,2.5,1,9.25),
    CALCIUM(0xD2C7A9,3,1,9.75);

    public static final long BASE_DEPLETION=50_000_000_000L,BASE_IGNITION=10_000_000L;
    private final int color;
    private final double reactionMult,depletionSpeed,fusingDifficulty;
    IcfFuel(int color,double reactionMult,double depletionSpeed,double fusingDifficulty){
        if(color<0||color>0xFFFFFF||!Double.isFinite(reactionMult)||reactionMult<=0
                ||!Double.isFinite(depletionSpeed)||depletionSpeed<=0
                ||!Double.isFinite(fusingDifficulty)||fusingDifficulty<=0)throw new IllegalArgumentException("Invalid ICF source definition");
        this.color=color;this.reactionMult=reactionMult;this.depletionSpeed=depletionSpeed;this.fusingDifficulty=fusingDifficulty;
    }
    public String id(){return name().toLowerCase(Locale.ROOT);}
    public int color(){return color;}
    public double reactionMult(){return reactionMult;}
    public double depletionSpeed(){return depletionSpeed;}
    public double fusingDifficulty(){return fusingDifficulty;}
    public static Optional<IcfFuel> byId(String id){return Arrays.stream(values()).filter(f->f.id().equals(id)).findFirst();}
    public static long maxDepletion(IcfFuel first,IcfFuel second){
        // Preserve the source's two sequential long compound divisions, including integer truncation.
        long amount=BASE_DEPLETION;amount/=first.depletionSpeed;amount/=second.depletionSpeed;return amount;
    }
    public static long ignitionEnergy(IcfFuel first,IcfFuel second,boolean muon){
        long energy=BASE_IGNITION;energy*=first.fusingDifficulty*second.fusingDifficulty;
        return muon?energy/4:energy;
    }
    public static double reactivity(IcfFuel first,IcfFuel second){return first.reactionMult*second.reactionMult;}
}
