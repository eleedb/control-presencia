package software.ulpgc.architecture.ports;

import software.ulpgc.architecture.model.Change;

import java.util.List;

/** Storage of the modifications. They are only added: never changed nor deleted. */
public interface ChangeRepository {
    void add(Change change);

    /** The latest {@code limit} changes, newest first. */
    List<Change> findLatest(int limit);
}
