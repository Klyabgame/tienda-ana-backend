package com.tiendaana.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.domain.exception.InvalidDomainValueException;
import com.tiendaana.domain.model.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void roundsToTwoDecimalsHalfUp() {
        assertThat(new Money(new BigDecimal("10.005")).amount()).isEqualByComparingTo("10.01");
        assertThat(Money.of("89").amount().scale()).isEqualTo(2);
    }

    @Test
    void addsAmounts() {
        assertThat(Money.of("89").plus(Money.of("40.50")).amount()).isEqualByComparingTo("129.50");
    }

    @Test
    void detectsNegativeAmounts() {
        assertThat(Money.of("-1").isNegative()).isTrue();
        assertThat(Money.ZERO.isNegative()).isFalse();
    }

    @Test
    void rejectsNullAmount() {
        assertThatThrownBy(() -> new Money(null)).isInstanceOf(InvalidDomainValueException.class);
    }
}
