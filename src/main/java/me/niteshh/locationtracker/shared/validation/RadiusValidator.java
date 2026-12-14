package me.niteshh.locationtracker.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RadiusValidator implements ConstraintValidator<ValidRadius, Integer> {

    public static final int MIN_RADIUS_METERS = 50;
    public static final int MAX_RADIUS_METERS = 5000;

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        if (value == null) {
            return true; // let @NotNull handle presence
        }
        return value >= MIN_RADIUS_METERS && value <= MAX_RADIUS_METERS;
    }
}
