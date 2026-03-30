package com.tour.dto;

import java.util.List;

/** DELETE /api/favorites/batch 请求体 */
public record BatchFavoriteDeleteRequest(List<Long> productIds) {}
