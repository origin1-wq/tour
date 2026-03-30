package com.tour.dto;

import java.util.List;

public record ProductReviewStatsResponse(
    double averageRating,
    long totalCount,
    List<StarDistributionItem> distribution) {

  public record StarDistributionItem(int star, long count, double percent) {
  }
}
