package com.tour.controller;

import com.tour.audit.LogAction;
import com.tour.entity.*;
import com.tour.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

@RestController
@RequestMapping("/api/merchants")
public class MerchantController {
  private final MerchantRepository merchantRepository;
  private final ProductRepository productRepository;
  private final OrderRepository orderRepository;
  private final UserRepository userRepository;

  @Value("${app.upload.dir:uploads}")
  private String uploadDir;

  public MerchantController(MerchantRepository merchantRepository, ProductRepository productRepository,
      OrderRepository orderRepository, UserRepository userRepository) {
    this.merchantRepository = merchantRepository;
    this.productRepository = productRepository;
    this.orderRepository = orderRepository;
    this.userRepository = userRepository;
  }

  @GetMapping
  ResponseEntity<?> list(HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }

    List<MerchantEntity> merchants = new ArrayList<>();
    if (user.getRoleType() == RoleType.ADMIN) {
      merchants = merchantRepository.findAll();
    } else if (user.getRoleType() == RoleType.MERCHANT || user.getRoleType() == RoleType.PROVIDER) {
      Optional<MerchantEntity> merchantOpt = merchantRepository.findById(user.getUserId());
      merchantOpt.ifPresent(merchants::add);
    } else {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限访问"));
    }

    return ResponseEntity.ok(merchants);
  }

  @PostMapping
  @LogAction("CREATE_MERCHANT")
  ResponseEntity<?> create(@Valid @RequestBody Map<String, Object> merchantData, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null || user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限创建商户"));
    }

    Object midObj = merchantData.get("merchantId");
    if (midObj == null) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(Map.of("message", "创建商户必须指定 merchantId（对应商户用户 userId）"));
    }
    long merchantUserId = ((Number) midObj).longValue();
    if (userRepository.findById(merchantUserId).isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "merchantId 对应的用户不存在"));
    }

    MerchantEntity merchant = new MerchantEntity();
    merchant.setMerchantId(merchantUserId);
    merchant.setMerchantName((String) merchantData.get("merchantName"));
    merchant.setContactPerson((String) merchantData.get("contactPerson"));
    merchant.setPhone((String) merchantData.get("phone"));
    merchant.setEmail((String) merchantData.get("email"));
    merchant.setAddress((String) merchantData.get("address"));
    merchant.setBusinessLicense((String) merchantData.get("businessLicense"));
    merchant.setStatus("ACTIVE");
    merchant.setAuditStatus(MerchantAuditStatus.APPROVED);
    merchantRepository.save(merchant);

    return ResponseEntity.ok(Map.of("message", "商户创建成功", "merchant", merchant));
  }

  @PutMapping("/{id}")
  @LogAction("UPDATE_MERCHANT")
  ResponseEntity<?> update(@PathVariable long id, @Valid @RequestBody Map<String, Object> merchantData,
                       HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null || user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限更新商户"));
    }

    Optional<MerchantEntity> merchantOpt = merchantRepository.findById(id);
    if (merchantOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    MerchantEntity merchant = merchantOpt.get();
    if (merchantData.containsKey("merchantName")) {
      merchant.setMerchantName((String) merchantData.get("merchantName"));
    }
    if (merchantData.containsKey("contactPerson")) {
      merchant.setContactPerson((String) merchantData.get("contactPerson"));
    }
    if (merchantData.containsKey("phone")) {
      merchant.setPhone((String) merchantData.get("phone"));
    }
    if (merchantData.containsKey("email")) {
      merchant.setEmail((String) merchantData.get("email"));
    }
    if (merchantData.containsKey("address")) {
      merchant.setAddress((String) merchantData.get("address"));
    }
    if (merchantData.containsKey("businessLicense")) {
      merchant.setBusinessLicense((String) merchantData.get("businessLicense"));
    }
    if (merchantData.containsKey("status")) {
      merchant.setStatus((String) merchantData.get("status"));
    }
    if (merchantData.containsKey("auditStatus")) {
      String as = (String) merchantData.get("auditStatus");
      if (as != null) {
        merchant.setAuditStatus(MerchantAuditStatus.valueOf(as.trim().toUpperCase()));
      }
    }
    if (merchantData.containsKey("licenseUrl")) {
      merchant.setLicenseUrl((String) merchantData.get("licenseUrl"));
    }
    merchantRepository.save(merchant);

    return ResponseEntity.ok(Map.of("message", "商户更新成功", "merchant", merchant));
  }

  /**
   * 上传营业执照图片；保存到本地目录并写入 licenseUrl，提交后审核状态为待审核。
   */
  @PostMapping(value = "/qualifications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @LogAction("UPLOAD_MERCHANT_LICENSE")
  ResponseEntity<?> uploadQualification(@RequestParam("file") MultipartFile file, HttpServletRequest request)
      throws IOException {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }
    if (user.getRoleType() != RoleType.MERCHANT && user.getRoleType() != RoleType.PROVIDER) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "仅商户或服务提供商可上传资质"));
    }
    if (file == null || file.isEmpty()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "请选择文件"));
    }
    String ct = file.getContentType();
    if (ct == null
        || !(ct.startsWith("image/jpeg")
            || ct.startsWith("image/png")
            || ct.startsWith("image/webp")
            || ct.startsWith("image/gif"))) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "仅支持 jpg、png、webp、gif 图片"));
    }
    if (file.getSize() > 5 * 1024 * 1024) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "文件大小不能超过 5MB"));
    }

    MerchantEntity merchant = ensureMerchantProfile(user);

    String original = file.getOriginalFilename();
    String ext = ".jpg";
    if (original != null && original.contains(".")) {
      ext = original.substring(original.lastIndexOf('.')).toLowerCase(Locale.ROOT);
      if (ext.length() > 8) {
        ext = ".jpg";
      }
    }
    String fileName = user.getUserId() + "-" + UUID.randomUUID() + ext;

    Path base = Path.of(uploadDir).toAbsolutePath().normalize();
    Path licensesDir = base.resolve("licenses");
    Files.createDirectories(licensesDir);
    Path target = licensesDir.resolve(fileName);
    try (InputStream in = file.getInputStream()) {
      Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
    }

    String publicPath = "/api/uploads/licenses/" + fileName;
    merchant.setLicenseUrl(publicPath);
    merchant.setAuditStatus(MerchantAuditStatus.PENDING);
    merchantRepository.save(merchant);

    return ResponseEntity.ok(
        Map.of(
            "message",
            "上传成功，请等待平台审核",
            "licenseUrl",
            publicPath,
            "auditStatus",
            merchant.getAuditStatus().name()));
  }

  private MerchantEntity ensureMerchantProfile(UserEntity user) {
    Optional<MerchantEntity> opt = merchantRepository.findById(user.getUserId());
    if (opt.isPresent()) {
      return opt.get();
    }
    MerchantEntity m = new MerchantEntity();
    m.setMerchantId(user.getUserId());
    m.setMerchantName(user.getUsername() != null ? user.getUsername() : "商户");
    m.setPhone(user.getPhone() != null ? user.getPhone() : "—");
    m.setStatus("ACTIVE");
    m.setAuditStatus(MerchantAuditStatus.APPROVED);
    return merchantRepository.save(m);
  }

  @DeleteMapping("/{id}")
  @LogAction("DELETE_MERCHANT")
  ResponseEntity<?> delete(@PathVariable long id, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null || user.getRoleType() != RoleType.ADMIN) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限删除商户"));
    }

    if (merchantRepository.existsById(id)) {
      merchantRepository.deleteById(id);

      return ResponseEntity.ok(Map.of("message", "商户删除成功"));
    }
    return ResponseEntity.notFound().build();
  }

  @GetMapping("/{id}/revenue")
  ResponseEntity<?> getRevenue(@PathVariable long id, HttpServletRequest request) {
    UserEntity user = (UserEntity) request.getAttribute("currentUser");
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "未登录"));
    }

    Optional<MerchantEntity> merchantOpt = merchantRepository.findById(id);
    if (merchantOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "商户不存在"));
    }

    MerchantEntity merchant = merchantOpt.get();
    if (!merchant.getMerchantId().equals(user.getUserId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "无权限查看此商户的收入"));
    }

    List<OrderEntity> orders = orderRepository.findByMerchantId(id);
    Double totalRevenue = orders.stream()
        .mapToDouble(OrderEntity::getTotalAmount)
        .sum();

    return ResponseEntity.ok(Map.of(
        "merchantId", merchant.getMerchantId(),
        "merchantName", merchant.getMerchantName(),
        "orderCount", orders.size(),
        "totalRevenue", totalRevenue
    ));
  }
}
