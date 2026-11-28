package com.hbm_m.inventory.menu;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class AshpitLayoutTest{
 @Test void originalFiveOutputInteriorsMatchActualUnchangedPng()throws Exception{try(var stream=getClass().getResourceAsStream("/assets/hbm_m/textures/gui/machine/gui_ashpit.png")){assertNotNull(stream);var image=javax.imageio.ImageIO.read(stream);for(int i=0;i<5;i++){int x=AshpitLayout.outputX(i),y=AshpitLayout.OUTPUT_Y;assertEquals(0xff1c1c1c,image.getRGB(x-1,y-1));assertEquals(0xff494949,image.getRGB(x,y));assertEquals(0xff868686,image.getRGB(x+16,y));}}}
 @Test void playerAndOutputRowsFitWithoutOverlap(){assertEquals(5,AshpitLayout.OUTPUT_COUNT);assertTrue(AshpitLayout.WIDTH<=320&&AshpitLayout.HEIGHT<=240);assertTrue(AshpitLayout.OUTPUT_Y+17<AshpitLayout.INVENTORY_LABEL_Y);assertTrue(AshpitLayout.INVENTORY_Y+2*18+17<AshpitLayout.HOTBAR_Y);assertTrue(AshpitLayout.HOTBAR_Y+17<AshpitLayout.HEIGHT);for(int i=0;i<5;i++)assertTrue(AshpitLayout.outputX(i)>1&&AshpitLayout.outputX(i)+17<AshpitLayout.WIDTH);}
}
