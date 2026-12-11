package software.ulpgc.employee.client.gui;

import org.junit.jupiter.api.Test;
import software.ulpgc.employee.client.model.ScoringRules;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoringRulesPanelTest {
    @Test
    void el_texto_refleja_las_reglas_recibidas() {
        ScoringRules rules = new ScoringRules(
                new ScoringRules.Policy(Duration.ofMinutes(5), 10, 5, -3, -20, 10, 20, 5, 20),
                List.of(new ScoringRules.Level("Bronce", 0), new ScoringRules.Level("Plata", 100)));
        String html = ScoringRulesPanel.html(rules);
        assertTrue(html.contains("hasta 5 min tarde"));
        assertTrue(html.contains("<b>-10 por hora</b>"));
        assertTrue(html.contains("<b>+20 por hora</b>"));
        assertTrue(html.contains("Bronce (0) &rarr; Plata (100)"));
    }
}
