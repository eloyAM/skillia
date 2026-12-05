package io.skillia.dto.stats;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record StatValue(
    @Min(0)
    Long count,
    @Min(0)
    int min,
    @Max(5)
    int max,
    @Min(0)
    @Max(5)
    double average
) {
}
