package com.hbm_m.item.industrial;

import java.util.Locale;

/** Original ItemWatzPellet's twelve profiles, including its smooth-square-root curves. */
public enum WatzFuelDefinition {
    SCHRABIDIUM(0x32FFFF,0x005C5C,2000,20,.01,1.5,10,false,0),
    HES(0x66DCD6,0x023933,1750,20,.005,1.25,15,false,0),
    MES(0xCBEADF,0x28473C,1500,15,.0025,1.15,15,false,0),
    LES(0xABB4A8,0x0C1105,1250,15,.00125,1,20,false,0),
    HEN(0xA6B2A6,0x030F03,0,10,.0005,100,10,true,0),
    MEU(0xC1C7BD,0x2B3227,0,10,.0005,75,10,true,0),
    MEP(0x9AA3A0,0x111A17,0,15,.0005,150,10,true,0),
    LEAD(0xA6A6B2,0x03030F,0,0,.0025,0,0,false,1),
    BORON(0xBDC8D2,0x29343E,0,0,.0025,0,0,false,2),
    DU(0xC1C7BD,0x2B3227,0,0,.0025,0,0,false,3),
    NQD(0x4B4B4B,0x121212,2000,20,.01,2,25,false,0),
    NQR(0x2D2D2D,0x0B0B0B,2500,30,.01,1.5,25,false,0);

    private final int light,dark,absorber;
    private final double passive,heatEmission,mudContent,burnCoefficient,fallFactor;
    private final boolean sqrtBurn;
    WatzFuelDefinition(int light,int dark,double passive,double heatEmission,double mudContent,double burnCoefficient,double fallFactor,boolean sqrtBurn,int absorber){
        this.light=light;this.dark=dark;this.passive=passive;this.heatEmission=heatEmission;
        // The original constructor halves the literal enum parameter.
        this.mudContent=mudContent/2D;this.burnCoefficient=burnCoefficient;this.fallFactor=fallFactor;this.sqrtBurn=sqrtBurn;this.absorber=absorber;
    }
    public String id(){return name().toLowerCase(Locale.ROOT);}
    public int colorLight(){return light;}
    public int colorDark(){return dark;}
    public double passive(){return passive;}
    public double heatEmission(){return heatEmission;}
    public double mudContent(){return mudContent;}
    public double yield(){return 500_000_000D;}
    /** FunctionSqrt delegates to BobMathUtil.squirt, not ordinary Math.sqrt. */
    public static double smoothSqrt(double x){return Math.sqrt(x+1D/((x+2D)*(x+2D)))-1D/(x+2D);}
    public double burn(double incomingFlux,double currentHeat){
        if(burnCoefficient==0||!Double.isFinite(incomingFlux)||incomingFlux<0||!Double.isFinite(currentHeat)||currentHeat<0)return 0;
        double raw=(sqrtBurn?smoothSqrt(incomingFlux):incomingFlux)*burnCoefficient;
        double divisor=smoothSqrt(currentHeat+fallFactor*fallFactor)/fallFactor;
        return raw/divisor;
    }
    public double absorb(double incomingFlux){
        if(!Double.isFinite(incomingFlux)||incomingFlux<0)return 0;
        return switch(absorber){case 1->smoothSqrt(incomingFlux)*10;case 2->incomingFlux*10;case 3->{double x=incomingFlux/100;yield x*x+1;}default->0;};
    }
}
