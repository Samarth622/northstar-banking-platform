package com.northstar.bank.shared.money;

import java.math.BigDecimal;
import java.util.Currency;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


public class MoneyTest {

    private static final Currency INR = Currency.getInstance("INR");
    
    @Nested
    class Creation {
        
        @Test
        void amount_is_stored_with_the_currencys_decimal_places() {
            Money money = Money.of("1000", "INR");
            
            Assertions.assertThat(money.amount()).isEqualByComparingTo("1000.00");
            Assertions.assertThat(money.amount().scale()).isEqualTo(2);
        }
        
        @Test
        void amount_with_more_decimal_places_than_the_currency_allows_is_rejected_not_rounded() {
            Assertions.assertThatIllegalArgumentException()
                .isThrownBy(() -> Money.of("10.005", "INR"))
                .withMessageContaining("decimal places");
        }
        
        @Test
        void amount_and_currency_are_required() {
            Assertions.assertThatNullPointerException().isThrownBy(() -> new Money(null, INR));
            Assertions.assertThatNullPointerException().isThrownBy(() -> new Money(BigDecimal.ONE, null));
        }
    }
    
    @Nested
    class Equality {
        
        @Test
        void the_same_amount_written_with_different_scales_is_equal() {
            Money written = Money.of("10", "INR");
            Money withDecimals = Money.of("10.00", "INR");
            
            Assertions.assertThat(written).isEqualTo(withDecimals);
            Assertions.assertThat(written).hasSameHashCodeAs(withDecimals);
        }
        
        @Test
        void the_same_amount_in_different_currencies_is_not_equal() {
            Assertions.assertThat(Money.of("10.00", "INR")).isNotEqualTo(Money.of("10.00", "USD"));
        }
    }
    
    @Nested
    class Arithmetic {
        
        @Test
        void addition_is_exact() {
            Money result = Money.of("0.10", "INR").add(Money.of("0.20", "INR"));
            
            Assertions.assertThat(result).isEqualTo(Money.of("0.30", "INR"));
        }
        
        @Test
        void money_addition_rejects_different_currencies() {
            Money rupees = Money.of("10.00", "INR");
            Money dollars = Money.of("10.00", "USD");
            
            Assertions.assertThatIllegalArgumentException()
                .isThrownBy(() -> rupees.add(dollars))
                .withMessageContaining("Currency mismatch");
        }
        
        @Test
        void subtraction_can_produce_a_negative_amount() {
            Money result = Money.of("5.00", "INR").subtract(Money.of("7.50", "INR"));
            
            Assertions.assertThat(result).isEqualTo(Money.of("-2.50", "INR"));
        }
        
        @Test
        void money_subtraction_rejects_different_currencies() {
            Assertions.assertThatIllegalArgumentException()
                .isThrownBy(() -> Money.of("10.00", "INR").subtract(Money.of("1.00", "USD")));
        }
    }
    
    @Nested
    class Comparison {
        
        @Test
        void only_amounts_above_zero_are_positive() {
            Assertions.assertThat(Money.of("0.01", "INR").isPositive()).isTrue();
            Assertions.assertThat(Money.zero(INR).isPositive()).isFalse();
            Assertions.assertThat(Money.of("-0.01", "INR").isPositive()).isFalse();
        }

        @Test
        void greater_than_or_equal_compares_amounts_in_the_same_currency() {
            Money hundred = Money.of("100.00", "INR");

            Assertions.assertThat(hundred.isGreaterThanOrEqualTo(Money.of("100", "INR"))).isTrue();
            Assertions.assertThat(hundred.isGreaterThanOrEqualTo(Money.of("99.99", "INR"))).isTrue();
            Assertions.assertThat(hundred.isGreaterThanOrEqualTo(Money.of("100.01", "INR"))).isFalse();
        }

        @Test
        void comparison_rejects_different_currencies() {
            Assertions.assertThatIllegalArgumentException()
                    .isThrownBy(() -> Money.of("1.00", "INR").isGreaterThanOrEqualTo(Money.of("1.00", "USD")));
        }
    }
    
    @Nested
    class Formatting {
        
        @Test
        void plain_string_always_has_two_decimal_places() {
            Assertions.assertThat(Money.of("1000", "INR").toPlaString()).isEqualTo("1000.00");
        }

        @Test
        void plain_string_never_uses_scientific_notation() {
            Money money = new Money(new BigDecimal("1E+3"), INR);

            Assertions.assertThat(money.toPlaString()).isEqualTo("1000.00");
        }
    }
    
    @Test
    void doubles_cannot_represent_money_exactly() {
        Assertions.assertThat(0.1 + 0.2).isNotEqualTo(0.3);
    }
}
