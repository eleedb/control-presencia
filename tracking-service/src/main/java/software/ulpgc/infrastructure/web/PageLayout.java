package software.ulpgc.infrastructure.web;

/** Common template of every form page: colored header, styles and HTML escaping. */
final class PageLayout {
    /** Header color depending on the kind of page. */
    enum Theme {
        NEUTRAL("neutral"), IN("in"), OUT("out"), ERROR("error");

        final String cssClass;

        Theme(String cssClass) {
            this.cssClass = cssClass;
        }
    }

    private static final String STYLE = """
            :root { --accent: #475569; }
            body.in { --accent: #16a34a; } body.out { --accent: #dc2626; } body.error { --accent: #b45309; }
            * { box-sizing: border-box; }
            body { margin: 0; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
                   background: #f1f5f9; color: #0f172a; }
            header { background: var(--accent); color: white; padding: 20px 16px; }
            header h1 { margin: 0; font-size: 1.4rem; }
            main { max-width: 420px; margin: 0 auto; padding: 20px 16px; }
            label { display: block; margin: 16px 0 6px; font-weight: 600; }
            input { width: 100%; padding: 12px; font-size: 1.1rem; border: 1px solid #cbd5e1; border-radius: 8px; }
            button { width: 100%; margin-top: 24px; padding: 14px; font-size: 1.1rem; font-weight: 600;
                     color: white; background: var(--accent); border: 0; border-radius: 8px; }
            .alert { background: #fee2e2; color: #991b1b; padding: 10px 12px; border-radius: 8px; }
            .muted { color: #64748b; font-size: .9rem; }
            .big { font-size: 1.3rem; font-weight: 600; }
            """;

    private PageLayout() {
    }

    /** Full page. {@code body} is already HTML: any variable text in it must already be escaped. */
    static String page(String title, Theme theme, String body) {
        return """
                <!doctype html>
                <html lang="es"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s</title>
                <style>%s</style></head>
                <body class="%s"><header><h1>%s</h1></header><main>%s</main></body></html>
                """.formatted(escape(title), STYLE, theme.cssClass, escape(title), body);
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
