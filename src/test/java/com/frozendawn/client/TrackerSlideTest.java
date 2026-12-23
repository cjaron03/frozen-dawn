package com.frozendawn.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.frozendawn.client.TrackerSlide.Face;
import org.junit.jupiter.api.Test;

class TrackerSlideTest {
    @Test void pulledOutSwitchedOffItStaysShut() {
        var slide = new TrackerSlide(100, false, false);
        assertEquals(0, slide.open(100), 1e-9);
        assertEquals(0, slide.open(200), 1e-9);
        assertEquals(Face.DARK, slide.face(200));
    }

    @Test void pulledOutSwitchedOnItOpensOnceItIsUp() {
        var slide = new TrackerSlide(100, true, true);
        assertEquals(0, slide.open(100 + TrackerSlide.RAISE_TICKS), 1e-9);
        assertTrue(slide.open(100 + TrackerSlide.RAISE_TICKS + TrackerSlide.OPEN_TICKS / 2) > .2);
        assertEquals(1, slide.open(100 + TrackerSlide.RAISE_TICKS + TrackerSlide.OPEN_TICKS), 1e-9);
    }

    /** Owner, 2026-12-22: "animation is way to fast lol. when it flips out so you barely see it". */
    @Test void theSlideIsSlowEnoughToWatch() {
        var slide = new TrackerSlide(0, false, false);
        slide.update(50, true, true);
        assertTrue(slide.open(55) < .5, "Not half out after a quarter of a second");
        assertTrue(slide.open(60) > .5 && slide.open(60) < .95, "Still moving after half a second");
        slide.update(200, false, false);
        assertTrue(slide.open(204) > .3, "Still going in after a fifth of a second");
        assertEquals(0, new TrackerSlide(0, true, true).open(7), 1e-9, "Shut until the hand has raised it");
    }

    @Test void switchingOnOpensBootsAndThenScans() {
        var slide = new TrackerSlide(0, false, false);
        slide.update(50, true, true);
        assertEquals(Face.DARK, slide.face(51), "The glass is dark while it comes out");
        assertEquals(Face.BOOT, slide.face(50 + TrackerSlide.BOOT_DELAY));
        assertEquals(Face.BOOT, slide.face(50 + TrackerSlide.BOOT_DELAY + TrackerSlide.BOOT_TICKS - .1));
        assertEquals(Face.LIVE, slide.face(50 + TrackerSlide.BOOT_DELAY + TrackerSlide.BOOT_TICKS));
    }

    @Test void switchingOffSnapsShut() {
        var slide = opened(true);
        slide.update(100, false, false);
        assertEquals(1, slide.open(100), 1e-9);
        assertEquals(0, slide.open(100 + TrackerSlide.SHUT_TICKS), 1e-9);
        assertEquals(Face.DARK, slide.face(100));
    }

    @Test void aSwitchPartwayCarriesOnFromWhereItIs() {
        var slide = new TrackerSlide(0, false, false);
        slide.update(50, true, true);
        double at = slide.open(52);
        slide.update(52, false, false);
        assertEquals(at, slide.open(52), 1e-9);
        slide.update(53, true, true);
        assertTrue(slide.open(53) < at);
        assertTrue(slide.open(53) > 0);
    }

    @Test void withNoChargeItOpensAndSaysSoThenBootsWhenACellArrives() {
        var slide = opened(false);
        assertEquals(1, slide.open(90), 1e-9);
        assertEquals(Face.NO_POWER, slide.face(90));
        slide.update(100, true, true);
        assertEquals(Face.BOOT, slide.face(100));
        assertEquals(0, slide.bootTick(100), 1e-9);
        slide.update(200, true, false);
        assertEquals(Face.NO_POWER, slide.face(200));
    }

    private static TrackerSlide opened(boolean powered) {
        var slide = new TrackerSlide(0, false, false);
        slide.update(10, true, powered);
        return slide;
    }
}
