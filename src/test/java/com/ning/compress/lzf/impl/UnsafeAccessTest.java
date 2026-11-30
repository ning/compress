package com.ning.compress.lzf.impl;

import java.lang.management.ManagementFactory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

class UnsafeAccessTest {
    /**
     * Whether this JVM was started with {@code Unsafe} memory access denied (JDK 24+,
     * see JEP 498); {@link UnsafeDeniedTest} covers that case.
     */
    static boolean unsafeDeniedByJvm() {
        return ManagementFactory.getRuntimeMXBean().getInputArguments()
                .contains("--sun-misc-unsafe-memory-access=deny");
    }

    @Test
    void isUnsafeSupported() {
        assumeFalse(unsafeDeniedByJvm(), "Unsafe denied for this JVM");
        // Hard assertion on purpose: if the probe broke and always returned `false`, all
        // "optimal" codecs would silently fall back to Vanilla and no other test would notice
        assertTrue(UnsafeAccess.isUnsafeSupported());
    }

    @Test
    void access() {
        assumeTrue(UnsafeAccess.isUnsafeSupported(), "Unsafe not supported on this JVM");
        assertNotNull(UnsafeAccess.Access.unsafe);
    }
}
