package software.ulpgc.employee.client.gui;

import org.jetbrains.annotations.NotNull;
import software.ulpgc.employee.client.model.ScoringRules;
import software.ulpgc.employee.client.model.ScoringRules.Policy;

import javax.swing.*;
import java.awt.*;
import java.util.stream.Collectors;

import static software.ulpgc.employee.client.gui.Formats.signed;

/**
 * Explains how points are scored. The text is built from the rules published by the employee-service,
 * so if the rules change this screen updates itself.
 */
public class ScoringRulesPanel extends JPanel {
    private final JLabel content = new JLabel("Cargando reglas...");

    public ScoringRulesPanel() {
        super(new BorderLayout());
        content.setVerticalAlignment(SwingConstants.TOP);
        add(new JScrollPane(content), BorderLayout.CENTER);
    }

    public void show(ScoringRules rules) {
        content.setText(html(rules));
    }

    static String html(ScoringRules rules) {
        Policy p = rules.policy();
        String levels = rules.levels().stream()
                .map(l -> l.label() + " (" + l.minPoints() + ")")
                .collect(Collectors.joining(" &rarr; "));
        return formatedHtmlBody(p, levels);
    }

    @NotNull
    private static String formatedHtmlBody(Policy p, String levels) {
        return htmlBody().formatted(p.tolerance().toMinutes(), signed(p.onTimeEntry()),
                signed(-p.pointsPerHour()), signed(p.fullDayExit()),
                signed(-p.pointsPerHour()), signed(-p.pointsPerHour()), signed(p.pointsPerHour()),
                signed(p.extraordinaryPointsPerHour()), signed(p.missingExit()),
                signed(p.absence()), p.streakLength(), signed(p.streakBonus()), levels);
    }

    private static String htmlBody() {
        return """
                <html><body style='padding:12px; font-size:12px'>
                <h2>Sistema de puntos</h2>
                <p>Cada día laborable se puntúa según tu horario y tus fichajes. El tiempo cuenta por minutos:
                una hora de retraso resta lo mismo que suma una hora fuera de tu horario.</p>
                <table border='0' cellpadding='4'>
                  <tr><td>Entrada puntual (hasta %d min tarde)</td><td><b>%s</b></td></tr>
                  <tr><td>Retraso</td><td><b>%s por hora</b></td></tr>
                  <tr><td>Salida a tu hora o más tarde</td><td><b>%s</b></td></tr>
                  <tr><td>Salida anticipada</td><td><b>%s por hora</b></td></tr>
                  <tr><td>Horario partido: salir antes al descanso o volver tarde</td><td><b>%s por hora</b></td></tr>
                  <tr><td>Horas extra (entrar antes o salir después de tu horario)</td><td><b>%s por hora</b></td></tr>
                  <tr><td>Jornada extraordinaria (trabajar en día no laborable)</td><td><b>%s por hora</b></td></tr>
                  <tr><td>No fichar la salida</td><td><b>%s</b></td></tr>
                  <tr><td>Falta (no fichar la entrada en día laborable)</td><td><b>%s</b></td></tr>
                  <tr><td>Cada %d días puntuales seguidos</td><td><b>%s</b></td></tr>
                </table>
                <p>Las vacaciones, bajas y permisos justificados no cuentan como falta ni rompen la racha.
                La puntuación nunca baja de 0.</p>
                <h2>Niveles</h2>
                <p>%s</p>
                </body></html>
                """;
    }
}
