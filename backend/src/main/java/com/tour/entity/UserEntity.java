package com.tour.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class UserEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Column(name = "user_id")
  private Long userId;

  @Column(name = "username", nullable = false, unique = true, length = 50)
  private String username;

  @Column(name = "password", nullable = false)
  private String password;

  @Column(name = "phone", nullable = false, length = 20)
  private String phone;

  @Enumerated(EnumType.STRING)
  @Column(name = "role_type", nullable = false)
  private RoleType roleType;

  @Lob
  @Column(name = "avatar", columnDefinition = "LONGTEXT")
  private String avatar;

  @Column(name = "email", length = 100)
  private String email;

  @Column(name = "real_name", length = 50)
  private String realName;

  @Column(name = "gender", length = 10)
  private String gender;

  @Column(name = "id_card", length = 20)
  private String idCard;

  @Column(name = "company_name", length = 100)
  private String companyName;

  @Column(name = "address", length = 200)
  private String address;

  @Column(name = "contact_person", length = 50)
  private String contactPerson;

  /** 逗号分隔的旅游偏好标签，如：海岛,穷游,亲子 */
  @Column(name = "preferences", length = 500)
  private String preferences;

  /** 常驻城市，如：广州市 */
  @Column(name = "city", length = 80)
  private String city;

  /** 出生日期，用于推算年龄 */
  @Column(name = "birthday")
  private LocalDate birthday;

  /**
   * 出行偏好标签（逗号分隔），与 preferences 可并存；推荐算法优先使用本字段。
   */
  @Column(name = "travel_preferences", length = 500)
  private String travelPreferences;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  /** 密码哈希禁止序列化到 JSON，避免接口泄露 */
  @JsonIgnore
  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public RoleType getRoleType() {
    return roleType;
  }

  public void setRoleType(RoleType roleType) {
    this.roleType = roleType;
  }

  public String getAvatar() {
    return avatar;
  }

  public void setAvatar(String avatar) {
    this.avatar = avatar;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getRealName() {
    return realName;
  }

  public void setRealName(String realName) {
    this.realName = realName;
  }

  public String getGender() {
    return gender;
  }

  public void setGender(String gender) {
    this.gender = gender;
  }

  public String getIdCard() {
    return idCard;
  }

  public void setIdCard(String idCard) {
    this.idCard = idCard;
  }

  public String getCompanyName() {
    return companyName;
  }

  public void setCompanyName(String companyName) {
    this.companyName = companyName;
  }

  public String getAddress() {
    return address;
  }

  public void setAddress(String address) {
    this.address = address;
  }

  public String getContactPerson() {
    return contactPerson;
  }

  public void setContactPerson(String contactPerson) {
    this.contactPerson = contactPerson;
  }

  public String getPreferences() {
    return preferences;
  }

  public void setPreferences(String preferences) {
    this.preferences = preferences;
  }

  public String getCity() {
    return city;
  }

  public void setCity(String city) {
    this.city = city;
  }

  public LocalDate getBirthday() {
    return birthday;
  }

  public void setBirthday(LocalDate birthday) {
    this.birthday = birthday;
  }

  public String getTravelPreferences() {
    return travelPreferences;
  }

  public void setTravelPreferences(String travelPreferences) {
    this.travelPreferences = travelPreferences;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }
}
