package com.hbm_m.client.render;
import com.hbm_m.blockentity.machines.fusion.MachineFusionPlasmaForgeBlockEntity;
import com.hbm_m.sound.ModSounds;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
/** Original ForgeArm state machines and independently repositioning ring, client-only. */
public final class PlasmaForgeAnimation{
    private final Random random;private long tick=Long.MIN_VALUE;private boolean processing;public final Arm striker=new Arm(false),jet=new Arm(true);
    private double ring,previousRing,ringTarget,ringSpeed;private int ringDelay;public long strokes;public final int timeOffset;
    public PlasmaForgeAnimation(long seed){random=new Random(seed);timeOffset=random.nextInt(30000);}
    public void update(MachineFusionPlasmaForgeBlockEntity be){long now=be.getLevel().getGameTime();if(tick==now)return;tick=now;processing=be.isActive();striker.update(be);jet.update(be);previousRing=ring;
        if(processing){if(ring!=ringTarget){double delta=Math.abs(ringTarget-ring);if(delta<=ringSpeed)ring=ringTarget;if(ringTarget>ring)ring+=ringSpeed;if(ringTarget<ring)ring-=ringSpeed;if(ringTarget==ring){double sub=ringTarget>=360?-360:360;ringTarget+=sub;ring+=sub;previousRing+=sub;ringDelay=100+random.nextInt(41);}}else{if(ringDelay>0)ringDelay--;if(ringDelay<=0){ringTarget+=(random.nextDouble()+1)*60*(random.nextBoolean()?-1:1);ringSpeed=2.5;}}}
    }
    public float ring(float partial){return(float)(previousRing+(ring-previousRing)*partial);}
    private enum State{REPOSITION,EXTEND1,EXTEND2,RETRACT1,RETRACT2,RETIRE}
    private static final double[][] STRIKER={{20,-30,-20,30},{45,-80,15,30},{30,-45,-10,30},{15,-20,-30,30},{0,10,-55,30}},JET={{10,45,-120},{20,45,-140},{0,30,-80},{0,40,-100},{30,50,-160}};
    public final class Arm{
        private final boolean isJet;private State state=State.RETIRE;private final double[] angle,previous,target,speed;private int delay;
        private Arm(boolean jet){isJet=jet;int count=jet?4:6;angle=new double[count];previous=new double[count];target=new double[count];speed=new double[count];for(int i=0;i<count;i++)speed[i]=i>4?.5:15;}
        public double[] positions(float partial){var result=new double[angle.length];for(int i=0;i<result.length;i++)result[i]=previous[i]+(angle[i]-previous[i])*partial;return result;}
        public boolean stableJet(){return processing&&isJet&&angle[2]==previous[2]&&angle[2]!=0;}
        private void choose(){var choice=(isJet?JET:STRIKER)[random.nextInt(5)];System.arraycopy(choice,0,target,0,choice.length);}
        private boolean move(){boolean moved=false;for(int i=0;i<angle.length;i++){if(angle[i]==target[i])continue;moved=true;double delta=Math.abs(angle[i]-target[i]);if(delta<=speed[i])angle[i]=target[i];else angle[i]+=angle[i]<target[i]?speed[i]:-speed[i];}return !moved;}
        private void strike(MachineFusionPlasmaForgeBlockEntity be){strokes++;Minecraft.getInstance().level.playLocalSound(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+1,be.getBlockPos().getZ()+.5,ModSounds.COMPRESSOR_STROKE.get(),SoundSource.BLOCKS,.25F,1.25F,false);}
        private void update(MachineFusionPlasmaForgeBlockEntity be){System.arraycopy(angle,0,previous,0,angle.length);if(!processing)state=State.RETIRE;if(state==State.RETIRE)delay=0;if(delay>0){delay--;return;}
            if(isJet){switch(state){case REPOSITION->{if(move()){delay=20+random.nextInt(3)*10;choose();}}case RETIRE->{java.util.Arrays.fill(target,0);if(move()){delay=10;state=State.REPOSITION;choose();}}default->{}}return;}
            switch(state){case REPOSITION->{if(move()){delay=5;state=State.EXTEND1;target[4]=.5;}}case EXTEND1->{if(move()){state=State.RETRACT1;target[4]=0;strike(be);}}case RETRACT1->{if(move()){state=State.EXTEND2;target[5]=.5;}}case EXTEND2->{if(move()){state=State.RETRACT2;target[5]=0;strike(be);}}case RETRACT2->{if(move()){if(random.nextInt(3)==0){delay=10;state=State.REPOSITION;choose();}else{delay=5;state=State.EXTEND1;target[4]=.5;}}}case RETIRE->{java.util.Arrays.fill(target,0);if(move()){delay=10;state=State.REPOSITION;choose();}}}
        }
    }
}
