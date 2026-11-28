package com.hbm_m.inventory.menu;
/** Pixel-measured original gui_ashpit.png, unchanged from the legacy source. */
public final class AshpitLayout{
 public static final int WIDTH=176,HEIGHT=168,INVENTORY_Y=86,HOTBAR_Y=144,INVENTORY_LABEL_Y=74;
 public static final int OUTPUT_X=44,OUTPUT_Y=27,OUTPUT_COUNT=5,SPACING=18;
 private AshpitLayout(){}
 public static int outputX(int slot){if(slot<0||slot>=OUTPUT_COUNT)throw new IndexOutOfBoundsException(slot);return OUTPUT_X+slot*SPACING;}
}
