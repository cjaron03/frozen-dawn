package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import com.frozendawn.config.ConfigPresets;
import com.frozendawn.config.DifficultyPresetManager;
import com.frozendawn.data.ApocalypseState;
import com.frozendawn.block.MonitoringStationTerminalBlockEntity;
import com.frozendawn.block.TowerAntennaConsoleBlockEntity;
import com.frozendawn.event.IceClawsHandler;
import com.frozendawn.event.WorldTickHandler;
import com.frozendawn.homo.HearthTransmissionManager;
import com.frozendawn.homo.CognitiveLoadManager;
import com.frozendawn.homo.HeartEchoManager;
import com.frozendawn.homo.HeartMemoryNodeManager;
import com.frozendawn.homo.HeartMaeveErasureManager;
import com.frozendawn.homo.MasterArchitectFourthWallManager;
import com.frozendawn.lore.ThaevenLoreManager;
import com.frozendawn.lore.ThaevenRecordId;
import com.frozendawn.shepherd.ShepherdBoot;
import com.frozendawn.shepherd.ShepherdTalk;
import com.frozendawn.entity.UndoneEntity;
import com.frozendawn.world.RocketLaunchManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Locale;

/**
 * Registers custom network payloads on the MOD bus.
 * Client-side handlers are isolated in {@link ClientHandlers} so the server
 * never tries to load client-only classes (Minecraft, Screen, etc.).
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetworking {

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(FrozenDawn.MOD_ID);
        registrar.playToClient(ShepherdNodePayload.TYPE, ShepherdNodePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleShepherdNode(payload)));
        registrar.playToClient(ShepherdPromptPayload.TYPE, ShepherdPromptPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handleShepherdPrompt));
        registrar.playToClient(ShepherdLinePayload.TYPE, ShepherdLinePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleShepherdLine(payload)));
        registrar.playToClient(ShepherdStripPayload.TYPE, ShepherdStripPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleShepherdStrip(payload)));
        registrar.playToClient(ShepherdCrashPayload.TYPE, ShepherdCrashPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handleShepherdCrash));
        registrar.playToClient(ShepherdHubPayload.TYPE, ShepherdHubPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleShepherdHub(payload)));
        registrar.playToClient(ShepherdLogPayload.TYPE, ShepherdLogPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleShepherdLog(payload)));
        registrar.playToServer(ShepherdReplyPayload.TYPE, ShepherdReplyPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) ShepherdTalk.reply(sp, payload.conversation(), payload.slot());
                }));
        registrar.playToServer(ShepherdTypedPayload.TYPE, ShepherdTypedPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) ShepherdTalk.typed(sp, payload.conversation(), payload.text());
                }));
        registrar.playToServer(ShepherdActionPayload.TYPE, ShepherdActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) ShepherdTalk.action(sp, payload.conversation(), payload.action());
                }));
        registrar.playToClient(ShepherdBootOfferPayload.TYPE, ShepherdBootOfferPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handleShepherdBootOffer));
        registrar.playToServer(ShepherdBootAnswerPayload.TYPE, ShepherdBootAnswerPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) ShepherdBoot.answer(sp, payload.boot());
                }));
        registrar.playBidirectional(ShepherdClosePayload.TYPE, ShepherdClosePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) ShepherdTalk.close(sp);
                    else ClientHandlers.handleShepherdClose();
                }));

        registrar.playToClient(CycloneSyncPayload.TYPE, CycloneSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleCyclone(payload)));

        registrar.playToClient(AuroraStatePayload.TYPE, AuroraStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleAurora(payload)));

        registrar.playToServer(IcarusSettingsPayload.TYPE, IcarusSettingsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) IcarusSettingsPayload.handle(player, payload);
                }));
        registrar.playToServer(HeadlampTogglePayload.TYPE, HeadlampTogglePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) HeadlampTogglePayload.handle(player);
                }));

        registrar.playToClient(PowerBinderPayload.TYPE, PowerBinderPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handlePowerBinder(payload)));
        registrar.playToClient(PowerBinderNoticePayload.TYPE, PowerBinderNoticePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handlePowerBinderNotice(payload)));

        registrar.playToClient(ReactorFlashPayload.TYPE, ReactorFlashPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleReactorFlash(payload)));
        registrar.playToClient(IcarusBlastPayload.TYPE, IcarusBlastPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleIcarusBlast(payload)));
        registrar.playToClient(IcarusCraterSitesPayload.TYPE, IcarusCraterSitesPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleIcarusCraterSites(payload)));
        registrar.playToClient(RadiationPayload.TYPE, RadiationPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleRadiation(payload)));

        registrar.playToClient(PlumbLineReturnsPayload.TYPE, PlumbLineReturnsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.PlumbLineOverlay.receive(payload)));
        registrar.playToClient(PayoffStatePayload.TYPE, PayoffStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handlePayoffState(payload)));
        registrar.playToClient(RespawnCuePayload.TYPE, RespawnCuePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleRespawnCue(payload)));
        registrar.playToClient(PayoffDeathLinePayload.TYPE, PayoffDeathLinePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handlePayoffDeathLine));
        registrar.playToClient(TerminusDischargePayload.TYPE, TerminusDischargePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.TerminusClient.receive(payload)));
        registrar.playToClient(VaultPurgePayload.TYPE, VaultPurgePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(com.frozendawn.client.VaultPurgeFlash::receive));
        registrar.playToClient(LashBeamPayload.TYPE, LashBeamPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.LashBeamClient.receive(payload)));
        registrar.playToClient(ArcFenceZapPayload.TYPE, ArcFenceZapPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.ArcFenceZapClient.receive(payload)));
        registrar.playToClient(TrackerPingPayload.TYPE, TrackerPingPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.ProximityTrackerScreen.receive(payload)));
        registrar.playToClient(SweepTurretViewPayload.TYPE, SweepTurretViewPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.SweepTurretScreen.receive(payload)));
        registrar.playToClient(SweepAimPayload.TYPE, SweepAimPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.SweepBoltClient.aim(payload)));
        registrar.playToClient(SweepHoverPayload.TYPE, SweepHoverPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.SweepBoltClient.hover(payload)));
        registrar.playToClient(SweepBoltPayload.TYPE, SweepBoltPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.frozendawn.client.SweepBoltClient.bolt(payload)));

        registrar.playToClient(SfrBlueprintPayload.TYPE, SfrBlueprintPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleSfrBlueprint(payload)));
        registrar.playToClient(IcarusBlueprintPayload.TYPE, IcarusBlueprintPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleIcarusBlueprint(payload)));

        registrar.playToClient(PowerLinksPayload.TYPE, PowerLinksPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handlePowerLinks(payload)));

        registrar.playToClient(RoomOxygenWarningPayload.TYPE, RoomOxygenWarningPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleRoomOxygenWarning(payload)));

        registrar.playToClient(RoomPressureStatePayload.TYPE, RoomPressureStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleRoomPressureState(payload)));

        registrar.playToClient(AirlockStatusPayload.TYPE, AirlockStatusPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleAirlockStatus(payload)));

        registrar.playToClient(SuffocationStatePayload.TYPE, SuffocationStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleSuffocationState(payload)));

        registrar.playToClient(RoomRecoveryPayload.TYPE, RoomRecoveryPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleRoomRecovery(payload)));

        registrar.playToClient(AtmosphericBreachPayload.TYPE, AtmosphericBreachPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleAtmosphericBreach(payload)));

        registrar.playToClient(EmergencyEvaPayload.TYPE, EmergencyEvaPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleEmergencyEva(payload)));

        registrar.playToClient(ContinuityRecoveryPayload.TYPE, ContinuityRecoveryPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleContinuityRecovery(payload)));

        registrar.playToServer(ContinuityTargetPayload.TYPE, ContinuityTargetPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        com.frozendawn.event.ContinuityRecoveryHandler.selectTarget(player, payload.issue(), payload.shelter());
                    }
                }));

        registrar.playToClient(ArchitectDebugPayload.TYPE, ArchitectDebugPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleArchitectDebug(payload)));

        // Client-bound packets — handlers delegate to ClientHandlers (only loaded on client)
        registrar.playToClient(
                ApocalypseDataPayload.TYPE,
                ApocalypseDataPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleApocalypseData(payload))
        );
        registrar.playToClient(
                TemperaturePayload.TYPE,
                TemperaturePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleTemperature(payload))
        );
        registrar.playToClient(
                BreathableStatePayload.TYPE,
                BreathableStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleBreathableState(payload))
        );
        registrar.playToClient(
                SuitIntegrityPayload.TYPE,
                SuitIntegrityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleSuitIntegrity(payload))
        );
        registrar.playToClient(
                SanityStagePayload.TYPE,
                SanityStagePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleSanityStage(payload))
        );
        registrar.playToClient(
                OpenDifficultySelectionPayload.TYPE,
                OpenDifficultySelectionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handleOpenDifficultySelection)
        );
        registrar.playToClient(
                OpenOrsaAwakeningPayload.TYPE,
                OpenOrsaAwakeningPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handleOpenOrsaAwakening)
        );
        registrar.playToClient(
                OpenTowerTerminalPayload.TYPE,
                OpenTowerTerminalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleOpenTowerTerminal(payload))
        );
        registrar.playToClient(
                OpenMonitoringTerminalPayload.TYPE,
                OpenMonitoringTerminalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleOpenMonitoringTerminal(payload))
        );
        registrar.playToClient(
                OpenMeteorologistJournalPayload.TYPE,
                OpenMeteorologistJournalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleOpenMeteorologistJournal(payload))
        );
        registrar.playToClient(
                ThermalVentEruptionPayload.TYPE,
                ThermalVentEruptionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleThermalVentEruption(payload))
        );
        registrar.playToClient(
                GeothermalCuePayload.TYPE,
                GeothermalCuePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleGeothermalCue(payload))
        );
        registrar.playToClient(
                LaunchSequencePayload.TYPE,
                LaunchSequencePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleLaunchSequence(payload))
        );
        registrar.playToClient(
                EndingSequencePayload.TYPE,
                EndingSequencePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientHandlers.handleEndingSequence(payload))
        );
        registrar.playToClient(
                OpenThaevenTransmissionPayload.TYPE,
                OpenThaevenTransmissionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleOpenThaevenTransmission(payload))
        );
        registrar.playToClient(
                CancelThaevenTransmissionPayload.TYPE,
                CancelThaevenTransmissionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleCancelThaevenTransmission(payload))
        );
        registrar.playToClient(
                HearthSurveyAudioPayload.TYPE,
                HearthSurveyAudioPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleHearthSurveyAudio(payload))
        );
        registrar.playToClient(
                MasterArchitectWeatherPayload.TYPE,
                MasterArchitectWeatherPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectWeather(payload))
        );
        registrar.playToClient(
                MasterArchitectAuraEventPayload.TYPE,
                MasterArchitectAuraEventPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectAuraEvent(payload))
        );
        registrar.playToClient(
                MasterArchitectFightMusicPayload.TYPE,
                MasterArchitectFightMusicPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectFightMusic(payload))
        );
        registrar.playToClient(
                HeartMusicStatePayload.TYPE,
                HeartMusicStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleHeartMusicState(payload))
        );
        registrar.playToClient(
                MasterArchitectTetherHitPayload.TYPE,
                MasterArchitectTetherHitPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectTetherHit(payload))
        );
        registrar.playToClient(
                MasterArchitectSeverTelegraphPayload.TYPE,
                MasterArchitectSeverTelegraphPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectSeverTelegraph(payload))
        );
        registrar.playToClient(
                MasterArchitectThermalSeverWarningPayload.TYPE,
                MasterArchitectThermalSeverWarningPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectThermalSeverWarning(payload))
        );
        registrar.playToClient(
                ContinuityFracturePayload.TYPE,
                ContinuityFracturePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleContinuityFracture(payload))
        );
        registrar.playToClient(
                HearthBoundaryEffectPayload.TYPE,
                HearthBoundaryEffectPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleHearthBoundaryEffect(payload))
        );
        registrar.playToClient(
                MasterArchitectFourthWallStatePayload.TYPE,
                MasterArchitectFourthWallStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectFourthWallState(payload))
        );
        registrar.playToClient(
                ThaevenLoopPayload.TYPE,
                ThaevenLoopPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleThaevenLoop(payload))
        );
        registrar.playToClient(
                MasterArchitectFloodStatePayload.TYPE,
                MasterArchitectFloodStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectFloodState(payload))
        );
        registrar.playToClient(
                MasterArchitectFloodMotePayload.TYPE,
                MasterArchitectFloodMotePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectFloodMote(payload))
        );
        registrar.playToClient(
                MasterArchitectFloodProgressPayload.TYPE,
                MasterArchitectFloodProgressPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleMasterArchitectFloodProgress(payload))
        );
        registrar.playToClient(
                CognitiveLoadPayload.TYPE,
                CognitiveLoadPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleCognitiveLoad(payload))
        );
        registrar.playToClient(
                PostMaeveWorldStatePayload.TYPE,
                PostMaeveWorldStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handlePostMaeveWorldState(payload))
        );
        registrar.playToClient(
                ThaevenLoreSyncPayload.TYPE,
                ThaevenLoreSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleThaevenLoreSync(payload))
        );
        registrar.playToClient(
                OpenThaevenArchivePayload.TYPE,
                OpenThaevenArchivePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleOpenThaevenArchive(payload))
        );
        registrar.playToClient(
                OpenEvacuationNoticePayload.TYPE,
                OpenEvacuationNoticePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(ClientHandlers::handleOpenEvacuationNotice)
        );
        registrar.playToClient(
                OpenScribeRecordPayload.TYPE,
                OpenScribeRecordPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleOpenScribeRecord(payload))
        );
        registrar.playToClient(
                StillpointFieldPayload.TYPE,
                StillpointFieldPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleStillpointField(payload))
        );
        registrar.playToClient(
                BloomStatePayload.TYPE,
                BloomStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleBloomState(payload))
        );
        registrar.playToClient(
                HearthrotPayload.TYPE,
                HearthrotPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleHearthrot(payload))
        );
        registrar.playToClient(
                HearthrotSalvationPayload.TYPE,
                HearthrotSalvationPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        ClientHandlers::handleHearthrotSalvation)
        );
        registrar.playToClient(
                HeartEchoStatePayload.TYPE,
                HeartEchoStatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleHeartEchoState(payload))
        );
        registrar.playToClient(
                HeartMemoryNodeEventPayload.TYPE,
                HeartMemoryNodeEventPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientHandlers.handleHeartMemoryNodeEvent(payload))
        );

        // Server-bound packets
        registrar.playToServer(
                CognitiveResistancePayload.TYPE,
                CognitiveResistancePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        CognitiveLoadManager.handleResistance(sp, payload.resistance());
                    }
                })
        );
        registrar.playToServer(
                UndoneStrugglePayload.TYPE,
                UndoneStrugglePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer player)
                            || !Float.isFinite(payload.input())) {
                        return;
                    }
                    player.serverLevel().getEntitiesOfClass(
                            UndoneEntity.class,
                            player.getBoundingBox().inflate(16.0D),
                            undone -> undone.getGraspTargetId() == player.getId())
                            .stream().findFirst()
                            .ifPresent(undone -> undone.applyStruggle(
                                    player, payload.input()));
                })
        );
        registrar.playToServer(
                HeartEchoActionPayload.TYPE,
                HeartEchoActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        HeartEchoManager.handleAction(sp, payload);
                    }
                })
        );
        registrar.playToServer(
                HeartMemoryNodeStrikePayload.TYPE,
                HeartMemoryNodeStrikePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        HeartMemoryNodeManager.handleStrike(
                                sp, payload.nodeIndex(), payload.renderedLoad());
                    }
                })
        );
        registrar.playToServer(
                HeartMaeveErasePayload.TYPE,
                HeartMaeveErasePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        HeartMaeveErasureManager.handlePulse(sp);
                    }
                })
        );
        registrar.playToServer(
                WatcherSeenPayload.TYPE,
                WatcherSeenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        WorldTickHandler.grantAdvancement(sp, "watcher_seen");
                    }
                })
        );
        registrar.playToServer(
                MasterArchitectFourthWallRequestPayload.TYPE,
                MasterArchitectFourthWallRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        MasterArchitectFourthWallManager.handleRequest(sp, payload);
                    }
                })
        );
        registrar.playToServer(
                IceClawsInputPayload.TYPE,
                IceClawsInputPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        BlockPos anchorPos = payload.hasAnchor() ? payload.anchorPos() : null;
                        var wallSide = payload.hasAnchor() ? IceClawsHandler.decodeWallSide(payload.wallSide2d()) : null;
                        IceClawsHandler.setClimbInput(sp, payload.jumpHeld(), anchorPos, wallSide);
                    }
                })
        );
        registrar.playToServer(
                SubmitTowerTerminalPayload.TYPE,
                SubmitTowerTerminalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer sp)) {
                        return;
                    }
                    if (sp.level().getBlockEntity(payload.pos()) instanceof TowerAntennaConsoleBlockEntity console) {
                        console.submitAction(sp, payload.nonce(), payload.actionType(), payload.actionIndex(), payload.typedGuess());
                    }
                })
        );
        registrar.playToServer(
                SubmitMonitoringTerminalPayload.TYPE,
                SubmitMonitoringTerminalPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer sp)) {
                        return;
                    }
                    if (sp.level().getBlockEntity(payload.pos()) instanceof MonitoringStationTerminalBlockEntity terminal) {
                        terminal.submitAction(sp, payload.nonce(), payload.actionType(), payload.actionIndex(), payload.typedGuess());
                    }
                })
        );
        registrar.playToServer(
                SelectDifficultyPresetPayload.TYPE,
                SelectDifficultyPresetPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer sp) || sp.getServer() == null) {
                        return;
                    }

                    ApocalypseState state = ApocalypseState.get(sp.getServer());
                    if (state.isDifficultyLocked()) {
                        sp.sendSystemMessage(Component.translatable("message.frozendawn.difficulty.locked")
                                .withStyle(ChatFormatting.GRAY));
                        return;
                    }

                    ConfigPresets preset;
                    try {
                        preset = ConfigPresets.valueOf(payload.presetName().toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException ignored) {
                        return;
                    }

                    boolean applied = DifficultyPresetManager.applyPreset(sp.getServer(), preset, true, false);
                    if (!applied) {
                        return;
                    }

                    WorldTickHandler.trySendOrsaAwakening(sp);

                    if (preset == ConfigPresets.BRUTAL) {
                        Component message = Component.translatable("message.frozendawn.difficulty.brutal_good_luck")
                                .withStyle(ChatFormatting.DARK_RED);
                        for (ServerPlayer online : sp.getServer().getPlayerList().getPlayers()) {
                            online.sendSystemMessage(message);
                        }
                    }
                })
        );
        registrar.playToServer(
                RocketLaunchInputPayload.TYPE,
                RocketLaunchInputPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        RocketLaunchManager.handleLaunchJump(sp);
                    }
                })
        );
        registrar.playToServer(
                ThaevenTransmissionResultPayload.TYPE,
                ThaevenTransmissionResultPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        HearthTransmissionManager.handleResult(
                                sp, payload.sessionId(), payload.completed());
                    }
                })
        );
        registrar.playToServer(
                ThaevenLoreViewedPayload.TYPE,
                ThaevenLoreViewedPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (!(context.player() instanceof ServerPlayer sp)
                            || payload.record() < 0
                            || payload.record() >= ThaevenRecordId.values().length) {
                        return;
                    }
                    ThaevenLoreManager.markViewed(sp,
                            ThaevenRecordId.values()[payload.record()],
                            payload.revision());
                })
        );
    }
}
