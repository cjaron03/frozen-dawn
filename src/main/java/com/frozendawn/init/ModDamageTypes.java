package com.frozendawn.init;

import com.frozendawn.FrozenDawn;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;

public class ModDamageTypes {

    public static final ResourceKey<DamageType> ATMOSPHERIC_SUFFOCATION =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "atmospheric_suffocation"));

    public static final ResourceKey<DamageType> HYPERTHERMIA =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "hyperthermia"));

    public static final ResourceKey<DamageType> THERMAL_SEVER =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "thermal_sever"));

    public static final ResourceKey<DamageType> RADIATION =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "radiation"));

    public static final ResourceKey<DamageType> THAE_IVEN =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "thae_iven"));

    public static final ResourceKey<DamageType> SEVER_LASH =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sever_lash"));

    public static final ResourceKey<DamageType> TERMINUS =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "terminus"));

    public static final ResourceKey<DamageType> SEARED =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "seared"));

    public static final ResourceKey<DamageType> VAULT_COLD =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "vault_cold"));

    public static final ResourceKey<DamageType> ARC_FENCE =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "arc_fence"));

    public static final ResourceKey<DamageType> ICARUS_DETONATION =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "icarus_detonation"));

    public static final ResourceKey<DamageType> SWEEP_TURRET =
            ResourceKey.create(Registries.DAMAGE_TYPE,
                    ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sweep_turret"));
}
