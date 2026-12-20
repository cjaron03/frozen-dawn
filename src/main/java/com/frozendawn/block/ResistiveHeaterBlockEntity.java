package com.frozendawn.block;

import com.frozendawn.init.*;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.world.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** RH-5. Allocation and readings are transient; electricity is paid before heat enters the solver. */
public final class ResistiveHeaterBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MAX_WATTS=50_000, DEFAULT_LIMIT_WATTS=5_000;
    public static final double HEAT_PER_JOULE=RoomThermalManager.BASE_HEATER_POWER/3500.0;
    /** A heater climbs at most this much per second, so a brief cold dip cannot spike past lower-tier loads. Dropping is immediate. */
    public static final int RAMP_WATTS_PER_SECOND=5_000;
    /** Outdoors, a heater with iced or icing Arc Fence wire in reach asks for this much more, flat (owner ruling 2026-12-17). */
    public static final int DE_ICE_WATTS=1000;
    private int request,previous,draw,allocated,deIce;
    private long deIcedAt=Long.MIN_VALUE;
    private int powerLimitWatts=DEFAULT_LIMIT_WATTS;
    private double temperature=Double.NaN,target=20,used;
    private boolean air;
    private long second=Long.MIN_VALUE;
    public ResistiveHeaterBlockEntity(BlockPos p,BlockState s){super(ModBlockEntities.RESISTIVE_HEATER.get(),p,s);}
    public int powerLimitWatts(){return powerLimitWatts;}
    public void setPowerLimitWatts(int watts){
        int limit=Math.clamp(watts,0,MAX_WATTS)/1000*1000;
        if(powerLimitWatts!=limit){powerLimitWatts=limit;setChanged();}
    }
    public void allocation(int watts){allocated=Math.clamp(watts,0,powerLimitWatts);}
    public int requestWatts(){return request;}
    public int drawWatts(){return draw;}
    public double temperature(){return temperature;}
    public double target(){return target;}
    public boolean airPresent(){return air;}
    public int rampLimitWatts(){return Math.min(powerLimitWatts,previous+RAMP_WATTS_PER_SECOND);}
    public void prepare(long tick,int watts,double sensed,double target,boolean air){
        if(second!=tick){second=tick;previous=request;used=0;draw=allocated=0;
            deIce=level instanceof ServerLevel l&&powerLimitWatts>=DE_ICE_WATTS&&com.frozendawn.defense.ArcFenceIcing.wantsHeat(l,worldPosition)?DE_ICE_WATTS:0;}
        // The de-icing load comes out of the power limit first; room heating gets the rest.
        request=Math.clamp(watts,0,Math.max(0,rampLimitWatts()-deIce))+deIce;temperature=sensed;this.target=target;this.air=air;
    }
    public void reading(double sensed,double target,boolean air){temperature=sensed;this.target=target;this.air=air;}
    public int deIceWatts(){return deIce;}
    /** The grid paid this second's de-icing at tick. */
    public void deIced(long tick){deIcedAt=tick;}
    /** Paid to de-ice at the latest allocation, which lasts until the next one, 20 ticks on. */
    public boolean deIcing(long now){return deIcedAt!=Long.MIN_VALUE&&now>=deIcedAt&&now-deIcedAt<=20;}
    public void paid(double joules){used+=joules;draw=(int)Math.ceil(used-1e-9);}
    public int status(){return powerLimitWatts==0?6:!Double.isFinite(temperature)?0:draw>0?(allocated<request?5:air?2:3):request>0?1:4;}
    public void publish(){if(level!=null){boolean active=draw>0;var s=getBlockState();if(s.getValue(ResistiveHeaterBlock.LIT)!=active)level.setBlock(worldPosition,s.setValue(ResistiveHeaterBlock.LIT,active),3);}}
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel l)PowerNetworks.heaterLoaded(l,worldPosition);}
    @Override public void setRemoved(){if(level instanceof ServerLevel l)PowerNetworks.heaterRemoved(l,worldPosition);super.setRemoved();}
    public void serverTick(){if(level instanceof ServerLevel l){
        if(draw>0)com.frozendawn.event.BlindArchitectEvents.machine(l,worldPosition);
        if(l.getGameTime()%20==0)RoomAtmosphere.keepAlive(this);
    }}
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag t,net.minecraft.core.HolderLookup.Provider r){super.loadAdditional(t,r);powerLimitWatts=t.contains("PowerLimitWatts")?Math.clamp(t.getInt("PowerLimitWatts"),0,MAX_WATTS)/1000*1000:DEFAULT_LIMIT_WATTS;request=previous=draw=allocated=deIce=0;deIcedAt=Long.MIN_VALUE;used=0;temperature=Double.NaN;target=20;air=false;second=Long.MIN_VALUE;}
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag t,net.minecraft.core.HolderLookup.Provider r){super.saveAdditional(t,r);t.putInt("PowerLimitWatts",powerLimitWatts);}
    public boolean stillValid(Player p){return !p.isSpectator()&&level!=null&&p.level()==level&&level.isLoaded(worldPosition)&&level.getBlockEntity(worldPosition)==this&&p.distanceToSqr(worldPosition.getCenter())<=64;}
    @Override public Component getDisplayName(){return Component.translatable("block.frozendawn.resistive_heater");}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player p){return new ResistiveHeaterMenu(id,inv,this);}
}
