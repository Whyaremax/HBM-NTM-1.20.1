package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.block.machines.WatzPumpBlock;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.render.implementations.WatzRenderer;
import com.hbm_m.client.render.implementations.WatzPumpRenderer;
import com.hbm_m.client.render.implementations.WatzStructurePreviewRenderer;
import com.hbm_m.client.texture.WatzPelletSpriteLoader;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIWatz;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Physical source components + real client placement/bolting/control. Only the0.5-yield pellet is a near-depletion fixture. */
public final class WatzClientSmoke {
    private static int phase,ticks,after,poweredTick,previousSelected,recoveryBaseline;
    private static BlockPos bottom,top,preview,missingBottom,missingTop,pump,power;
    private static Vec3 returnPos;private static float yaw,pitch;private static boolean gravity;
    private static final ItemStack[] previous=new ItemStack[36];
    private static final AtomicBoolean ready=new AtomicBoolean(),previewSaved=new AtomicBoolean(),paletteSaved=new AtomicBoolean(),worldSaved=new AtomicBoolean(),bottomSaved=new AtomicBoolean(),topSaved=new AtomicBoolean();
    private WatzClientSmoke(){}
    private static ItemStack pellet(WatzFuelDefinition kind,boolean spent,int count){return WatzPellets.stack(kind,spent?WatzPelletItem.State.DEPLETED:WatzPelletItem.State.FRESH,count);}
    public static boolean verify(Minecraft client){
        if(phase==40)return true;if(++ticks>1600)throw new AssertionError("WATZ client timeout phase="+phase+" poweredTick="+poweredTick+" screen="+client.screen);
        var server=client.getSingleplayerServer();if(server==null||client.player==null||client.level==null)return false;var uuid=client.player.getUUID();
        if(phase==2&&ticks<after)org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4+(ticks&1),4);
        if(phase==0){
            phase=1;after=ticks+25;client.setScreen(null);WatzRenderer.smokeRendered=false;WatzRenderer.smokeLights.clear();WatzPumpRenderer.smokeRendered=false;WatzStructurePreviewRenderer.smokeRendered=false;
            returnPos=client.player.position();yaw=client.player.getYRot();pitch=client.player.getXRot();previousSelected=client.player.getInventory().selected;bottom=client.player.blockPosition().offset(128,0,144).atY(200);top=bottom.above(3);preview=bottom.offset(12,0,0);missingBottom=bottom.east(3);missingTop=top.east(3);pump=top.above(3);power=top.above(5);
            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var level=player.serverLevel();player.closeContainer();gravity=player.isNoGravity();player.setNoGravity(true);for(int i=0;i<36;i++)previous[i]=player.getInventory().getItem(i).copy();
                for(int x=-6;x<=16;x++)for(int z=-6;z<=6;z++)for(int y=-1;y<=10;y++)level.setBlockAndUpdate(bottom.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());
                // Open a sky column in the disposable fixture even when the seed has high terrain here.
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                    for (int y = bottom.getY() + 11; y < level.getMaxBuildHeight(); y++) {
                        var overhead = new BlockPos(bottom.getX() + x, y, bottom.getZ() + z);
                        if (!level.getBlockState(overhead).isAir()) level.setBlockAndUpdate(overhead, Blocks.AIR.defaultBlockState());
                    }
                }
                for(var core:new BlockPos[]{bottom,top})for(var cell:WatzAssembly.layout()){
                    var at=core.offset(cell.offset());if(at.equals(missingBottom)||at.equals(missingTop))continue;var state=WatzAssembly.component(cell.kind()).defaultBlockState();if(cell.kind()==WatzAssembly.Kind.END)state=state.setValue(WatzComponentBlock.BOLTED,true);level.setBlockAndUpdate(at,state);
                }
                level.setBlockAndUpdate(preview,ModBlocks.STRUCT_WATZ_CORE.get().defaultBlockState());player.getInventory().setItem(0,new ItemStack(ModBlocks.WATZ_END.get(),2));player.getInventory().setItem(1,new ItemStack(ModItems.BOLTGUN.get()));player.getInventory().setItem(2,new ItemStack(ModBlocks.WATZ_PUMP.get()));player.getInventory().setItem(3,new ItemStack(Blocks.REDSTONE_BLOCK));
                var nearly=pellet(WatzFuelDefinition.SCHRABIDIUM,false,1);WatzPelletItem.setYield(nearly,.5);player.getInventory().setItem(4,nearly);player.getInventory().setItem(5,pellet(WatzFuelDefinition.HES,false,4));player.getInventory().setItem(6,pellet(WatzFuelDefinition.HES,false,4));player.getInventory().setItem(7,new ItemStack(ModItems.BOLT_DURA.get(),8));player.getInventory().setItem(8,new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));player.getInventory().setItem(35,ItemStack.EMPTY);
                int slot=9;for(var kind:WatzFuelDefinition.values())for(boolean spent:new boolean[]{false,true})player.getInventory().setItem(slot++,pellet(kind,spent,1));
                player.teleportTo(level,preview.getX()-7,preview.getY()+3,preview.getZ()-8,-40,18);ready.set(true);
            });
        }else if(phase==1&&ready.get()&&ticks>=after&&WatzStructurePreviewRenderer.smokeRendered){
            for(var key:new String[]{"tooltip.hbm_m.watz.physical_assembly","tooltip.hbm_m.watz.unsafe_dismantle"})if(!net.minecraft.client.resources.language.I18n.exists(key))throw new AssertionError("WATZ machine tooltip is not translated: "+key);
            verifyPalettes(client);MainRegistry.LOGGER.info("HBM_WATZ_MODEL reactor {}",SteamFacilityModelChecks.verify(client,ModBlocks.WATZ_POWERPLANT.get(),Set.of("Circle")));MainRegistry.LOGGER.info("HBM_WATZ_MODEL pump {}",SteamFacilityModelChecks.verify(client,ModBlocks.WATZ_PUMP.get(),Set.of("Plane")));
            Screenshot.grab(client.gameDirectory,"hbm-watz-preview.png",client.getMainRenderTarget(),message->previewSaved.set(true));client.setScreen(new InventoryScreen(client.player));org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4,4);phase=2;after=ticks+12;
        }else if(phase==2&&ticks>=after&&previewSaved.get()&&client.screen instanceof InventoryScreen){
            Screenshot.grab(client.gameDirectory,"hbm-watz-pellets.png",client.getMainRenderTarget(),message->paletteSaved.set(true));client.setScreen(null);phase=3;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.teleportTo(p.serverLevel(),bottom.getX()+5.5,bottom.getY(),bottom.getZ()+.5,90,10);ready.set(true);});
        }else if(phase==3&&ready.get()&&ticks>=after&&paletteSaved.get()){
            select(client,0);use(client,missingBottom.west(),Direction.EAST);phase=4;
        }else if(phase==4&&client.level.getBlockState(missingBottom).is(ModBlocks.WATZ_END.get())){
            select(client,1);use(client,missingBottom,Direction.EAST);phase=5;
        }else if(phase==5&&client.level.getBlockEntity(bottom) instanceof MachineWatzPowerplantBlockEntity){
            phase=6;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.teleportTo(p.serverLevel(),top.getX()+5.5,top.getY(),top.getZ()+.5,90,10);ready.set(true);});
        }else if(phase==6&&ready.get()&&ticks>=after){select(client,0);use(client,missingTop.west(),Direction.EAST);phase=7;
        }else if(phase==7&&client.level.getBlockState(missingTop).is(ModBlocks.WATZ_END.get())){select(client,1);use(client,missingTop,Direction.EAST);phase=8;
        }else if(phase==8&&client.level.getBlockEntity(top) instanceof MachineWatzPowerplantBlockEntity){
            phase=9;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();var lower=(MachineWatzPowerplantBlockEntity)level.getBlockEntity(bottom);var upper=(MachineWatzPowerplantBlockEntity)level.getBlockEntity(top);
                if(!p.isCreative()&&(!p.getInventory().getItem(7).isEmpty()||((WatzComponentBlockEntity)level.getBlockEntity(missingBottom)).getPaidBolts()!=4||((WatzComponentBlockEntity)level.getBlockEntity(missingTop)).getPaidBolts()!=4))throw new AssertionError("Actual survival WATZ bolting did not consume four durasteel bolts per finishing casing");
                var port=level.getBlockEntity(top.above(2)).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);var a=lower.saveWithoutMetadata();var b=upper.saveWithoutMetadata();
                if(port.fill(new FluidStack(ModFluids.COOLANT.getSource(),100000),IFluidHandler.FluidAction.SIMULATE)!=100000||!a.equals(lower.saveWithoutMetadata())||!b.equals(upper.saveWithoutMetadata()))throw new AssertionError("WATZ shared cold-coolant simulation changed source state");
                if(port.fill(new FluidStack(ModFluids.COOLANT.getSource(),100000),IFluidHandler.FluidAction.EXECUTE)!=100000||lower.getCapability(ForgeCapabilities.ENERGY).isPresent()||upper.getCapability(ForgeCapabilities.ENERGY).isPresent())throw new AssertionError("WATZ lost its real top inlet or invented directFE");
                p.teleportTo(level,bottom.getX()+5.5,bottom.getY(),bottom.getZ()+.5,90,10);ready.set(true);
            });
        }else if(phase==9&&ready.get()&&ticks>=after){select(client,8);use(client,missingBottom,Direction.EAST);phase=10;
        }else if(phase==10&&client.screen instanceof GUIWatz screen&&screen.getMenu().getBlockEntity().getBlockPos().equals(bottom)){
            checkGui(screen);quickMove(client,55);quickMove(client,56);phase=11;
        }else if(phase==11&&client.screen instanceof GUIWatz screen&&screen.getMenu().getSlot(0).getItem().getItem() instanceof WatzPelletItem first&&first.definition()==WatzFuelDefinition.SCHRABIDIUM&&screen.getMenu().getSlot(4).hasItem()){
            screen.mouseClicked(screen.lockButtonX(),screen.lockButtonY(),0);phase=12;
        }else if(phase==12&&client.screen instanceof GUIWatz screen&&screen.getMenu().isLocked()){
            phase=13;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var be=(MachineWatzPowerplantBlockEntity)p.serverLevel().getBlockEntity(bottom);var saved=be.saveWithoutMetadata();var copy=be.getLock(0);copy.setCount(0);be.load(saved);
                if(!be.isLocked()||!(be.getLock(0).getItem() instanceof WatzPelletItem pellet)||pellet.definition()!=WatzFuelDefinition.SCHRABIDIUM||be.getLock(0).getCount()!=1)throw new AssertionError("WATZ kind mask lost persistence or defensive copies");p.closeContainer();p.teleportTo(p.serverLevel(),top.getX()+5.5,top.getY(),top.getZ()+.5,90,10);ready.set(true);});
            client.player.closeContainer();client.setScreen(null);after=ticks+5;
        }else if(phase==13&&ready.get()&&ticks>=after){use(client,missingTop,Direction.EAST);phase=14;
        }else if(phase==14&&client.screen instanceof GUIWatz screen&&screen.getMenu().getBlockEntity().getBlockPos().equals(top)){
            checkGui(screen);quickMove(client,57);phase=15;
        }else if(phase==15&&client.screen instanceof GUIWatz screen&&screen.getMenu().getSlot(3).hasItem()){
            recoveryBaseline=countFreshHes(client.player);client.player.closeContainer();client.setScreen(null);phase=16;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),top.getX()+.5,top.getY()+3,top.getZ()-2.5,0,35);ready.set(true);});
        }else if(phase==16&&ready.get()&&ticks>=after){select(client,2);sneakUse(client,top.above(2),Direction.UP);phase=17;
        }else if(phase==17&&client.level.getBlockState(pump).is(ModBlocks.WATZ_PUMP.get())&&client.level.getBlockState(pump.above()).is(ModBlocks.WATZ_PUMP.get())&&client.level.getBlockState(pump.above()).getValue(WatzPumpBlock.UPPER)){
            select(client,3);use(client,pump.above(),Direction.UP);poweredTick=ticks;phase=18;
        }else if(phase==18&&client.level.getBlockEntity(bottom) instanceof MachineWatzPowerplantBlockEntity be&&be.isOn()&&be.getHeat()>65535&&be.getSharedTanks()[1].getFill()>0){
            phase=19;after=ticks+12;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.teleportTo(p.serverLevel(),bottom.getX()-8,bottom.getY()+4,bottom.getZ()-11,-35,12);ready.set(true);});
        }else if(phase==19&&ready.get()&&ticks>=after&&WatzRenderer.smokeRendered&&WatzPumpRenderer.smokeRendered){
            int outside=client.level.getBrightness(net.minecraft.world.level.LightLayer.SKY,bottom.east(4));
            if (outside < 12 && ticks < after + 80) return false;
            var sky=new java.util.ArrayList<Integer>();for(var core:new BlockPos[]{bottom,top}){var packed=WatzRenderer.smokeLights.get(core);int sampled=packed==null?-1:net.minecraft.client.renderer.LightTexture.sky(packed);sky.add(sampled);if(outside<12||sampled<outside-2)throw new AssertionError("Original WATZ shell is shadowed by its hidden physical cells: core="+core+" actualRendererSky="+sampled+" exteriorSky="+outside);}
            MainRegistry.LOGGER.info("HBM_WATZ_LIGHTING_SMOKE_PASS actualRendererSky={} exteriorSky={} noFullbright=true originalTexture=true",sky,outside);
            Screenshot.grab(client.gameDirectory,"hbm-watz-world.png",client.getMainRenderTarget(),message->worldSaved.set(true));phase=20;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.teleportTo(p.serverLevel(),bottom.getX()+5.5,bottom.getY(),bottom.getZ()+.5,90,10);ready.set(true);});
        }else if(phase==20&&ready.get()&&ticks>=after&&worldSaved.get()){select(client,8);use(client,missingBottom,Direction.EAST);phase=21;
        }else if(phase==21&&client.screen instanceof GUIWatz screen&&screen.getMenu().getBlockEntity().getBlockPos().equals(bottom)&&screen.getMenu().isOn()&&screen.getMenu().getHeat()>65535&&screen.getMenu().getFlux()>0){
            checkGui(screen);if(!screen.getMenu().isLocked()||screen.getMenu().getSlot(1).mayPickup(client.player))throw new AssertionError("Hot WATZ GUI lost its kind mask or allowed fresh fuel recovery");quickMove(client,1);phase=22;after=ticks+8;
        }else if(phase==22&&ticks>=after&&client.screen instanceof GUIWatz){
            if(countFreshHes(client.player)!=recoveryBaseline)throw new AssertionError("Hot WATZ GUI recovered a fresh pellet");Screenshot.grab(client.gameDirectory,"hbm-watz-bottom-gui.png",client.getMainRenderTarget(),message->bottomSaved.set(true));client.player.closeContainer();client.setScreen(null);phase=23;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),top.getX()+5.5,top.getY(),top.getZ()+.5,90,10);ready.set(true);});
        }else if(phase==23&&ready.get()&&ticks>=after){use(client,missingTop,Direction.EAST);phase=24;
        }else if(phase==24&&client.screen instanceof GUIWatz screen&&screen.getMenu().getBlockEntity().getBlockPos().equals(top)&&screen.getMenu().isOn()&&screen.getMenu().getHeat()>65535&&screen.getMenu().getFlux()>0){
            checkGui(screen);phase=25;after=ticks+8;
        }else if(phase==25&&ticks>=after&&client.screen instanceof GUIWatz){
            Screenshot.grab(client.gameDirectory,"hbm-watz-top-gui.png",client.getMainRenderTarget(),message->topSaved.set(true));client.player.closeContainer();client.setScreen(null);phase=26;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),power.getX()+.5,power.getY(),power.getZ()-2.5,0,20);ready.set(true);});
        }else if(phase==26&&ready.get()&&ticks>=after&&topSaved.get()&&bottomSaved.get()){
            select(client,8);
            if(client.gameMode==null||!client.gameMode.startDestroyBlock(power,Direction.NORTH))throw new AssertionError("Cannot physically switch off WATZ redstone control");phase=27;
        }else if(phase==27&&!client.level.getBlockState(power).isAir()){
            // The real smoke world is Survival. Continue actual mining instead of
            // assuming creative's startDestroyBlock removes a hardness5 block.
            client.gameMode.continueDestroyBlock(power,Direction.NORTH);
        }else if(phase==27&&client.level.getBlockState(power).isAir()&&client.level.getBlockEntity(bottom) instanceof MachineWatzPowerplantBlockEntity lower&&!lower.isOn()&&lower.safeRecovery()&&client.level.getBlockEntity(top) instanceof MachineWatzPowerplantBlockEntity upper&&!upper.isOn()&&upper.safeRecovery()){
            phase=28;after=ticks+5;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();var be=(MachineWatzPowerplantBlockEntity)level.getBlockEntity(bottom);var up=(MachineWatzPowerplantBlockEntity)level.getBlockEntity(top);
                if(be.getFailureId()!=null||up.getFailureId()!=null||!be.safeRecovery()||!up.safeRecovery()||be.getSharedTanks()[1].getFill()<=0||be.getSharedTanks()[2].getFill()<=0||be.getSharedTanks()[0].getFill()+be.getSharedTanks()[1].getFill()!=100000)throw new AssertionError("WATZ controlled thermal/material cycle did not conserve cold/hot coolant or safely cool");
                var items=level.getBlockEntity(bottom.east(2)).getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);var spent=items.extractItem(0,1,false);
                if(!(spent.getItem() instanceof WatzPelletItem pellet)||pellet.definition()!=WatzFuelDefinition.SCHRABIDIUM||pellet.state()!=WatzPelletItem.State.DEPLETED)throw new AssertionError("Near-depletion item fixture did not yield the same-kind spent pellet");p.getInventory().add(spent);
                if(!(be.getLock(0).getItem() instanceof WatzPelletItem mask)||mask.definition()!=WatzFuelDefinition.SCHRABIDIUM)throw new AssertionError("WATZ kind lock followed mutable reactor inventory rather than the saved mask");
                p.teleportTo(level,bottom.getX()+5.5,bottom.getY(),bottom.getZ()+.5,90,10);ready.set(true);
            });
        }else if(phase==28&&ready.get()&&ticks>=after){use(client,missingBottom,Direction.EAST);phase=29;
        }else if(phase==29&&client.screen instanceof GUIWatz screen&&screen.getMenu().getBlockEntity().safeRecovery()){
            if(!screen.getMenu().getSlot(1).mayPickup(client.player))throw new AssertionError("Cold/off WATZ GUI prevents legitimate fresh fuel recovery");quickMove(client,1);phase=30;
        }else if(phase==30&&countFreshHes(client.player)==recoveryBaseline+1){client.player.closeContainer();client.setScreen(null);phase=31;
        }else if(phase==31){
            if(ModList.get().isLoaded("jei")&&!verifyJei())return false;phase=32;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);for(int i=0;i<36;i++)p.getInventory().setItem(i,previous[i]);p.getInventory().selected=previousSelected;p.teleportTo(p.serverLevel(),returnPos.x,returnPos.y,returnPos.z,yaw,pitch);p.setNoGravity(gravity);ready.set(true);});
        }else if(phase==32&&ready.get()&&client.player.position().distanceTo(returnPos)<2){client.player.getInventory().selected=previousSelected;phase=40;MainRegistry.LOGGER.info("HBM_WATZ_CLIENT_SMOKE_PASS physicalSourceComponents=true clientPlacedAndBolted=true segments2=true originalModels=true palette24=true preview=true pumpTwoHigh=true actualRedstone=true menus60=true viewport=true heat32=true fluxDouble=true shared128k=true kindLockPersisted=true nearDepletionItemFixture=true sameKindSpent=true noDirectFE=true hotCoolant=true mud=true physicalShutdown=true cooledFreshRecovery=true spentAutomation=true screenshots=true restored=true");return true;}
        if(poweredTick>0&&ticks-poweredTick>200&&phase<27)server.execute(()->{var level=server.getPlayerList().getPlayer(uuid).serverLevel();if(level.getBlockState(power).is(Blocks.REDSTONE_BLOCK))level.setBlockAndUpdate(power,Blocks.AIR.defaultBlockState());});
        return false;
    }
    private static void checkGui(GUIWatz screen){var tanks=screen.getMenu().getBlockEntity().getSharedTanks();String title=screen.getTitle().getString();if(!screen.fitsViewport()||screen.getMenu().slots.size()!=60||title.startsWith("container.")||title.contains("WIP")||tanks.length!=3)throw new AssertionError("WATZ original menu/layout/title is not usable");for(var tank:tanks)if(tank.getCapacityMb()!=128000)throw new AssertionError("WATZ shared tanks lost their second segment or high16-bit volume");}
    private static void select(Minecraft client,int slot){client.player.getInventory().selected=slot;client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft client,BlockPos clicked,Direction face){if(client.gameMode==null)throw new AssertionError("No real client game mode");var at=Vec3.atCenterOf(clicked).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5));if(!client.gameMode.useItemOn(client.player,InteractionHand.MAIN_HAND,new BlockHitResult(at,face,clicked,false)).consumesAction())throw new AssertionError("WATZ client item interaction rejected at "+clicked+" face="+face);}
    private static void sneakUse(Minecraft client,BlockPos pos,Direction face){client.player.setShiftKeyDown(true);client.player.connection.send(new ServerboundPlayerCommandPacket(client.player,ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY));use(client,pos,face);client.player.connection.send(new ServerboundPlayerCommandPacket(client.player,ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));client.player.setShiftKeyDown(false);}
    private static void quickMove(Minecraft client,int slot){client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId,slot,0,ClickType.QUICK_MOVE,client.player);}
    private static int countFreshHes(net.minecraft.world.entity.player.Player player){int count=0;for(int i=0;i<36;i++){var stack=player.getInventory().getItem(i);if(stack.getItem() instanceof WatzPelletItem pellet&&pellet.definition()==WatzFuelDefinition.HES&&pellet.state()==WatzPelletItem.State.FRESH)count+=stack.getCount();}return count;}
    private static boolean verifyJei(){try{return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyWatzClientSmoke").invoke(null));}catch(ReflectiveOperationException error){throw new AssertionError("WATZ JEI hook failed",error);}}
    private static void verifyPalettes(Minecraft client){
        try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/item/watz_pellet.png")).orElseThrow(AssertionError::new).open();var source=NativeImage.read(stream)){
            int count=0;for(var kind:WatzFuelDefinition.values())for(boolean spent:new boolean[]{false,true}){
                var id=WatzPelletSpriteLoader.sprite(kind,spent);var sprite=client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);var image=sprite.contents().getOriginalImage();
                if(!sprite.contents().name().equals(id)||image.getWidth()!=source.getWidth()||image.getHeight()!=source.getHeight())throw new AssertionError("WATZ palette atlas alias is missing: "+id);
                int light=spent?WatzPelletItem.desaturate(kind.colorLight()):kind.colorLight(),dark=spent?WatzPelletItem.desaturate(kind.colorDark()):kind.colorDark();
                for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++)if(image.getPixelRGBA(x,y)!=WatzPelletSpriteLoader.remapAbgr(source.getPixelRGBA(x,y),light,dark))throw new AssertionError("WATZ original two-endpoint palette/alpha changed: "+id+" "+x+","+y);
                var stack=pellet(kind,spent,1);if(!net.minecraft.client.resources.language.I18n.exists(stack.getDescriptionId()))throw new AssertionError("Missing WATZ pellet translation: "+stack.getDescriptionId());count++;
            }MainRegistry.LOGGER.info("HBM_WATZ_PALETTE_SMOKE_PASS sprites={} sourceUnmodified=true exactEndpoints=true alpha=true depletedDesaturation=true",count);
        }catch(java.io.IOException error){throw new AssertionError("Cannot inspect original WATZ greyscale palette",error);}
    }
}
