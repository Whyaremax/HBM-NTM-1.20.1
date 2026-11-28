package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.config.schema.ConfigSchema;
import com.hbm_m.config.schema.ConfigSide;
import com.hbm_m.inventory.gui.GUIHeatingOven;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.network.ConfigSyncS2CPacket;
import com.hbm_m.recipe.SolidFuelHeaterProfiles;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Real server-setting/S2C changes and naturally earned over-cap heat. No heat, work or paid state is injected.
 * All39 fields and the player's state are restored through the server, including on assertion failure. */
public final class SolidFuelHeaterProfileClientSmoke {
    private static int phase,ticks,phaseTick,lastPhase=-1,selected,captures;
    private static BlockPos core;
    private static Vec3 previous;
    private static float yaw,pitch,health,absorption,saturation,dose,radEnv,radBuf;
    private static int food,fire;
    private static boolean gravity,invulnerable;
    private static List<MobEffectInstance> effects;
    private static ItemStack offhand;
    private static final ItemStack[] inventory=new ItemStack[36];
    private static volatile ServerLevel level;
    private static volatile Map<String,String> original,expected,initialPayload;
    private static volatile long packetBaseline,heldHeat,heldSpent,heldEpoch,heldCount;
    private static volatile int heldBurn;
    private static long catalogBaseline,stableCatalog;
    private static Object recipeManager;
    private static final AtomicBoolean prepared=new AtomicBoolean(),confirmed=new AtomicBoolean(),probing=new AtomicBoolean(),restored=new AtomicBoolean();
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private static final AtomicInteger saved=new AtomicInteger();
    private static String diagnostic="not prepared";
    private SolidFuelHeaterProfileClientSmoke(){}

    public static boolean verify(Minecraft c){
        if(phase==99)return true;
        ticks++;
        if(ticks>2000)throw new AssertionError("Heater profile test exhausted2000ticks while restoring phase="+phase+" "+diagnostic,failure.get());
        var server=c.getSingleplayerServer();if(server==null||c.player==null||c.level==null)return false;
        var id=c.player.getUUID();
        if(phase<90&&(failure.get()!=null||ticks>1600)){
            if(ticks>1600)failure.compareAndSet(null,new AssertionError("Heater profile work exceeded1600ticks phase="+phase+" "+diagnostic));
            beginRestore(c);
        }
        if(lastPhase!=phase){lastPhase=phase;MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_PHASE phase={} tick={}",phase,ticks);}
        try{
            if(phase<90){c.player.setNoGravity(true);c.player.setDeltaMovement(Vec3.ZERO);}
            if(phase==0){
                if(c.screen!=null)return false;
                require(c.gameMode.getPlayerMode()==GameType.SURVIVAL,"Profile witness must remain Survival");
                previous=c.player.position();yaw=c.player.getYRot();pitch=c.player.getXRot();selected=c.player.getInventory().selected;
                recipeManager=c.level.getRecipeManager();
                core=c.player.blockPosition().offset(112,Math.min(160,c.player.getBlockY()+8)-c.player.getBlockY(),112);
                advance(1);server.execute(()->guarded(()->prepare(server.getPlayerList().getPlayer(id))));
            }else if(phase==1&&prepared.get()&&packetAck()){
                select(c,8);observe(c,()->ready(level,server.getPlayerList().getPlayer(id)));
                diagnostic="open ready="+confirmed.get()+" client="+ready(c.level,c.player)+" packet="+ConfigSyncS2CPacket.smokeClientApplyRevision()+" screen="+c.screen;
                if(confirmed.get()&&c.screen==null&&ready(c.level,c.player)){
                    use(c);MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_PACKET_ACK stage=initial fields=39 actualS2C=true revision={}",ConfigSyncS2CPacket.smokeClientApplyRevision());advance(2);
                }
            }else if(phase==2&&c.screen instanceof GUIHeatingOven gui){
                if(gui.getMenu().getMaxHeat()!=100000||gui.getMenu().getHeatStored()!=0)return false;
                int coal=-1;for(int i=2;i<gui.getMenu().slots.size();i++)if(gui.getMenu().slots.get(i).getItem().is(Items.COAL))coal=i;
                if(coal<0)return false;
                require(gui.fitsViewport(),"Initial profile GUI escapes viewport");
                c.gameMode.handleInventoryMouseClick(c.player.containerMenu.containerId,coal,0,ClickType.QUICK_MOVE,c.player);advance(3);
            }else if(phase==3&&c.screen instanceof GUIHeatingOven gui){
                observe(c,()->heater().getConsumedFuelItems()==1&&heater().getHeatStored()>=50000&&heater().getMaxBurnTime()==400&&heater().getBurnHeat()==2000);
                if(confirmed.get()&&gui.getMenu().getHeatStored()>=50000&&gui.getMenu().getMaxBurnTime()==400&&gui.getMenu().getBurnHeat()==2000){
                    capture(c,"hbm-solid-heater-profile-before-gui.png");
                    catalogBaseline=catalogRevision();advance(40);
                    server.execute(()->guarded(()->{
                        var be=heater();heldHeat=be.getHeatStored();heldBurn=be.getBurnTime();heldSpent=be.getFuelSpentTU();heldEpoch=level.getGameTime();heldCount=be.getHeldEpochs();
                        require(heldHeat>=50000&&be.getFuelPotentialTU()==802000&&heldSpent==be.getGeneratedTU(),"Initial actual paid coal quote/invoice changed");
                        var changed=new LinkedHashMap<>(original);
                        changed.put("firebox.baseHeat","7");changed.put("firebox.burnTimeMultiplier","0.0375");changed.put("firebox.heatCap","10000");
                        changed.put("firebox.timeCoal","0.5");changed.put("firebox.heatCoal","0.5");
                        changed.put("firebox.timeLog","1.25");changed.put("firebox.heatLog","1.5");
                        changed.put("firebox.timeWood","0.75");changed.put("firebox.heatWood","0.25");
                        changed.put("heatingOven.baseHeat","11");changed.put("heatingOven.burnTimeMultiplier","0.1875");changed.put("heatingOven.heatCap","23000");
                        changed.put("heatingOven.timeLog","1.75");changed.put("heatingOven.timeWood","0.5");changed.put("heatingOven.heatPullEfficiency","0.375");
                        changed.put("heatingOven.heatLog","1.5");changed.put("heatingOven.heatWood","0.25");changed.put("heatingOven.timeCoal","0.5");changed.put("heatingOven.heatCoal","0.5");
                        var p=server.getPlayerList().getPlayer(id);apply(p,changed);
                        // A real delayed old packet must not mutate the shared integrated-server authority.
                        com.hbm_m.network.ModPacketHandler.sendToPlayer(p,com.hbm_m.network.ModPacketHandler.CONFIG_SYNC,new ConfigSyncS2CPacket(initialPayload));
                    }));
                }
            }else if(phase==40){
                if(confirmed.get())advance(4);
                else if(ConfigSyncS2CPacket.smokeClientApplyRevision()>packetBaseline&&initialPayload.equals(ConfigSyncS2CPacket.smokeHeaterPayload()))observe(c,()->{
                    require(snapshot().equals(expected),"Delayed profile-A S2C overwrote newer authoritative server-B settings");
                    MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_STALE_PACKET_PASS actualOldPayloadS2C=true clientIntegratedShared=true skippedAuthorityOverwrite=true serverProfileBUnchanged=true");
                    packetBaseline=ConfigSyncS2CPacket.smokeClientApplyRevision();ConfigSyncS2CPacket.sendTo(server.getPlayerList().getPlayer(id));return true;
                });
            }else if(phase==4&&packetAck()&&c.screen instanceof GUIHeatingOven gui){
                observe(c,()->{
                    if(level.getGameTime()-heldEpoch<12)return false;var be=heater();
                    require(be.getConsumedFuelItems()==1&&be.getFuelPotentialTU()==802000&&be.getHeatStored()==heldHeat&&be.getBurnTime()==heldBurn
                            &&be.getMaxBurnTime()==400&&be.getBurnHeat()==2000&&be.getFuelSpentTU()==heldSpent&&be.getGeneratedTU()==heldSpent&&be.getHeldEpochs()>heldCount,
                            "Live cap decrease changed paid quote/earned heat or created heat while held");return true;
                });
                var m=gui.getMenu();diagnostic="overcap packet="+packetAck()+" observed="+confirmed.get()+" gui="+m.getHeatStored()+"/"+m.getMaxHeat()+" burn="+m.getBurnTime()+" rate="+m.getBurnHeat();
                if(confirmed.get()&&m.getMaxHeat()==10000&&m.getHeatStored()==heldHeat&&m.getBurnTime()==heldBurn&&m.getMaxBurnTime()==400&&m.getBurnHeat()==2000){
                    require(gui.fitsViewport()&&m.getHeatStored()>32767&&m.getHeatScaled(69)==69&&m.getBurnTimeScaled(70)>0,"Retained over-cap source GUI words/bar invalid");
                    require(c.level.getRecipeManager()==recipeManager,"Test unexpectedly reloaded RecipeManager");
                    capture(c,"hbm-solid-heater-profile-overcap-gui.png");
                    MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_PACKET_ACK stage=live fields=39 actualS2C=true revision={}",ConfigSyncS2CPacket.smokeClientApplyRevision());
                    MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_OVERCAP_PASS actualCoal1=true oldMaxBurn400=true oldRate2000=true oldPotential802000=true retainedHeat={} cap10000=true spent={} held12NaturalEpochs=true actualShortSafeGui=true saturated69PixelBar=true",heldHeat,heldSpent);
                    c.player.closeContainer();c.setScreen(null);advance(5);
                }
            }else if(phase==5){
                if(Boolean.getBoolean("hbm_m.expectJei")&&!jei(false))return false;
                if(Boolean.getBoolean("hbm_m.expectJei"))require(catalogRevision()>catalogBaseline,"Same-RecipeManager config change did not refresh JEI");
                stableCatalog=catalogRevision();advance(6);
            }else if(phase==6&&ticks-phaseTick>=12){
                require(catalogRevision()==stableCatalog,"Unchanged profiles rebuild JEI catalog every tick");
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_STABLE_CATALOG_PASS unchanged12ClientTicks=true sameRecipeManager=true revision={}",stableCatalog);
                beginRestore(c);
            }else if(phase==90&&restored.get()&&(original==null||packetAck())){
                if(Boolean.getBoolean("hbm_m.expectJei")&&!jei(true))return false;
                if(previous!=null&&c.player.position().distanceTo(previous)>.2)return false;
                if(effects!=null){for(int i=0;i<36;i++)if(!ItemStack.matches(inventory[i],c.player.getInventory().getItem(i)))return false;if(!ItemStack.matches(offhand,c.player.getOffhandItem()))return false;}
                c.player.getInventory().selected=selected;c.player.setNoGravity(gravity);c.player.setDeltaMovement(Vec3.ZERO);
                if(saved.get()!=captures)return false;
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_RESTORE_PASS fields=39 serverExecute=true realRestoreS2C=true revision={} originalCatalogRestored=true playerRestored=true",ConfigSyncS2CPacket.smokeClientApplyRevision());
                if(failure.get()!=null){phase=98;throw new AssertionError("Heater profile proof failed;39settings/player/realS2C restored",failure.get());}
                phase=99;MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_CLIENT_PASS actualLoginReceipt=true realLiveS2C=true sameRecipeManagerRefresh=true capturedQuotesAndCapacity=true retainedPaidBurnAndHeat=true noPositiveHeatInjection=true all39SettingsRestored=true captures={}",captures);return true;
            }
        }catch(Throwable error){
            if(phase>=90)throw error instanceof AssertionError assertion?assertion:new AssertionError(error);
            failure.compareAndSet(null,error);beginRestore(c);
        }
        return false;
    }
    private static void prepare(ServerPlayer p){
        level=p.serverLevel();original=snapshot();require(original.size()==39,"Heater native config count differs: "+original.size());
        require(ConfigSyncS2CPacket.smokeClientApplyRevision()>0&&ConfigSyncS2CPacket.smokeHeaterPayload().equals(original),"Initial login did not deliver actual39-field heater S2C payload");
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_LOGIN_PASS actualClientPacketRevision={} fields=39",ConfigSyncS2CPacket.smokeClientApplyRevision());
        p.closeContainer();gravity=p.isNoGravity();invulnerable=p.isInvulnerable();health=p.getHealth();absorption=p.getAbsorptionAmount();food=p.getFoodData().getFoodLevel();saturation=p.getFoodData().getSaturationLevel();fire=p.getRemainingFireTicks();
        dose=com.hbm_m.radiation.PlayerHandler.getPlayerRads(p);radEnv=com.hbm_m.extprop.HbmLivingProps.getRadEnv(p);radBuf=com.hbm_m.extprop.HbmLivingProps.getRadBuf(p);
        effects=p.getActiveEffects().stream().map(MobEffectInstance::new).toList();offhand=p.getOffhandItem().copy();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setNoGravity(true);p.setInvulnerable(true);
        for(int i=0;i<36;i++){inventory[i]=p.getInventory().getItem(i).copy();p.getInventory().setItem(i,ItemStack.EMPTY);}p.getInventory().setItem(0,new ItemStack(Items.COAL));
        for(int x=-3;x<=3;x++)for(int z=-4;z<=3;z++)for(int y=-1;y<=3;y++)level.setBlockAndUpdate(core.offset(x,y,z),(y==-1?Blocks.SEA_LANTERN:Blocks.AIR).defaultBlockState());
        level.setBlockAndUpdate(core,ModBlocks.FIREBOX.get().defaultBlockState().setValue(SolidFuelHeaterBlock.FACING,Direction.NORTH));
        require(heater().isFacilityReady()&&heater().getHeatStored()==0&&heater().getFuelSpentTU()==0,"Explicit empty profile fixture failed source formation");
        var initial=new LinkedHashMap<>(original);initial.put("firebox.baseHeat","1000");initial.put("firebox.burnTimeMultiplier","0.2");initial.put("firebox.heatCap","100000");initial.put("firebox.timeCoal","1.25");initial.put("firebox.heatCoal","2.0");
        apply(p,initial);initialPayload=expected;p.setDeltaMovement(Vec3.ZERO);p.teleportTo(level,core.getX()+.5,core.getY(),core.getZ()-3.5,0,0);prepared.set(true);
        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PROFILE_FIXTURE emptySource9CellFirebox=true explicitNonEarnedStructure=true actualPlayerCoal1=true noPositiveHeatOrWorkInjection=true permissionsUnchanged=true");
    }
    private static Map<String,String> snapshot(){var result=new LinkedHashMap<String,String>();for(var e:ConfigSchema.snapshot(ModClothConfig.get(),ConfigSide.SERVER).entrySet())if(e.getKey().startsWith("firebox.")||e.getKey().startsWith("heatingOven."))result.put(e.getKey(),e.getValue());return Map.copyOf(result);}
    private static void apply(ServerPlayer p,Map<String,String> values){require(values.size()==39,"Only39heater fields may change");packetBaseline=ConfigSyncS2CPacket.smokeClientApplyRevision();ConfigSchema.applyAll(ModClothConfig.get(),ConfigSide.SERVER,values);expected=snapshot();ConfigSyncS2CPacket.sendTo(p);}
    private static boolean packetAck(){return expected!=null&&ConfigSyncS2CPacket.smokeClientApplyRevision()>packetBaseline&&expected.equals(ConfigSyncS2CPacket.smokeHeaterPayload());}
    private static boolean ready(Level w,net.minecraft.world.entity.player.Player p){
        if(!(w.getBlockEntity(core)instanceof SolidFuelHeaterBlockEntity b)||!b.isFacilityReady()||!b.canPlayerAccess(p)||p.getInventory().selected!=8||!p.getMainHandItem().isEmpty()||!p.getOffhandItem().isEmpty()||!p.containerMenu.getCarried().isEmpty()||p.position().distanceTo(new Vec3(core.getX()+.5,core.getY(),core.getZ()-3.5))>.1)return false;
        int owned=0;for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)if(x!=0||z!=0)if(w.getBlockEntity(core.offset(x,0,z))instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos()))owned++;
        return owned==8;
    }
    private static SolidFuelHeaterBlockEntity heater(){return(SolidFuelHeaterBlockEntity)level.getBlockEntity(core);}
    private static void select(Minecraft c,int slot){c.player.getInventory().selected=slot;c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));}
    private static void use(Minecraft c){var at=core.north();var result=c.gameMode.useItemOn(c.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at).add(0,0,-.5),Direction.NORTH,at,false));require(result.consumesAction(),"Actual source proxy open rejected: "+result);}
    private static void capture(Minecraft c,String name){captures++;org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(),4,4);Screenshot.grab(c.gameDirectory,name,c.getMainRenderTarget(),m->saved.incrementAndGet());}
    private static void advance(int next){phase=next;phaseTick=ticks;confirmed.set(false);}
    private static void observe(Minecraft c,BooleanSupplier check){if(confirmed.get()||!probing.compareAndSet(false,true))return;int epoch=phase;c.getSingleplayerServer().execute(()->{try{if(phase==epoch&&check.getAsBoolean())confirmed.set(true);}catch(Throwable t){failure.compareAndSet(null,t);}finally{probing.set(false);}});}
    private static void guarded(Runnable work){try{work.run();}catch(Throwable t){failure.compareAndSet(null,t);}}
    private static long catalogRevision(){if(!Boolean.getBoolean("hbm_m.expectJei"))return 0;try{return(Long)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("solidHeaterCatalogRevision").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static boolean jei(boolean restore){try{return(Boolean)Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifySolidFuelHeaterProfileClientSmoke",boolean.class).invoke(null,restore);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void beginRestore(Minecraft c){
        if(phase>=90)return;c.player.closeContainer();c.setScreen(null);advance(90);
        c.getSingleplayerServer().execute(()->{
            try{
                var p=c.getSingleplayerServer().getPlayerList().getPlayer(c.player.getUUID());
                if(original!=null)apply(p,original);
                if(effects!=null){
                    p.closeContainer();if(level!=null&&core!=null)level.destroyBlock(core,false);
                    for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory[i]);p.setItemInHand(InteractionHand.OFF_HAND,offhand);p.getInventory().selected=selected;
                    p.removeAllEffects();for(var effect:effects)p.addEffect(new MobEffectInstance(effect));p.setHealth(health);p.setAbsorptionAmount(absorption);p.getFoodData().setFoodLevel(food);p.getFoodData().setSaturation(saturation);p.setRemainingFireTicks(fire);
                    com.hbm_m.radiation.PlayerHandler.setPlayerRads(p,dose);com.hbm_m.extprop.HbmLivingProps.setRadEnv(p,radEnv);com.hbm_m.extprop.HbmLivingProps.setRadBuf(p,radBuf);p.setNoGravity(gravity);p.setInvulnerable(invulnerable);p.setDeltaMovement(Vec3.ZERO);p.teleportTo(level,previous.x,previous.y,previous.z,yaw,pitch);
                }
                restored.set(true);
            }catch(Throwable t){failure.compareAndSet(null,t);MainRegistry.LOGGER.error("Heater profile restore failed",t);}
        });
    }
    private static void require(boolean check,String message){if(!check)throw new AssertionError(message);}
}
