package com.tour.entity;

import javax.persistence.*;

/**
 * 个性化推荐多维权重（单例行 id=1）：四项整数之和必须为 100，与热度分项独立叠加。
 */
@Entity
@Table(name = "recommend_rules")
public class RecommendRuleEntity {

  public static final long SINGLETON_ID = 1L;

  @Id
  @Column(name = "id")
  private Long id = SINGLETON_ID;

  @Column(name = "city_weight", nullable = false)
  private Integer cityWeight = 20;

  @Column(name = "age_weight", nullable = false)
  private Integer ageWeight = 15;

  @Column(name = "preference_weight", nullable = false)
  private Integer preferenceWeight = 30;

  @Column(name = "behavior_weight", nullable = false)
  private Integer behaviorWeight = 35;

  /** 每次管理员发布新规则时递增 */
  @Column(name = "version", nullable = false)
  private Integer version = 1;

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Integer getCityWeight() {
    return cityWeight;
  }

  public void setCityWeight(Integer cityWeight) {
    this.cityWeight = cityWeight;
  }

  public Integer getAgeWeight() {
    return ageWeight;
  }

  public void setAgeWeight(Integer ageWeight) {
    this.ageWeight = ageWeight;
  }

  public Integer getPreferenceWeight() {
    return preferenceWeight;
  }

  public void setPreferenceWeight(Integer preferenceWeight) {
    this.preferenceWeight = preferenceWeight;
  }

  public Integer getBehaviorWeight() {
    return behaviorWeight;
  }

  public void setBehaviorWeight(Integer behaviorWeight) {
    this.behaviorWeight = behaviorWeight;
  }

  public Integer getVersion() {
    return version;
  }

  public void setVersion(Integer version) {
    this.version = version;
  }
}
