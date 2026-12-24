package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class SweepTurretLangTest {
    /** The screen builds these keys from the enum, so a missing one shows as a raw key across the button. */
    @Test void everyAimModeHasAName() throws IOException {
        try (var in = SweepTurretLangTest.class.getResourceAsStream("/assets/frozendawn/lang/en_us.json")) {
            assertNotNull(in, "en_us.json on the classpath");
            var lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var mode : TurretTargeting.values()) {
                var key = "screen.frozendawn.sweep_turret.mode." + mode.name().toLowerCase(Locale.ROOT);
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), key);
            }
        }
    }
}
