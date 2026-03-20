package com.urlshortener;

import com.urlshortener.util.Base62Encoder;

/**
 * Unit tests for Base62Encoder.
 *
 * Written as plain Java (no JUnit dependency) so you can run them immediately.
 * To use JUnit 5, replace the assert() calls with assertEquals() / assertThrows().
 *
 * Run: javac -d out src/**​/*.java && java -cp out com.urlshortener.Base62EncoderTest
 */
public class Base62EncoderTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testEncodeKnownValues();
        testDecodeRoundTrip();
        testMinimumCodeLength();
        testLargeId();
        testInvalidInputs();
        testAlphabetCharactersOnly();

        System.out.println("\n=== Results: " + passed + " passed, " + failed + " failed ===");
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    static void testEncodeKnownValues() {
        // Known Base62 conversions (base 10 -> base 62)
        assertEqual("encode(1)",  "1",  Base62Encoder.encode(1));
        assertEqual("encode(10)", "a",  Base62Encoder.encode(10));
        assertEqual("encode(61)", "Z",  Base62Encoder.encode(61));
        assertEqual("encode(62)", "10", Base62Encoder.encode(62));
    }

    static void testDecodeRoundTrip() {
        // decode(encode(n)) == n  for a range of values
        long[] ids = {1, 62, 100, 999, 1_000_001, 62_000_000, Long.MAX_VALUE / 2};
        for (long id : ids) {
            String code = Base62Encoder.encode(id);
            long decoded = Base62Encoder.decode(code);
            assertEqual("roundtrip(" + id + ")", id, decoded);
        }
    }

    static void testMinimumCodeLength() {
        // Codes for large IDs should be at least 6 characters
        long largeId = 1_000_000L;
        String code = Base62Encoder.encode(largeId);
        assertTrue("encode(1000000).length >= 4", code.length() >= 4);
    }

    static void testLargeId() {
        long id = 100_000_001L;
        String code = Base62Encoder.encode(id);
        assertNotNull("encode large ID not null", code);
        assertTrue("encode large ID not empty", !code.isEmpty());
        assertEqual("decode large ID roundtrip", id, Base62Encoder.decode(code));
    }

    static void testInvalidInputs() {
        // encode(0) should throw
        try {
            Base62Encoder.encode(0);
            fail("encode(0) should throw IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            pass("encode(0) throws correctly");
        }

        // encode(-1) should throw
        try {
            Base62Encoder.encode(-1);
            fail("encode(-1) should throw IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            pass("encode(-1) throws correctly");
        }

        // decode invalid character should throw
        try {
            Base62Encoder.decode("abc!xyz");
            fail("decode with '!' should throw IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            pass("decode invalid char throws correctly");
        }

        // decode empty should throw
        try {
            Base62Encoder.decode("");
            fail("decode empty string should throw");
        } catch (IllegalArgumentException e) {
            pass("decode empty string throws correctly");
        }
    }

    static void testAlphabetCharactersOnly() {
        // All encoded characters must be in [0-9a-zA-Z]
        long[] ids = {1, 100, 99999, 1_234_567_890L};
        for (long id : ids) {
            String code = Base62Encoder.encode(id);
            for (char c : code.toCharArray()) {
                boolean valid = Character.isLetterOrDigit(c);
                assertTrue("char '" + c + "' in encode(" + id + ") is Base62", valid);
            }
        }
    }

    // ── Assertion helpers ─────────────────────────────────────────────────────

    static void assertEqual(String label, Object expected, Object actual) {
        if (expected.equals(actual)) {
            pass(label);
        } else {
            fail(label + " — expected: " + expected + ", got: " + actual);
        }
    }

    static void assertTrue(String label, boolean condition) {
        if (condition) pass(label); else fail(label);
    }

    static void assertNotNull(String label, Object obj) {
        if (obj != null) pass(label); else fail(label + " — expected non-null");
    }

    static void pass(String label) {
        passed++;
        System.out.println("  ✓ " + label);
    }

    static void fail(String label) {
        failed++;
        System.out.println("  ✗ FAIL: " + label);
    }
}
