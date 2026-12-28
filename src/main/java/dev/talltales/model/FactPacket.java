package dev.talltales.model;

import java.util.List;

/**
 * What the NPC knows about the player it is talking to. Slice 1 fills this
 * with a mock packet (the same facts as the TallTales quick test) so answers
 * can be compared directly; a later slice replaces the mock with real
 * bobquest game state (party members, cleared places, skills, discovery).
 */
public record FactPacket(
        String playerName,
        String companionName,
        List<String> events,
        String bestSkill,
        UndiscoveredPlace undiscovered) {

    /** A place the player has not discovered yet: name, direction, distance. */
    public record UndiscoveredPlace(String name, String direction, int distanceBlocks) {
    }

    public FactPacket {
        events = events == null ? List.of() : List.copyOf(events);
    }

    /**
     * Renders the facts as the bullet list the system prompt expects, e.g.
     * {@code - The player is Sean. He travels with Ryan.} Null/empty parts
     * are skipped, so a packet with only a player name still renders.
     */
    public String render() {
        StringBuilder sb = new StringBuilder();
        sb.append("- The player is ").append(playerName).append('.');
        if (companionName != null && !companionName.isBlank()) {
            sb.append(" He travels with ").append(companionName).append('.');
        }
        sb.append('\n');
        for (String event : events) {
            sb.append("- ").append(event).append('\n');
        }
        if (bestSkill != null && !bestSkill.isBlank()) {
            sb.append("- ").append(playerName).append("'s best skill is ").append(bestSkill).append(".\n");
        }
        if (undiscovered != null) {
            sb.append("- Nearest place ").append(playerName).append(" hasn't found: ")
                    .append(undiscovered.name()).append(", ")
                    .append(undiscovered.distanceBlocks()).append(" blocks ")
                    .append(undiscovered.direction()).append(".\n");
        }
        return sb.toString();
    }

    /** The exact facts the TallTales quick test used on 2026-12-28. */
    public static FactPacket quickTestMock() {
        return new FactPacket(
                "Sean",
                "Ryan",
                List.of("Yesterday they cleared a bandit camp. Ryan died twice."),
                "Mining",
                new UndiscoveredPlace("a ruined tower", "north", 400));
    }
}
