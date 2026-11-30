package com.ning.compress.lzf.impl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.ning.compress.BufferRecycler;
import com.ning.compress.lzf.*;
import com.ning.compress.lzf.util.ChunkDecoderFactory;
import com.ning.compress.lzf.util.ChunkEncoderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

/**
 * Verifies the fallback behavior when {@code Unsafe} cannot be used. Only runs in a JVM started
 * with {@code --sun-misc-unsafe-memory-access=deny}, which the {@code unsafe-denied} surefire
 * execution (profile {@code jdk24+} in {@code pom.xml}) does; skipped otherwise.
 */
class UnsafeDeniedTest {
    private static final byte[] DATA = ("Some test data, some test data, some test data, "
            + "and more test data to make it compressible").getBytes(StandardCharsets.UTF_8);

    @BeforeEach
    void requireDenied() {
        assumeTrue(UnsafeAccessTest.unsafeDeniedByJvm(), "Unsafe not denied for this JVM");
    }

    @Test
    void notSupported() {
        assertFalse(UnsafeAccess.isUnsafeSupported());
    }

    @Test
    void factoriesFallBackToVanilla() {
        assertInstanceOf(VanillaChunkDecoder.class, ChunkDecoderFactory.optimalInstance());

        BufferRecycler recycler = BufferRecycler.instance();
        ChunkEncoder[] encoders = {
            ChunkEncoderFactory.optimalInstance(),
            ChunkEncoderFactory.optimalInstance(1000),
            ChunkEncoderFactory.optimalNonAllocatingInstance(1000),
            ChunkEncoderFactory.optimalInstance(recycler),
            ChunkEncoderFactory.optimalInstance(1000, recycler),
            ChunkEncoderFactory.optimalNonAllocatingInstance(1000, recycler),
        };
        for (ChunkEncoder encoder : encoders) {
            assertInstanceOf(VanillaChunkEncoder.class, encoder);
            encoder.close();
        }
    }

    @Test
    void directConstructionFailsFast() {
        BufferRecycler recycler = BufferRecycler.instance();
        Executable[] constructions = {
            UnsafeChunkDecoder::new,
            () -> new UnsafeChunkEncoderLE(1000),
            () -> new UnsafeChunkEncoderBE(1000),
            () -> new UnsafeChunkEncoderLE(1000, recycler),
            () -> new UnsafeChunkEncoderBE(1000, recycler, false),
            () -> UnsafeChunkEncoders.createEncoder(1000),
            () -> UnsafeChunkEncoders.createNonAllocatingEncoder(1000),
            () -> UnsafeChunkEncoders.createEncoder(1000, recycler),
            () -> UnsafeChunkEncoders.createNonAllocatingEncoder(1000, recycler),
        };
        for (Executable construction : constructions) {
            IllegalStateException e = assertThrows(IllegalStateException.class, construction);
            assertTrue(e.getMessage().contains("not supported"), e.getMessage());
        }
    }

    @Test
    void defaultApiStillWorks() throws IOException {
        // Block API, which uses the "optimal" codecs by default
        assertArrayEquals(DATA, LZFDecoder.decode(LZFEncoder.encode(DATA)));

        // Streaming API
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (LZFOutputStream out = new LZFOutputStream(bytes)) {
            out.write(DATA);
        }
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        try (LZFInputStream in = new LZFInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            byte[] buf = new byte[100];
            int count;
            while ((count = in.read(buf)) > 0) {
                result.write(buf, 0, count);
            }
        }
        assertArrayEquals(DATA, result.toByteArray());
    }
}
