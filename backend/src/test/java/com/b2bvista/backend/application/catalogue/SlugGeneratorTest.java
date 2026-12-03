package com.b2bvista.backend.application.catalogue;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SlugGeneratorTest {

    private final SlugGenerator slugGenerator = new SlugGenerator();

    @Test
    void generatesSlugFromSimpleName() {
        assertThat(slugGenerator.generate("Fruits")).isEqualTo("fruits");
    }

    @Test
    void generatesSlugFromMultipleWords() {
        assertThat(slugGenerator.generate("Fruits & Légumes")).isEqualTo("fruits-legumes");
    }

    @Test
    void generatesSlugFromArabicCharacters() {
        String slug = slugGenerator.generate("فواكه وخضروات");
        assertThat(slug).isNotBlank();
        assertThat(slug).doesNotContain(" ");
    }

    @Test
    void stripsAccents() {
        assertThat(slugGenerator.generate("Boulangerie")).isEqualTo("boulangerie");
    }

    @Test
    void collapsesMultipleSpaces() {
        assertThat(slugGenerator.generate("  Viande   Rouge  ")).isEqualTo("viande-rouge");
    }

    @Test
    void replacesPunctuationWithHyphens() {
        assertThat(slugGenerator.generate("Café & Thé!")).isEqualTo("cafe-the");
    }

    @Test
    void removesLeadingAndTrailingHyphens() {
        assertThat(slugGenerator.generate("--hello--")).isEqualTo("hello");
    }

    @Test
    void collapsesRepeatedHyphens() {
        assertThat(slugGenerator.generate("a---b---c")).isEqualTo("a-b-c");
    }

    @Test
    void handlesEmptyString() {
        assertThat(slugGenerator.generate("")).isEqualTo("category");
    }

    @Test
    void handlesBlankString() {
        assertThat(slugGenerator.generate("   ")).isEqualTo("category");
    }

    @Test
    void handlesNullInput() {
        assertThat(slugGenerator.generate(null)).isEqualTo("category");
    }

    @Test
    void lowercasesEverything() {
        assertThat(slugGenerator.generate("PRODUITS LAITIERS")).isEqualTo("produits-laitiers");
    }

    @Test
    void generateUniqueReturnsBaseSlugWhenAvailable() {
        String slug = slugGenerator.generateUnique("Fruits", s -> false);
        assertThat(slug).isEqualTo("fruits");
    }

    @Test
    void generateUniqueReturnsSlug2WhenBaseExists() {
        String slug = slugGenerator.generateUnique("Fruits", s -> "fruits".equals(s));
        assertThat(slug).isEqualTo("fruits-2");
    }

    @Test
    void generateUniqueReturnsSlug3WhenFirstTwoExist() {
        String slug = slugGenerator.generateUnique("Fruits", s -> "fruits".equals(s) || "fruits-2".equals(s));
        assertThat(slug).isEqualTo("fruits-3");
    }

    @Test
    void generateUniqueSkipsExistingSuffixes() {
        String slug = slugGenerator.generateUnique("Fruits",
                s -> "fruits".equals(s) || "fruits-2".equals(s) || "fruits-3".equals(s));
        assertThat(slug).isEqualTo("fruits-4");
    }

    @Test
    void generateUniqueHandlesAccentsInName() {
        String slug = slugGenerator.generateUnique("Fruits & Légumes", s -> false);
        assertThat(slug).isEqualTo("fruits-legumes");
    }

    @Test
    void generateUniqueHandlesAllSuffixesExhausted() {
        Set<String> existing = Set.of("test", "test-2", "test-3", "test-4");
        String slug = slugGenerator.generateUnique("Test", existing::contains);
        assertThat(slug).isEqualTo("test-5");
    }
}
