package com.tour.entity;

public enum OrderStatus {
  /** 待支付（下单后需在有效期内完成支付） */
  UNPAID,
  PAID,
  CANCELLED,
  COMPLETED,
  REFUNDING,
  REFUNDED
}
