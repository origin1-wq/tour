package com.tour.service;

import com.tour.dto.RecommendRuleUpdateRequest;
import com.tour.dto.RecommendRuleView;
import com.tour.entity.RecommendRuleEntity;
import com.tour.repository.RecommendRuleRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecommendRuleService {

  private static final int WEIGHT_SUM = 100;

  /** 与历史阶段 4 行为分项上限一致，用于将内部 raw 行为分缩放到 behaviorWeight */
  public static final double LEGACY_BEHAVIOR_CAP = 35.0;

  private final RecommendRuleRepository recommendRuleRepository;

  public RecommendRuleService(RecommendRuleRepository recommendRuleRepository) {
    this.recommendRuleRepository = recommendRuleRepository;
  }

  @Cacheable(cacheNames = "recommendRule", key = "'singleton'")
  public RecommendRuleEntity getEffectiveRule() {
    return recommendRuleRepository
        .findById(RecommendRuleEntity.SINGLETON_ID)
        .orElseGet(RecommendRuleService::defaultRuleNotPersisted);
  }

  private static RecommendRuleEntity defaultRuleNotPersisted() {
    RecommendRuleEntity e = new RecommendRuleEntity();
    e.setId(RecommendRuleEntity.SINGLETON_ID);
    e.setCityWeight(20);
    e.setAgeWeight(15);
    e.setPreferenceWeight(30);
    e.setBehaviorWeight(35);
    e.setVersion(1);
    return e;
  }

  public RecommendRuleView toView(RecommendRuleEntity e) {
    Integer v = e.getVersion();
    return new RecommendRuleView(
        e.getCityWeight(),
        e.getAgeWeight(),
        e.getPreferenceWeight(),
        e.getBehaviorWeight(),
        v != null ? v : 1);
  }

  @Transactional
  @Caching(
      evict = {
        @CacheEvict(cacheNames = "recommendRule", allEntries = true),
        @CacheEvict(cacheNames = "recommendations", allEntries = true)
      })
  public RecommendRuleView updateRules(RecommendRuleUpdateRequest req) {
    if (req.sum() != WEIGHT_SUM) {
      throw new IllegalArgumentException("四项权重之和必须等于 100，当前为 " + req.sum());
    }
    RecommendRuleEntity e =
        recommendRuleRepository
            .findById(RecommendRuleEntity.SINGLETON_ID)
            .orElseGet(
                () -> {
                  RecommendRuleEntity n = new RecommendRuleEntity();
                  n.setId(RecommendRuleEntity.SINGLETON_ID);
                  n.setVersion(0);
                  return n;
                });
    e.setCityWeight(req.cityWeight());
    e.setAgeWeight(req.ageWeight());
    e.setPreferenceWeight(req.preferenceWeight());
    e.setBehaviorWeight(req.behaviorWeight());
    int prev = e.getVersion() == null ? 0 : e.getVersion();
    e.setVersion(prev + 1);
    recommendRuleRepository.save(e);
    return toView(e);
  }
}
