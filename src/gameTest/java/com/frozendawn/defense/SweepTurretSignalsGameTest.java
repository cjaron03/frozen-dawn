package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretGameTest.*;
import static com.frozendawn.defense.TrackerFixtures.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.network.SweepAimPayload;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the Sweep Turret tells the clients that draw it. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SweepTurretSignalsGameTest {
    private SweepTurretSignalsGameTest() {}

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_signals", timeoutTicks = 200)
    public static void clientsLearnHowToDrawIt(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h).placedBy(new GameProfile(UUID.randomUUID(), "Placer"));
            edit(h, tag -> {
                tag.putInt("turns", 3);
                tag.putInt("wear", 250);
                tag.putDouble("heat", 0.5);
            });
            tracked(h);
        }).thenExecuteAfter(PAID, () -> {
            var turret = turret(h);
            h.assertTrue(!turret.fixedAim(), "It follows its tracker");
            var tag = turret.getUpdateTag(h.getLevel().registryAccess());
            var copy = new SweepTurretBlockEntity(turret.getBlockPos(), turret.getBlockState());
            copy.loadWithComponents(tag, h.getLevel().registryAccess());
            h.assertTrue(copy.facingYaw() == turret.facingYaw() && copy.wear() == 250, "The arc and the burnt barrel");
            h.assertTrue(!copy.fixedAim(), "and that it holds no fixed line");
            h.assertTrue(copy.placer().isEmpty() && !tag.toString().contains("Placer"), "but not who placed it");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_signals", timeoutTicks = 300)
    public static void theLaserRestsThenTheGunFires(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, 2_000_000);
        }).thenExecuteAfter(PAID, () -> h.assertTrue(turret(h).aim().isEmpty(), "Nobody to aim at")
        ).thenWaitUntil(() -> onTick(h, 5)
        ).thenExecute(() -> still(h, EntityType.ZOMBIE, X, 4, Z + 8).setInvulnerable(true)
        ).thenExecuteAfter(3, () -> {
            var aim = turret(h).aim().orElseThrow();
            h.assertTrue(aim.has(SweepAimPayload.LASER) && !aim.has(SweepAimPayload.FIRING), "The laser is on it");
            h.assertTrue(Math.abs(aim.yaw()) < 1e-3 && Math.abs(aim.pitch()) < 1e-3, "straight ahead");
            h.assertTrue(Math.abs(aim.length() - 7.7) < 0.05, "and ends at its chest, not its spine: " + aim.length());
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring(), "It fires")
        ).thenExecuteAfter(2, () -> {
            var aim = turret(h).aim().orElseThrow();
            h.assertTrue(aim.has(SweepAimPayload.FIRING) && !aim.has(SweepAimPayload.LASER), "The laser goes out as it fires");
            h.assertTrue(aim.heat() > 0, "and the barrel warms");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_signals", timeoutTicks = 300)
    public static void theGunTurnsToItsTarget(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, 2_000_000);
            linkTracker(h);
        }).thenExecuteAfter(PAID, () -> walker(h, EntityType.ZOMBIE, X + 4, 4, Z + 8).setInvulnerable(true)
        ).thenWaitUntil(() -> h.assertTrue(turret(h).aim().isPresent(), "It sees the zombie")
        ).thenExecute(() -> {
            var turret = turret(h);
            var aim = turret.aim().orElseThrow();
            Vec3 at = turret.aimAt(turret.targets().getFirst()).orElseThrow().subtract(turret.muzzle()).normalize();
            h.assertTrue(Vec3.directionFromRotation(aim.pitch(), aim.yaw()).dot(at) > 0.999, "The gun points at it: " + aim);
            h.assertTrue(aim.yaw() < -10, "off to its side");
        }).thenSucceed());
    }
}
