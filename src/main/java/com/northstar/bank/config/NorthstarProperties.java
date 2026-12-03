package com.northstar.bank.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Validated 
@ConfigurationProperties(prefix = "northstar")
public record NorthstarProperties(
    @Valid @NotNull Bank bank,
    @Valid @NotNull Money money,
    @Valid @NotNull Transfer transfer) {
    
    public record Bank(@NotBlank String displayName){
    }

    public record Money(
        @NotBlank 
        @Pattern(regexp = "INR", message = "only INR is supported in the first release") 
        String currency){
    }

    public record Transfer(
        @NotNull 
        @Positive 
        @Digits(integer = 17, fraction = 2)
        BigDecimal maxPerTransaction){
    }

}
