package com.hbm_m.particle.custom;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.ParticleGroup;
import net.minecraft.core.particles.SimpleParticleType;
import java.util.Optional;
/** Source ParticleCoolingTower motion/scale/fade; cosmetic only, never a pollution or hazard entity. */
public final class IndustrialVentParticle extends TextureSheetParticle{
 private static final ParticleGroup GROUP=new ParticleGroup(512);
 public static int smokeCreated,smokeRendered;private final int initialLife;
 private IndustrialVentParticle(ClientLevel level,double x,double y,double z,SpriteSet sprites){super(level,x,y,z);xd=yd=zd=0;hasPhysics=false;lifetime=(250+random.nextInt(50))/(net.minecraft.client.Minecraft.getInstance().options.particles().get()==net.minecraft.client.ParticleStatus.DECREASED?2:1);initialLife=lifetime;rCol=gCol=bCol=64F/255;alpha=.25F;quadSize=.75F+.75F*.75F;pickSprite(sprites);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeCreated++;}
 @Override public void tick(){xo=x;yo=y;zo=z;float fraction=(float)age/lifetime;alpha=.25F-fraction*.25F;quadSize=.75F+(float)Math.pow(3F*fraction-.75F,2);age++;if(yd<10)yd+=.01;xd+=random.nextGaussian()*.075*fraction;zd+=random.nextGaussian()*.075*fraction;xd+=.02*fraction;zd-=.01*fraction;if(age>=lifetime){remove();return;}move(xd,yd,zd);xd*=.925;yd*=.925;zd*=.925;}
 @Override public void render(com.mojang.blaze3d.vertex.VertexConsumer out,net.minecraft.client.Camera camera,float partial){super.render(out,camera,partial);if(Boolean.getBoolean("hbm_m.clientSmoke")){if(initialLife<125||initialLife>299||hasPhysics)throw new AssertionError("Industrial vent lost source quality-scaled lifetime/noncolliding behavior");smokeRendered++;}}
 @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
 @Override public Optional<ParticleGroup> getParticleGroup(){return Optional.of(GROUP);}
 public static final class Provider implements ParticleProvider<SimpleParticleType>{private final SpriteSet sprites;public Provider(SpriteSet sprites){this.sprites=sprites;}@Override public Particle createParticle(SimpleParticleType type,ClientLevel level,double x,double y,double z,double dx,double dy,double dz){return new IndustrialVentParticle(level,x,y,z,sprites);}}
}
