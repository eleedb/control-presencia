package software.ulpgc.employee.client.ports;

import java.util.List;

/** Management of schedules, groups, assignments or incidents (used by the administrator). */
public interface Management<T> {
    List<T> list();

    T create(T item);

    T update(T item);

    void delete(T item);
}
