package com.frontline.tickets;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

final class TestData {

    private static final Properties VALUES = load();

    private TestData() {}

    static String text(String key) {
        String value = VALUES.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("test-data.properties has no key " + key);
        }
        return value;
    }

    static int number(String key) {
        return Integer.parseInt(text(key));
    }

    /** Returns a price as a float, because REST Assured reads JSON decimals as floats. */
    static float price(String key) {
        return Float.parseFloat(text(key));
    }

    static String message(String key, Object... values) {
        return String.format(text(key), values);
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream file = TestData.class.getResourceAsStream("/test-data.properties")) {
            properties.load(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read test-data.properties", e);
        }
        return properties;
    }
}
