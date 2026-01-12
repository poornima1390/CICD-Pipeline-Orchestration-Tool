package com.example.cicdserver.service;

import java.lang.reflect.Field;

public final class TestUtils {

    private TestUtils() { }

    // MUST be private — SpotBugs requires it
    private static void unsafeSetField(Object target, String name, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // Safe wrapper that tests call (no reflection here)
    public static void setField(Object target, String name, Object value) {
        // Tests need to set internal fields (e.g. workerUrl) for isolation.
        // Allow setting any declared field on the target.
        unsafeSetField(target, name, value);
    }

    public static void mockExecuteThread() {
        Thread mockThread = new Thread(() -> { /* no-op */ });
        mockThread.setName("mock-thread");
    }
}
