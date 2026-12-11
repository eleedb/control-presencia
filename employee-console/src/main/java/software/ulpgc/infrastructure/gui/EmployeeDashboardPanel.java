package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.model.EmployeeDashboard;
import software.ulpgc.employee.client.gui.ScorePanel;
import software.ulpgc.employee.client.gui.ScoringRulesPanel;

import javax.swing.*;

/** Tabs of the employee console: their score, the ranking and how points are earned. */
class EmployeeDashboardPanel extends JTabbedPane {
    private final ScorePanel scorePanel = new ScorePanel();
    private final MyRankingPanel rankingPanel = new MyRankingPanel();
    private final ScoringRulesPanel rulesPanel = new ScoringRulesPanel();

    EmployeeDashboardPanel() {
        addTab("Mi puntuación", scorePanel);
        addTab("Ranking", rankingPanel);
        addTab("Cómo se puntúa", rulesPanel);
    }

    void show(EmployeeDashboard data, String myId) {
        scorePanel.show(data.score(), data.history());
        rankingPanel.show(data.ranking(), myId);
        rulesPanel.show(data.rules());
    }
}
