package com.frozendawn.init;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.AcheronForgeBlockEntity;
import com.frozendawn.block.AlarmBeaconBlockEntity;
import com.frozendawn.block.CampRadioBlockEntity;
import com.frozendawn.block.EmergencyLightBlockEntity;
import com.frozendawn.block.FuelProcessingSiloBlockEntity;
import com.frozendawn.block.GeothermalCoreBlockEntity;
import com.frozendawn.block.MonitoringStationTerminalBlockEntity;
import com.frozendawn.block.MiteAwayBlockEntity;
import com.frozendawn.block.OrsaFlagBlockEntity;
import com.frozendawn.block.PhaseBarometerBlockEntity;
import com.frozendawn.block.RocketEngineBlockEntity;
import com.frozendawn.block.ThermalHeaterBlockEntity;
import com.frozendawn.block.TownPASpeakerBlockEntity;
import com.frozendawn.block.TowerAntennaConsoleBlockEntity;
import com.frozendawn.block.TransponderBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = FrozenDawn.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FrozenDawn.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.AirlockControllerBlockEntity>> AIRLOCK_CONTROLLER =
            BLOCK_ENTITIES.register("airlock_controller", () -> BlockEntityType.Builder.of(
                    com.frozendawn.block.AirlockControllerBlockEntity::new, ModBlocks.AIRLOCK_CONTROLLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultMechanismBlockEntity>> VAULT_MECHANISM = BLOCK_ENTITIES.register("vault_mechanism",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultMechanismBlockEntity::new, ModBlocks.VAULT_MECHANISM.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultTechnicianBlockEntity>> VAULT_TECHNICIAN = BLOCK_ENTITIES.register("vault_technician",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultTechnicianBlockEntity::new, ModBlocks.VAULT_TECHNICIAN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultCradleBlockEntity>> VAULT_CRADLE = BLOCK_ENTITIES.register("vault_cradle",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultCradleBlockEntity::new, ModBlocks.VAULT_CRADLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultClockBlockEntity>> VAULT_CLOCK = BLOCK_ENTITIES.register("vault_clock",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultClockBlockEntity::new, ModBlocks.VAULT_CLOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultArgusBlockEntity>> VAULT_ARGUS = BLOCK_ENTITIES.register("vault_argus",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultArgusBlockEntity::new, ModBlocks.VAULT_ARGUS.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultPlotBlockEntity>> VAULT_PLOT = BLOCK_ENTITIES.register("vault_plot",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultPlotBlockEntity::new, ModBlocks.VAULT_PLOT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultRecorderBlockEntity>> VAULT_RECORDER = BLOCK_ENTITIES.register("vault_recorder",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultRecorderBlockEntity::new, ModBlocks.VAULT_RECORDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultVitalsBlockEntity>> VAULT_VITALS = BLOCK_ENTITIES.register("vault_vitals",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultVitalsBlockEntity::new, ModBlocks.VAULT_VITALS.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.vault.VaultFightClockBlockEntity>> VAULT_FIGHT_CLOCK = BLOCK_ENTITIES.register("vault_fight_clock",
            () -> BlockEntityType.Builder.of(com.frozendawn.vault.VaultFightClockBlockEntity::new, ModBlocks.VAULT_FIGHT_CLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.OrsaEmergencyLightBlockEntity>> ORSA_EMERGENCY_LIGHT =
            BLOCK_ENTITIES.register("orsa_emergency_light",()->BlockEntityType.Builder.of(com.frozendawn.block.OrsaEmergencyLightBlockEntity::new,ModBlocks.ORSA_EMERGENCY_LIGHT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.BatteryLanternBlockEntity>> BATTERY_LANTERN = BLOCK_ENTITIES.register("battery_lantern",()->BlockEntityType.Builder.of(com.frozendawn.block.BatteryLanternBlockEntity::new,ModBlocks.BATTERY_LANTERN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.OxygenReservoirBlockEntity>> OXYGEN_RESERVOIR=BLOCK_ENTITIES.register("oxygen_reservoir",()->BlockEntityType.Builder.of(com.frozendawn.block.OxygenReservoirBlockEntity::new,ModBlocks.OXYGEN_RESERVOIR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.OxygenGaugeBlockEntity>> OXYGEN_GAUGE=
            BLOCK_ENTITIES.register("oxygen_gauge",()->BlockEntityType.Builder.of(com.frozendawn.block.OxygenGaugeBlockEntity::new,ModBlocks.OXYGEN_GAUGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.HeatVentBlockEntity>> HEAT_VENT=
            BLOCK_ENTITIES.register("heat_vent",()->BlockEntityType.Builder.of(com.frozendawn.block.HeatVentBlockEntity::new,ModBlocks.HEAT_VENT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.ThermostatBlockEntity>> THERMOSTAT=
            BLOCK_ENTITIES.register("thermostat",()->BlockEntityType.Builder.of(com.frozendawn.block.ThermostatBlockEntity::new,ModBlocks.THERMOSTAT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ThermalHeaterBlockEntity>> THERMAL_HEATER =
            BLOCK_ENTITIES.register("thermal_heater",
                    () -> BlockEntityType.Builder.of(ThermalHeaterBlockEntity::new,
                            ModBlocks.THERMAL_HEATER.get(),
                            ModBlocks.IRON_THERMAL_HEATER.get(),
                            ModBlocks.GOLD_THERMAL_HEATER.get(),
                            ModBlocks.DIAMOND_THERMAL_HEATER.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MiteAwayBlockEntity>> MITEAWAY =
            BLOCK_ENTITIES.register("miteaway",
                    () -> BlockEntityType.Builder.of(MiteAwayBlockEntity::new,
                            ModBlocks.MITEAWAY.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.ResistiveHeaterBlockEntity>> RESISTIVE_HEATER = BLOCK_ENTITIES.register("resistive_heater", () -> BlockEntityType.Builder.of(com.frozendawn.block.ResistiveHeaterBlockEntity::new,ModBlocks.RESISTIVE_HEATER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.SfrControllerBlockEntity>> SFR_CONTROLLER =
            BLOCK_ENTITIES.register("sfr_controller", () -> BlockEntityType.Builder.of(com.frozendawn.block.SfrControllerBlockEntity::new, ModBlocks.SFR_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IcarusControllerBlockEntity>> ICARUS_CONTROLLER =
            BLOCK_ENTITIES.register("icarus_controller", () -> BlockEntityType.Builder.of(com.frozendawn.block.IcarusControllerBlockEntity::new, ModBlocks.ICARUS_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.SfrFuelPortBlockEntity>> SFR_FUEL_PORT =
            BLOCK_ENTITIES.register("sfr_fuel_port", () -> BlockEntityType.Builder.of(com.frozendawn.block.SfrFuelPortBlockEntity::new, ModBlocks.SFR_FUEL_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.HyperionControllerBlockEntity>> HYPERION_CONTROLLER =
            BLOCK_ENTITIES.register("hyperion_controller", () -> BlockEntityType.Builder.of(com.frozendawn.block.HyperionControllerBlockEntity::new, ModBlocks.HYPERION_CONTROLLER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.HyperionPortBlockEntity>> HYPERION_PORT =
            BLOCK_ENTITIES.register("hyperion_port", () -> BlockEntityType.Builder.of(com.frozendawn.block.HyperionPortBlockEntity::new, ModBlocks.HYPERION_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IcarusPowerPortBlockEntity>> ICARUS_POWER_PORT =
            BLOCK_ENTITIES.register("icarus_power_port", () -> BlockEntityType.Builder.of(com.frozendawn.block.IcarusPowerPortBlockEntity::new, ModBlocks.ICARUS_POWER_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IcarusMatterPortBlockEntity>> ICARUS_MATTER_PORT =
            BLOCK_ENTITIES.register("icarus_matter_port", () -> BlockEntityType.Builder.of(com.frozendawn.block.IcarusMatterPortBlockEntity::new, ModBlocks.ICARUS_MATTER_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IcarusCapsuleDockBlockEntity>> ICARUS_CAPSULE_DOCK =
            BLOCK_ENTITIES.register("icarus_capsule_dock", () -> BlockEntityType.Builder.of(com.frozendawn.block.IcarusCapsuleDockBlockEntity::new, ModBlocks.ICARUS_CAPSULE_DOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.HalseyCoreBlockEntity>> HALSEY_CORE =
            BLOCK_ENTITIES.register("halsey_core", () -> BlockEntityType.Builder.of(com.frozendawn.block.HalseyCoreBlockEntity::new, ModBlocks.HALSEY_CORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IcarusStabilizerBlockEntity>> ICARUS_STABILIZER =
            BLOCK_ENTITIES.register("icarus_stabilizer", () -> BlockEntityType.Builder.of(com.frozendawn.block.IcarusStabilizerBlockEntity::new, ModBlocks.ICARUS_STABILIZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IcarusInjectorBlockEntity>> ICARUS_INJECTOR =
            BLOCK_ENTITIES.register("icarus_injector", () -> BlockEntityType.Builder.of(com.frozendawn.block.IcarusInjectorBlockEntity::new, ModBlocks.ICARUS_INJECTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.SfrPowerPortBlockEntity>> SFR_POWER_PORT =
            BLOCK_ENTITIES.register("sfr_power_port", () -> BlockEntityType.Builder.of(com.frozendawn.block.SfrPowerPortBlockEntity::new, ModBlocks.SFR_POWER_PORT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.ReactorControllerBlockEntity>> REACTOR_CONTROLLER =
            BLOCK_ENTITIES.register("reactor_controller", () -> BlockEntityType.Builder.of(com.frozendawn.block.ReactorControllerBlockEntity::new, ModBlocks.REACTOR_CONTROLLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.PixieBlockEntity>> PIXIE = BLOCK_ENTITIES.register("pixie", () -> BlockEntityType.Builder.of(com.frozendawn.block.PixieBlockEntity::new,ModBlocks.PIXIE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.PlumbLineBlockEntity>> PLUMB_LINE =
            BLOCK_ENTITIES.register("plumb_line", () -> BlockEntityType.Builder.of(com.frozendawn.block.PlumbLineBlockEntity::new,ModBlocks.PLUMB_LINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.WallTrackerBlockEntity>> WALL_TRACKER =
            BLOCK_ENTITIES.register("wall_tracker", () -> BlockEntityType.Builder.of(com.frozendawn.block.WallTrackerBlockEntity::new,ModBlocks.WALL_TRACKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.ArcFencePostBlockEntity>> ARC_FENCE_POST =
            BLOCK_ENTITIES.register("arc_fence_post", () -> BlockEntityType.Builder.of(com.frozendawn.block.ArcFencePostBlockEntity::new,ModBlocks.ARC_FENCE_POST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.ArcFenceGateBlockEntity>> ARC_FENCE_GATE =
            BLOCK_ENTITIES.register("arc_fence_gate", () -> BlockEntityType.Builder.of(com.frozendawn.block.ArcFenceGateBlockEntity::new,ModBlocks.ARC_FENCE_GATE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.SweepTurretBlockEntity>> SWEEP_TURRET =
            BLOCK_ENTITIES.register("sweep_turret", () -> BlockEntityType.Builder.of(com.frozendawn.block.SweepTurretBlockEntity::new,ModBlocks.SWEEP_TURRET.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.shepherd.ShepherdDockBlockEntity>> CS1_DOCK =
            BLOCK_ENTITIES.register("cs1_dock", () -> BlockEntityType.Builder.of(com.frozendawn.shepherd.ShepherdDockBlockEntity::new, ModBlocks.CS1_DOCK.get(), ModBlocks.VAULT_CS1_DOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.UplinkConsoleBlockEntity>> UPLINK_CONSOLE =
            BLOCK_ENTITIES.register("uplink_console", () -> BlockEntityType.Builder.of(com.frozendawn.block.UplinkConsoleBlockEntity::new,ModBlocks.UPLINK_CONSOLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.UplinkDishBlockEntity>> UPLINK_DISH =
            BLOCK_ENTITIES.register("uplink_dish", () -> BlockEntityType.Builder.of(com.frozendawn.block.UplinkDishBlockEntity::new,ModBlocks.UPLINK_DISH.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.PowerMonitorBlockEntity>> POWER_MONITOR =
            BLOCK_ENTITIES.register("power_monitor", () -> BlockEntityType.Builder.of(com.frozendawn.block.PowerMonitorBlockEntity::new,ModBlocks.POWER_MONITOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.InductionFurnaceBlockEntity>> INDUCTION_FURNACE =
            BLOCK_ENTITIES.register("induction_furnace", () -> BlockEntityType.Builder.of(com.frozendawn.block.InductionFurnaceBlockEntity::new,ModBlocks.INDUCTION_FURNACE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.FabricatorBlockEntity>> FABRICATOR =
            BLOCK_ENTITIES.register("fabricator", () -> BlockEntityType.Builder.of(com.frozendawn.block.FabricatorBlockEntity::new, ModBlocks.FABRICATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.AntiparticleFoundryBlockEntity>> ANTIPARTICLE_FOUNDRY =
            BLOCK_ENTITIES.register("antiparticle_foundry", () -> BlockEntityType.Builder.of(com.frozendawn.block.AntiparticleFoundryBlockEntity::new, ModBlocks.ANTIPARTICLE_FOUNDRY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.IsotopeColumnBlockEntity>> ISOTOPE_COLUMN =
            BLOCK_ENTITIES.register("isotope_column", () -> BlockEntityType.Builder.of(com.frozendawn.block.IsotopeColumnBlockEntity::new, ModBlocks.ISOTOPE_COLUMN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.PowerStorageBlockEntity>> POWER_STORAGE =
            BLOCK_ENTITIES.register("power_storage", () -> BlockEntityType.Builder.of(com.frozendawn.block.PowerStorageBlockEntity::new,
                    ModBlocks.BATTERY_BANK.get(), ModBlocks.CELL_DOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeothermalCoreBlockEntity>> GEOTHERMAL_CORE =
            BLOCK_ENTITIES.register("geothermal_core",
                    () -> BlockEntityType.Builder.of(GeothermalCoreBlockEntity::new,
                            ModBlocks.GEOTHERMAL_CORE.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelProcessingSiloBlockEntity>> FUEL_PROCESSING_SILO =
            BLOCK_ENTITIES.register("fuel_processing_silo",
                    () -> BlockEntityType.Builder.of(FuelProcessingSiloBlockEntity::new,
                            ModBlocks.FUEL_PROCESSING_SILO_CONTROLLER.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RocketEngineBlockEntity>> ROCKET_ENGINE =
            BLOCK_ENTITIES.register("rocket_engine",
                    () -> BlockEntityType.Builder.of(RocketEngineBlockEntity::new,
                            ModBlocks.ROCKET_ENGINE.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AcheronForgeBlockEntity>> ACHERON_FORGE =
            BLOCK_ENTITIES.register("acheron_forge",
                    () -> BlockEntityType.Builder.of(AcheronForgeBlockEntity::new,
                            ModBlocks.ACHERON_FORGE.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransponderBlockEntity>> TRANSPONDER =
            BLOCK_ENTITIES.register("transponder",
                    () -> BlockEntityType.Builder.of(TransponderBlockEntity::new,
                            ModBlocks.TRANSPONDER.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CampRadioBlockEntity>> CAMP_RADIO =
            BLOCK_ENTITIES.register("camp_radio",
                    () -> BlockEntityType.Builder.of(CampRadioBlockEntity::new,
                            ModBlocks.CAMP_RADIO.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TowerAntennaConsoleBlockEntity>> TOWER_ANTENNA_CONSOLE =
            BLOCK_ENTITIES.register("tower_antenna_console",
                    () -> BlockEntityType.Builder.of(TowerAntennaConsoleBlockEntity::new,
                            ModBlocks.TOWER_ANTENNA_CONSOLE.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonitoringStationTerminalBlockEntity>> MONITORING_STATION_TERMINAL =
            BLOCK_ENTITIES.register("monitoring_station_terminal",
                    () -> BlockEntityType.Builder.of(MonitoringStationTerminalBlockEntity::new,
                            ModBlocks.MONITORING_STATION_TERMINAL.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhaseBarometerBlockEntity>> PHASE_BAROMETER =
            BLOCK_ENTITIES.register("phase_barometer",
                    () -> BlockEntityType.Builder.of(PhaseBarometerBlockEntity::new,
                            ModBlocks.PHASE_BAROMETER.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.descent.DescentSlotBlockEntity>> DESCENT_SLOT =
            BLOCK_ENTITIES.register("descent_slot", () -> BlockEntityType.Builder.of(
                    com.frozendawn.descent.DescentSlotBlockEntity::new, ModBlocks.DESCENT_SLOT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.descent.DescentDripBlockEntity>> DESCENT_DRIP =
            BLOCK_ENTITIES.register("descent_drip", () -> BlockEntityType.Builder.of(
                    com.frozendawn.descent.DescentDripBlockEntity::new, ModBlocks.DESCENT_DRIP.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OrsaFlagBlockEntity>> ORSA_FLAG =
            BLOCK_ENTITIES.register("orsa_flag",
                    () -> BlockEntityType.Builder.of(OrsaFlagBlockEntity::new,
                            ModBlocks.ORSA_FLAG.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlarmBeaconBlockEntity>> ALARM_BEACON =
            BLOCK_ENTITIES.register("alarm_beacon",
                    () -> BlockEntityType.Builder.of(AlarmBeaconBlockEntity::new,
                            ModBlocks.ALARM_BEACON.get(),
                            ModBlocks.WALL_ALARM_BEACON.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmergencyLightBlockEntity>> EMERGENCY_LIGHT =
            BLOCK_ENTITIES.register("emergency_light",
                    () -> BlockEntityType.Builder.of(EmergencyLightBlockEntity::new,
                            ModBlocks.EMERGENCY_LIGHT.get(),
                            ModBlocks.WALL_EMERGENCY_LIGHT.get(),
                            ModBlocks.STREET_LIGHT.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TownPASpeakerBlockEntity>> TOWN_PA_SPEAKER =
            BLOCK_ENTITIES.register("town_pa_speaker",
                    () -> BlockEntityType.Builder.of(TownPASpeakerBlockEntity::new,
                            ModBlocks.TOWN_PA_SPEAKER.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.frozendawn.block.SeafoodBoilBlockEntity>> SEAFOOD_BOIL =
            BLOCK_ENTITIES.register("seafood_boil",
                    () -> BlockEntityType.Builder.of(com.frozendawn.block.SeafoodBoilBlockEntity::new,
                            ModBlocks.SEAFOOD_BOIL.get()
                    ).build(null));

    @SubscribeEvent
    public static void onBlockEntityValidBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.SKULL, ModBlocks.ARCHITECT_MASK.get(), ModBlocks.ARCHITECT_WALL_MASK.get());
        event.modify(BlockEntityType.BARREL, ModBlocks.ORSA_SUPPLY_CRATE.get());
    }
}
