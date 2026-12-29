package com.frozendawn.power;

import com.frozendawn.FrozenDawn;
import com.frozendawn.init.ModItems;
import com.frozendawn.network.PowerLinksPayload;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Bounded loaded graph. Saved links survive chunk unload; inactive edges do not connect networks. */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class PowerNetworks {
    private static final Map<ServerLevel, Runtime> LEVELS = new WeakHashMap<>();
    private static final class Runtime {
        long revision = -1;
        long geometryRevision;
        long coordinatedTick=Long.MIN_VALUE;
        final ArrayDeque<PowerLink> pending = new ArrayDeque<>();
        final Set<PowerLink> pendingSet = new HashSet<>();
        final Set<PowerLink> undecided = new HashSet<>();
        long undecidedRetry = Long.MIN_VALUE;
        final Set<PowerLink> active = new TreeSet<>();
        Map<BlockPos, Set<BlockPos>> components = Map.of();
        boolean graphDirty = true;
        Map<BlockPos, Budget> budgets = Map.of();
        Map<BlockPos, PowerMonitorReading> monitorReadings = Map.of();
        /** Per cell, the component's generation and how much of it loads and banks took last interval. */
        Map<BlockPos, Absorption> absorption = Map.of();
        Set<BlockPos> powered = Set.of();
        Set<BlockPos> lamps = Set.of();
        final Set<BlockPos> stores = new TreeSet<>();
        /** Formed Hyperions' ports, by controller: chained together as extra edges so one battery is one component. */
        final Map<BlockPos, List<BlockPos>> hyperions = new HashMap<>();
        final Map<BlockPos,Long> storeEnergyTicks = new HashMap<>();
        final Set<BlockPos> machines = new TreeSet<>();
        final Set<BlockPos> heaters = new TreeSet<>();
        final Set<BlockPos> airlocks = new TreeSet<>();
        Map<Long,BlockPos> airlockInputs = Map.of();
        final Map<BlockPos,PumpGrant> pumpGrants = new HashMap<>();
        final Map<Long,Long> pumpTicks = new HashMap<>();
        final Map<BlockPos,HeaterGrant> heaterGrants = new HashMap<>();
        final Set<BlockPos> lifeSupport = new TreeSet<>();
        Map<BlockPos,Integer> priorityRemaining = Map.of();
        Map<BlockPos, MachineGrant> machineGrants = Map.of();
        final Map<BlockPos, Long> machineTicks = new HashMap<>();
    }
    private static final class HeaterGrant {
        final int watts,generation;final long tick;final List<BlockPos> stores;double used;int batteryPaid,deIce;
        HeaterGrant(int watts,int generation,long tick,List<BlockPos> stores){this.watts=watts;this.generation=generation;this.tick=tick;this.stores=stores;}
    }
    private static final class PumpGrant {
        final int generation; final long expires; final List<BlockPos> stores; final Set<BlockPos> component; int ticks;
        PumpGrant(int generation,long expires,List<BlockPos> stores,Set<BlockPos> component){this.generation=generation;this.expires=expires;this.stores=stores;this.component=Set.copyOf(component);}
    }
    public static final int AIRLOCK_WATTS=2000;
    public static void airlockLoaded(ServerLevel l,BlockPos p){runtime(l).airlocks.add(p.immutable());}
    public static void airlockRemoved(ServerLevel l,BlockPos p){var r=runtime(l);r.airlocks.remove(p);r.pumpGrants.remove(p);}
    private static void prepareAirlocks(ServerLevel l,Runtime r){
        r.airlocks.removeIf(p->!l.isLoaded(p)||!(l.getBlockEntity(p) instanceof com.frozendawn.block.AirlockControllerBlockEntity));
        var selected=new HashMap<Long,BlockPos>();
        for(var p:r.airlocks){
            var panel=(com.frozendawn.block.AirlockControllerBlockEntity)l.getBlockEntity(p);
            var c=panel.assigned()?com.frozendawn.airlock.AirlockSavedState.get(l).byId(panel.chamberId()):null;
            if(c==null||!c.gas.cycling()||!c.panels.contains(p))continue;
            selected.merge(c.id,p,(a,b)->priorityBudget(l,b)>priorityBudget(l,a)?b:a);
        }
        r.airlockInputs=Map.copyOf(selected);
        r.pumpGrants.keySet().retainAll(selected.values());
    }
    public static int airlockDemand(ServerLevel l,Set<BlockPos> component){return (int)runtime(l).airlockInputs.values().stream().filter(component::contains).count()*AIRLOCK_WATTS;}
    public static boolean airlockCanStart(ServerLevel l,com.frozendawn.airlock.AirlockSavedState.Chamber c){
        return c.panels.stream().filter(l::isLoaded).anyMatch(p->priorityBudget(l,p)>=AIRLOCK_WATTS);
    }
    /** One chamber, one paid 100 J tick, even with multiple panels or repeated callbacks. */
    public static boolean consumeAirlockTick(ServerLevel l,com.frozendawn.airlock.AirlockSavedState.Chamber c){
        var r=runtime(l);long tick=l.getGameTime();
        // Validation-only refreshes can suspend an unchanged edge. Resolve the bounded
        // pending work before deciding whether the existing paid connection survived.
        if(r.graphDirty||!r.pending.isEmpty()||r.revision!=PowerNetworkSavedData.get(l).revision())update(l);
        var input=r.airlockInputs.get(c.id);
        var g=input==null?null:r.pumpGrants.get(input);
        if(g==null||tick>g.expires||g.ticks>=20||!g.component.equals(component(l,input))||r.pumpTicks.getOrDefault(c.id,Long.MIN_VALUE)==tick
                ||!l.isLoaded(input)||!c.panels.contains(input)||!(l.getBlockEntity(input) instanceof com.frozendawn.block.AirlockControllerBlockEntity))return false;
        int generation=Math.min(g.generation,component(l,input).stream().mapToInt(p->supplyWatts(l,p)).sum());
        // A changed generator requires a fresh allocation; never borrow another load's reservation.
        if(generation<g.generation)return false;
        int needed=(AIRLOCK_WATTS-generation)/20;
        var stores=stores(l,g.stores);
        if(stores.stream().mapToLong(EnergyStore::availableEnergy).sum()<needed)return false;
        for(var store:stores){int drawn=(int)store.drawEnergy(needed);needed-=drawn;store.publishMachineDraw(drawn);if(needed==0)break;}
        g.ticks++;r.pumpTicks.put(c.id,tick);return true;
    }
    private record MachineGrant(int generationWatts, List<BlockPos> stores, long expires) {}
    private record Budget(int supplyWatts, int demandWatts, long storedJoules) {}
    public record Reading(int nodes, int links, int inactiveLinks, double supplyKw, double demandKw, double storedKj) {}
    public record Absorption(int supplyWatts, int absorbedWatts) { static final Absorption NONE = new Absorption(0, 0); }
    private PowerNetworks() {}
    private static Runtime runtime(ServerLevel level) { return LEVELS.computeIfAbsent(level, unused -> new Runtime()); }
    public static void heaterLoaded(ServerLevel l,BlockPos p){runtime(l).heaters.add(p.immutable());}
    public static void heaterRemoved(ServerLevel l,BlockPos p){var r=runtime(l);r.heaters.remove(p);r.heaterGrants.remove(p);}
    public static List<BlockPos> heaters(ServerLevel l){var r=runtime(l);r.heaters.removeIf(p->!l.isLoaded(p)||!(l.getBlockEntity(p) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity));return List.copyOf(r.heaters);}
    /** The grant left for room heating: an Arc Fence de-icing load is paid before rooms see it. */
    public static int heaterGrant(ServerLevel l,BlockPos p){var g=runtime(l).heaterGrants.get(p);return g!=null&&g.tick==l.getGameTime()?g.watts-g.deIce:0;}
    /** Pay before delivery. Fractional joules round up cumulatively, at most one joule per heater-second. */
    public static double consumeHeaterEnergy(ServerLevel l,BlockPos p,double joules){
        var g=runtime(l).heaterGrants.get(p);
        if(g==null||g.tick!=l.getGameTime()||!Double.isFinite(joules)||joules<=0||!l.isLoaded(p)||!(l.getBlockEntity(p) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity h))return 0;
        double q=Math.min(joules,Math.max(0,g.watts-g.used));
        int debt=(int)Math.ceil(Math.max(0,g.used+q-g.generation)-1e-9)-g.batteryPaid;
        var stores=stores(l,g.stores);
        if(stores.stream().mapToLong(EnergyStore::availableEnergy).sum()<debt)return 0;
        int needed=debt;for(var store:stores){int drawn=(int)store.drawEnergy(needed);needed-=drawn;store.publishHeaterDraw(drawn);if(needed==0)break;}
        g.batteryPaid+=debt;g.used+=q;h.paid(q);return q;
    }
    /** A heater's flat de-icing load is paid whole, up front, or not at all. */
    private static void payDeIce(ServerLevel l,HeaterGrant g,BlockPos p,com.frozendawn.block.ResistiveHeaterBlockEntity heater){
        int watts=heater.deIceWatts();
        if(watts<=0||g.deIce>0||g.watts<watts)return;
        if(consumeHeaterEnergy(l,p,watts)>=watts-1e-9){g.deIce=watts;heater.deIced(l.getGameTime());}
    }
    public static void pixieLoaded(ServerLevel l,BlockPos p){runtime(l).lifeSupport.add(p.immutable());}
    public static void pixieRemoved(ServerLevel l,BlockPos p){runtime(l).lifeSupport.remove(p);}
    /** Cached active neighbors only. Oxygen plumbing is an explicit PIXIE-to-tank Binder link. */
    public static List<com.frozendawn.block.OxygenReservoirBlockEntity> linkedOxygenTanks(ServerLevel l,BlockPos p){
        return runtime(l).active.stream().filter(link->link.touches(p)).map(link->link.a().equals(p)?link.b():link.a())
                .sorted().filter(l::isLoaded).map(l::getBlockEntity).filter(com.frozendawn.block.OxygenReservoirBlockEntity.class::isInstance)
                .map(com.frozendawn.block.OxygenReservoirBlockEntity.class::cast).toList();
    }
    /** Loaded radiators on saved coolant links of one port. Coolant legality is only type and range, so these
     * links are read directly and never flicker while unrelated geometry edits revalidate electrical paths. */
    public static List<BlockPos> coolantRadiators(ServerLevel l,BlockPos port){
        if(!l.isLoaded(port)||!(l.getBlockState(port).getBlock() instanceof com.frozendawn.block.CoolantPortBlock))return List.of();
        return PowerNetworkSavedData.get(l).links().stream().filter(link->link.touches(port)).map(link->link.a().equals(port)?link.b():link.a())
                .filter(p->p.distSqr(port)<=com.frozendawn.block.CoolantPortBlock.LINK_RANGE*com.frozendawn.block.CoolantPortBlock.LINK_RANGE)
                .sorted().filter(l::isLoaded).filter(p->l.getBlockState(p).getBlock() instanceof com.frozendawn.block.ReactorRadiatorBlock).toList();
    }
    /** Load-follow target from the last allocation: demand, plus a charging margin while banks are below
     * capacity, minus what other generators already supply. Unlinked reactors are asked for nothing. */
    public static int loadFollowTargetWatts(ServerLevel l,BlockPos p,int ownWatts){
        var m=runtime(l).monitorReadings.get(p);if(m==null||!m.connected())return 0;
        long charge=(m.storedJoules()<m.capacityJoules()?com.frozendawn.block.ReactorControllerBlockEntity.CHARGE_MARGIN_WATTS:0)+hyperionHeadroomWatts(l,p);
        return (int)Math.max(0,Math.min(Integer.MAX_VALUE,m.demandWatts()+charge+scheduledWatts(l,p)-Math.max(0,m.generationWatts()-ownWatts)));
    }
    /** What the Hyperions on this node's network can still take this second: load-follow fills them as fast as their ports allow. */
    public static long hyperionHeadroomWatts(ServerLevel l,BlockPos p){
        long sum=0;for(var store:stores(l,component(l,p)))if(store instanceof com.frozendawn.block.HyperionControllerBlockEntity c)sum+=c.chargeHeadroomWatts();
        return sum;
    }
    /** Scheduled load: an armed Uplink announces its transmit draw so load-follow ramps before it starts. Nothing is served. */
    static long scheduledWatts(ServerLevel l,BlockPos p){
        long sum=0;for(var cell:component(l,p))if(l.isLoaded(cell)&&l.getBlockEntity(cell) instanceof com.frozendawn.block.UplinkConsoleBlockEntity c)sum+=c.scheduledWatts();
            else if(l.isLoaded(cell)&&l.getBlockEntity(cell) instanceof com.frozendawn.block.SfrPowerPortBlockEntity sfr)sum+=sfr.scheduledWatts();
        return sum;
    }
    public static Set<BlockPos> component(ServerLevel l,BlockPos p){return runtime(l).components.getOrDefault(p,Set.of(p));}
    public static void accountHeating(ServerLevel l){var r=runtime(l);if(!heaters(l).isEmpty()&&r.coordinatedTick!=l.getGameTime()){update(l);account(l);r.coordinatedTick=l.getGameTime();}}
    public static void accountLifeSupport(ServerLevel l){account(l);runtime(l).coordinatedTick=l.getGameTime();}
    /** Physical loaded supply and stored energy for planning; no energy transfer or forced chunks. */
    public static long priorityBudget(ServerLevel l,BlockPos p){var cells=component(l,p);return cells.stream().mapToLong(node->supplyWatts(l,node)).sum()+stores(l,cells).stream().mapToLong(EnergyStore::availableEnergy).sum();}
    public static int priorityHeadroom(ServerLevel l,BlockPos p){return runtime(l).priorityRemaining.getOrDefault(p,0);}
    public static void storageLoaded(ServerLevel level, BlockPos pos) { runtime(level).stores.add(pos.immutable()); }
    public static void storageRemoved(ServerLevel level, BlockPos pos) { var rt=runtime(level);rt.stores.remove(pos);rt.storeEnergyTicks.remove(pos); }
    public static void machineLoaded(ServerLevel level, BlockPos pos) { runtime(level).machines.add(pos.immutable()); }
    public static void machineRemoved(ServerLevel level, BlockPos pos) {
        var rt=runtime(level);rt.machines.remove(pos);rt.machineTicks.remove(pos);
        var grants=new HashMap<>(rt.machineGrants);grants.remove(pos);rt.machineGrants=Map.copyOf(grants);
    }
    /** Allocation reserves capacity once per second; cells pay only for actual processing ticks.
     * A partial/blocked job never burns its unused battery reservation. No prepaid energy is saved. */
    public static boolean consumeMachineTick(ServerLevel level, BlockPos pos) {
        var rt=runtime(level);var grant=rt.machineGrants.get(pos);long tick=level.getGameTime();
        if(grant==null||tick>grant.expires()||!level.isLoaded(pos)
                ||rt.machineTicks.getOrDefault(pos,Long.MIN_VALUE)==tick)return false;
        if(!(level.getBlockEntity(pos) instanceof PoweredMachine furnace)||!furnace.wantsPower())return false;
        // Revalidate the live component before paying: cut links must not keep a stale
        // processing grant alive until the next allocation.
        if(rt.graphDirty||rt.revision!=PowerNetworkSavedData.get(level).revision())update(level);
        var cells=component(level,pos);
        if(cells.size()<2||!cells.containsAll(grant.stores()))return false;
        // Generation that fell since allocation (a reactor wobbling around its target) is paid
        // from the banks, up to this machine's generator share; with no charge left it pauses.
        int live=cells.stream().mapToInt(p->supplyWatts(level,p)).sum();
        int shortfall=Math.min(grant.generationWatts(),Math.max(0,rt.monitorReadings.getOrDefault(pos,PowerMonitorReading.EMPTY).generationWatts()-live));
        int needed=Math.max(0,furnace.demandWatts()-grant.generationWatts()+shortfall)/20;
        var stores=stores(level,grant.stores());
        if(stores.stream().mapToLong(EnergyStore::availableEnergy).sum()<needed)return false;
        for(var store:stores){int drawn=(int)store.drawEnergy(needed);needed-=drawn;store.publishMachineDraw(drawn);if(needed==0)break;}
        rt.machineTicks.put(pos,tick);return true;
    }
    public static PowerLinkRules.Result link(ServerLevel level, BlockPos a, BlockPos b) {
        var result = PowerLinkRules.validate(level, a, b);
        if (result != PowerLinkRules.Result.OK) return result;
        var data = PowerNetworkSavedData.get(level); var link = new PowerLink(a, b);
        if (data.links().contains(link)) return PowerLinkRules.Result.DUPLICATE;
        if (!data.add(link)) return PowerLinkRules.Result.LIMIT;
        var rt = runtime(level); revokePumpGrants(rt,link); rt.active.add(link); rt.graphDirty = true;
        return PowerLinkRules.Result.OK;
    }
    public static int clear(ServerLevel level, BlockPos pos) {
        int removed = PowerNetworkSavedData.get(level).clear(pos);
        var rt = runtime(level); revokePumpGrants(rt,pos); rt.active.removeIf(link -> link.touches(pos)); rt.graphDirty = true;
        return removed;
    }
    /** Physical node removal clears saved links. Ordinary solid material changes do not
     * change beam legality. Geometry edits suspend only affected connections. */
    public static void blockChanged(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        boolean node=before.getBlock()!=after.getBlock()&&(PowerLinkRules.range(before)>0||PowerLinkRules.range(after)>0);
        if(before.getBlock()!=after.getBlock()&&PowerLinkRules.range(before)>0)clear(level,pos);
        var rt=LEVELS.get(level);if(rt==null)return;
        boolean passage=com.frozendawn.world.RoomAtmosphere.isPassage(level,pos,before)!=com.frozendawn.world.RoomAtmosphere.isPassage(level,pos,after);
        boolean port=before.getBlock()!=after.getBlock()&&(isFeedthrough(before)||isFeedthrough(after));
        if(!node&&!passage&&!port)return;
        var rooms=com.frozendawn.world.RoomAtmosphere.cachedRoomViews(level).stream().map(com.frozendawn.world.RoomAtmosphere.RoomView::geometry).toList();
        var touched=rooms.stream().filter(g->g.cells().contains(pos)||g.walls().contains(pos)).toList();
        invalidate(level,rt,link->{
            // A path stays within its 32 block range, so one that crosses pos is also near it: a far link needs no path
            // unless a room that changed might hold it.
            boolean near=near(link,pos);
            if(!near&&touched.isEmpty())return false;
            var path=PowerLinkRules.path(link.a(),link.b());
            return path.contains(pos)||touched.stream().anyMatch(g->touches(g,path))||near&&!protectedRoom(rooms,path);
        },null);
    }
    /** blockChanged for a batch, such as one tick's carve of a crater chunk: one invalidation covers every change.
     * Nearness is tested against the batch's bounding box, which can only refresh a few more links. */
    public static void blocksChanged(ServerLevel level, List<com.frozendawn.world.BlockChangeHooks.Change> changes) {
        var rt=LEVELS.get(level);boolean any=false;
        // With no links there is nothing to suspend; skip the per-block geometry tests.
        boolean linked=rt!=null&&!PowerNetworkSavedData.get(level).links().isEmpty();
        var moved=new HashSet<BlockPos>();int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,minZ=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,maxY=Integer.MIN_VALUE,maxZ=Integer.MIN_VALUE;
        for(var c:changes){var pos=c.pos();var before=c.before();var after=c.after();
            boolean node=before.getBlock()!=after.getBlock()&&(PowerLinkRules.range(before)>0||PowerLinkRules.range(after)>0);
            if(before.getBlock()!=after.getBlock()&&PowerLinkRules.range(before)>0)clear(level,pos);
            if(!linked)continue;
            boolean passage=com.frozendawn.world.RoomAtmosphere.isPassage(level,pos,before)!=com.frozendawn.world.RoomAtmosphere.isPassage(level,pos,after);
            boolean port=before.getBlock()!=after.getBlock()&&(isFeedthrough(before)||isFeedthrough(after));
            if(!node&&!passage&&!port)continue;
            any=true;moved.add(pos);
            minX=Math.min(minX,pos.getX());minY=Math.min(minY,pos.getY());minZ=Math.min(minZ,pos.getZ());
            maxX=Math.max(maxX,pos.getX());maxY=Math.max(maxY,pos.getY());maxZ=Math.max(maxZ,pos.getZ());
        }
        if(rt!=null&&!linked){rt.geometryRevision++;return;}
        if(!any)return;
        var rooms=com.frozendawn.world.RoomAtmosphere.cachedRoomViews(level).stream().map(com.frozendawn.world.RoomAtmosphere.RoomView::geometry).toList();
        var touched=rooms.stream().filter(g->moved.stream().anyMatch(p->g.cells().contains(p)||g.walls().contains(p))).toList();
        var box=new net.minecraft.world.phys.AABB(minX-80,minY-48,minZ-80,maxX+80,maxY+48,maxZ+80);
        invalidate(level,rt,link->{var path=PowerLinkRules.path(link.a(),link.b());
            return path.stream().anyMatch(moved::contains)||touched.stream().anyMatch(g->touches(g,path))
                    ||!protectedRoom(rooms,path)&&(inside(box,link.a())||inside(box,link.b()));
        },null);
    }
    private static boolean inside(net.minecraft.world.phys.AABB box,BlockPos p){
        return p.getX()>=box.minX&&p.getX()<=box.maxX&&p.getY()>=box.minY&&p.getY()<=box.maxY&&p.getZ()>=box.minZ&&p.getZ()<=box.maxZ;
    }
    private static boolean isFeedthrough(BlockState s){return s.getBlock() instanceof com.frozendawn.block.PowerRelayBlock relay&&relay.isFeedthrough();}
    private static boolean near(PowerLink link,BlockPos p){return near(link.a(),p)||near(link.b(),p);}
    private static boolean near(BlockPos a,BlockPos b){return Math.abs(a.getX()-b.getX())<=80&&Math.abs(a.getZ()-b.getZ())<=80&&Math.abs(a.getY()-b.getY())<=48;}
    private static boolean touches(com.frozendawn.world.RoomAtmosphere.Geometry g,List<BlockPos> path){return path.stream().anyMatch(p->g.cells().contains(p)||g.walls().contains(p));}
    private static boolean protectedRoom(List<com.frozendawn.world.RoomAtmosphere.Geometry> rooms,List<BlockPos> path){
        return rooms.stream().anyMatch(g->(g.cells().contains(path.getFirst())||g.walls().contains(path.getFirst()))
                &&(g.cells().contains(path.getLast())||g.walls().contains(path.getLast()))
                &&path.stream().allMatch(p->g.cells().contains(p)||g.walls().contains(p)));
    }
    /** Runs inside chunk-load events: it must never wait on a chunk that is still loading, or the server deadlocks. */
    static boolean coolantLink(ServerLevel l,PowerLink link){
        return com.frozendawn.world.ReadyChunks.ready(l,link.a())&&com.frozendawn.world.ReadyChunks.ready(l,link.b())
                &&PowerLinkRules.coolant(l.getBlockState(link.a()))&&PowerLinkRules.coolant(l.getBlockState(link.b()));
    }
    private static void enqueue(Runtime rt,PowerLink link){if(rt.pendingSet.add(link))rt.pending.addLast(link);}
    private static void revokePumpGrants(Runtime rt,BlockPos node) {
        var component=rt.components.getOrDefault(node,Set.of(node));
        rt.pumpGrants.keySet().removeIf(component::contains);
    }
    private static void revokePumpGrants(Runtime rt,PowerLink link) {
        revokePumpGrants(rt,link.a());revokePumpGrants(rt,link.b());
    }
    private static void invalidate(ServerLevel l,Runtime rt,java.util.function.Predicate<PowerLink> affected,net.minecraft.world.level.ChunkPos unloadedChunk){
        rt.geometryRevision++;
        for(var link:PowerNetworkSavedData.get(l).links()){
            // Already queued for a re-check: only an unload has more to do. A build that sets many blocks in one tick
            // then tests each link once, not once per block.
            if(unloadedChunk==null&&rt.pendingSet.contains(link)||!affected.test(link))continue;
            // Coolant pipes are legal by type and range alone; geometry cannot break a live one.
            if(coolantLink(l,link)&&rt.active.contains(link))continue;
            // An unloaded power path drops immediately. Other refreshes keep the link and its
            // grant live until the re-check actually fails, so a door never splits a network.
            if(unloadedChunk!=null&&PowerLinkRules.path(link.a(),link.b()).stream()
                    .anyMatch(p->new net.minecraft.world.level.ChunkPos(p).equals(unloadedChunk))){
                revokePumpGrants(rt,link);if(rt.active.remove(link))rt.graphDirty=true;
            }
            enqueue(rt,link);
        }
    }
    private static void chunkChanged(ServerLevel l,net.minecraft.world.level.chunk.ChunkAccess chunk,boolean unloaded){
        var rt=LEVELS.get(l);if(rt==null)return;var cp=chunk.getPos();
        var rooms=com.frozendawn.world.RoomAtmosphere.cachedRoomViews(l).stream().map(com.frozendawn.world.RoomAtmosphere.RoomView::geometry).toList();
        var touched=rooms.stream().filter(g->java.util.stream.Stream.concat(g.cells().stream(),g.walls().stream()).anyMatch(p->new net.minecraft.world.level.ChunkPos(p).equals(cp))).toList();
        invalidate(l,rt,link->{var path=PowerLinkRules.path(link.a(),link.b());
            boolean close=List.of(link.a(),link.b()).stream().anyMatch(p->Math.abs((p.getX()>>4)-cp.x)<=5&&Math.abs((p.getZ()>>4)-cp.z)<=5);
            return path.stream().anyMatch(p->new net.minecraft.world.level.ChunkPos(p).equals(cp))
                    ||touched.stream().anyMatch(g->touches(g,path))||!protectedRoom(rooms,path)&&close;
        },unloaded?cp:null);
    }
    @SubscribeEvent public static void chunkLoad(ChunkEvent.Load event){if(event.getLevel() instanceof ServerLevel l)chunkChanged(l,event.getChunk(),false);}
    @SubscribeEvent public static void chunkUnload(ChunkEvent.Unload event){if(event.getLevel() instanceof ServerLevel l)chunkChanged(l,event.getChunk(),true);}
    public static void update(ServerLevel level) {
        var data = PowerNetworkSavedData.get(level); var rt = runtime(level);
        if (rt.revision != data.revision()) {
            rt.pendingSet.retainAll(data.links());rt.pending.removeIf(link->!rt.pendingSet.contains(link));
            for(var link:rt.active)if(!data.links().contains(link))revokePumpGrants(rt,link);
            rt.active.retainAll(data.links());
            for(var link:data.links())if(!rt.active.contains(link))enqueue(rt,link);
            rt.revision = data.revision(); rt.graphDirty = true;
        }
        // A room still being scanned (a door just joined a large base) has no seal decision yet.
        // Such links keep their current state and are re-checked a few ticks later, not dropped.
        if (!rt.undecided.isEmpty() && level.getGameTime() >= rt.undecidedRetry) {
            for (var link : rt.undecided) if (data.links().contains(link)) enqueue(rt, link);
            rt.undecided.clear();
        }
        // Never force chunks, and never perform an unbounded flood-fill loop in a server tick.
        for (int budget = 0; budget < 8 && !rt.pending.isEmpty(); budget++) {
            var link = rt.pending.removeFirst();rt.pendingSet.remove(link);
            var result = PowerLinkRules.validate(level, link.a(), link.b());
            if (result == PowerLinkRules.Result.OK) {
                if (!rt.active.contains(link)) {rt.active.add(link);rt.graphDirty=true;}
            } else if (result == PowerLinkRules.Result.UNKNOWN_SEAL) {
                if (rt.undecided.isEmpty()) rt.undecidedRetry = level.getGameTime() + 5;
                rt.undecided.add(link);
            } else if (rt.active.contains(link)) {revokePumpGrants(rt,link);rt.active.remove(link);rt.graphDirty=true;}
        }
        if (rt.graphDirty) {
            var neighbors = new HashMap<BlockPos, Set<BlockPos>>();
            for (var link : rt.active) {
                neighbors.computeIfAbsent(link.a(), unused -> new HashSet<>()).add(link.b());
                neighbors.computeIfAbsent(link.b(), unused -> new HashSet<>()).add(link.a());
            }
            for (var ports : rt.hyperions.values()) for (int i = 1; i < ports.size(); i++) {
                neighbors.computeIfAbsent(ports.get(i - 1), unused -> new HashSet<>()).add(ports.get(i));
                neighbors.computeIfAbsent(ports.get(i), unused -> new HashSet<>()).add(ports.get(i - 1));
            }
            var components = new HashMap<BlockPos, Set<BlockPos>>();
            for (var node : neighbors.keySet()) if (!components.containsKey(node)) {
                var cells = new HashSet<BlockPos>(); var queue = new ArrayDeque<BlockPos>(); queue.add(node);
                while (!queue.isEmpty()) { var next = queue.removeFirst();
                    if (cells.add(next)) queue.addAll(neighbors.getOrDefault(next, Set.of())); }
                var frozen = Set.copyOf(cells); for (var cell : cells) components.put(cell, frozen);
            }
            rt.components = Map.copyOf(components); rt.graphDirty = false;
        }
    }
    public static long geometryRevision(ServerLevel level) { return runtime(level).geometryRevision; }
    public static Reading reading(ServerLevel level, BlockPos node) {
        var rt = runtime(level); var cells = rt.components.getOrDefault(node, Set.of(node));
        int links = (int) rt.active.stream().filter(link -> cells.contains(link.a())).count();
        int inactive = (int) PowerNetworkSavedData.get(level).links().stream()
                .filter(link -> (cells.contains(link.a()) || cells.contains(link.b())) && !rt.active.contains(link)).count();
        var budget = rt.budgets.getOrDefault(node, new Budget(supplyWatts(level, node), demandWatts(level, node), storedJoules(level, node)));
        return new Reading(cells.size(), links, inactive, budget.supplyWatts() / 1000.0, budget.demandWatts() / 1000.0, budget.storedJoules() / 1000.0);
    }
    public static Absorption absorption(ServerLevel level, BlockPos node) { return runtime(level).absorption.getOrDefault(node, Absorption.NONE); }
    public static PowerMonitorReading monitorReading(ServerLevel level, BlockPos pos) {
        var rt=runtime(level);
        if(!level.isLoaded(pos)||!rt.components.containsKey(pos))return PowerMonitorReading.EMPTY;
        return rt.monitorReadings.getOrDefault(pos,PowerMonitorReading.EMPTY);
    }
    private static int supplyWatts(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return 0;
        if (level.getBlockEntity(pos) instanceof com.frozendawn.block.ReactorControllerBlockEntity reactor) return reactor.powerWatts();
        if (level.getBlockEntity(pos) instanceof com.frozendawn.block.SfrPowerPortBlockEntity sfr) return sfr.supplyWatts();
        if (level.getBlockEntity(pos) instanceof com.frozendawn.block.IcarusPowerPortBlockEntity icarus) return icarus.supplyWatts();
        return level.getBlockEntity(pos) instanceof com.frozendawn.block.GeothermalCoreBlockEntity core
                ? core.getPowerShare() * 200 : 0;
    }
    private static long storedJoules(ServerLevel level, BlockPos pos) {
        return store(level, pos).map(EnergyStore::storedEnergy).orElse(0L);
    }
    /** The store a node reaches: a bank or dock itself. Never loads chunks. */
    public static Optional<EnergyStore> store(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return Optional.empty();
        var be = level.getBlockEntity(pos);
        if (be instanceof com.frozendawn.block.PowerStorageBlockEntity bank) return Optional.of(bank);
        if (be instanceof com.frozendawn.block.HyperionPortBlockEntity port) return port.controller().map(EnergyStore.class::cast);
        return be instanceof com.frozendawn.block.HyperionControllerBlockEntity c && c.shell().valid() ? Optional.of(c) : Optional.empty();
    }
    /** Nodes whose block can hold a store, formed or not; the runtime keeps them registered across formation. */
    private static boolean storeBlock(ServerLevel level, BlockPos pos) {
        var be = level.getBlockEntity(pos);
        return be instanceof com.frozendawn.block.PowerStorageBlockEntity || be instanceof com.frozendawn.block.HyperionPortBlockEntity;
    }
    public static void hyperionFormed(ServerLevel level, BlockPos controller, List<BlockPos> ports) {
        var rt = runtime(level); var copy = List.copyOf(ports);
        if (!copy.equals(rt.hyperions.put(controller.immutable(), copy))) rt.graphDirty = true;
    }
    public static void hyperionUnformed(ServerLevel level, BlockPos controller) {
        var rt = LEVELS.get(level); if (rt != null && rt.hyperions.remove(controller) != null) rt.graphDirty = true;
    }
    /** One node per distinct store among these positions, loaded only, in sorted order: the first node that reaches it. */
    static List<BlockPos> storeNodes(ServerLevel level, Collection<BlockPos> nodes) {
        var keys = new HashSet<BlockPos>(); var out = new ArrayList<BlockPos>();
        for (var p : new TreeSet<>(nodes)) store(level, p).ifPresent(s -> { if (keys.add(s.storeKey())) out.add(p); });
        return out;
    }
    /** The distinct stores these positions reach, loaded only, in sorted order. */
    public static List<EnergyStore> stores(ServerLevel level, Collection<BlockPos> nodes) {
        var keys = new HashSet<BlockPos>(); var out = new ArrayList<EnergyStore>();
        for (var p : new TreeSet<>(nodes)) store(level, p).ifPresent(s -> { if (keys.add(s.storeKey())) out.add(s); });
        return out;
    }
    private static int demandWatts(ServerLevel level, BlockPos pos) {
        if(runtime(level).airlockInputs.containsValue(pos))return AIRLOCK_WATTS;
        if(level.isLoaded(pos)&&level.getBlockEntity(pos) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity heater)return heater.requestWatts();
        if(level.isLoaded(pos)&&level.getBlockEntity(pos) instanceof com.frozendawn.block.PixieBlockEntity pixie)return pixie.requestWatts();
        if(level.isLoaded(pos)&&level.getBlockEntity(pos) instanceof PoweredMachine furnace)
            return furnace.wantsPower()?furnace.demandWatts():0;
        if(level.isLoaded(pos)&&level.getBlockEntity(pos) instanceof com.frozendawn.block.UplinkConsoleBlockEntity uplink)return uplink.demandWatts();
        if(level.isLoaded(pos)&&level.getBlockEntity(pos) instanceof com.frozendawn.block.PlumbLineBlockEntity gpr)return gpr.demandWatts();
        if(level.isLoaded(pos)&&level.getBlockState(pos).getBlock() instanceof com.frozendawn.block.DeconShowerBlock)
            return com.frozendawn.block.DeconShowerBlock.demandWatts(level.getBlockState(pos));
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof GridLight light
                ? light.demandWatts(level.getBlockState(pos)) : 0;
    }
    /** One-second allocation, in integer watts. Each unique node contributes once, including in cycles. */
    public static void account(ServerLevel level) {
        var rt = runtime(level);
        // Issue replacement grants only against the current active graph.
        if(rt.graphDirty||rt.revision!=PowerNetworkSavedData.get(level).revision())update(level);
        prepareAirlocks(level,rt);
        com.frozendawn.world.RoomThermalManager.prepareElectricHeating(level);
        rt.heaterGrants.entrySet().removeIf(e->e.getValue().tick!=level.getGameTime()||!rt.heaters.contains(e.getKey()));
        var nodes = new TreeSet<BlockPos>();
        nodes.addAll(heaters(level)); nodes.addAll(rt.airlockInputs.values());
        for (var link : PowerNetworkSavedData.get(level).links()) {
            if (level.isLoaded(link.a())) nodes.add(link.a());
            if (level.isLoaded(link.b())) nodes.add(link.b());
        }
        rt.stores.removeIf(pos -> !level.isLoaded(pos) || !storeBlock(level, pos));
        nodes.addAll(rt.stores);
        rt.machines.removeIf(pos -> !level.isLoaded(pos)||!(level.getBlockEntity(pos) instanceof PoweredMachine));
        nodes.addAll(rt.machines);
        rt.lifeSupport.removeIf(p->!level.isLoaded(p)||!(level.getBlockEntity(p) instanceof com.frozendawn.block.PixieBlockEntity));
        nodes.addAll(rt.lifeSupport);
        var priorityRemaining=new HashMap<BlockPos,Integer>();
        rt.machineTicks.keySet().retainAll(rt.machines);
        var machineGrants=new HashMap<BlockPos,MachineGrant>();
        // The duplicate guard belongs to physical stores, so an unrelated freshly linked network
        // receives its first allocation even after another component was queried this tick.
        rt.storeEnergyTicks.keySet().removeIf(pos -> store(level,pos).map(s->!s.storeKey().equals(pos)).orElse(true));
        var visited = new HashSet<BlockPos>(); var budgets = new HashMap<BlockPos, Budget>();
        var monitorReadings=new HashMap<BlockPos,PowerMonitorReading>();
        var absorption=new HashMap<BlockPos,Absorption>();
        var powered = new HashSet<BlockPos>(); var lamps = new HashSet<BlockPos>();
        for (var node : nodes) {
            if (visited.contains(node)) continue;
            var cells = rt.components.getOrDefault(node, Set.of(node)); visited.addAll(cells);
            int supply = 0, demand = 0;
            var loads = new TreeSet<BlockPos>(Comparator.comparingInt((BlockPos p)->level.getBlockEntity(p) instanceof com.frozendawn.block.PixieBlockEntity?0:rt.airlockInputs.containsValue(p)?1:level.getBlockEntity(p) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity?2:level.getBlockEntity(p) instanceof com.frozendawn.block.SweepTurretBlockEntity?4:3).thenComparing(Comparator.naturalOrder()));
            for (var cell : cells) {
                supply += supplyWatts(level, cell); int watts = demandWatts(level, cell); demand += watts;
                if (watts > 0) loads.add(cell);
                if(level.isLoaded(cell)&&level.getBlockState(cell).getBlock() instanceof GridLight) lamps.add(cell);
            }
            var storeNodes = storeNodes(level, cells); var stores = stores(level, storeNodes);
            // Stored joules fund the next one-second interval. Saturate large networks safely.
            long stored = stores.stream().mapToLong(EnergyStore::availableEnergy).sum();
            boolean energyStep=stores.stream().allMatch(store -> rt.storeEnergyTicks.getOrDefault(store.storeKey(),Long.MIN_VALUE)!=level.getGameTime());
            if (!energyStep && !stores.isEmpty()) {
                // Keep the already committed interval, including its served-light decision.
                for (var load : loads) if (rt.powered.contains(load)) {
                    powered.add(load);if(rt.machineGrants.containsKey(load))machineGrants.put(load,rt.machineGrants.get(load));
                }
                for (var cell : cells) {
                    budgets.put(cell,rt.budgets.getOrDefault(cell,new Budget(supply,demand,stored)));
                    monitorReadings.put(cell,rt.monitorReadings.getOrDefault(cell,PowerMonitorReading.EMPTY));
                    absorption.put(cell,rt.absorption.getOrDefault(cell,Absorption.NONE));
                    priorityRemaining.put(cell,rt.priorityRemaining.getOrDefault(cell,0));
                }
                continue;
            }
            for(var store:stores)rt.storeEnergyTicks.put(store.storeKey(),level.getGameTime());
            long remaining = supply + stored; int served = 0;
            var pixieGrants=new HashMap<BlockPos,Integer>();
            var heaterWatts=new HashMap<BlockPos,Integer>();
            for (var load : loads) {
                int watts = demandWatts(level, load);
                if(level.getBlockEntity(load) instanceof com.frozendawn.block.PixieBlockEntity pixie){
                    int grant=(int)Math.min(watts,remaining)/pixie.powerQuantum()*pixie.powerQuantum();pixieGrants.put(load,grant);remaining-=grant;served+=grant;
                    if(grant==watts)powered.add(load);
                } else if(level.getBlockEntity(load) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity){
                    int grant=(int)Math.min(watts,remaining);heaterWatts.put(load,grant);remaining-=grant;served+=grant;if(grant==watts)powered.add(load);
                } else if (watts <= remaining || rt.airlockInputs.containsValue(load)
                        && remaining >= Math.max(0,supply-served)+(watts-Math.min(watts,Math.max(0,supply-served)))/20) {
                    powered.add(load); remaining=Math.max(0,remaining-watts); served+=watts;
                }
            }
            for(var input:rt.airlockInputs.values())if(cells.contains(input)&&!powered.contains(input))rt.pumpGrants.remove(input);
            int lifeWatts=pixieGrants.values().stream().mapToInt(Integer::intValue).sum()+ (int)rt.airlockInputs.values().stream().filter(cells::contains).filter(powered::contains).count()*AIRLOCK_WATTS;
            for(var cell:cells)priorityRemaining.put(cell,(int)Math.min(Integer.MAX_VALUE,supply+stored-lifeWatts));
            int generation=supply, lampShortage=0;
            var storePositions=storeNodes;
            for(var load:loads) if(powered.contains(load)||pixieGrants.containsKey(load)||heaterWatts.containsKey(load)) {
                int watts=heaterWatts.getOrDefault(load,pixieGrants.getOrDefault(load,demandWatts(level,load))),fromCore=Math.min(watts,generation);generation-=fromCore;
                if(rt.airlockInputs.containsValue(load))
                    rt.pumpGrants.put(load,new PumpGrant(fromCore,level.getGameTime()+20,storePositions,cells));
                else if(level.getBlockEntity(load) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity heater) {
                    rt.heaterGrants.putIfAbsent(load,new HeaterGrant(watts,fromCore,level.getGameTime(),storePositions));
                    heater.allocation(rt.heaterGrants.get(load).watts);
                    payDeIce(level,rt.heaterGrants.get(load),load,heater);
                }
                else if(level.getBlockEntity(load) instanceof PoweredMachine)
                    machineGrants.put(load,new MachineGrant(fromCore,storePositions,level.getGameTime()+20));
                else lampShortage+=watts-fromCore;
            }
            int discharged=Math.max(0,served-supply),surplus=generation;
            for (var store : stores) {
                int drawn = (int) store.drawEnergy(lampShortage); lampShortage -= drawn;
                int charged = store.acceptsCharge() ? (int) store.chargeEnergy(surplus) : 0; surplus -= charged;
                store.publish(charged, drawn);
            }
            for(var cell:cells)if(level.isLoaded(cell)&&level.getBlockEntity(cell) instanceof com.frozendawn.block.PixieBlockEntity pixie)
                pixie.produce(pixieGrants.getOrDefault(cell,0));
            long after = stores.stream().mapToLong(EnergyStore::storedEnergy).sum();
            var budget = new Budget(supply + discharged, demand, after);
            long capacity=stores.stream().mapToLong(EnergyStore::energyCapacity).sum();
            var shed=loads.stream().filter(load->!powered.contains(load)).map(load->new PowerMonitorReading.ShedLoad(
                    level.getBlockState(load).getBlock() instanceof com.frozendawn.block.WorkLampBlock?10:level.getBlockEntity(load) instanceof com.frozendawn.block.AcheronForgeBlockEntity?7:rt.airlockInputs.containsValue(load)?5:level.getBlockEntity(load) instanceof com.frozendawn.block.ResistiveHeaterBlockEntity?4:level.getBlockEntity(load) instanceof com.frozendawn.block.PixieBlockEntity?3:level.getBlockEntity(load) instanceof com.frozendawn.block.WallTrackerBlockEntity?11:level.getBlockEntity(load) instanceof com.frozendawn.block.ArcFencePostBlockEntity?12:level.getBlockEntity(load) instanceof com.frozendawn.block.ArcFenceGateBlockEntity?14:level.getBlockEntity(load) instanceof com.frozendawn.block.SweepTurretBlockEntity?13:level.getBlockEntity(load) instanceof PoweredMachine?2:level.getBlockState(load).getBlock() instanceof com.frozendawn.block.DeconShowerBlock?6:level.getBlockEntity(load) instanceof com.frozendawn.block.UplinkConsoleBlockEntity?8:level.getBlockEntity(load) instanceof com.frozendawn.block.PlumbLineBlockEntity?9:1,load)).toList();
            var monitor=new PowerMonitorReading(cells.size()>1,budget.supplyWatts(),supply,demand,after,capacity,shed);
            var absorbed=new Absorption(supply,supply-surplus);
            for (var cell : cells) {budgets.put(cell,budget);monitorReadings.put(cell,monitor);absorption.put(cell,absorbed);}
        }
        var affected = new HashSet<>(rt.lamps); affected.addAll(lamps);
        rt.budgets = Map.copyOf(budgets); rt.powered = Set.copyOf(powered); rt.lamps = Set.copyOf(lamps);
        rt.machineGrants=Map.copyOf(machineGrants);
        rt.monitorReadings=Map.copyOf(monitorReadings);
        rt.absorption=Map.copyOf(absorption);
        rt.priorityRemaining=Map.copyOf(priorityRemaining);
        for (var lamp : affected) if(level.isLoaded(lamp)&&level.getBlockState(lamp).getBlock() instanceof GridLight light)
            light.setGridPowered(level,lamp,powered.contains(lamp));
    }
    public static boolean powered(ServerLevel level, BlockPos pos) {
        var rt = runtime(level);
        // Output changes at the fixed accounting cadence, not on unrelated chunk/geometry notifications.
        return level.isLoaded(pos) && rt.powered.contains(pos);
    }
    public static List<PowerLink> nearby(ServerLevel level, BlockPos pos) {
        return runtime(level).active.stream().filter(link -> link.a().distSqr(pos) <= 64 * 64
                || link.b().distSqr(pos) <= 64 * 64).limit(PowerLinksPayload.MAX_LINKS).toList();
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        for (var level : event.getServer().getAllLevels()) {
            if (!LEVELS.containsKey(level) && level.players().isEmpty()) continue;
            if(runtime(level).coordinatedTick!=level.getGameTime()) {
                update(level);
                if (level.getGameTime() % 20 == 0) account(level);
            }
            for (var player : level.players()) {
                if (level.getGameTime() % 20 == 0)
                    PacketDistributor.sendToPlayer(player, new PowerLinksPayload(level.dimension().location().toString(), nearby(level, player.blockPosition())));
                if (level.getGameTime() % 5 == 0) PowerBinderFeedback.send(player);
            }
        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { LEVELS.clear(); PowerBinderFeedback.reset(); }
}
