package net.guzhenren.shengxian.core;

import java.io.IOException;
import java.util.Optional;

public interface SessionRepository {
    Optional<AscensionRecord> find(ApertureKey key) throws IOException;

    /**
     * expectedStateRevision=-1 creates an absent record; updates compare the saved
     * stateRevision, not the phase count.
     */
    void save(AscensionRecord record, long expectedStateRevision) throws IOException;

    /**
     * Deletes one persisted record.
     *
     * <p>Only the lifespan reset rule needs this: an attempt whose owner aged out is void, and a
     * surviving record would reject every later prepare. Returns whether a file was removed.</p>
     */
    boolean remove(ApertureKey key) throws IOException;
}
