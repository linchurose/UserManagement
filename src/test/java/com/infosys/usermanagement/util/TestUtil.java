package com.infosys.usermanagement.util;

import com.fasterxml.jackson.databind.ObjectMapper;

public class TestUtil {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TestUtil() {}

    public static String json(Object o) {
        try {
            return MAPPER.writeValueAsString(o);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}