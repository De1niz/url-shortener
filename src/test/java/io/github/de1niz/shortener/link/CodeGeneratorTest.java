package io.github.de1niz.shortener.link;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CodeGeneratorTest {

    @Test
    void codesAreSevenBase62Characters() {
        CodeGenerator generator = new CodeGenerator();
        for (int i = 0; i < 1_000; i++) {
            assertThat(generator.next()).hasSize(7).matches("[0-9A-Za-z]{7}");
        }
    }

    @Test
    void codesDoNotRepeatInPractice() {
        CodeGenerator generator = new CodeGenerator(new Random(1));
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            seen.add(generator.next());
        }
        assertThat(seen).hasSize(10_000);
    }
}
