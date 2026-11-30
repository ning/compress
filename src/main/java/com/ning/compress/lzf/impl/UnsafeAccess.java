package com.ning.compress.lzf.impl;

import sun.misc.Unsafe;

import java.lang.reflect.Field;

/**
 * Provides access to {@code sun.misc.Unsafe}. <b>Internal class.</b>
 *
 * <p>Callers of this class should only check {@link #isUnsafeSupported()} and access {@code Unsafe}
 * when it is actually used, so that users on newer JDKs where memory access through {@code Unsafe}
 * is deprecated (see also <a href="https://openjdk.org/jeps/498">JEP 498</a>) don't receive any
 * warnings when they don't use the {@code Unsafe}-based implementation.
 *
 * @since 1.2.2
 */
@SuppressWarnings("restriction")
public final class UnsafeAccess {
    // Separate nested class to delay loading of `Unsafe` (and potentially triggering a `LinkageError`)
    // until it is actually needed; package-private so that only the codecs in this package can use it
    static class Access {
        static final Unsafe unsafe;

        static {
            try {
                Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
                theUnsafe.setAccessible(true);
                unsafe = (Unsafe) theUnsafe.get(null);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        static final long BYTE_ARRAY_OFFSET = Unsafe.ARRAY_BYTE_BASE_OFFSET;
    }

    private static volatile Boolean unsafeSupported = null;

    private UnsafeAccess() { }

    /**
     * Checks (once, lazily) whether {@code sun.misc.Unsafe} is available and usable
     * on this platform.
     *
     * @return {@code true} if the {@code Unsafe}-based codecs can be used
     */
    public static boolean isUnsafeSupported() {
        Boolean unsafeSupported = UnsafeAccess.unsafeSupported;
        if (unsafeSupported != null) {
            return unsafeSupported;
        }

        try {
            Unsafe unsafe = Access.unsafe;
            byte[] array = { 1 };
            unsafeSupported = unsafe.getByte(array, Access.BYTE_ARRAY_OFFSET) == array[0];
        } catch (Throwable t) {
            // Catch everything: "optimal" codec selection must never hard-fail, only fall back
            unsafeSupported = false;
        }
        // Tolerate concurrent initialization by multiple threads
        UnsafeAccess.unsafeSupported = unsafeSupported;
        return unsafeSupported;
    }

    /**
     * Verifies that {@code Unsafe} can be used, for codecs constructed directly
     * rather than through the factories; fails fast instead of on first use.
     *
     * @throws IllegalStateException if {@code Unsafe} is not supported
     */
    static void checkUnsafeSupported() {
        if (!isUnsafeSupported()) {
            throw new IllegalStateException("`sun.misc.Unsafe` is not supported on this platform;"
                    + " use the 'safe' (Vanilla) codec instead");
        }
    }
}
