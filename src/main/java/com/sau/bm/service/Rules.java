package com.sau.bm.service;

import com.sau.bm.exception.InvalidInputException;

import java.math.BigDecimal;

/** The limits of the database columns. A value is stored exactly as it came, or it is refused. */
final class Rules {

    private Rules() {
    }

    static void text(String field, String value, int longest) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(field + " is required");
        }
        if (value.length() > longest) {
            throw new InvalidInputException(field + " can have at most " + longest + " characters");
        }
    }

    /** Whether the amount fits into numeric(15,2) without being rounded. */
    static boolean fits(BigDecimal amount) {
        BigDecimal shortest = amount.stripTrailingZeros();
        return shortest.scale() <= 2 && shortest.precision() - shortest.scale() <= 13;
    }
}
