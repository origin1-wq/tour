package com.tour.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "merchants")
public class MerchantEntity {
  /** 与对应商户用户 user_id 一致，由业务层显式赋值 */
  @Id
  @Column(name = "merchant_id")
  private Long merchantId;

  @Column(name = "merchant_name", nullable = false, length = 100)
  private String merchantName;

  @Column(name = "contact_person", length = 50)
  private String contactPerson;

  @Column(name = "phone", nullable = false, length = 20)
  private String phone;

  @Column(name = "email", length = 100)
  private String email;

  @Column(name = "address", length = 200)
  private String address;

  @Column(name = "business_license", length = 100)
  private String businessLicense;

  /** 营业执照图片访问路径（相对站点，如 /api/uploads/licenses/xxx.jpg） */
  @Column(name = "license_url", length = 1024)
  private String licenseUrl;

  @Enumerated(EnumType.STRING)
  @Column(name = "audit_status", nullable = false, length = 20)
  private MerchantAuditStatus auditStatus = MerchantAuditStatus.APPROVED;

  @Column(name = "status", nullable = false)
  private String status;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  @PrePersist
  protected void onMerchantCreate() {
    if (createdAt == null) {
      createdAt = LocalDateTime.now();
    }
    if (auditStatus == null) {
      auditStatus = MerchantAuditStatus.APPROVED;
    }
  }

  public Long getMerchantId() {
    return merchantId;
  }

  public void setMerchantId(Long merchantId) {
    this.merchantId = merchantId;
  }

  public String getMerchantName() {
    return merchantName;
  }

  public void setMerchantName(String merchantName) {
    this.merchantName = merchantName;
  }

  public String getContactPerson() {
    return contactPerson;
  }

  public void setContactPerson(String contactPerson) {
    this.contactPerson = contactPerson;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getAddress() {
    return address;
  }

  public void setAddress(String address) {
    this.address = address;
  }

  public String getBusinessLicense() {
    return businessLicense;
  }

  public void setBusinessLicense(String businessLicense) {
    this.businessLicense = businessLicense;
  }

  public String getLicenseUrl() {
    return licenseUrl;
  }

  public void setLicenseUrl(String licenseUrl) {
    this.licenseUrl = licenseUrl;
  }

  public MerchantAuditStatus getAuditStatus() {
    return auditStatus;
  }

  public void setAuditStatus(MerchantAuditStatus auditStatus) {
    this.auditStatus = auditStatus;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }
}
