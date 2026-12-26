package com.tiendaana.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.Slug;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class SlugTest {

    @ParameterizedTest
    @ValueSource(strings = {"rosa-nocturna", "colonias", "crema-facial-vitamina-c", "p2"})
    void acceptsLowercaseHyphenatedSlugs(String value) {
        assertThat(new Slug(value)).hasToString(value);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "Rosa", "rosa nocturna", "-rosa", "rosa-", "rosa--nocturna", "ámbar"})
    void rejectsInvalidSlugs(String value) {
        assertThatThrownBy(() -> new Slug(value)).isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void rejectsTooLongSlugs() {
        assertThatThrownBy(() -> new Slug("a".repeat(Slug.MAX_LENGTH + 1)))
                .isInstanceOf(InvalidDomainValueException.class);
    }
}
