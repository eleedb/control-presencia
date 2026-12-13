package software.ulpgc.infrastructure.gui.schedule;

import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.employee.client.model.Employee;

import javax.swing.*;
import java.util.List;

/** An element of a combo box: what is chosen and the text that the administrator sees. */
record Option<T>(T value, String text) {
    @Override
    public String toString() {
        return text;
    }

    static Option<String> of(Employee employee) {
        return new Option<>(employee.id(), employee.fullName() + " (" + employee.id() + ")");
    }

    static <T> String textOf(T value, List<Option<T>> options) {
        return options.stream().filter(o -> o.value().equals(value)).map(Option::text).findFirst().orElse(value.toString());
    }

    /** @param selected the value chosen at first, or null for the first one */
    static <T> JComboBox<Option<T>> combo(List<Option<T>> options, T selected) {
        JComboBox<Option<T>> combo = new JComboBox<>();
        options.forEach(combo::addItem);
        options.stream().filter(o -> o.value().equals(selected)).findFirst().ifPresent(combo::setSelectedItem);
        return combo;
    }

    static <T> T selected(JComboBox<Option<T>> combo) {
        if (combo.getSelectedIndex() < 0) throw new InvalidDataException("Primero hay que crear un horario, un grupo o un empleado que elegir");
        return combo.getItemAt(combo.getSelectedIndex()).value();
    }
}
