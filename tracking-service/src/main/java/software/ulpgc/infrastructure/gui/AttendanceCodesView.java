package software.ulpgc.infrastructure.gui;

import software.ulpgc.architecture.domain.AttendanceCodeGenerator;
import software.ulpgc.architecture.model.AttendanceCode;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.TrackingEvent;

import javax.swing.*;
import java.awt.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** The ENTRY and EXIT QR codes of a building and the countdown until they change. */
class AttendanceCodesView extends JPanel {
    private static final int QR_SIZE = 300;

    private final AttendanceCodeGenerator codes;
    private final String formUrl;
    private final Clock clock;
    private final QrCodePanel inPanel = new QrCodePanel("ENTRADA", new Color(22, 163, 74), QR_SIZE);
    private final QrCodePanel outPanel = new QrCodePanel("SALIDA", new Color(220, 38, 38), QR_SIZE);
    private final JProgressBar countdown = new JProgressBar();
    private String shownKey = "";

    AttendanceCodesView(AttendanceCodeGenerator codes, String formUrl, Clock clock) {
        super(new BorderLayout(0, 10));
        this.codes = codes;
        this.formUrl = formUrl;
        this.clock = clock;
        JPanel qrs = new JPanel(new GridLayout(1, 2, 16, 0));
        qrs.add(inPanel);
        qrs.add(outPanel);
        countdown.setStringPainted(true);
        add(qrs, BorderLayout.CENTER);
        add(countdown, BorderLayout.SOUTH);
    }

    /** Updates the countdown and, if the code has changed, redraws the QR codes. */
    void refresh(Building building) {
        if (building == null) {
            clear();
            return;
        }
        Instant now = clock.instant();
        AttendanceCode in = codes.current(building.id(), TrackingEvent.Type.IN, now);
        AttendanceCode out = codes.current(building.id(), TrackingEvent.Type.OUT, now);
        refreshCountdown(Duration.between(now, in.validUntil()));
        refreshCodes(in, out);
    }

    private void refreshCountdown(Duration remaining) {
        long left = Math.max(0, remaining.toSeconds());
        countdown.setMaximum((int) codes.period().toSeconds());
        countdown.setValue((int) left);
        countdown.setString("El código cambia en " + left + " s");
    }

    /** Redraws the QR codes only if they are not the ones already shown. */
    private void refreshCodes(AttendanceCode in, AttendanceCode out) {
        String key = in.buildingId() + in.code() + out.code();
        if (key.equals(shownKey)) return;
        shownKey = key;
        inPanel.show(in.code(), urlFor(in));
        outPanel.show(out.code(), urlFor(out));
    }

    private void clear() {
        shownKey = "";
        inPanel.clear();
        outPanel.clear();
        countdown.setValue(0);
        countdown.setString("Selecciona un edificio");
    }

    private String urlFor(AttendanceCode code) {
        return formUrl + "?b=" + URLEncoder.encode(code.buildingId(), StandardCharsets.UTF_8)
                + "&t=" + code.type() + "&c=" + code.code();
    }
}
