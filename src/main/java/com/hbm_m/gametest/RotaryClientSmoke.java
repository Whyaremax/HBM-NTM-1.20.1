package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.render.implementations.RotaryFurnaceRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineRotaryFurnace;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import com.hbm_m.main.MainRegistry;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Real loaded ticks, source Saturnite bill, finite steam/coal and two actual basin casts. No accelerated work. */
public final class RotaryClientSmoke {
    private static int phase,ticks,after,selected,supplied,spent;
    private static BlockPos pos,basin;private static Vec3 returnPos;private static float yaw,pitch;private static boolean gravity;
    private static final ItemStack[] previous=new ItemStack[36];
    private static final AtomicBoolean ready=new AtomicBoolean(),guiSaved=new AtomicBoolean(),worldSaved=new AtomicBoolean(),finished=new AtomicBoolean();
    private RotaryClientSmoke(){}
    private static RotaryFurnaceRecipes.Entry recipe(){return RotaryFurnaceRecipes.all().stream().filter(r->r.id().getPath().equals("rotary/saturnite")).findFirst().orElseThrow();}
    public static boolean verify(Minecraft client){
        if(phase==30)return true;if(++ticks>1500)throw new AssertionError("Rotary client timeout phase="+phase+" supplied="+supplied+" spent="+spent+" screen="+client.screen);
        var server=client.getSingleplayerServer();if(server==null||client.level==null||client.player==null)return false;var uuid=client.player.getUUID();
        if(phase>=3&&phase<12)server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);if(!(p.serverLevel().getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity be))throw new AssertionError("Rotary fixture disappeared");var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);if(supplied<80000)supplied+=fluids.fill(new FluidStack(ModFluids.STEAM.getSource(),80000-supplied),IFluidHandler.FluidAction.EXECUTE);spent+=fluids.drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(),120),IFluidHandler.FluidAction.EXECUTE).getAmount();});
        if(phase==0){phase=1;after=ticks+25;client.setScreen(null);returnPos=client.player.position();yaw=client.player.getYRot();pitch=client.player.getXRot();selected=client.player.getInventory().selected;pos=client.player.blockPosition().offset(160,8,128);basin=pos.east(3);RotaryFurnaceRenderer.resetSmoke();
            server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();p.closeContainer();gravity=p.isNoGravity();p.setNoGravity(true);for(int i=0;i<36;i++)previous[i]=p.getInventory().getItem(i).copy();for(int x=-6;x<=7;x++)for(int z=-6;z<=6;z++)for(int y=-1;y<=7;y++)level.setBlockAndUpdate(pos.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos,ModBlocks.ROTARY_FURNACE.get().defaultBlockState());var be=(MachineRotaryFurnaceBlockEntity)level.getBlockEntity(pos);if(!be.isFacilityReady()||be.getCapability(ForgeCapabilities.ENERGY).isPresent())throw new AssertionError("Rotary source facility incomplete or invented direct FE");
                for(int i=0;i<36;i++)p.getInventory().setItem(i,ItemStack.EMPTY);var row=recipe();for(int i=0;i<row.ingredients().size();i++){var in=row.ingredients().get(i);if(in.ingredient().getItems().length==0)throw new AssertionError("Source Saturnite input tag is empty");p.getInventory().setItem(i,in.ingredient().getItems()[0].copyWithCount(in.count()));}p.getInventory().setItem(2,new ItemStack(Items.COAL));p.getInventory().setItem(3,new ItemStack(ModItems.MOLD_INGOT.get()));
                var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var before=be.saveWithoutMetadata();if(fluids.fill(new FluidStack(ModFluids.REFORMGAS.getSource(),250),IFluidHandler.FluidAction.SIMULATE)!=250||!before.equals(be.saveWithoutMetadata()))throw new AssertionError("Rotary SIMULATE mutated auxiliary fluid");if(fluids.fill(new FluidStack(ModFluids.REFORMGAS.getSource(),250),IFluidHandler.FluidAction.EXECUTE)!=250)throw new AssertionError("Rotary rejected actual reformgas");p.teleportTo(level,pos.getX()+.5,pos.getY(),pos.getZ()-3,0,10);ready.set(true);
            });
        }else if(phase==1&&ready.get()&&ticks>=after){MainRegistry.LOGGER.info("HBM_ROTARY_MODEL {}",SteamFacilityModelChecks.verify(client,ModBlocks.ROTARY_FURNACE.get(),Set.of("Furnace","Piston")));select(client,8);use(client,pos,Direction.NORTH);phase=2;
        }else if(phase==2&&client.screen instanceof GUIMachineRotaryFurnace screen){checkGui(screen);quick(client,32);quick(client,33);quick(client,34);phase=3;
        }else if(phase==3&&client.screen instanceof GUIMachineRotaryFurnace screen&&screen.getMenu().isActive()&&screen.getMenu().getProgress()>0){checkGui(screen);phase=4;after=ticks+8;
        }else if(phase==4&&ticks>=after&&client.screen instanceof GUIMachineRotaryFurnace screen){if(screen.getMenu().getMaxBurnTime()!=800||screen.getMenu().getBurnTime()<=0||screen.getMenu().getBurnHeat()!=1)throw new AssertionError("Real coal fuel telemetry lost source duration/heat");Screenshot.grab(client.gameDirectory,"hbm-rotary-gui.png",client.getMainRenderTarget(),message->guiSaved.set(true));client.player.closeContainer();client.setScreen(null);phase=5;ready.set(false);after=ticks+12;server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),pos.getX()-7,pos.getY()+3,pos.getZ()-9,-35,12);ready.set(true);});
        }else if(phase==5&&ready.get()&&ticks>=after&&RotaryFurnaceRenderer.smokeMoved&&RotaryFurnaceRenderer.smokeParts.containsAll(Set.of("Furnace","Piston"))){Screenshot.grab(client.gameDirectory,"hbm-rotary-world.png",client.getMainRenderTarget(),message->worldSaved.set(true));phase=6;
        }else if(phase==6&&client.level.getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity be&&be.getOutputAmount()==2000){phase=7;ready.set(false);after=ticks+8;server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var machine=(MachineRotaryFurnaceBlockEntity)p.serverLevel().getBlockEntity(pos);spent+=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(),120),IFluidHandler.FluidAction.EXECUTE).getAmount();if(machine.getOutputMaterial()!=MaterialType.SATURNITE||machine.getBurnTime()!=600||supplied!=80000||spent!=800||machine.getAllTanks()[0].getFill()!=0||machine.getAllTanks()[1].getFill()!=0)throw new AssertionError("Rotary actual Saturnite cycle did not conserve 250reformgas/80000steam/800spent/200paid fuel ticks: "+supplied+"/"+spent);p.serverLevel().setBlockAndUpdate(basin,ModBlocks.FOUNDRY_BASIN.get().defaultBlockState());p.teleportTo(p.serverLevel(),basin.getX()+.5,basin.getY(),basin.getZ()-2.5,0,15);ready.set(true);});
        }else if(phase==7&&ready.get()&&ticks>=after){select(client,3);use(client,basin,Direction.NORTH);phase=8;
        }else if(phase==8&&client.level.getBlockEntity(basin) instanceof MachineFoundryBasinBlockEntity be&&!be.getOutputSlot().isEmpty()){select(client,8);use(client,basin,Direction.NORTH);phase=9;
        }else if(phase==9&&count(client)==1){phase=10;
        }else if(phase==10&&client.level.getBlockEntity(basin) instanceof MachineFoundryBasinBlockEntity be&&!be.getOutputSlot().isEmpty()){use(client,basin,Direction.NORTH);phase=11;
        }else if(phase==11&&count(client)==2){phase=12;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var be=(MachineRotaryFurnaceBlockEntity)p.serverLevel().getBlockEntity(pos);var cast=(MachineFoundryBasinBlockEntity)p.serverLevel().getBlockEntity(basin);if(be.getOutputAmount()!=0||cast.amount!=0||!cast.getMoldSlot().is(ModItems.MOLD_INGOT.get())||!cast.getOutputSlot().isEmpty())throw new AssertionError("Real basin duplicated molten material or consumed its reusable mold");ready.set(true);});
        }else if(phase==12&&ready.get()&&guiSaved.get()&&worldSaved.get()){if(ModList.get().isLoaded("jei")&&!verifyJei())return false;phase=13;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);for(int i=0;i<36;i++)p.getInventory().setItem(i,previous[i]);p.getInventory().selected=selected;p.teleportTo(p.serverLevel(),returnPos.x,returnPos.y,returnPos.z,yaw,pitch);p.setNoGravity(gravity);ready.set(true);});
        }else if(phase==13&&ready.get()&&client.player.position().distanceTo(returnPos)<2){client.player.getInventory().selected=selected;phase=30;MainRegistry.LOGGER.info("HBM_ROTARY_CLIENT_SMOKE_PASS originalParts2=true pistonAnimated=true iconBounds=true gui41=true viewport=true sourceSaturnite=true coal200paidTicks=true reformgas250=true steam80000=true spent800=true molten2000=true actualBasinCasts2=true reusableMold=true noDirectFE=true inventoryRestored=true");return true;}
        return false;
    }
    private static void checkGui(GUIMachineRotaryFurnace screen){if(screen.getMenu().slots.size()!=41||!screen.fitsViewport()||screen.getTitle().getString().contains("WIP")||screen.getTitle().getString().contains("container."))throw new AssertionError("Rotary menu/title escapes source41-slot layout");}
    private static int count(Minecraft client){int count=0;for(var stack:client.player.getInventory().items)if(stack.is(ModItems.getIngot(ModIngots.SATURNITE).get()))count+=stack.getCount();return count;}
    private static void select(Minecraft client,int slot){client.player.getInventory().selected=slot;client.getConnection().send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft client,BlockPos at,Direction face){client.gameMode.useItemOn(client.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)),face,at,false));}
    private static void quick(Minecraft client,int slot){client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId,slot,0,ClickType.QUICK_MOVE,client.player);}
    private static boolean verifyJei(){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyRotaryClientSmoke").invoke(null);}catch(ReflectiveOperationException error){throw new AssertionError("Cannot verify genuine Rotary/casting JEI route",error);}}
}
