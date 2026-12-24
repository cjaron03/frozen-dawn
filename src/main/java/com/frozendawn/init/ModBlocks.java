package com.frozendawn.init;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.AcheroniteCrystalBlock;
import com.frozendawn.block.AlarmBeaconBlock;
import com.frozendawn.block.AcheronForgeBlock;
import com.frozendawn.block.BloomMassBlock;
import com.frozendawn.block.BloomCoreBlock;
import com.frozendawn.block.BloomTipBlock;
import com.frozendawn.block.EmergencyLightBlock;
import com.frozendawn.block.FishingHoleBlock;
import com.frozendawn.block.FuelProcessingSiloControllerBlock;
import com.frozendawn.block.FrozenAtmosphereBlock;
import com.frozendawn.block.GeothermalCoreBlock;
import com.frozendawn.block.HearthBoundaryMarkerBlock;
import com.frozendawn.block.IcicleBlock;
import com.frozendawn.block.CampRadioBlock;
import com.frozendawn.block.LaunchPadBlock;
import com.frozendawn.block.MonitoringStationTerminalBlock;
import com.frozendawn.block.MiteAwayBlock;
import com.frozendawn.block.RemnantMembraneBlock;
import com.frozendawn.block.RemnantPropBlock;
import com.frozendawn.block.RemnantSeamBlock;
import com.frozendawn.block.OrsaFlagBlock;
import com.frozendawn.block.OrsaSupplyCrateBlock;
import com.frozendawn.block.PhaseBarometerBlock;
import com.frozendawn.block.RocketEngineBlock;
import com.frozendawn.block.ScorchedGroundBlock;
import com.frozendawn.block.SealedLatticeBlock;
import com.frozendawn.block.StillpointCoreBlock;
import com.frozendawn.block.AggregateResidueBlock;
import com.frozendawn.block.StreetLightBlock;
import com.frozendawn.block.SulfurCrustBlock;
import com.frozendawn.block.ThermalHeaterBlock;
import com.frozendawn.block.ThermalVentPoolBlock;
import com.frozendawn.block.ThaevenCarrierBlock;
import com.frozendawn.lore.ThaevenRecordId;
import com.frozendawn.block.TownPASpeakerBlock;
import com.frozendawn.block.TowerAntennaConsoleBlock;
import com.frozendawn.block.TransponderBlock;
import com.frozendawn.block.VentLavaBlock;
import com.frozendawn.block.VolcanicAshBlock;
import com.frozendawn.block.WallAlarmBeaconBlock;
import com.frozendawn.block.WallEmergencyLightBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(FrozenDawn.MOD_ID);

    // ORSA CFU-7 Hearthstone Reactor
    public static final DeferredBlock<com.frozendawn.block.ReactorCasingBlock> REACTOR_CASING = BLOCKS.register("reactor_casing",
            () -> new com.frozendawn.block.ReactorCasingBlock(BlockBehaviour.Properties.of().strength(6f, 12f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<Block> REACTOR_CORE = BLOCKS.register("reactor_core",
            () -> new Block(BlockBehaviour.Properties.of().strength(8f, 20f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<Block> CONTROL_ROD_DRIVE = BLOCKS.register("control_rod_drive",
            () -> new Block(BlockBehaviour.Properties.of().strength(6f, 12f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.CoolantPortBlock> COOLANT_PORT = BLOCKS.register("coolant_port",
            () -> new com.frozendawn.block.CoolantPortBlock(BlockBehaviour.Properties.of().strength(6f, 12f).requiresCorrectToolForDrops().sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.ReactorControllerBlock> REACTOR_CONTROLLER = BLOCKS.register("reactor_controller",
            () -> new com.frozendawn.block.ReactorControllerBlock(BlockBehaviour.Properties.of().strength(5f, 12f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> switch (state.getValue(com.frozendawn.block.ReactorControllerBlock.ALARM)) { case 1 -> 4; case 2 -> 9; case 3 -> 12; default -> 0; })));
    public static final DeferredBlock<com.frozendawn.block.ReactorRadiatorBlock> REACTOR_RADIATOR = BLOCKS.register("reactor_radiator",
            () -> new com.frozendawn.block.ReactorRadiatorBlock(BlockBehaviour.Properties.of().strength(4f, 8f).requiresCorrectToolForDrops().sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.ReactorRadiatorBlock.HOT) ? 10 : 0).emissiveRendering((state, level, pos) -> state.getValue(com.frozendawn.block.ReactorRadiatorBlock.HOT))));
    public static final DeferredBlock<com.frozendawn.block.CoriumBlock> CORIUM = BLOCKS.register("corium",
            () -> new com.frozendawn.block.CoriumBlock(BlockBehaviour.Properties.of().strength(50f, 1200f).requiresCorrectToolForDrops().sound(SoundType.ANCIENT_DEBRIS).lightLevel(state -> 7).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.FalloutBlock> FALLOUT = BLOCKS.register("fallout",
            () -> new com.frozendawn.block.FalloutBlock(BlockBehaviour.Properties.of().strength(0.4f).sound(SoundType.SAND).noCollission().noOcclusion()
                    .pushReaction(PushReaction.DESTROY).mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.block.ReactorDebrisBlock> REACTOR_DEBRIS = BLOCKS.register("reactor_debris",
            () -> new com.frozendawn.block.ReactorDebrisBlock(BlockBehaviour.Properties.of().strength(3f, 6f).requiresCorrectToolForDrops().sound(SoundType.ANCIENT_DEBRIS)
                    .lightLevel(state -> 4).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<com.frozendawn.block.MoltenCoriumBlock> MOLTEN_CORIUM = BLOCKS.register("molten_corium",
            () -> new com.frozendawn.block.MoltenCoriumBlock(BlockBehaviour.Properties.of().strength(-1f, 3600000f).noLootTable().sound(SoundType.ANCIENT_DEBRIS)
                    .lightLevel(state -> 15).emissiveRendering((state, level, pos) -> true).pushReaction(PushReaction.BLOCK)));
    // ORSA SFR-1 Solstice Reactor
    public static final DeferredBlock<com.frozendawn.block.SfrControllerBlock> SFR_CONTROLLER = BLOCKS.register("sfr_controller",
            () -> new com.frozendawn.block.SfrControllerBlock(sfrShell().strength(5f, 12f)));
    public static final DeferredBlock<com.frozendawn.block.SfrFuelPortBlock> SFR_FUEL_PORT = BLOCKS.register("sfr_fuel_port",
            () -> new com.frozendawn.block.SfrFuelPortBlock(sfrShell()));
    public static final DeferredBlock<com.frozendawn.block.SfrPowerPortBlock> SFR_POWER_PORT = BLOCKS.register("sfr_power_port",
            () -> new com.frozendawn.block.SfrPowerPortBlock(sfrShell().sound(SoundType.COPPER)));
    public static final DeferredBlock<com.frozendawn.block.SfrVacuumPortBlock> SFR_VACUUM_PORT = BLOCKS.register("sfr_vacuum_port",
            () -> new com.frozendawn.block.SfrVacuumPortBlock(sfrShell()));
    public static final DeferredBlock<com.frozendawn.block.SfrHatchBlock> SFR_MAINTENANCE_HATCH = BLOCKS.register("sfr_maintenance_hatch",
            () -> new com.frozendawn.block.SfrHatchBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_DOOR).pushReaction(PushReaction.BLOCK)
                    .lightLevel(com.frozendawn.block.SfrHatchBlock::light)));
    public static final DeferredBlock<com.frozendawn.block.MagnetCoilBlock> MAGNET_COIL = BLOCKS.register("magnet_coil",
            () -> new com.frozendawn.block.MagnetCoilBlock(sfrShell()));
    public static final DeferredBlock<com.frozendawn.block.FirstWallBlock> FIRST_WALL = BLOCKS.register("first_wall",
            () -> new com.frozendawn.block.FirstWallBlock(sfrShell().strength(8f, 20f).sound(SoundType.NETHERITE_BLOCK)));
    public static final DeferredBlock<Block> LITHIUM_BLANKET = BLOCKS.register("lithium_blanket",
            () -> new Block(sfrShell()));
    public static final DeferredBlock<Block> CONFINEMENT_CORE = BLOCKS.register("confinement_core",
            () -> new Block(sfrShell().strength(8f, 20f).sound(SoundType.NETHERITE_BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.HighTemperatureRadiatorBlock> HIGH_TEMPERATURE_RADIATOR = BLOCKS.register("high_temperature_radiator",
            () -> new com.frozendawn.block.HighTemperatureRadiatorBlock(BlockBehaviour.Properties.of().strength(4f, 8f).requiresCorrectToolForDrops().sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.ReactorRadiatorBlock.HOT) ? 12 : 0).emissiveRendering((state, level, pos) -> state.getValue(com.frozendawn.block.ReactorRadiatorBlock.HOT))));
    public static final DeferredBlock<com.frozendawn.block.SuperconductingCellBlock> SUPERCONDUCTING_CELL = BLOCKS.register("superconducting_cell",
            () -> new com.frozendawn.block.SuperconductingCellBlock(sfrShell().sound(SoundType.DEEPSLATE_TILES)));
    public static final DeferredBlock<com.frozendawn.block.HyperionPortBlock> HYPERION_PORT = BLOCKS.register("hyperion_port",
            () -> new com.frozendawn.block.HyperionPortBlock(sfrShell().sound(SoundType.COPPER)));
    public static final DeferredBlock<com.frozendawn.block.CryocoolerBlock> CRYOCOOLER = BLOCKS.register("cryocooler",
            () -> new com.frozendawn.block.CryocoolerBlock(sfrShell()));
    public static final DeferredBlock<com.frozendawn.block.QuenchVentBlock> QUENCH_VENT = BLOCKS.register("quench_vent",
            () -> new com.frozendawn.block.QuenchVentBlock(sfrShell()));
    public static final DeferredBlock<com.frozendawn.block.HyperionControllerBlock> HYPERION_CONTROLLER = BLOCKS.register("hyperion_controller",
            () -> new com.frozendawn.block.HyperionControllerBlock(sfrShell().noOcclusion()));
    private static BlockBehaviour.Properties sfrShell() {
        return BlockBehaviour.Properties.of().strength(6f, 12f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK);
    }

    public static final DeferredBlock<net.minecraft.world.level.block.DropExperienceBlock> GALENA_ORE = BLOCKS.register("galena_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.ConstantInt.of(0),
                    BlockBehaviour.Properties.of().strength(3f, 3f).requiresCorrectToolForDrops().sound(SoundType.STONE).mapColor(net.minecraft.world.level.material.MapColor.STONE)));
    public static final DeferredBlock<net.minecraft.world.level.block.DropExperienceBlock> DEEPSLATE_GALENA_ORE = BLOCKS.register("deepslate_galena_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.ConstantInt.of(0),
                    BlockBehaviour.Properties.of().strength(4.5f, 3f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).mapColor(net.minecraft.world.level.material.MapColor.DEEPSLATE)));
    /** Coarse pale granite found only as pods deep in deepslate; it hosts the spodumene. */
    public static final DeferredBlock<Block> PEGMATITE = BLOCKS.register("pegmatite",
            () -> new Block(BlockBehaviour.Properties.of().strength(3f, 6f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).mapColor(net.minecraft.world.level.material.MapColor.QUARTZ)));
    public static final DeferredBlock<net.minecraft.world.level.block.DropExperienceBlock> DEEPSLATE_SPODUMENE_ORE = BLOCKS.register("deepslate_spodumene_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.ConstantInt.of(0),
                    BlockBehaviour.Properties.of().strength(4.5f, 3f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).mapColor(net.minecraft.world.level.material.MapColor.QUARTZ)));
    public static final DeferredBlock<com.frozendawn.block.DeconShowerBlock> DECON_SHOWER = BLOCKS.register("decon_shower",
            () -> new com.frozendawn.block.DeconShowerBlock(BlockBehaviour.Properties.of().strength(2f, 6f).requiresCorrectToolForDrops().sound(SoundType.COPPER).noOcclusion()));
    /** Dense radiation shielding: x0.1 per block (RadiationField.factor). */
    public static final DeferredBlock<Block> LEAD_BLOCK = BLOCKS.register("lead_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)));
    public static final DeferredBlock<net.minecraft.world.level.block.DropExperienceBlock> DEEPSLATE_URANIUM_ORE = BLOCKS.register("deepslate_uranium_ore",
            () -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of().strength(4.5f, 3f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).mapColor(net.minecraft.world.level.material.MapColor.DEEPSLATE)));

    public static final DeferredBlock<com.frozendawn.block.PowerRelayBlock> POWER_RELAY = BLOCKS.register("power_relay",
            () -> new com.frozendawn.block.PowerRelayBlock(BlockBehaviour.Properties.of().strength(3f).sound(SoundType.METAL).noOcclusion(), 16, false));
    public static final DeferredBlock<com.frozendawn.block.PowerRelayBlock> LARGE_POWER_RELAY = BLOCKS.register("large_power_relay",
            () -> new com.frozendawn.block.PowerRelayBlock(BlockBehaviour.Properties.of().strength(4f).sound(SoundType.METAL).noOcclusion(), 32, false));
    public static final DeferredBlock<com.frozendawn.block.PowerRelayBlock> BULKHEAD_FEEDTHROUGH = BLOCKS.register("bulkhead_feedthrough",
            () -> new com.frozendawn.block.PowerRelayBlock(BlockBehaviour.Properties.of().strength(4f).sound(SoundType.METAL), 16, true));

    public static final DeferredBlock<com.frozendawn.block.ResistiveHeaterBlock> RESISTIVE_HEATER = BLOCKS.register("resistive_heater", () -> new com.frozendawn.block.ResistiveHeaterBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<com.frozendawn.block.PixieBlock> PIXIE = BLOCKS.register("pixie", () -> new com.frozendawn.block.PixieBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<com.frozendawn.block.PlumbLineBlock> PLUMB_LINE = BLOCKS.register("plumb_line",
            () -> new com.frozendawn.block.PlumbLineBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.PlumbLineBlock.PULSING) ? 6 : 0)));

    public static final DeferredBlock<com.frozendawn.block.WallTrackerBlock> WALL_TRACKER = BLOCKS.register("wall_tracker",
            () -> new com.frozendawn.block.WallTrackerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(2f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<com.frozendawn.block.FloodlightBlock> FLOODLIGHT = BLOCKS.register("floodlight",
            () -> new com.frozendawn.block.FloodlightBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(2f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()
                    .pushReaction(PushReaction.DESTROY).lightLevel(state -> state.getValue(com.frozendawn.block.FloodlightBlock.LIT) ? 12 : 0)));
    public static final DeferredBlock<com.frozendawn.block.ArcFencePostBlock> ARC_FENCE_POST = BLOCKS.register("arc_fence_post",
            () -> new com.frozendawn.block.ArcFencePostBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.ArcFenceWireBlock> ARC_FENCE_WIRE = BLOCKS.register("arc_fence_wire",
            () -> new com.frozendawn.block.ArcFenceWireBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .strength(3f, 6f).requiresCorrectToolForDrops().sound(SoundType.COPPER).noOcclusion().randomTicks()));
    public static final DeferredBlock<com.frozendawn.block.ArcFenceGateBlock> ARC_FENCE_GATE = BLOCKS.register("arc_fence_gate",
            () -> new com.frozendawn.block.ArcFenceGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(3f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.SweepTurretBlock> SWEEP_TURRET = BLOCKS.register("sweep_turret",
            () -> new com.frozendawn.block.SweepTurretBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<com.frozendawn.block.UplinkConsoleBlock> UPLINK_CONSOLE = BLOCKS.register("uplink_console",
            () -> new com.frozendawn.block.UplinkConsoleBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.UplinkConsoleBlock.ACTIVE) * 3)));

    public static final DeferredBlock<com.frozendawn.block.UplinkDishBlock> UPLINK_DISH = BLOCKS.register("uplink_dish",
            () -> new com.frozendawn.block.UplinkDishBlock(BlockBehaviour.Properties.of().strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<com.frozendawn.shepherd.ShepherdDockBlock> CS1_DOCK = BLOCKS.register("cs1_dock",
            () -> new com.frozendawn.shepherd.ShepherdDockBlock(BlockBehaviour.Properties.of().strength(3f).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<com.frozendawn.block.PowerMonitorBlock> POWER_MONITOR = BLOCKS.register("power_monitor",
            () -> new com.frozendawn.block.PowerMonitorBlock(BlockBehaviour.Properties.of().strength(2f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<com.frozendawn.block.InductionFurnaceBlock> INDUCTION_FURNACE = BLOCKS.register("induction_furnace",
            () -> new com.frozendawn.block.InductionFurnaceBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.InductionFurnaceBlock.LIT) ? 4 : 0)));
    public static final DeferredBlock<com.frozendawn.block.FabricatorBlock> FABRICATOR = BLOCKS.register("fabricator",
            () -> new com.frozendawn.block.FabricatorBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.FabricatorBlock.LIT) ? 4 : 0)));
    public static final DeferredBlock<com.frozendawn.block.AntiparticleFoundryBlock> ANTIPARTICLE_FOUNDRY = BLOCKS.register("antiparticle_foundry",
            () -> new com.frozendawn.block.AntiparticleFoundryBlock(BlockBehaviour.Properties.of().strength(5f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.AntiparticleFoundryBlock.LIT) ? 7 : 0)));
    // AMR-1 Icarus parts; IcarusPartBlock makes each one piston-proof. The core, stabilizers and injector are Fabricator prints.
    public static final DeferredBlock<com.frozendawn.block.HalseyCoreBlock> HALSEY_CORE = BLOCKS.register("halsey_core",
            () -> new com.frozendawn.block.HalseyCoreBlock(BlockBehaviour.Properties.of().strength(6f, 12f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.IcarusStabilizerBlock> ICARUS_STABILIZER = BLOCKS.register("icarus_stabilizer",
            () -> new com.frozendawn.block.IcarusStabilizerBlock(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusInjectorBlock> ICARUS_INJECTOR = BLOCKS.register("icarus_injector",
            () -> new com.frozendawn.block.IcarusInjectorBlock(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusPartBlock.Simple> ICARUS_FRAME = BLOCKS.register("icarus_frame",
            () -> new com.frozendawn.block.IcarusPartBlock.Simple(BlockBehaviour.Properties.of().strength(4f, 12f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredBlock<com.frozendawn.block.IcarusPartBlock.Simple> ICARUS_INJECTOR_CASING = BLOCKS.register("icarus_injector_casing",
            () -> new com.frozendawn.block.IcarusPartBlock.Simple(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusPartBlock.Simple> ICARUS_STABILIZER_HOUSING = BLOCKS.register("icarus_stabilizer_housing",
            () -> new com.frozendawn.block.IcarusPartBlock.Simple(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusPartBlock.Simple> ICARUS_RESERVE_BANK = BLOCKS.register("icarus_reserve_bank",
            () -> new com.frozendawn.block.IcarusPartBlock.Simple(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusControllerBlock> ICARUS_CONTROLLER = BLOCKS.register("icarus_controller",
            () -> new com.frozendawn.block.IcarusControllerBlock(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusPowerPortBlock> ICARUS_POWER_PORT = BLOCKS.register("icarus_power_port",
            () -> new com.frozendawn.block.IcarusPowerPortBlock(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusMatterPortBlock> ICARUS_MATTER_PORT = BLOCKS.register("icarus_matter_port",
            () -> new com.frozendawn.block.IcarusMatterPortBlock(icarusPart()));
    public static final DeferredBlock<com.frozendawn.block.IcarusCapsuleDockBlock> ICARUS_CAPSULE_DOCK = BLOCKS.register("icarus_capsule_dock",
            () -> new com.frozendawn.block.IcarusCapsuleDockBlock(icarusPart()));
    private static BlockBehaviour.Properties icarusPart() { return BlockBehaviour.Properties.of().strength(5f, 12f).requiresCorrectToolForDrops().sound(SoundType.METAL); }
    public static final DeferredBlock<com.frozendawn.block.IsotopeColumnBlock> ISOTOPE_COLUMN = BLOCKS.register("isotope_column",
            () -> new com.frozendawn.block.IsotopeColumnBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.IsotopeColumnBlock.LIT) ? 6 : 0)));

    public static final DeferredBlock<com.frozendawn.block.PowerStorageBlock> BATTERY_BANK = BLOCKS.register("battery_bank",
            () -> new com.frozendawn.block.PowerStorageBlock(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK), true));
    public static final DeferredBlock<com.frozendawn.block.PowerStorageBlock> CELL_DOCK = BLOCKS.register("cell_dock",
            () -> new com.frozendawn.block.PowerStorageBlock(BlockBehaviour.Properties.of().strength(3f).requiresCorrectToolForDrops().sound(SoundType.METAL).pushReaction(PushReaction.BLOCK), false));

    public static final DeferredBlock<com.frozendawn.block.OrsaEmergencyLightBlock> ORSA_EMERGENCY_LIGHT = BLOCKS.register("orsa_emergency_light",
            () -> new com.frozendawn.block.OrsaEmergencyLightBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(3,6).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().noCollission().lightLevel(state -> state.getValue(com.frozendawn.block.OrsaEmergencyLightBlock.LIT)?6:0)));

    // Internal transient light only: no item, loot, collision, heat or sensory emission.
    public static final DeferredBlock<com.frozendawn.block.HeldLanternLightBlock> HELD_LANTERN_LIGHT = BLOCKS.register("held_lantern_light",
            () -> new com.frozendawn.block.HeldLanternLightBlock(BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion()
                    .noLootTable().strength(-1).lightLevel(net.minecraft.world.level.block.LightBlock.LIGHT_EMISSION)));

    public static final DeferredBlock<com.frozendawn.block.BatteryLanternBlock> BATTERY_LANTERN = BLOCKS.register("battery_lantern",
            () -> new com.frozendawn.block.BatteryLanternBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(.3f).sound(SoundType.METAL).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.BatteryLanternBlock.LIT) ? 14 : 0)));

    public static final DeferredBlock<com.frozendawn.block.WorkLampBlock> WORK_LAMP = BLOCKS.register("work_lamp",
            () -> new com.frozendawn.block.WorkLampBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(2f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion().noCollission()
                    .pushReaction(PushReaction.DESTROY).lightLevel(state -> state.getValue(com.frozendawn.block.WorkLampBlock.LIT) ? 12 : 0)));

    public static final DeferredBlock<com.frozendawn.block.PanelLightBlock> PANEL_LIGHT = BLOCKS.register("panel_light",
            () -> new com.frozendawn.block.PanelLightBlock(BlockBehaviour.Properties.of()
                    .strength(2f).requiresCorrectToolForDrops().sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(com.frozendawn.block.PanelLightBlock.LIT) ? 15 : 0)));

    public static final DeferredBlock<com.frozendawn.block.AirlockDoorBlock> AIRLOCK_DOOR = BLOCKS.register("airlock_door",
            () -> new com.frozendawn.block.AirlockDoorBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_DOOR)
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.block.AirlockControllerBlock> AIRLOCK_CONTROLLER = BLOCKS.register("airlock_controller",
            () -> new com.frozendawn.block.AirlockControllerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(4,6).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).lightLevel(s -> 3)));
    public static final DeferredBlock<com.frozendawn.block.ManualVentValveBlock> MANUAL_VENT_VALVE = BLOCKS.register("manual_vent_valve",
            () -> new com.frozendawn.block.ManualVentValveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(4,6).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK)));

    // The Terminus Vault. Its shell and mechanisms cannot be mined or blasted, and no mob spawns on them.
    private static BlockBehaviour.Properties vaultSealed(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noLootTable()
                .pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false);
    }
    public static final DeferredBlock<net.minecraft.world.level.block.Block> VAULT_SHELL = BLOCKS.register("vault_shell",
            () -> new net.minecraft.world.level.block.Block(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> VAULT_FLOOR = BLOCKS.register("vault_floor",
            () -> new net.minecraft.world.level.block.Block(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> VAULT_WALKWAY = BLOCKS.register("vault_walkway",
            () -> new net.minecraft.world.level.block.Block(vaultSealed(MapColor.METAL).sound(SoundType.METAL)));
    public static final DeferredBlock<com.frozendawn.vault.VaultMechanismBlock> VAULT_MECHANISM = BLOCKS.register("vault_mechanism",
            () -> new com.frozendawn.vault.VaultMechanismBlock(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.vault.VaultDoorCellBlock> VAULT_DOOR_CELL = BLOCKS.register("vault_door_cell",
            () -> new com.frozendawn.vault.VaultDoorCellBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultClockBlock> VAULT_CLOCK = BLOCKS.register("vault_clock",
            () -> new com.frozendawn.vault.VaultClockBlock(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.vault.VaultCotBlock> VAULT_COT = BLOCKS.register("vault_cot",
            () -> new com.frozendawn.vault.VaultCotBlock(vaultSealed(MapColor.COLOR_GRAY).sound(SoundType.WOOL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultTechnicianBlock> VAULT_TECHNICIAN = BLOCKS.register("vault_technician",
            () -> new com.frozendawn.vault.VaultTechnicianBlock(vaultSealed(MapColor.COLOR_GRAY).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultCradleBlock> VAULT_CRADLE = BLOCKS.register("vault_cradle",
            () -> new com.frozendawn.vault.VaultCradleBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultDeskBlock> VAULT_DESK = BLOCKS.register("vault_desk",
            () -> new com.frozendawn.vault.VaultDeskBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion()));
    /** Her dock where the story leaves it: the same dock, sealed like the fittings around it, with no item of its own. */
    public static final DeferredBlock<com.frozendawn.shepherd.ShepherdDockBlock> VAULT_CS1_DOCK = BLOCKS.register("vault_cs1_dock",
            () -> new com.frozendawn.shepherd.ShepherdDockBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.shepherd.ShepherdHuskBlock> CS1_HUSK = BLOCKS.register("cs1_husk",
            () -> new com.frozendawn.shepherd.ShepherdHuskBlock(vaultSealed(MapColor.COLOR_GRAY).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultArgusBlock> VAULT_ARGUS = BLOCKS.register("vault_argus",
            () -> new com.frozendawn.vault.VaultArgusBlock(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.vault.VaultBoardBlock> VAULT_BOARD = BLOCKS.register("vault_board",
            () -> new com.frozendawn.vault.VaultBoardBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).lightLevel(com.frozendawn.vault.VaultBoardBlock::light)));
    public static final DeferredBlock<com.frozendawn.vault.VaultFuseBlock> VAULT_FUSE = BLOCKS.register("vault_fuse",
            () -> new com.frozendawn.vault.VaultFuseBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).lightLevel(com.frozendawn.vault.VaultBoardBlock::light)));
    public static final DeferredBlock<com.frozendawn.vault.VaultFightClockBlock> VAULT_FIGHT_CLOCK = BLOCKS.register("vault_fight_clock",
            () -> new com.frozendawn.vault.VaultFightClockBlock(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.vault.VaultPlotBlock> VAULT_PLOT = BLOCKS.register("vault_plot",
            () -> new com.frozendawn.vault.VaultPlotBlock(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.vault.VaultTallyBlock> VAULT_TALLY = BLOCKS.register("vault_tally",
            () -> new com.frozendawn.vault.VaultTallyBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).lightLevel(com.frozendawn.vault.VaultTallyBlock::light)));
    public static final DeferredBlock<com.frozendawn.vault.VaultTallyBlock> VAULT_LINTEL = BLOCKS.register("vault_lintel",
            () -> new com.frozendawn.vault.VaultTallyBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).lightLevel(state -> 5)));
    public static final DeferredBlock<com.frozendawn.vault.VaultTallyBlock> VAULT_PLATE = BLOCKS.register("vault_plate",
            () -> new com.frozendawn.vault.VaultTallyBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).lightLevel(com.frozendawn.vault.VaultTallyBlock::light)));
    public static final DeferredBlock<com.frozendawn.vault.VaultAcDialBlock> VAULT_AC_DIAL = BLOCKS.register("vault_ac_dial",
            () -> new com.frozendawn.vault.VaultAcDialBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 3)));
    public static final DeferredBlock<com.frozendawn.vault.VaultAcBlock> VAULT_AC = BLOCKS.register("vault_ac",
            () -> new com.frozendawn.vault.VaultAcBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> VAULT_ARCH = BLOCKS.register("vault_arch",
            () -> new net.minecraft.world.level.block.Block(vaultSealed(MapColor.METAL).sound(SoundType.METAL)));
    public static final DeferredBlock<net.minecraft.world.level.block.SlabBlock> VAULT_ARCH_HEAD = BLOCKS.register("vault_arch_head",
            () -> new net.minecraft.world.level.block.SlabBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL)));
    public static final DeferredBlock<com.frozendawn.vault.VaultProjectorBlock> VAULT_PROJECTOR = BLOCKS.register("vault_projector",
            () -> new com.frozendawn.vault.VaultProjectorBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 4)));
    public static final DeferredBlock<com.frozendawn.vault.VaultVitalsBlock> VAULT_VITALS = BLOCKS.register("vault_vitals",
            () -> new com.frozendawn.vault.VaultVitalsBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultRecorderBlock> VAULT_RECORDER = BLOCKS.register("vault_recorder",
            () -> new com.frozendawn.vault.VaultRecorderBlock(vaultSealed(MapColor.METAL).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 7)));
    public static final DeferredBlock<com.frozendawn.vault.VaultKeyBlock> VAULT_KEY = BLOCKS.register("vault_key",
            () -> new com.frozendawn.vault.VaultKeyBlock(vaultSealed(MapColor.GOLD).sound(SoundType.METAL).lightLevel(com.frozendawn.vault.VaultKeyBlock::light)));
    public static final DeferredBlock<com.frozendawn.vault.VaultLightBlock> VAULT_LIGHT = BLOCKS.register("vault_light",
            () -> new com.frozendawn.vault.VaultLightBlock(vaultSealed(MapColor.COLOR_RED).sound(SoundType.METAL).noOcclusion().noCollission()
                    .lightLevel(state -> state.getValue(com.frozendawn.vault.VaultLightBlock.LIT) ? 6 : 0)));
    public static final DeferredBlock<com.frozendawn.vault.VaultMarkBlock> VAULT_MARK = BLOCKS.register("vault_mark",
            () -> new com.frozendawn.vault.VaultMarkBlock(vaultSealed(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<com.frozendawn.vault.VaultDressingBlock> VAULT_DRESSING = BLOCKS.register("vault_dressing",
            () -> new com.frozendawn.vault.VaultDressingBlock(vaultSealed(MapColor.COLOR_GRAY).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.vault.VaultGrateBlock> VAULT_GRATE = BLOCKS.register("vault_grate",
            () -> new com.frozendawn.vault.VaultGrateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5, 6)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, type) -> false)));

    private static int heaterLight(net.minecraft.world.level.block.state.BlockState state, int maxLight) {
        if (!state.getValue(ThermalHeaterBlock.LIT)) return 0;
        int glowStage = state.getValue(ThermalHeaterBlock.GLOW_STAGE);
        return Math.max(1, Math.round(maxLight * ((glowStage + 1) / 5.0f)));
    }

    public static final DeferredBlock<com.frozendawn.block.ExtinguishedTorchBlock> SPENT_TORCH = BLOCKS.register("spent_torch",
            () -> new com.frozendawn.block.ExtinguishedTorchBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.TORCH)
                    .lightLevel(state -> 0).dropsLike(net.minecraft.world.level.block.Blocks.TORCH)));
    public static final DeferredBlock<com.frozendawn.block.ExtinguishedWallTorchBlock> SPENT_WALL_TORCH = BLOCKS.register("spent_wall_torch",
            () -> new com.frozendawn.block.ExtinguishedWallTorchBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.WALL_TORCH)
                    .lightLevel(state -> 0).dropsLike(net.minecraft.world.level.block.Blocks.TORCH)));
    public static final DeferredBlock<net.minecraft.world.level.block.LanternBlock> EXTINGUISHED_LANTERN = BLOCKS.register("extinguished_lantern",
            () -> new net.minecraft.world.level.block.LanternBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.LANTERN)
                    .lightLevel(state -> 0).dropsLike(net.minecraft.world.level.block.Blocks.LANTERN)));

    static {
        BLOCKS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "extinguished_torch"),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "spent_torch"));
        BLOCKS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "extinguished_wall_torch"),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "spent_wall_torch"));
    }

    // Grass Block -> Dead Grass Block (phase 2+). Drops dirt.
    public static final DeferredBlock<Block> DEAD_GRASS_BLOCK = BLOCKS.register("dead_grass_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.5F)
                    .sound(SoundType.GRAVEL)));

    // Dirt -> Frozen Dirt (phase 4+). Drops dirt + ice shard. 1.5x hardness.
    public static final DeferredBlock<Block> FROZEN_DIRT = BLOCKS.register("frozen_dirt",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.75F) // 1.5x dirt's 0.5
                    .sound(SoundType.STONE)));

    // Sand -> Frozen Sand / permafrost (phase 3+). Drops sand. NOT gravity-affected.
    public static final DeferredBlock<Block> FROZEN_SAND = BLOCKS.register("frozen_sand",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.75F)
                    .sound(SoundType.STONE)));

    // Exposed cobblestone ruins frost over in phase 4+. More brittle than normal cobble.
    public static final DeferredBlock<Block> FROZEN_COBBLESTONE = BLOCKS.register("frozen_cobblestone",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .requiresCorrectToolForDrops()
                    .strength(1.7F, 6.0F)
                    .sound(SoundType.STONE)));

    // Exposed masonry follows after cobble to give ruins a colder silhouette.
    public static final DeferredBlock<Block> FROZEN_STONE_BRICKS = BLOCKS.register("frozen_stone_bricks",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .requiresCorrectToolForDrops()
                    .strength(1.8F, 6.0F)
                    .sound(SoundType.STONE)));

    // Exposed plank structures glaze over before they start to splinter apart.
    public static final DeferredBlock<Block> FROZEN_PLANKS = BLOCKS.register("frozen_planks",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(1.5F, 4.0F)
                    .sound(SoundType.WOOD)));

    // Logs -> Dead Log (phase 3+). Drops 2-4 sticks. Grey, cracked.
    public static final DeferredBlock<RotatedPillarBlock> DEAD_LOG = BLOCKS.register("dead_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)));

    // Dead Log -> Frozen Log (phase 4+). Drops 1-2 sticks + ice shard. Ice-encased.
    public static final DeferredBlock<RotatedPillarBlock> FROZEN_LOG = BLOCKS.register("frozen_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(2.5F)
                    .sound(SoundType.GLASS)));

    // Leaves -> Dead Leaves (phase 2+). Drops nothing (rare stick). Brown.
    public static final DeferredBlock<Block> DEAD_LEAVES = BLOCKS.register("dead_leaves",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(0.1F)
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .pushReaction(PushReaction.DESTROY)));

    // Dead Leaves -> Frozen Leaves (phase 4+). Drops ice shard. Shatters like glass.
    public static final DeferredBlock<Block> FROZEN_LEAVES = BLOCKS.register("frozen_leaves",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.1F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .pushReaction(PushReaction.DESTROY)));

    // Hanging ice spike that forms under frozen overhangs in phase 4+.
    public static final DeferredBlock<IcicleBlock> ICICLE = BLOCKS.register("icicle",
            () -> new IcicleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.15F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .pushReaction(PushReaction.DESTROY)));

    // Obsidian -> Frozen Obsidian (phase 4+). Used by late-game cold-core recipes.
    public static final DeferredBlock<Block> FROZEN_OBSIDIAN = BLOCKS.register("frozen_obsidian",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)));

    public static final DeferredBlock<ScorchedGroundBlock> SCORCHED_GROUND = BLOCKS.register("scorched_ground",
            () -> new ScorchedGroundBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.8F)
                    .sound(SoundType.CALCITE)
                    .lightLevel(state -> 4)));

    public static final DeferredBlock<SulfurCrustBlock> SULFUR_CRUST = BLOCKS.register("sulfur_crust",
            () -> new SulfurCrustBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(1.2F)
                    .sound(SoundType.CALCITE)));

    public static final DeferredBlock<Block> SULFUR_ORE = BLOCKS.register("sulfur_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .requiresCorrectToolForDrops()
                    .strength(2.1F, 6.0F)
                    .sound(SoundType.CALCITE)));

    public static final DeferredBlock<Block> HYDROTHERMAL_ROCK = BLOCKS.register("hydrothermal_rock",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .strength(1.8F)
                    .sound(SoundType.TUFF)));

    public static final DeferredBlock<VolcanicAshBlock> VOLCANIC_ASH = BLOCKS.register("volcanic_ash",
            () -> new VolcanicAshBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(0.15F)
                    .sound(SoundType.SAND)
                    .replaceable()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .isViewBlocking((state, level, pos) -> state.getValue(SnowLayerBlock.LAYERS) >= 8)
                    .isSuffocating((state, level, pos) -> state.getValue(SnowLayerBlock.LAYERS) >= 8)));

    // Drilled by the Ice Auger; reports still water so a rod can fish through the ice.
    public static final DeferredBlock<FishingHoleBlock> FISHING_HOLE = BLOCKS.register("fishing_hole",
            () -> new FishingHoleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WATER)
                    .strength(-1.0F, 100.0F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    // Four servings; breaking a started pot loses the rest, like cake.
    public static final DeferredBlock<com.frozendawn.block.SeafoodBoilBlock> SEAFOOD_BOIL = BLOCKS.register("seafood_boil",
            () -> new com.frozendawn.block.SeafoodBoilBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.0F)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<ThermalVentPoolBlock> THERMAL_VENT_POOL = BLOCKS.register("thermal_vent_pool",
            () -> new ThermalVentPoolBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WATER)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .lightLevel(state -> 2 + state.getValue(ThermalVentPoolBlock.HEAT_STAGE) * 2)
                    .noLootTable()));

    public static final DeferredBlock<VentLavaBlock> VENT_LAVA = BLOCKS.register("vent_lava",
            () -> new VentLavaBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.EMPTY)
                    .replaceable()
                    .noCollission()
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()));

    public static final DeferredBlock<OrsaSupplyCrateBlock> ORSA_SUPPLY_CRATE = BLOCKS.register("orsa_supply_crate",
            () -> new OrsaSupplyCrateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(2.5F)
                    .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredBlock<CampRadioBlock> CAMP_RADIO = BLOCKS.register("camp_radio",
            () -> new CampRadioBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(2.5F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .lightLevel(state -> 3)));

    public static final DeferredBlock<OrsaFlagBlock> ORSA_FLAG = BLOCKS.register("orsa_flag",
            () -> new OrsaFlagBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .lightLevel(state -> 2)));

    public static final DeferredBlock<AlarmBeaconBlock> ALARM_BEACON = BLOCKS.register("alarm_beacon",
            () -> new AlarmBeaconBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> 0)));

    public static final DeferredBlock<WallAlarmBeaconBlock> WALL_ALARM_BEACON = BLOCKS.register("wall_alarm_beacon",
            () -> new WallAlarmBeaconBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> 0)));

    public static final DeferredBlock<EmergencyLightBlock> EMERGENCY_LIGHT = BLOCKS.register("emergency_light",
            () -> new EmergencyLightBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(0.8F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .lightLevel(EmergencyLightBlock::lightLevelForStage)));

    public static final DeferredBlock<WallEmergencyLightBlock> WALL_EMERGENCY_LIGHT = BLOCKS.register("wall_emergency_light",
            () -> new WallEmergencyLightBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(0.8F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .lightLevel(EmergencyLightBlock::lightLevelForStage)));

    public static final DeferredBlock<StreetLightBlock> STREET_LIGHT = BLOCKS.register("street_light",
            () -> new StreetLightBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(0.8F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .lightLevel(EmergencyLightBlock::lightLevelForStage)));

    public static final DeferredBlock<TownPASpeakerBlock> TOWN_PA_SPEAKER = BLOCKS.register("town_pa_speaker",
            () -> new TownPASpeakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(1.2F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredBlock<TowerAntennaConsoleBlock> TOWER_ANTENNA_CONSOLE = BLOCKS.register("tower_antenna_console",
            () -> new TowerAntennaConsoleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .lightLevel(state -> 6)));

    public static final DeferredBlock<MonitoringStationTerminalBlock> MONITORING_STATION_TERMINAL = BLOCKS.register("monitoring_station_terminal",
            () -> new MonitoringStationTerminalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .lightLevel(state -> 4)));

    public static final DeferredBlock<PhaseBarometerBlock> PHASE_BAROMETER = BLOCKS.register("phase_barometer",
            () -> new PhaseBarometerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredBlock<com.frozendawn.block.OxygenReservoirBlock> OXYGEN_RESERVOIR=BLOCKS.register("oxygen_reservoir",()->new com.frozendawn.block.OxygenReservoirBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK)));

    // --- Player Agency blocks ---
    public static final DeferredBlock<com.frozendawn.block.OxygenGaugeBlock> OXYGEN_GAUGE=BLOCKS.register("oxygen_gauge",
            ()->new com.frozendawn.block.OxygenGaugeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<com.frozendawn.block.HeatVentBlock> HEAT_VENT=BLOCKS.register("heat_vent",
            ()->new com.frozendawn.block.HeatVentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<com.frozendawn.block.ThermostatBlock> THERMOSTAT=BLOCKS.register("thermostat",
            ()->new com.frozendawn.block.ThermostatBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()));

    // Thermal Heater: right-click fuel, radius 7, +35C when lit
    public static final DeferredBlock<ThermalHeaterBlock> THERMAL_HEATER = BLOCKS.register("thermal_heater",
            () -> new ThermalHeaterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> heaterLight(state, 13))));

    // Iron Thermal Heater: +50C, radius 9, 1.5x fuel consumption
    public static final DeferredBlock<ThermalHeaterBlock> IRON_THERMAL_HEATER = BLOCKS.register("iron_thermal_heater",
            () -> new ThermalHeaterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> heaterLight(state, 13)), 1.5f));

    // Gold Thermal Heater: +65C, radius 11, 2x fuel consumption
    public static final DeferredBlock<ThermalHeaterBlock> GOLD_THERMAL_HEATER = BLOCKS.register("gold_thermal_heater",
            () -> new ThermalHeaterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> heaterLight(state, 14)), 2.0f));

    // Diamond Thermal Heater: +80C, radius 14, 3x fuel consumption
    public static final DeferredBlock<ThermalHeaterBlock> DIAMOND_THERMAL_HEATER = BLOCKS.register("diamond_thermal_heater",
            () -> new ThermalHeaterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> heaterLight(state, 15)), 3.0f));

    public static final DeferredBlock<MiteAwayBlock> MITEAWAY = BLOCKS.register("miteaway",
            () -> new MiteAwayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(0.6F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(MiteAwayBlock.LIT) ? 4 : 0)));

    // Insulated Glass: transparent, counts as shelter (roof check)
    public static final DeferredBlock<HalfTransparentBlock> INSULATED_GLASS = BLOCKS.register("insulated_glass",
            () -> new HalfTransparentBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.5F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)));

    // Frozen Coal Ore: coal ore that freezes in configurable phase, Y >= 0 only
    public static final DeferredBlock<Block> FROZEN_COAL_ORE = BLOCKS.register("frozen_coal_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F)
                    .sound(SoundType.STONE)));

    // Geothermal Core: endgame block, upgradeable warm zone + O2 production, light level 15
    public static final DeferredBlock<GeothermalCoreBlock> GEOTHERMAL_CORE = BLOCKS.register("geothermal_core",
            () -> new GeothermalCoreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 15)));

    public static final DeferredBlock<FuelProcessingSiloControllerBlock> FUEL_PROCESSING_SILO_CONTROLLER = BLOCKS.register("fuel_processing_silo_controller",
            () -> new FuelProcessingSiloControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 12.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(FuelProcessingSiloControllerBlock.LIT) ? 7 : 0)));

    public static final DeferredBlock<LaunchPadBlock> LAUNCH_PAD = BLOCKS.register("launch_pad",
            () -> new LaunchPadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 9.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)));

    public static final DeferredBlock<RocketEngineBlock> ROCKET_ENGINE = BLOCKS.register("rocket_engine",
            () -> new RocketEngineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.5F, 12.0F)
                    .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredBlock<Block> ROCKET_FIN = BLOCKS.register("rocket_fin",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 10.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> ROCKET_HULL = BLOCKS.register("rocket_hull",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> ROCKET_NOSE_CONE = BLOCKS.register("rocket_nose_cone",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(4.8F, 10.0F)
                    .sound(SoundType.METAL)));

    // --- Acheronite ---

    // Acheronite Crystal: 4 growth stages, forms on frozen substrates in phase 5+
    public static final DeferredBlock<AcheroniteCrystalBlock> ACHERONITE_CRYSTAL = BLOCKS.register("acheronite_crystal",
            () -> new AcheroniteCrystalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(1.5F, 1.5F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST_CLUSTER)
                    .noOcclusion()
                    .lightLevel(state -> {
                        if (state.getValue(AcheroniteCrystalBlock.DARK)) {
                            return 0;
                        }
                        int base = switch (state.getValue(AcheroniteCrystalBlock.AGE)) {
                            case 0 -> 3;
                            case 1 -> 5;
                            case 2 -> 7;
                            default -> 10;
                        };
                        return state.getValue(AcheroniteCrystalBlock.BURIED) ? Math.min(12, base + 2) : base;
                    })
                    .pushReaction(PushReaction.DESTROY)));

    // Acheron Forge: processes shards into refined acheronite, requires Y<0 + heat
    public static final DeferredBlock<AcheronForgeBlock> ACHERON_FORGE = BLOCKS.register("acheron_forge",
            () -> new AcheronForgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.METAL)));

    // Frozen Atmosphere: thin surface deposit, forms in phase 6 late, sublimates above -150C
    public static final DeferredBlock<FrozenAtmosphereBlock> FROZEN_ATMOSPHERE = BLOCKS.register("frozen_atmosphere",
            () -> new FrozenAtmosphereBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .replaceable()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .lightLevel(state -> state.getValue(FrozenAtmosphereBlock.DARK) ? 0 : 2)
                    .pushReaction(PushReaction.DESTROY)));

    // Architect Mask: placeable Architect head trophy
    public static final DeferredBlock<SkullBlock> ARCHITECT_MASK = BLOCKS.register("architect_mask",
            () -> new SkullBlock(
                    ModSkullTypes.ARCHITECT,
                    BlockBehaviour.Properties.of()
                            .instrument(NoteBlockInstrument.CUSTOM_HEAD)
                            .strength(1.0F)
                            .pushReaction(PushReaction.DESTROY)
            ));
    public static final DeferredBlock<WallSkullBlock> ARCHITECT_WALL_MASK = BLOCKS.register("architect_wall_mask",
            () -> new WallSkullBlock(
                    ModSkullTypes.ARCHITECT,
                    BlockBehaviour.Properties.of()
                            .strength(1.0F)
                            .dropsLike(ARCHITECT_MASK.get())
                            .pushReaction(PushReaction.DESTROY)
            ));

    // --- Win Condition ---

    // ORSA Transponder: endgame broadcast block, must be below Y=0 near geothermal core
    public static final DeferredBlock<TransponderBlock> TRANSPONDER = BLOCKS.register("transponder",
            () -> new TransponderBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> switch (state.getValue(TransponderBlock.STATE)) {
                        case 1 -> 10; // BROADCASTING
                        case 2 -> 15; // COMPLETE
                        case 3 -> 7;  // PAUSED
                        default -> 0; // IDLE
                    })));

    // --- Frost Ward Torch ---

    // Frost Ward Torch: light 15, snowflake particles, Hollows flee at 16-block radius
    public static final DeferredBlock<TorchBlock> FROST_WARD_TORCH = BLOCKS.register("frost_ward_torch",
            () -> new TorchBlock(ParticleTypes.SNOWFLAKE, BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .lightLevel(state -> 15)
                    .sound(SoundType.WOOD)
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<WallTorchBlock> FROST_WARD_WALL_TORCH = BLOCKS.register("frost_ward_wall_torch",
            () -> new WallTorchBlock(ParticleTypes.SNOWFLAKE, BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .lightLevel(state -> 15)
                    .sound(SoundType.WOOD)
                    .pushReaction(PushReaction.DESTROY)
                    .lootFrom(FROST_WARD_TORCH)));

    // Acheronite Block: decorative, passive warmth aura, counts as shelter
    public static final DeferredBlock<Block> ACHERONITE_BLOCK = BLOCKS.register("acheronite_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 5)));

    // Legacy migration marker retained so experimental Hearth saves can reconcile it away.
    public static final DeferredBlock<HearthBoundaryMarkerBlock> HEARTH_BOUNDARY_MARKER =
            BLOCKS.register("hearth_boundary_marker",
                    () -> new HearthBoundaryMarkerBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_CYAN)
                            .strength(3.0F, 8.0F)
                            .sound(SoundType.AMETHYST)
                            .lightLevel(state -> 7)
                            .noCollission()
                            .noOcclusion()
                            .isViewBlocking((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
                            .pushReaction(PushReaction.BLOCK)));

    // --- Post-Maeve Bloom ---
    public static final DeferredBlock<BloomMassBlock> BLOOM_MASS = BLOCKS.register("bloom_mass",
            () -> new BloomMassBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .requiresCorrectToolForDrops()
                    .strength(2.2F, 4.0F)
                    .sound(SoundType.CALCITE)));

    public static final DeferredBlock<SnowLayerBlock> BLOOM_CRUST = BLOCKS.register("bloom_crust",
            () -> new SnowLayerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(0.25F)
                    .sound(SoundType.MOSS)
                    .replaceable()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<BloomTipBlock> BLOOM_TIP = BLOCKS.register("bloom_tip",
            () -> new BloomTipBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(0.4F)
                    .sound(SoundType.AMETHYST_CLUSTER)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredBlock<BloomCoreBlock> BLOOM_CORE = BLOCKS.register("bloom_core",
            () -> new BloomCoreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .requiresCorrectToolForDrops()
                    .strength(3.4F, 7.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 6)));

    // --- Aggregate scar and temporary encounter material ---
    public static final DeferredBlock<AggregateResidueBlock> AGGREGATE_RESIDUE = BLOCKS.register(
            "aggregate_residue", () -> new AggregateResidueBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(0.8F, 3.0F)
                    .sound(SoundType.BONE_BLOCK).noLootTable()));
    public static final DeferredBlock<Block> AGGREGATE_MASS = BLOCKS.register(
            "aggregate_mass", () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops()
                    .strength(2.8F, 8.0F).sound(SoundType.BONE_BLOCK).noLootTable()));
    public static final DeferredBlock<RotatedPillarBlock> AGGREGATE_RIB = BLOCKS.register(
            "aggregate_rib", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops()
                    .strength(3.2F, 9.0F).sound(SoundType.BONE_BLOCK).noLootTable()));
    public static final DeferredBlock<Block> AGGREGATE_TEMPORARY_MASS = BLOCKS.register(
            "aggregate_temporary_mass", () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(1.8F, 5.0F)
                    .sound(SoundType.BONE_BLOCK).noLootTable()));
    public static final DeferredBlock<StillpointCoreBlock> INERT_CONVERGENCE_CORE =
            BLOCKS.register("inert_convergence_core", () -> new StillpointCoreBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .requiresCorrectToolForDrops().strength(5.0F, 1_200.0F)
                            .lightLevel(state -> 5).sound(SoundType.DEEPSLATE)
                            .pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<Block> INERT_ACHERONITE = BLOCKS.register("inert_acheronite",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 8.0F)
                    .sound(SoundType.DEEPSLATE)));

    public static final DeferredBlock<SealedLatticeBlock> SEALED_LATTICE =
            BLOCKS.register("sealed_lattice",
                    () -> new SealedLatticeBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_LIGHT_GRAY)
                            .requiresCorrectToolForDrops()
                            .strength(5.0F, 12.0F)
                            .sound(SoundType.METAL)));

    public static final DeferredBlock<RemnantMembraneBlock> REMNANT_MEMBRANE =
            BLOCKS.register("remnant_membrane", () -> new RemnantMembraneBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .strength(3.0F, 8.0F).sound(SoundType.SCULK)
                            .noLootTable().noOcclusion()));
    public static final DeferredBlock<RemnantSeamBlock> REMNANT_SEAM =
            BLOCKS.register("remnant_seam", () -> new RemnantSeamBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .strength(2.0F, 6.0F).sound(SoundType.WOOD)
                            .lightLevel(state -> 4).noLootTable()));
    public static final DeferredBlock<RemnantPropBlock> REMNANT_PROP =
            BLOCKS.register("remnant_prop", () -> new RemnantPropBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .strength(2.5F, 6.0F).sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(RemnantPropBlock.LIT) ? 5 : 0)
                    .noLootTable()));

    // World-shared lore carriers intentionally have no block items.
    public static final DeferredBlock<ThaevenCarrierBlock> VEL_AN_RELIC =
            BLOCKS.register("vel_an_relic", () -> new ThaevenCarrierBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .strength(-1.0F, 3600000.0F).sound(SoundType.DEEPSLATE)
                            .pushReaction(PushReaction.BLOCK)
                            .noOcclusion().noLootTable(),
                    ThaevenRecordId.VEL_AN, ThaevenCarrierBlock.Form.RELIC));
    public static final DeferredBlock<ThaevenCarrierBlock> VEL_AN_MEMORY_WALL =
            BLOCKS.register("vel_an_memory_wall", () -> new ThaevenCarrierBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .strength(-1.0F, 3600000.0F).sound(SoundType.DEEPSLATE)
                            .pushReaction(PushReaction.BLOCK)
                            .noOcclusion().noLootTable(),
                    ThaevenRecordId.THE_FIRST_CROSSING,
                    ThaevenCarrierBlock.Form.WALL));
    public static final DeferredBlock<ThaevenCarrierBlock> UNTHREADING_VESSEL =
            BLOCKS.register("unthreading_vessel", () -> new ThaevenCarrierBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                            .strength(-1.0F, 3600000.0F).sound(SoundType.SCULK)
                            .lightLevel(state -> 8)
                            .pushReaction(PushReaction.BLOCK)
                            .noOcclusion().noLootTable(),
                    ThaevenRecordId.THE_UNTHREADING,
                    ThaevenCarrierBlock.Form.RESIDUE));

    // Cold Flora (Notion "Cold Flora: Frostcap and Rimewood"): Rimewood grows only at -20C or colder; Frostcap glows faintly.
    private static BlockBehaviour.Properties rimewood(net.minecraft.world.level.block.Block like, MapColor color) {
        return BlockBehaviour.Properties.ofFullCopy(like).mapColor(color);
    }
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_RIMEWOOD_LOG = BLOCKS.register("stripped_rimewood_log",
            () -> new RotatedPillarBlock(rimewood(net.minecraft.world.level.block.Blocks.STRIPPED_SPRUCE_LOG, MapColor.COLOR_LIGHT_GRAY)));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_RIMEWOOD_WOOD = BLOCKS.register("stripped_rimewood_wood",
            () -> new RotatedPillarBlock(rimewood(net.minecraft.world.level.block.Blocks.STRIPPED_SPRUCE_WOOD, MapColor.COLOR_LIGHT_GRAY)));
    public static final DeferredBlock<com.frozendawn.flora.RimewoodLogBlock> RIMEWOOD_LOG = BLOCKS.register("rimewood_log",
            () -> new com.frozendawn.flora.RimewoodLogBlock(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_LOG, MapColor.COLOR_GRAY), STRIPPED_RIMEWOOD_LOG));
    public static final DeferredBlock<com.frozendawn.flora.RimewoodLogBlock> RIMEWOOD_WOOD = BLOCKS.register("rimewood_wood",
            () -> new com.frozendawn.flora.RimewoodLogBlock(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_WOOD, MapColor.COLOR_GRAY), STRIPPED_RIMEWOOD_WOOD));
    public static final DeferredBlock<Block> RIMEWOOD_PLANKS = BLOCKS.register("rimewood_planks",
            () -> new Block(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.StairBlock> RIMEWOOD_STAIRS = BLOCKS.register("rimewood_stairs",
            () -> new net.minecraft.world.level.block.StairBlock(RIMEWOOD_PLANKS.get().defaultBlockState(), rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_STAIRS, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.SlabBlock> RIMEWOOD_SLAB = BLOCKS.register("rimewood_slab",
            () -> new net.minecraft.world.level.block.SlabBlock(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_SLAB, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.FenceBlock> RIMEWOOD_FENCE = BLOCKS.register("rimewood_fence",
            () -> new net.minecraft.world.level.block.FenceBlock(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_FENCE, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.FenceGateBlock> RIMEWOOD_FENCE_GATE = BLOCKS.register("rimewood_fence_gate",
            () -> new net.minecraft.world.level.block.FenceGateBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_FENCE_GATE, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.DoorBlock> RIMEWOOD_DOOR = BLOCKS.register("rimewood_door",
            () -> new net.minecraft.world.level.block.DoorBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD_SET, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_DOOR, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.TrapDoorBlock> RIMEWOOD_TRAPDOOR = BLOCKS.register("rimewood_trapdoor",
            () -> new net.minecraft.world.level.block.TrapDoorBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD_SET, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_TRAPDOOR, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.ButtonBlock> RIMEWOOD_BUTTON = BLOCKS.register("rimewood_button",
            () -> new net.minecraft.world.level.block.ButtonBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD_SET, 30, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_BUTTON, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.PressurePlateBlock> RIMEWOOD_PRESSURE_PLATE = BLOCKS.register("rimewood_pressure_plate",
            () -> new net.minecraft.world.level.block.PressurePlateBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD_SET, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_PRESSURE_PLATE, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.StandingSignBlock> RIMEWOOD_SIGN = BLOCKS.register("rimewood_sign",
            () -> new net.minecraft.world.level.block.StandingSignBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_SIGN, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.WallSignBlock> RIMEWOOD_WALL_SIGN = BLOCKS.register("rimewood_wall_sign",
            () -> new net.minecraft.world.level.block.WallSignBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_WALL_SIGN, MapColor.COLOR_LIGHT_BLUE).lootFrom(RIMEWOOD_SIGN)));
    public static final DeferredBlock<net.minecraft.world.level.block.CeilingHangingSignBlock> RIMEWOOD_HANGING_SIGN = BLOCKS.register("rimewood_hanging_sign",
            () -> new net.minecraft.world.level.block.CeilingHangingSignBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_HANGING_SIGN, MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<net.minecraft.world.level.block.WallHangingSignBlock> RIMEWOOD_WALL_HANGING_SIGN = BLOCKS.register("rimewood_wall_hanging_sign",
            () -> new net.minecraft.world.level.block.WallHangingSignBlock(com.frozendawn.flora.ColdFlora.RIMEWOOD, rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_WALL_HANGING_SIGN, MapColor.COLOR_LIGHT_BLUE).lootFrom(RIMEWOOD_HANGING_SIGN)));
    public static final DeferredBlock<net.minecraft.world.level.block.LeavesBlock> RIMEWOOD_LEAVES = BLOCKS.register("rimewood_leaves",
            () -> new net.minecraft.world.level.block.LeavesBlock(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_LEAVES, MapColor.COLOR_CYAN)));
    public static final DeferredBlock<com.frozendawn.flora.RimewoodSaplingBlock> RIMEWOOD_SAPLING = BLOCKS.register("rimewood_sapling",
            () -> new com.frozendawn.flora.RimewoodSaplingBlock(rimewood(net.minecraft.world.level.block.Blocks.SPRUCE_SAPLING, MapColor.COLOR_CYAN)));
    public static final DeferredBlock<net.minecraft.world.level.block.FlowerPotBlock> POTTED_RIMEWOOD_SAPLING = BLOCKS.register("potted_rimewood_sapling",
            () -> new net.minecraft.world.level.block.FlowerPotBlock(() -> (net.minecraft.world.level.block.FlowerPotBlock) net.minecraft.world.level.block.Blocks.FLOWER_POT,
                    RIMEWOOD_SAPLING, BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.POTTED_SPRUCE_SAPLING)));
    /** Frostcap: foxfire light 3, no heat, no collision; the crop is dropped by its loot table. */
    public static final DeferredBlock<com.frozendawn.flora.FrostcapBlock> FROSTCAP = BLOCKS.register("frostcap",
            () -> new com.frozendawn.flora.FrostcapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().instabreak()
                    .sound(SoundType.FUNGUS).lightLevel(s -> 3).pushReaction(PushReaction.DESTROY)));

    // --- The descent (CH-44 to CH-46): creative-only, so no recipe, loot table or world generation. ---
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_MUSIC_BOX = instrument("descent_music_box",
            com.frozendawn.descent.DescentEra.HOUSE_1816, new double[]{3, 0, 4, 15, 6, 12}, SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_CHURCH_BELL = instrument("descent_church_bell",
            com.frozendawn.descent.DescentEra.MAUNDER, new double[]{1, 0, 4, 15, 16, 12}, SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_MONASTERY_BELL = instrument("descent_monastery_bell",
            com.frozendawn.descent.DescentEra.FAMINE, new double[]{2, 0, 5, 14, 16, 11}, SoundType.STONE, MapColor.STONE);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_LYRE = instrument("descent_lyre",
            com.frozendawn.descent.DescentEra.LATE_ANTIQUE, new double[]{3, 0, 6, 13, 15, 10}, SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_BRONZE_LUR = instrument("descent_bronze_lur",
            com.frozendawn.descent.DescentEra.BRONZE_AGE, new double[]{4, 0, 3, 12, 16, 12}, SoundType.COPPER, MapColor.COLOR_ORANGE);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_BULL_LYRE = instrument("descent_bull_lyre",
            com.frozendawn.descent.DescentEra.FOUR_KILOYEAR, new double[]{2, 0, 6, 15, 16, 10}, SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_DRUM_AND_WHISTLE = instrument("descent_drum_and_whistle",
            com.frozendawn.descent.DescentEra.EIGHT_KILOYEAR, new double[]{2, 0, 3, 15, 8, 13}, SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_STONE_WHISTLE = instrument("descent_stone_whistle",
            com.frozendawn.descent.DescentEra.YOUNGER_DRYAS, new double[]{3, 0, 3, 13, 4, 13}, SoundType.STONE, MapColor.STONE);
    public static final DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> DESCENT_BONE_FLUTE = instrument("descent_bone_flute",
            com.frozendawn.descent.DescentEra.GLACIAL_MAXIMUM, new double[]{2, 0, 4, 14, 3, 12}, SoundType.BONE_BLOCK, MapColor.STONE);

    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_INK_MARK = mark("descent_ink_mark",
            com.frozendawn.descent.DescentEra.HOUSE_1816, SoundType.STONE, MapColor.SAND);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_PANEL_MARK = mark("descent_panel_mark",
            com.frozendawn.descent.DescentEra.MAUNDER, SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_GLASS_MARK = mark("descent_glass_mark",
            com.frozendawn.descent.DescentEra.FAMINE, SoundType.GLASS, MapColor.COLOR_BLUE);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_MOSAIC_MARK = mark("descent_mosaic_mark",
            com.frozendawn.descent.DescentEra.LATE_ANTIQUE, SoundType.STONE, MapColor.SAND);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_BRONZE_MARK = mark("descent_bronze_mark",
            com.frozendawn.descent.DescentEra.BRONZE_AGE, SoundType.WOOD, MapColor.COLOR_BROWN);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_CLAY_MARK = mark("descent_clay_mark",
            com.frozendawn.descent.DescentEra.FOUR_KILOYEAR, SoundType.MUD_BRICKS, MapColor.TERRACOTTA_ORANGE);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_PLASTER_MARK = mark("descent_plaster_mark",
            com.frozendawn.descent.DescentEra.EIGHT_KILOYEAR, SoundType.STONE, MapColor.SAND);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_CARVED_MARK = mark("descent_carved_mark",
            com.frozendawn.descent.DescentEra.YOUNGER_DRYAS, SoundType.STONE, MapColor.STONE);
    public static final DeferredBlock<com.frozendawn.descent.DescentMarkBlock> DESCENT_OCHRE_MARK = mark("descent_ochre_mark",
            com.frozendawn.descent.DescentEra.GLACIAL_MAXIMUM, SoundType.STONE, MapColor.STONE);

    // The chambers (CH-44, CH-45): placed by templates and the dev command; nothing drops.
    public static final DeferredBlock<com.frozendawn.descent.DescentSeatedFigureBlock> DESCENT_SEATED_FIGURE = BLOCKS.register(
            "descent_seated_figure", () -> new com.frozendawn.descent.DescentSeatedFigureBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(1.5F, 6.0F).sound(SoundType.GLASS).noOcclusion().noLootTable()
                    .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.descent.DescentSlotBlock> DESCENT_SLOT = BLOCKS.register(
            "descent_slot", () -> new com.frozendawn.descent.DescentSlotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY).strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion().noLootTable()
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<com.frozendawn.descent.DescentDripBlock> DESCENT_DRIP = BLOCKS.register(
            "descent_drip", () -> new com.frozendawn.descent.DescentDripBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE).strength(0.5F).sound(SoundType.GLASS).noOcclusion().noLootTable()
                    .pushReaction(PushReaction.DESTROY)));
    // The crawl's floor: stone to look at, and a player on it is held on their belly (DescentCrawl).
    public static final DeferredBlock<net.minecraft.world.level.block.Block> DESCENT_CRAWL_FLOOR = BLOCKS.register(
            "descent_crawl_floor", () -> new net.minecraft.world.level.block.Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()
                    .noLootTable()));

    private static DeferredBlock<com.frozendawn.descent.DescentInstrumentBlock> instrument(String id, com.frozendawn.descent.DescentEra era,
            double[] bounds, SoundType sound, MapColor color) {
        return BLOCKS.register(id, () -> new com.frozendawn.descent.DescentInstrumentBlock(era, bounds,
                BlockBehaviour.Properties.of().mapColor(color).strength(0.8F).sound(sound).noOcclusion()
                        .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                        .pushReaction(PushReaction.BLOCK)));
    }

    private static DeferredBlock<com.frozendawn.descent.DescentMarkBlock> mark(String id, com.frozendawn.descent.DescentEra era,
            SoundType sound, MapColor color) {
        return BLOCKS.register(id, () -> new com.frozendawn.descent.DescentMarkBlock(era,
                BlockBehaviour.Properties.of().mapColor(color).strength(1.5F, 6.0F).sound(sound)));
    }
}
