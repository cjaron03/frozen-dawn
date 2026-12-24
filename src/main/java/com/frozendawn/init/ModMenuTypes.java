package com.frozendawn.init;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.AcheronForgeMenu;
import com.frozendawn.block.FuelProcessingSiloMenu;
import com.frozendawn.block.GeothermalCoreMenu;
import com.frozendawn.block.PhaseBarometerMenu;
import com.frozendawn.block.ThermalHeaterMenu;
import com.frozendawn.block.TransponderMenu;
import com.frozendawn.item.ThermalContainerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, FrozenDawn.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.ResistiveHeaterMenu>> RESISTIVE_HEATER = MENU_TYPES.register("resistive_heater", () -> IMenuTypeExtension.create(com.frozendawn.block.ResistiveHeaterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.HyperionControllerMenu>> HYPERION_CONTROLLER = MENU_TYPES.register("hyperion_controller", () -> IMenuTypeExtension.create(com.frozendawn.block.HyperionControllerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.IcarusControllerMenu>> ICARUS_CONTROLLER = MENU_TYPES.register("icarus_controller", () -> IMenuTypeExtension.create(com.frozendawn.block.IcarusControllerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.SfrControllerMenu>> SFR_CONTROLLER = MENU_TYPES.register("sfr_controller", () -> IMenuTypeExtension.create(com.frozendawn.block.SfrControllerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.ReactorControllerMenu>> REACTOR_CONTROLLER = MENU_TYPES.register("reactor_controller", () -> IMenuTypeExtension.create(com.frozendawn.block.ReactorControllerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.PixieMenu>> PIXIE = MENU_TYPES.register("pixie", () -> IMenuTypeExtension.create(com.frozendawn.block.PixieMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.PlumbLineMenu>> PLUMB_LINE =
            MENU_TYPES.register("plumb_line", () -> IMenuTypeExtension.create(com.frozendawn.block.PlumbLineMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.UplinkConsoleMenu>> UPLINK_CONSOLE =
            MENU_TYPES.register("uplink_console", () -> IMenuTypeExtension.create(com.frozendawn.block.UplinkConsoleMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.PowerMonitorMenu>> POWER_MONITOR =
            MENU_TYPES.register("power_monitor", () -> IMenuTypeExtension.create(com.frozendawn.block.PowerMonitorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.InductionFurnaceMenu>> INDUCTION_FURNACE =
            MENU_TYPES.register("induction_furnace", () -> IMenuTypeExtension.create(com.frozendawn.block.InductionFurnaceMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.FabricatorMenu>> FABRICATOR =
            MENU_TYPES.register("fabricator", () -> IMenuTypeExtension.create(com.frozendawn.block.FabricatorMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.AntiparticleFoundryMenu>> ANTIPARTICLE_FOUNDRY =
            MENU_TYPES.register("antiparticle_foundry", () -> IMenuTypeExtension.create(com.frozendawn.block.AntiparticleFoundryMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.IsotopeColumnMenu>> ISOTOPE_COLUMN =
            MENU_TYPES.register("isotope_column", () -> IMenuTypeExtension.create(com.frozendawn.block.IsotopeColumnMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.PowerStorageMenu>> POWER_STORAGE =
            MENU_TYPES.register("power_storage", () -> IMenuTypeExtension.create(com.frozendawn.block.PowerStorageMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<GeothermalCoreMenu>> GEOTHERMAL_CORE =
            MENU_TYPES.register("geothermal_core",
                    () -> IMenuTypeExtension.create(GeothermalCoreMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<FuelProcessingSiloMenu>> FUEL_PROCESSING_SILO =
            MENU_TYPES.register("fuel_processing_silo",
                    () -> IMenuTypeExtension.create(FuelProcessingSiloMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ThermalContainerMenu>> THERMAL_CONTAINER =
            MENU_TYPES.register("thermal_container",
                    () -> IMenuTypeExtension.create(ThermalContainerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AcheronForgeMenu>> ACHERON_FORGE =
            MENU_TYPES.register("acheron_forge",
                    () -> IMenuTypeExtension.create(AcheronForgeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<TransponderMenu>> TRANSPONDER =
            MENU_TYPES.register("transponder",
                    () -> IMenuTypeExtension.create(TransponderMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PhaseBarometerMenu>> PHASE_BAROMETER =
            MENU_TYPES.register("phase_barometer",
                    () -> IMenuTypeExtension.create(PhaseBarometerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.ThermostatMenu>> THERMOSTAT=
            MENU_TYPES.register("thermostat",()->IMenuTypeExtension.create(com.frozendawn.block.ThermostatMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ThermalHeaterMenu>> THERMAL_HEATER =
            MENU_TYPES.register("thermal_heater",
                    () -> IMenuTypeExtension.create(ThermalHeaterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.frozendawn.block.SweepTurretMenu>> SWEEP_TURRET =
            MENU_TYPES.register("sweep_turret", () -> IMenuTypeExtension.create(com.frozendawn.block.SweepTurretMenu::new));
}
