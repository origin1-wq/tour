package com.tour.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public record RecommendRuleUpdateRequest(
    @NotNull @Min(0) @Max(100) Integer cityWeight,
    @NotNull @Min(0) @Max(100) Integer ageWeight,
    @NotNull @Min(0) @Max(100) Integer preferenceWeight,
    @NotNull @Min(0) @Max(100) Integer behaviorWeight) {

  public int sum() {
    return cityWeight + ageWeight + preferenceWeight + behaviorWeight;
  }
}
