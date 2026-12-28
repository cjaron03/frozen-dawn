package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.*;

import com.frozendawn.item.TurretModuleItem;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class SweepTurretLangTest {
    private static final String SCREEN = "screen.frozendawn.sweep_turret.";

    /** The screen builds these keys from the enum, so a missing one shows as a raw key across the button. */
    @Test void everyAimModeHasAName() throws IOException {
        var lang = lang();
        for (var mode : TurretTargeting.values()) named(lang, SCREEN + "mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    /** The modules line and page build their keys from the kind and the tier. */
    @Test void everyModuleTierIsNamedAndExplained() throws IOException {
        var lang = lang();
        named(lang, SCREEN + "modules");
        named(lang, SCREEN + "modules.none");
        named(lang, SCREEN + "modules.all");
        named(lang, SCREEN + "modules.count");
        for (var kind : TurretModuleItem.Kind.values()) for (int tier = 0; tier <= TurretModules.MAX_TIER; tier++) {
            String key = SCREEN + "module." + kind.name().toLowerCase(Locale.ROOT) + "." + tier;
            named(lang, key);
            if (tier > 0) named(lang, key + ".does");
        }
    }

    @Test void theSoulIsNamedAndExplained() throws IOException {
        var lang = lang();
        for (String key : new String[] {"soul", "soul.does", "soul.asleep"}) named(lang, SCREEN + "module." + key);
    }

    private static void named(JsonObject lang, String key) {
        assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), key);
    }

    private static JsonObject lang() throws IOException {
        try (var in = SweepTurretLangTest.class.getResourceAsStream("/assets/frozendawn/lang/en_us.json")) {
            assertNotNull(in, "en_us.json on the classpath");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
