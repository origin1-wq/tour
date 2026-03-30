package com.tour.config;

import com.tour.entity.ProductEntity;
import com.tour.entity.ProductStatus;
import com.tour.entity.RoleType;
import com.tour.entity.UserEntity;
import com.tour.entity.MerchantAuditStatus;
import com.tour.entity.MerchantEntity;
import com.tour.entity.RecommendRuleEntity;
import com.tour.repository.MerchantRepository;
import com.tour.repository.ProductRepository;
import com.tour.repository.RecommendRuleRepository;
import com.tour.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

@Configuration
public class DataInitializer {

  @Bean
  CommandLineRunner initData(
      UserRepository userRepository,
      ProductRepository productRepository,
      MerchantRepository merchantRepository,
      RecommendRuleRepository recommendRuleRepository,
      PasswordEncoder passwordEncoder,
      JdbcTemplate jdbcTemplate
  ) {
    return args -> {
      ensureAutoIncrementForMysql(jdbcTemplate, "users", "user_id");
      ensureAutoIncrementForMysql(jdbcTemplate, "products", "product_id");
      ensureAutoIncrementForMysql(jdbcTemplate, "orders", "order_id");
      ensureAutoIncrementForMysql(jdbcTemplate, "audit_logs", "log_id");
      ensureAutoIncrementForMysql(jdbcTemplate, "product_reviews", "review_id");
      ensureAutoIncrementForMysql(jdbcTemplate, "favorites", "id");
      ensureAutoIncrementForMysql(jdbcTemplate, "notifications", "id");
      ensureLongTextForMysql(jdbcTemplate, "products", "image_url");
      ensureProductImageUrlsColumns(jdbcTemplate);
      ensureLongTextForMysql(jdbcTemplate, "users", "avatar");
      ensureTagsColumnForMysql(jdbcTemplate);
      migrateOrderPendingToUnpaid(jdbcTemplate);

      try {
        ensureUser(userRepository, passwordEncoder, "admin", "admin123", "13800000001", RoleType.ADMIN);
        ensureUser(userRepository, passwordEncoder, "user", "user123", "13800000002", RoleType.USER);
        ensureUser(userRepository, passwordEncoder, "provider", "provider123", "13800000003", RoleType.PROVIDER);
        ensureUser(userRepository, passwordEncoder, "merchant", "merchant123", "13800000004", RoleType.MERCHANT);

        for (String un : List.of("provider", "merchant")) {
          userRepository
              .findByUsername(un)
              .ifPresent(
                  u -> {
                    if (!merchantRepository.existsById(u.getUserId())) {
                      MerchantEntity m = new MerchantEntity();
                      m.setMerchantId(u.getUserId());
                      m.setMerchantName(u.getUsername());
                      m.setPhone(u.getPhone() != null ? u.getPhone() : "—");
                      m.setStatus("ACTIVE");
                      m.setAuditStatus(MerchantAuditStatus.APPROVED);
                      merchantRepository.save(m);
                    }
                  });
        }

        if (!recommendRuleRepository.existsById(RecommendRuleEntity.SINGLETON_ID)) {
          RecommendRuleEntity r = new RecommendRuleEntity();
          r.setId(RecommendRuleEntity.SINGLETON_ID);
          r.setCityWeight(20);
          r.setAgeWeight(15);
          r.setPreferenceWeight(30);
          r.setBehaviorWeight(35);
          r.setVersion(1);
          recommendRuleRepository.save(r);
        }

        Optional<Long> defaultMerchantId = userRepository.findByUsername("merchant")
            .map(UserEntity::getUserId);
        if (defaultMerchantId.isEmpty()) {
          defaultMerchantId = userRepository.findByUsername("provider").map(UserEntity::getUserId);
        }

        if (productRepository.count() == 0 && defaultMerchantId.isPresent()) {
          Long mid = defaultMerchantId.get();
          productRepository.save(
              newProduct(
                  "三亚海岛自由行",
                  "海岛",
                  "三亚",
                  "海岛,海鲜,潜水,五星级酒店,亲子",
                  1999.0,
                  50,
                  "出发前3天可退",
                  ProductStatus.ON_SHELF,
                  mid));
          productRepository.save(
              newProduct(
                  "云南深度游",
                  "风光",
                  "丽江/大理",
                  "风光,民宿,徒步,摄影,慢旅行",
                  2599.0,
                  35,
                  "出发前5天可退",
                  ProductStatus.ON_SHELF,
                  mid));
          productRepository.save(
              newProduct(
                  "故宫文化之旅",
                  "文化",
                  "北京",
                  "文化,故宫,研学,亲子,一日游",
                  899.0,
                  100,
                  "出发前1天可退",
                  ProductStatus.PENDING,
                  mid));
        }

        // 历史数据：无 merchant_id 的产品挂到首个商户账号，避免无法下单
        if (defaultMerchantId.isPresent()) {
          Long mid = defaultMerchantId.get();
          for (ProductEntity p : productRepository.findAll()) {
            if (p.getMerchantId() == null) {
              p.setMerchantId(mid);
              productRepository.save(p);
            }
          }
        }
      } catch (Exception ignored) {
        // 初始化失败不阻断应用启动，避免接口整体不可用
      }
    };
  }

  private void ensureAutoIncrementForMysql(JdbcTemplate jdbcTemplate, String tableName, String idColumn) {
    try {
      jdbcTemplate.execute(
          "ALTER TABLE " + tableName + " MODIFY COLUMN " + idColumn + " BIGINT NOT NULL AUTO_INCREMENT"
      );
    } catch (Exception ignored) {
      // 表不存在或已是自增时忽略
    }
  }

  private void ensureLongTextForMysql(JdbcTemplate jdbcTemplate, String tableName, String columnName) {
    try {
      jdbcTemplate.execute(
          "ALTER TABLE " + tableName + " MODIFY COLUMN " + columnName + " LONGTEXT NULL"
      );
    } catch (Exception ignored) {
      // 列不存在或已是 longtext 时忽略
    }
  }

  private void ensureTagsColumnForMysql(JdbcTemplate jdbcTemplate) {
    try {
      jdbcTemplate.execute("ALTER TABLE products ADD COLUMN tags VARCHAR(500) NULL");
    } catch (Exception ignored) {
      // 列已存在或非 MySQL 时忽略
    }
  }

  /** 多图 image_urls、富文本 rich_description；历史单图 image_url 回填到 image_urls */
  private void ensureProductImageUrlsColumns(JdbcTemplate jdbcTemplate) {
    try {
      jdbcTemplate.execute("ALTER TABLE products ADD COLUMN image_urls LONGTEXT NULL");
    } catch (Exception ignored) {
    }
    try {
      jdbcTemplate.execute("ALTER TABLE products ADD COLUMN rich_description LONGTEXT NULL");
    } catch (Exception ignored) {
    }
    try {
      jdbcTemplate.execute(
          "UPDATE products SET image_urls = image_url WHERE (image_urls IS NULL OR image_urls = '') "
              + "AND image_url IS NOT NULL AND TRIM(image_url) <> ''");
    } catch (Exception ignored) {
    }
    ensureLongTextForMysql(jdbcTemplate, "products", "image_urls");
    ensureLongTextForMysql(jdbcTemplate, "products", "rich_description");
  }

  /** 历史订单状态 PENDING（旧版待支付）迁移为 UNPAID */
  private void migrateOrderPendingToUnpaid(JdbcTemplate jdbcTemplate) {
    try {
      jdbcTemplate.execute("UPDATE orders SET order_status = 'UNPAID' WHERE order_status = 'PENDING'");
    } catch (Exception ignored) {
      // 非 MySQL 或列值已迁移时忽略
    }
  }

  private void ensureUser(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      String username,
      String rawPassword,
      String phone,
      RoleType roleType
  ) {
    if (userRepository.existsByUsername(username)) {
      return;
    }
    UserEntity user = new UserEntity();
    user.setUsername(username);
    user.setPassword(passwordEncoder.encode(rawPassword));
    user.setPhone(phone);
    user.setRoleType(roleType);
    userRepository.save(user);
  }

  private ProductEntity newProduct(
      String name,
      String category,
      String destination,
      String tags,
      double price,
      int stock,
      String refundRule,
      ProductStatus status,
      Long merchantId
  ) {
    ProductEntity product = new ProductEntity();
    product.setProductName(name);
    product.setCategory(category);
    product.setDestination(destination);
    product.setTags(tags);
    product.setPrice(price);
    product.setStock(stock);
    product.setRefundRule(refundRule);
    product.setStatus(status);
    product.setMerchantId(merchantId);
    return product;
  }
}
