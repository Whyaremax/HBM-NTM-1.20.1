package com.hbm_m.inventory.menu;
import static org.junit.jupiter.api.Assertions.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
class MixerLayoutTest{
 @Test void fluidAndItemDrawsHaveOnePixelPaddingInsideMeasuredArtwork(){
  assertTrue(MixerLayout.contained());
  assertEquals(new MixerLayout.Rect(23,23,16,52),MixerLayout.POWER);
  assertEquals(new MixerLayout.Rect(43,23,7,52),MixerLayout.TANKS.get(0));
  assertEquals(new MixerLayout.Rect(52,23,7,52),MixerLayout.TANKS.get(1));
  assertEquals(new MixerLayout.Rect(117,23,16,52),MixerLayout.TANKS.get(2));
  assertEquals(new MixerLayout.Rect(43,77,16,16),MixerLayout.SLOTS.get(1));
  for(int i=0;i<3;i++)assertEquals(MixerLayout.TANK_FRAMES.get(i).inset(),MixerLayout.TANKS.get(i));
  for(int i=0;i<5;i++)assertEquals(MixerLayout.SLOT_FRAMES.get(i).inset(),MixerLayout.SLOTS.get(i));
 }
 @Test void legacyCoordinatesAreNotAcceptedAsCurrentArtworkCoordinates(){
  assertFalse(MixerLayout.TANK_FRAMES.get(2).contains(new MixerLayout.Rect(126,18,16,52)));
  assertFalse(MixerLayout.SLOT_FRAMES.get(1).contains(new MixerLayout.Rect(52,72,16,16)));
  assertFalse(MixerLayout.POWER_FRAME.contains(new MixerLayout.Rect(12,18,16,52)));
 }
 @Test void measuredFramesActuallyMatchTheRetainedPngBevelPixels()throws Exception{
  try(var stream=getClass().getResourceAsStream("/assets/hbm_m/textures/gui/processing/gui_mixer.png")){
   assertNotNull(stream,"Retained Mixer GUI artwork must be packaged");
   var image=ImageIO.read(stream);assertEquals(256,image.getWidth());assertEquals(256,image.getHeight());
   var frames=new java.util.ArrayList<MixerLayout.Rect>();frames.add(MixerLayout.POWER_FRAME);frames.addAll(MixerLayout.TANK_FRAMES);frames.addAll(MixerLayout.SLOT_FRAMES.subList(0,3));
   for(var f:frames){assertEquals(0xff44433f,image.getRGB(f.x(),f.y()),"Measured top-left frame bevel");assertEquals(0xff787770,image.getRGB(f.x()+1,f.y()+1),"Measured interior begins one pixel inward");assertEquals(0xffc7c1a3,image.getRGB(f.x()+f.width()-1,f.y()+1),"Right bevel must remain outside all fluid/item draws");assertEquals(0xffc7c1a3,image.getRGB(f.x()+1,f.y()+f.height()-1),"Bottom bevel must remain outside all fluid/item draws");}
  }
 }
 @Test void progressSpriteContourIsAlignedWithItsAuthoredMixerRotor()throws Exception{
  try(var stream=getClass().getResourceAsStream("/assets/hbm_m/textures/gui/processing/gui_mixer.png")){assertNotNull(stream);var image=ImageIO.read(stream);int highlights=0,shadows=0;var r=MixerLayout.PROGRESS;for(int y=0;y<r.height();y++)for(int x=0;x<r.width();x++){int sprite=image.getRGB(192+x,y);if(sprite==0xffc7c1a3){assertEquals(0xff44433f,image.getRGB(r.x()+x,r.y()+y));highlights++;}else if(sprite==0xff44433f){assertEquals(0xffc7c1a3,image.getRGB(r.x()+x,r.y()+y));shadows++;}}assertEquals(159,highlights);assertEquals(148,shadows);}
 }
}
