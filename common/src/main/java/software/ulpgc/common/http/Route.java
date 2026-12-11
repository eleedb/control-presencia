package software.ulpgc.common.http;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A {@link RestServer} route: method, pattern such as {@code /buildings/{id}} and the handler that serves it. */
final class Route {
    private static final Pattern PARAMETER = Pattern.compile("\\{(\\w+)}");

    private final String method;
    private final Pattern pattern;
    private final List<String> names = new ArrayList<>();
    private final Handler handler;

    Route(String method, String path, Handler handler) {
        this.method = method;
        this.handler = handler;
        this.pattern = compile(path);
    }

    String method() {
        return method;
    }

    Handler handler() {
        return handler;
    }

    /** The path parameters (for example {@code id}) if the route matches {@code path}. */
    Optional<Map<String, String>> match(String path) {
        Matcher m = pattern.matcher(path);
        if (!m.matches()) return Optional.empty();
        Map<String, String> params = new HashMap<>();
        for (int i = 0; i < names.size(); i++) params.put(names.get(i), QueryString.decode(m.group(i + 1)));
        return Optional.of(params);
    }

    /** Turns {@code /buildings/{id}} into the regular expression {@code ^/buildings/([^/]+)/?$}. */
    private Pattern compile(String path) {
        Matcher m = PARAMETER.matcher(path);
        StringBuilder regex = new StringBuilder();
        int last = 0;
        while (m.find()) {
            regex.append(Pattern.quote(path.substring(last, m.start()))).append("([^/]+)");
            names.add(m.group(1));
            last = m.end();
        }
        regex.append(Pattern.quote(path.substring(last)));
        return Pattern.compile("^" + regex + "/?$");
    }
}
