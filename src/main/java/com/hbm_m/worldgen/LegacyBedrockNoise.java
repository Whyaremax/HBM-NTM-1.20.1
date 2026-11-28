package com.hbm_m.worldgen;

import java.util.Random;

/**
 * The four unnormalised 2-D simplex octaves used by 1.7.10
 * NoiseGeneratorPerlin.func_151601_a. This is intentionally NOT modern
 * PerlinSimplexNoise: its normalisation changes HBM's ore-grade thresholds.
 * Immutable permutations and Java Random preserve the original seeded field.
 */
public final class LegacyBedrockNoise {
    private static final double SKEW=(Math.sqrt(3)-1)/2,UNSKEW=(3-Math.sqrt(3))/6;
    private static final int[][] GRADIENT={{1,1},{-1,1},{1,-1},{-1,-1},{1,0},{-1,0},{1,0},{-1,0},{0,1},{0,-1},{0,1},{0,-1}};
    private final int[][] permutations=new int[4][256];
    public LegacyBedrockNoise(long seed){
        var random=new Random(seed);
        for(var permutation:permutations){
            // Simplex's x/y/z offsets are unused by point sampling, but still
            // consume the same random values before each permutation.
            random.nextDouble();random.nextDouble();random.nextDouble();
            for(int i=0;i<256;i++)permutation[i]=i;
            for(int i=0;i<256;i++){int other=i+random.nextInt(256-i);int swap=permutation[i];permutation[i]=permutation[other];permutation[other]=swap;}
        }
    }
    private static int floor(double value){return value>0?(int)value:(int)value-1;}
    private static int perm(int[] table,int index){return table[index&255];}
    private static double corner(int[] permutation,int x,int z,double dx,double dz){
        double falloff=.5-dx*dx-dz*dz;if(falloff<0)return 0;
        var gradient=GRADIENT[perm(permutation,x+perm(permutation,z))%12];falloff*=falloff;
        return falloff*falloff*(gradient[0]*dx+gradient[1]*dz);
    }
    private static double simplex(int[] permutation,double x,double z){
        double skew=(x+z)*SKEW;int cellX=floor(x+skew),cellZ=floor(z+skew);
        double unskew=(cellX+cellZ)*UNSKEW;
        double dx=x-(cellX-unskew),dz=z-(cellZ-unskew);
        int stepX=dx>dz?1:0,stepZ=1-stepX;
        double first=corner(permutation,cellX,cellZ,dx,dz);
        double middle=corner(permutation,cellX+stepX,cellZ+stepZ,dx-stepX+UNSKEW,dz-stepZ+UNSKEW);
        double last=corner(permutation,cellX+1,cellZ+1,dx-1+2*UNSKEW,dz-1+2*UNSKEW);
        return 70*(first+middle+last);
    }
    public double value(double x,double z){
        double sum=0,frequency=1;
        for(var permutation:permutations){sum+=simplex(permutation,x*frequency,z*frequency)/frequency;frequency/=2;}
        return sum;
    }
}
