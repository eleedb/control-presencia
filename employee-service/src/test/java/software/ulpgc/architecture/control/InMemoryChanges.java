package software.ulpgc.architecture.control;

import software.ulpgc.architecture.model.Change;
import software.ulpgc.architecture.ports.ChangeRepository;

import java.util.ArrayList;
import java.util.List;

/** In-memory change log for the tests. */
public class InMemoryChanges implements ChangeRepository {
    private final List<Change> changes = new ArrayList<>();

    @Override
    public void add(Change change) {
        changes.add(change);
    }

    @Override
    public List<Change> findLatest(int limit) {
        return changes.reversed().stream().limit(limit).toList();
    }
}
