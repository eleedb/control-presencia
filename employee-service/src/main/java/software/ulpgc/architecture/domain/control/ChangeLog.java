package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.model.Change;
import software.ulpgc.architecture.model.Change.Action;
import software.ulpgc.architecture.model.Change.Entity;
import software.ulpgc.architecture.ports.ChangeRepository;

import java.time.Clock;
import java.util.List;

/** Records what the administrator modifies. Each entity arrives already described as text. */
public class ChangeLog {
    private static final int MAX_CHANGES = 1000;

    private final ChangeRepository changes;
    private final Clock clock;

    public ChangeLog(ChangeRepository changes, Clock clock) {
        this.changes = changes;
        this.clock = clock;
    }

    /** Newest first. */
    public List<Change> latest() {
        return changes.findLatest(MAX_CHANGES);
    }

    public void created(Entity entity, String id, String description) {
        add(entity, id, Action.CREATED, description);
    }

    /** If nothing has changed there is nothing to record. */
    public void updated(Entity entity, String id, String before, String after) {
        if (!before.equals(after)) add(entity, id, Action.UPDATED, before + " → " + after);
    }

    public void deleted(Entity entity, String id, String description) {
        add(entity, id, Action.DELETED, description);
    }

    private void add(Entity entity, String id, Action action, String details) {
        changes.add(new Change(clock.instant(), entity, id, action, details));
    }
}
