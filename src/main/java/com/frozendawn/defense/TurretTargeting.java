package com.frozendawn.defense;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** How a Sweep Turret chooses. The mode's pick gets every other bolt; the rest go round the other targets in turn. */
public enum TurretTargeting {
    CLOSEST(Comparator.comparingDouble(Candidate::distance)),
    FIRST_SEEN(Comparator.comparingLong(Candidate::firstSeen)),
    BIGGEST(Comparator.comparingDouble(Candidate::maxHealth).reversed()),
    STUNNED_FIRST(Comparator.comparing(Candidate::stunned).reversed());

    /** One body it may fire on. {@code firstSeen} is the game time it entered this turret's sight. */
    public record Candidate(int id, double distance, long firstSeen, float maxHealth, boolean stunned) {}

    private final Comparator<Candidate> order;

    TurretTargeting(Comparator<Candidate> order) {
        this.order = order.thenComparingDouble(Candidate::distance).thenComparingInt(Candidate::id);
    }

    public Optional<Candidate> pick(List<Candidate> candidates) { return candidates.stream().min(order); }

    /** Who the bolt numbered {@code shot} goes to, counting from 0. */
    public Optional<Candidate> shot(List<Candidate> candidates, int shot) {
        var pick = pick(candidates);
        if (candidates.size() < 2 || shot % 2 == 0) return pick;
        var others = candidates.stream().filter(c -> c != pick.get()).sorted(Comparator.comparingInt(Candidate::id)).toList();
        return Optional.of(others.get(shot / 2 % others.size()));
    }
}
