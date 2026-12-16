package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.entity.ShadowFigureEntity;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModEntities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Only the Heart's last Echo wears her outline; a watcher never does (CH-14, CH-32). */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FounderEchoGameTest {
    @GameTest(template = GameTestTemplates.EMPTY)
    public static void aWatcherIsNeverTheFounder(GameTestHelper h) {
        ShadowFigureEntity first = ModEntities.SHADOW_FIGURE.get().create(h.getLevel());
        first.setFounder(true);
        h.assertTrue(first.isFounder() && first.isEcho() && !first.isWatcher(),
                "her figure is an Echo and no watcher");
        first.setWatcher(true);
        h.assertFalse(first.isFounder(), "a watcher drops her outline");

        ShadowFigureEntity second = ModEntities.SHADOW_FIGURE.get().create(h.getLevel());
        second.setWatcher(true);
        second.setFounder(true);
        h.assertFalse(second.isWatcher(), "her figure drops the watcher");
        h.assertTrue(second.isFounder(), "the later call wins");

        ShadowFigureEntity plain = ModEntities.SHADOW_FIGURE.get().create(h.getLevel());
        plain.setEcho(true);
        h.assertFalse(plain.isFounder(), "a plain Echo is not hers");

        ShadowFigureEntity unmade = ModEntities.SHADOW_FIGURE.get().create(h.getLevel());
        unmade.setFounder(true);
        unmade.setEcho(false);
        h.assertFalse(unmade.isFounder(), "a figure that is no Echo is never hers");
        h.succeed();
    }
}
