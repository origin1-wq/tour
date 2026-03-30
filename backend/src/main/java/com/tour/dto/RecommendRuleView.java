package com.tour.dto;

/** 当前生效的推荐权重（供管理端展示与编辑） */
public record RecommendRuleView(
    Integer cityWeight,
    Integer ageWeight,
    Integer preferenceWeight,
    Integer behaviorWeight,
    Integer version) {}
