package edu.vku.lancord.client.ui.v2.router;

import java.util.HashMap;
import java.util.Map;

public class RouteArgs {
    public static final RouteArgs EMPTY = new RouteArgs();

    private final Map<String, Object> params = new HashMap<>();

    public RouteArgs set(String key, Object value) {
        params.put(key, value);
        return this;
    }

    public static RouteArgs of(String key, Object value) {
        return new RouteArgs().set(key, value);
    }

    public Object get(String key) {
        return params.get(key);
    }

    public String getString(String key) {
        Object val = params.get(key);
        return val != null ? val.toString() : null;
    }

    public int getInt(String key, int defaultVal) {
        Object val = params.get(key);
        if (val instanceof Number n) {
            return n.intValue();
        }
        return defaultVal;
    }
}
