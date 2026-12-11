package software.ulpgc.common.http;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Reads parameters encoded as {@code a=1&b=two}: a URL query or the body of an HTML form. */
public final class QueryString {
    private QueryString() {
    }

    public static Map<String, String> parse(String encoded) {
        Map<String, String> result = new HashMap<>();
        if (encoded == null || encoded.isEmpty()) return result;
        for (String pair : encoded.split("&")) {
            int i = pair.indexOf('=');
            if (i < 0) result.put(decode(pair), "");
            else result.put(decode(pair.substring(0, i)), decode(pair.substring(i + 1)));
        }
        return result;
    }

    public static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
