package com.tour.repository;

import com.tour.entity.PassengerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PassengerRepository extends JpaRepository<PassengerEntity, Long> {

  void deleteByOrderId(Long orderId);

  long countByOrderId(Long orderId);
}
