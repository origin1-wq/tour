package com.tour.repository;

import com.tour.entity.RecommendRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RecommendRuleRepository extends JpaRepository<RecommendRuleEntity, Long> {}
