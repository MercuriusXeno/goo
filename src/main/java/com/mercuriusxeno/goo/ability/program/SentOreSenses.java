package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.network.OreSensePayload;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The last ore sense the server sent each caster, so a gametest reads what
 * a held Glimmer or Magnet sent to a mock player whose client holds no channel.
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 */
public final class SentOreSenses {

    /** The server's senses, every caster's. */
    public static final SentOreSenses SERVER = new SentOreSenses();

    private final Map<UUID, OreSensePayload> lastSent = new ConcurrentHashMap<>();

    private SentOreSenses() {
    }

    /**
     * Keeps the sense just sent to a caster.
     *
     * @param caster  the caster
     * @param payload the sense sent
     */
    void sent(UUID caster, OreSensePayload payload) {
        lastSent.put(caster, payload);
    }

    /**
     * @param caster the caster
     * @return the sense last sent to the caster, empty where none was
     */
    public Optional<OreSensePayload> lastSentTo(UUID caster) {
        return Optional.ofNullable(lastSent.get(caster));
    }
}
