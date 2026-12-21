package com.northstar.bank.identity.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@ConfigurationProperties("northstar.identity.demo-users")
public record DemoUserProperties(
    @NotBlank @Size(min=12) String customerPassword,
    @NotBlank @Size(min=12) String staffPassword
) {
    
    @Override
    public String toString() {
        return "DemoUserProperties[customerPassword=<redacted>, staffPassword=<redacted>]";
    }

}
