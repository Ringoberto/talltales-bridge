package dev.talltales.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Assembles the final system prompt: the bundled persona (a copy of the
 * TallTales repo's {@code innkeeper/system-prompt.txt}, the source of truth)
 * with its embedded fact list replaced by a {@link FactPacket}'s rendering.
 *
 * The split happens at the {@code Facts:} marker line: everything before it
 * is persona, everything after is dropped and rebuilt from the packet. That
 * is what lets the bobquest integration swap mock facts for real game state
 * without touching the persona.
 */
public final class PromptBuilder {
    public static final String PERSONA_RESOURCE = "/assets/talltales/system_prompts/innkeeper.txt";
    public static final String FACTS_MARKER = "Facts:";

    private static String personaCache;

    private PromptBuilder() {
    }

    /** The bundled persona prompt, minus its embedded facts. Loaded once. */
    public static String loadPersona() {
        if (personaCache == null) {
            try (InputStream in = PromptBuilder.class.getResourceAsStream(PERSONA_RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("bundled system prompt not found: " + PERSONA_RESOURCE);
                }
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
                int marker = text.indexOf(FACTS_MARKER);
                personaCache = marker >= 0 ? text.substring(0, marker).trim() : text;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return personaCache;
    }

    /** Persona + the packet's facts, in the shape the quick test used. */
    public static String build(FactPacket facts) {
        return loadPersona() + "\n\n" + FACTS_MARKER + "\n" + facts.render().trim() + "\n";
    }

    /** Drops the cached persona; for tests that swap the bundled resource. */
    static void resetCache() {
        personaCache = null;
    }
}
