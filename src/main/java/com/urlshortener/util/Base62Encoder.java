package com.urlshortener.util;

/**
 * Converts between long integers and Base62 strings.
 *
 * Alphabet: 0-9, a-z, A-Z  (62 characters)
 * With 7 characters: 62^7 = ~3.5 trillion unique codes — more than enough.
 *
 * Usage:
 *   Base62Encoder.encode(1)         -> "1"
 *   Base62Encoder.encode(100000001) -> "6LAze"
 *   Base62Encoder.decode("6LAze")   -> 100000001
 */
public final class Base62Encoder {

    private static final String ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length();  // 62

    // Utility class — no instantiation
    private Base62Encoder() {}

    /**
     * Encodes a positive long ID into a Base62 string.
     *
     * @param id  A positive long (typically an auto-incremented DB primary key)
     * @return    A compact alphanumeric short code
     * @throws    IllegalArgumentException if id <= 0
     */
    public static String encode(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID must be a positive number, got: " + id);
        }
        StringBuilder sb = new StringBuilder();
        while (id > 0) {
            sb.append(ALPHABET.charAt((int) (id % BASE)));
            id /= BASE;
        }
        // Reverse because we built the string least-significant digit first
        return sb.reverse().toString();
    }

    /**
     * Decodes a Base62 string back to its original long ID.
     *
     * @param code  A Base62-encoded string (e.g. "6LAze")
     * @return      The original numeric ID
     * @throws      IllegalArgumentException if the string contains invalid characters
     */
    public static long decode(String code) {
        if (code == null || code.isEmpty()) {
            throw new IllegalArgumentException("Code must not be null or empty");
        }
        long result = 0;
        for (char c : code.toCharArray()) {
            int index = ALPHABET.indexOf(c);
            if (index == -1) {
                throw new IllegalArgumentException(
                        "Invalid Base62 character '" + c + "' in code: " + code);
            }
            result = result * BASE + index;
        }
        return result;
    }
}
