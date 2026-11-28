package com.hbm_m.inventory.menu;
import java.util.List;
/** Measured retained modernized256px artwork; NOT the differently positioned legacy Mixer PNG. */
public final class MixerLayout{
 public static final int WIDTH=176,HEIGHT=204,HEADER_CENTER=88,HEADER_WIDTH=136;
 public record Rect(int x,int y,int width,int height){
  public boolean contains(Rect r){return r.x>=x&&r.y>=y&&r.x+r.width<=x+width&&r.y+r.height<=y+height;}
  public Rect inset(){return new Rect(x+1,y+1,width-2,height-2);}
 }
 public static final Rect POWER_FRAME=new Rect(22,22,18,54),POWER=POWER_FRAME.inset();
 public static final List<Rect> TANK_FRAMES=List.of(new Rect(42,22,9,54),new Rect(51,22,9,54),new Rect(116,22,18,54));
 public static final List<Rect> TANKS=TANK_FRAMES.stream().map(Rect::inset).toList();
 public static final List<Rect> SLOT_FRAMES=List.of(new Rect(22,76,18,18),new Rect(42,76,18,18),new Rect(116,76,18,18),new Rect(136,22,18,18),new Rect(136,40,18,18));
 public static final List<Rect> SLOTS=SLOT_FRAMES.stream().map(Rect::inset).toList();
 public static final Rect PROGRESS=new Rect(62,36,52,44),AUTOMATIC=new Rect(62,22,12,12),RECOVERY=new Rect(138,77,14,14);
 private MixerLayout(){}
 public static boolean contained(){var panel=new Rect(15,1,146,99);if(!panel.contains(POWER)||!panel.contains(PROGRESS)||!panel.contains(RECOVERY))return false;for(int i=0;i<3;i++)if(!panel.contains(TANKS.get(i))||!TANK_FRAMES.get(i).inset().equals(TANKS.get(i)))return false;for(int i=0;i<5;i++)if(!panel.contains(SLOTS.get(i))||!SLOT_FRAMES.get(i).inset().equals(SLOTS.get(i)))return false;return true;}
}
