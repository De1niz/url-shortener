package io.github.de1niz.shortener.link;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

/**
 * Generates random Base62 codes. Seven characters give 62^7 ≈ 3.5 trillion codes,
 * and random (not sequential) codes cannot be guessed by counting.
 */
@Component
public class CodeGenerator {

    static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    static final int LENGTH = 7;

    private final RandomGenerator random;

    public CodeGenerator() {
        this(new SecureRandom());
    }

    CodeGenerator(RandomGenerator random) {
        this.random = random;
    }

    public String next() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
