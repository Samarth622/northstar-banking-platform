package com.northstar.bank.shared.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

public record Money( BigDecimal amount, Currency currency) {
    
    public Money {
        Objects.requireNonNull(amount, "amount is required");
        Objects.requireNonNull(currency, "currency is required");
        int decimalPlaces = currency. getDefaultFractionDigits();
        if(decimalPlaces < 0){
            throw new IllegalArgumentException("Unsupported currency: " + currency.getCurrencyCode());
        }
        try {
            amount = amount.setScale(decimalPlaces, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Amount has more decimal places than " + currency.getCurrencyCode() + 
                "allows (" + decimalPlaces + ")", ex);
        }
    }
    
    public static Money of(String amount, String currencyCode){
        return new Money(new BigDecimal(amount), Currency.getInstance(currencyCode));
    }
    
    public static Money zero(Currency currency){
        return new Money(BigDecimal.ZERO, currency);
    }
    
    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }
    
    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }
    
    public boolean isPositive() {
        return amount.signum() > 0;
    }
    
    public boolean isGreaterThanOrEqualTo(Money other){
        requireSameCurrency(other);
        return amount.compareTo(other.amount) >= 0;
    }
    
    public String toPlaString() {
        return amount.toPlainString();
    }
    
    private void requireSameCurrency(Money other){
        Objects.requireNonNull(other, "other money is required");
        if(!currency.equals(other.currency)){
            throw new IllegalArgumentException("Currency mismatch: " + currency.getCurrencyCode() + " and " + other.currency.getCurrencyCode());
        }
    }

}
