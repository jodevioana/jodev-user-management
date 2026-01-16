package com.jodev.userservice.api.validation;

import io.micrometer.common.util.StringUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.Locale;

public class CountryCodeValidator implements ConstraintValidator<CountryCode, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (StringUtils.isEmpty(value)) {
          return true;
        }
        return Arrays.stream(Locale.getISOCountries())
            .anyMatch(countryCode -> countryCode.equalsIgnoreCase(value));
    }
}
