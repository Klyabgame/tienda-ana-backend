package com.tiendaana.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.ProductImage;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductImageTest {

    @Test
    void isEitherAPathOrAStoredFile() {
        UUID fileId = UUID.randomUUID();

        assertThat(ProductImage.ofPath("/images/a.svg").fileId()).isNull();
        assertThat(ProductImage.ofStoredFile(fileId).path()).isNull();
        assertThat(ProductImage.ofStoredFile(fileId).fileId()).isEqualTo(fileId);
    }

    @Test
    void rejectsHavingBothOrNeither() {
        assertThatThrownBy(() -> new ProductImage(null, null)).isInstanceOf(InvalidDomainValueException.class);
        assertThatThrownBy(() -> new ProductImage("/a.svg", UUID.randomUUID()))
                .isInstanceOf(InvalidDomainValueException.class);
    }

    @Test
    void keepsTheExistingPathRulesAndMessage() {
        assertThatThrownBy(() -> ProductImage.ofPath("javascript:alert(1)"))
                .isInstanceOf(InvalidDomainValueException.class)
                .hasMessage("Las imágenes deben ser una ruta relativa (/...) o una URL https de hasta 255 caracteres");
    }
}
