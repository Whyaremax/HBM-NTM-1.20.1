package com.hbm_m.inventory.gui;
import com.hbm_m.client.gui.PlasmaForgeGuiRendering;
import com.hbm_m.network.FusionPlasmaForgeControlC2SPacket;
import com.hbm_m.recipe.PlasmaForgeRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
/** The visible set comes from actual inserted blueprint permissions, never a free recipe bank. */
public final class GUIPlasmaForgeRecipeSelector extends Screen{
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_recipe_selector.png");
    private final GUIFusionPlasmaForge parent;private final List<PlasmaForgeRecipe> all=new ArrayList<>(),filtered=new ArrayList<>();private int left,top,page;private EditBox search;
    public GUIPlasmaForgeRecipeSelector(GUIFusionPlasmaForge parent){super(Component.translatable("gui.hbm_m.plasma_forge.selector"));this.parent=parent;}
    @Override protected void init(){super.init();left=(width-176)/2;top=(height-132)/2;String query=search==null?"":search.getValue();all.clear();all.addAll(parent.getMenu().getBlockEntity().getAvailableRecipes());all.sort(java.util.Comparator.comparing(row->row.getId().toString()));search=addRenderableWidget(new EditBox(font,left+28,top+111,102,12,Component.translatable("gui.hbm_m.plasma_forge.search")));search.setMaxLength(64);search.setBordered(false);search.setTextColor(0xffffff);search.setResponder(this::filter);search.setValue(query);filter(query);setInitialFocus(search);}
    private void filter(String query){filtered.clear();String value=query.toLowerCase(Locale.ROOT);for(var row:all)if(value.isEmpty()||(row.getId()+" "+row.getOutput().getHoverName().getString()).toLowerCase(Locale.ROOT).contains(value))filtered.add(row);page=0;}
    private int maxPage(){return Math.max(0,(filtered.size()-33)/8);}
    private boolean hover(double x,double y,int rx,int ry,int w,int h){return x>=left+rx&&x<left+rx+w&&y>=top+ry&&y<top+ry+h;}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){renderBackground(g);g.blit(TEXTURE,left,top,0,0,176,132);g.drawString(font,font.plainSubstrByWidth(title.getString(),138),left+8,top+5,0x404040,false);g.drawCenteredString(font,Component.literal("×"),left+160,top+57,0xffaaaa);PlasmaForgeRecipe hovered=null;var selected=parent.getMenu().getBlockEntity().getSelectedRecipeId();for(int i=0;i<40&&page*8+i<filtered.size();i++){var row=filtered.get(page*8+i);int x=8+i%8*18,y=18+i/8*18;if(row.getId().equals(selected))g.blit(TEXTURE,left+x-1,top+y-1,192,0,18,18);g.renderItem(row.getOutput(),left+x,top+y);if(hover(mouseX,mouseY,x-1,y-1,18,18))hovered=row;}var current=parent.getMenu().getBlockEntity().getCurrentRecipe();if(current!=null)g.renderItem(current.getOutput(),left+152,top+72);super.render(g,mouseX,mouseY,partial);if(hovered!=null)g.renderTooltip(font,PlasmaForgeGuiRendering.tooltip(hovered),java.util.Optional.empty(),mouseX,mouseY);}
    private void select(ResourceLocation id){FusionPlasmaForgeControlC2SPacket.select(parent.getMenu().getBlockEntity().getBlockPos(),id);}
    @Override public boolean mouseClicked(double x,double y,int button){if(button!=0)return super.mouseClicked(x,y,button);if(hover(x,y,152,18,16,16)){page=Math.max(0,page-1);return true;}if(hover(x,y,152,36,16,16)){page=Math.min(maxPage(),page+1);return true;}if(hover(x,y,152,54,16,16)){select(null);return true;}if(hover(x,y,152,90,16,16)){onClose();return true;}if(hover(x,y,134,108,16,16)){search.setValue("");return true;}for(int i=0;i<40&&page*8+i<filtered.size();i++)if(hover(x,y,7+i%8*18,17+i/8*18,18,18)){select(filtered.get(page*8+i).getId());return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){page=Math.max(0,Math.min(maxPage(),page+(amount<0?1:-1)));return true;}
    @Override public void tick(){search.tick();if(minecraft!=null&&minecraft.player!=null&&minecraft.player.containerMenu!=parent.getMenu())minecraft.setScreen(null);}
    @Override public boolean isPauseScreen(){return false;}@Override public void onClose(){minecraft.setScreen(parent);}
    public int getGuiLeft(){return left;}public int getGuiTop(){return top;}public EditBox getSearch(){return search;}public int getRecipeCount(){return filtered.size();}public boolean fitsViewport(){return left>=0&&top>=0&&left+176<=width&&top+132<=height;}
}
