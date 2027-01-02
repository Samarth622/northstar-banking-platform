package com.northstar.bank.shared.money;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.stream.Stream;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;


public class MoneyTest {

    private static final Currency INR = Currency.getInstance("INR");
    
    @Nested
    class Creation {
        
        @ParameterizedTest(name = "\"{0}\" is stored as {1}")
        @CsvSource({
            "1000, 1000.00",
            "10.5, 10.50",
            "0, 0.00",
            "-0.10, -0.10",
            "1E+3, 1000.00"
        })
        void amount_is_stored_with_the_currencys_two_decimal_places(String input, String expected) {
            Money money = Money.of(input, "INR");
            
            Assertions.assertThat(money.toPlaString()).isEqualTo(expected);
            Assertions.assertThat(money.amount().scale()).isEqualTo(2);
        }
        
        @ParameterizedTest(name = "{0} is rejected, not rounded")
        @ValueSource(strings = {"10.005", "0.001", "-1.999", "1000.00000001"})
        void amount_with_more_decimal_places_than_the_currency_allows_is_rejected_not_rounded(String input) {
            Assertions.assertThatIllegalArgumentException()
                .isThrownBy(() -> Money.of(input, "INR"))
                .withMessageContaining("decimal places");
        }
        
        @ParameterizedTest(name = "\"{0}\" is not a plain decimal number")
        @EmptySource
        @ValueSource(strings = {" ", "abc", "1,000.00", "₹100", "10.00 INR"})
        void text_that_is_not_a_plain_decimal_number_is_rejected(String input) {
            Assertions.assertThatIllegalArgumentException().isThrownBy(() -> Money.of(input, "INR"));
        }
        
        @Test
        void amount_and_currency_are_required() {
            Assertions.assertThatNullPointerException().isThrownBy(() -> new Money(null, INR));
            Assertions.assertThatNullPointerException().isThrownBy(() -> new Money(BigDecimal.ONE, null));
        }
    }
    
    @Nested
    class Equality {
        
        @ParameterizedTest(name = "{0} equals {1}")
        @CsvSource({
            "10, 10.00",
            "10.5, 10.50",
            "0, 0.00",
            "1E+1, 10"
        })
        void the_same_amount_written_with_different_scales_is_equal(String one, String other) {
            Money written = Money.of(one, "INR");
            Money withDecimals = Money.of(other, "INR");
            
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
        
        @ParameterizedTest(name = "{0} + {1} = {2}")
        @CsvSource({
            "0.10, 0.20, 0.30",
            "999.99, 0.01, 1000.00",
            "-5.00, 5.00, 0.00",
            "100000000.00, 0.01, 100000000.01"
        })
        void addition_is_exact(String left, String right, String expectedSum) {
            Money result = Money.of(left, "INR").add(Money.of(right, "INR"));
            
            Assertions.assertThat(result).isEqualTo(Money.of(expectedSum, "INR"));
        }
        
        @ParameterizedTest(name = "{0} - {1} = {2}")
        @CsvSource({
            "5.00, 7.50, -2.50",
            "1000.00, 0.01, 999.99",
            "0.30, 0.10, 0.20"
        })
        void subtraction_is_exact(String left, String right, String expectedDiffernce) {
            Money result = Money.of(left, "INR").subtract(Money.of(right, "INR"));
            
            Assertions.assertThat(result).isEqualTo(Money.of(expectedDiffernce, "INR"));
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
        
        @ParameterizedTest(name = "{0} is positive: {1}")
        @CsvSource({
            "0.01, true",
            "100000.00, true",
            "0.00, false",
            "-0.01, false"
        })
        void only_amounts_above_zero_are_positive(String amount, boolean expected) {
            Assertions.assertThat(Money.of(amount, "INR").isPositive()).isEqualTo(expected);
        }

        @ParameterizedTest(name = "[{index}] {0} >= {1}: {2}")
        @MethodSource("comparisons")
        void greater_than_or_equal_compares_amounts_in_the_same_currency(Money left, Money right, boolean expected) {
            Assertions.assertThat(left.isGreaterThanOrEqualTo(right)).isEqualTo(expected);
        }
        
        static Stream<Arguments> comparisons() {
            return Stream.of(
                Arguments.arguments(Money.of("100.00", "INR"), Money.of("100", "INR"), true),
                Arguments.arguments(Money.of("100.00", "INR"), Money.of("99.99", "INR"), true),
                Arguments.arguments(Money.of("100.00", "INR"), Money.of("100.01", "INR"), false),
                Arguments.arguments(Money.of("-1.00", "INR"), Money.zero(INR), false)
            );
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
