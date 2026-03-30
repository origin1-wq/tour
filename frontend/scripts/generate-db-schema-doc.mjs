/**
 * 根据 JPA 实体汇总生成数据库表结构 Word 文档（.docx）
 * 运行：npm run docs:db（在 frontend 目录）
 */
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'
import {
  Document,
  Packer,
  Paragraph,
  TextRun,
  Table,
  TableRow,
  TableCell,
  WidthType,
  HeadingLevel,
  AlignmentType,
  BorderStyle
} from 'docx'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const outDir = path.resolve(__dirname, '../../docs')
const outFile = path.join(outDir, '数据库表结构及关联说明.docx')

/** @type {{ table: string, title: string, pk: string, unique?: string[], columns: { name: string, type: string, length?: string, nullable: string, extra?: string }[] }[]} */
const tables = [
  {
    table: 'users',
    title: '用户表',
    pk: 'user_id',
    columns: [
      { name: 'user_id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'username', type: 'VARCHAR', length: '50', nullable: '否', extra: '唯一' },
      { name: 'password', type: 'VARCHAR', length: '255', nullable: '否', extra: '密码哈希（JPA 未标长度，常见映射）' },
      { name: 'phone', type: 'VARCHAR', length: '20', nullable: '否', extra: '' },
      { name: 'role_type', type: 'VARCHAR', length: '20', nullable: '否', extra: '枚举：ADMIN/USER/MERCHANT/PROVIDER 等' },
      { name: 'avatar', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'email', type: 'VARCHAR', length: '100', nullable: '是', extra: '' },
      { name: 'real_name', type: 'VARCHAR', length: '50', nullable: '是', extra: '' },
      { name: 'gender', type: 'VARCHAR', length: '10', nullable: '是', extra: '' },
      { name: 'id_card', type: 'VARCHAR', length: '20', nullable: '是', extra: '' },
      { name: 'company_name', type: 'VARCHAR', length: '100', nullable: '是', extra: '' },
      { name: 'address', type: 'VARCHAR', length: '200', nullable: '是', extra: '' },
      { name: 'contact_person', type: 'VARCHAR', length: '50', nullable: '是', extra: '' },
      { name: 'preferences', type: 'VARCHAR', length: '500', nullable: '是', extra: '' },
      { name: 'city', type: 'VARCHAR', length: '80', nullable: '是', extra: '常驻城市' },
      { name: 'birthday', type: 'DATE', nullable: '是', extra: '' },
      { name: 'travel_preferences', type: 'VARCHAR', length: '500', nullable: '是', extra: '' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'merchants',
    title: '商户表',
    pk: 'merchant_id',
    columns: [
      { name: 'merchant_id', type: 'BIGINT', nullable: '否', extra: '主键，与 users.user_id 一致（业务赋值）' },
      { name: 'merchant_name', type: 'VARCHAR', length: '100', nullable: '否', extra: '' },
      { name: 'contact_person', type: 'VARCHAR', length: '50', nullable: '是', extra: '' },
      { name: 'phone', type: 'VARCHAR', length: '20', nullable: '否', extra: '' },
      { name: 'email', type: 'VARCHAR', length: '100', nullable: '是', extra: '' },
      { name: 'address', type: 'VARCHAR', length: '200', nullable: '是', extra: '' },
      { name: 'business_license', type: 'VARCHAR', length: '100', nullable: '是', extra: '' },
      { name: 'license_url', type: 'VARCHAR', length: '1024', nullable: '是', extra: '营业执照图片路径' },
      {
        name: 'audit_status',
        type: 'VARCHAR',
        length: '20',
        nullable: '否',
        extra: 'PENDING/APPROVED/REJECTED'
      },
      { name: 'status', type: 'VARCHAR', length: '255', nullable: '否', extra: '如 ACTIVE（JPA 未标长度）' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'products',
    title: '产品表',
    pk: 'product_id',
    columns: [
      { name: 'product_id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'product_name', type: 'VARCHAR', length: '100', nullable: '否', extra: '' },
      { name: 'category', type: 'VARCHAR', length: '50', nullable: '是', extra: '' },
      { name: 'destination', type: 'VARCHAR', length: '120', nullable: '是', extra: '' },
      { name: 'destination_city', type: 'VARCHAR', length: '80', nullable: '是', extra: '' },
      { name: 'target_age_group', type: 'VARCHAR', length: '40', nullable: '是', extra: '' },
      { name: 'product_tags', type: 'VARCHAR', length: '500', nullable: '是', extra: '' },
      { name: 'tags', type: 'VARCHAR', length: '500', nullable: '是', extra: '' },
      { name: 'price', type: 'DOUBLE', nullable: '否', extra: '' },
      { name: 'stock', type: 'INT', nullable: '否', extra: '' },
      { name: 'refund_rule', type: 'VARCHAR', length: '200', nullable: '是', extra: '' },
      { name: 'status', type: 'VARCHAR', length: '20', nullable: '否', extra: 'ProductStatus 枚举' },
      { name: 'image_url', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'image_urls', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'rich_description', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'merchant_id', type: 'BIGINT', nullable: '是', extra: '逻辑关联 users.user_id（商户）' },
      { name: 'average_rating', type: 'DOUBLE', nullable: '是', extra: '' },
      { name: 'review_count', type: 'INT', nullable: '是', extra: '' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'orders',
    title: '订单表',
    pk: 'order_id',
    columns: [
      { name: 'order_id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'user_id', type: 'BIGINT', nullable: '否', extra: '关联 users.user_id' },
      { name: 'product_id', type: 'BIGINT', nullable: '否', extra: '关联 products.product_id' },
      { name: 'quantity', type: 'INT', nullable: '否', extra: '' },
      { name: 'total_amount', type: 'DOUBLE', nullable: '否', extra: '' },
      { name: 'order_status', type: 'VARCHAR', length: '20', nullable: '否', extra: 'OrderStatus 枚举' },
      { name: 'merchant_id', type: 'BIGINT', nullable: '是', extra: '关联商户用户' },
      { name: 'travel_date', type: 'DATE', nullable: '是', extra: '' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'passengers',
    title: '订单出行人表',
    pk: 'id',
    columns: [
      { name: 'id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'order_id', type: 'BIGINT', nullable: '否', extra: '关联 orders.order_id' },
      { name: 'real_name', type: 'VARCHAR', length: '50', nullable: '否', extra: '' },
      { name: 'id_card', type: 'VARCHAR', length: '32', nullable: '否', extra: '' }
    ]
  },
  {
    table: 'product_reviews',
    title: '产品评价表',
    pk: 'review_id',
    unique: ['order_id（唯一）'],
    columns: [
      { name: 'review_id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'product_id', type: 'BIGINT', nullable: '否', extra: '关联 products' },
      { name: 'user_id', type: 'BIGINT', nullable: '否', extra: '关联 users' },
      { name: 'order_id', type: 'BIGINT', nullable: '否', extra: '关联 orders，唯一（一单一评）' },
      { name: 'rating', type: 'INT', nullable: '否', extra: '1–5' },
      { name: 'comment', type: 'VARCHAR', length: '2000', nullable: '是', extra: '' },
      { name: 'is_appended', type: 'TINYINT/BOOLEAN', nullable: '否', extra: '是否已追评' },
      { name: 'append_comment', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'append_images', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'appended_at', type: 'DATETIME', nullable: '是', extra: '' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'favorites',
    title: '收藏表',
    pk: 'id',
    unique: ['(user_id, product_id) 联合唯一'],
    columns: [
      { name: 'id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'user_id', type: 'BIGINT', nullable: '否', extra: '关联 users' },
      { name: 'product_id', type: 'BIGINT', nullable: '否', extra: '关联 products' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'notifications',
    title: '消息通知表',
    pk: 'id',
    columns: [
      { name: 'id', type: 'BIGINT', nullable: '否', extra: '主键，自增（IDENTITY）' },
      { name: 'user_id', type: 'BIGINT', nullable: '否', extra: '关联 users' },
      { name: 'title', type: 'VARCHAR', length: '200', nullable: '否', extra: '' },
      { name: 'content', type: 'LONGTEXT', nullable: '是', extra: '' },
      { name: 'is_read', type: 'TINYINT/BOOLEAN', nullable: '否', extra: '' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'view_history',
    title: '浏览足迹表',
    pk: 'id',
    unique: ['(user_id, product_id) 联合唯一'],
    columns: [
      { name: 'id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'user_id', type: 'BIGINT', nullable: '否', extra: '关联 users' },
      { name: 'product_id', type: 'BIGINT', nullable: '否', extra: '关联 products' },
      { name: 'viewed_at', type: 'DATETIME', nullable: '否', extra: '' },
      { name: 'view_count', type: 'INT', nullable: '否', extra: '累计浏览次数' }
    ]
  },
  {
    table: 'audit_logs',
    title: '审计日志表',
    pk: 'log_id',
    columns: [
      { name: 'log_id', type: 'BIGINT', nullable: '否', extra: '主键，自增' },
      { name: 'user_id', type: 'BIGINT', nullable: '是', extra: '操作者用户，可空' },
      { name: 'actor', type: 'VARCHAR', length: '100', nullable: '否', extra: '操作者展示名' },
      { name: 'action', type: 'VARCHAR', length: '80', nullable: '否', extra: '' },
      { name: 'detail', type: 'VARCHAR', length: '2000', nullable: '是', extra: '' },
      { name: 'created_at', type: 'DATETIME', nullable: '是', extra: '' }
    ]
  },
  {
    table: 'recommend_rules',
    title: '推荐权重规则表（单行配置）',
    pk: 'id（固定为 1）',
    columns: [
      { name: 'id', type: 'BIGINT', nullable: '否', extra: '主键，固定值 1' },
      { name: 'city_weight', type: 'INT', nullable: '否', extra: '城市维度权重' },
      { name: 'age_weight', type: 'INT', nullable: '否', extra: '年龄维度权重' },
      { name: 'preference_weight', type: 'INT', nullable: '否', extra: '偏好维度权重' },
      { name: 'behavior_weight', type: 'INT', nullable: '否', extra: '行为维度权重' },
      { name: 'version', type: 'INT', nullable: '否', extra: '规则版本号' }
    ]
  }
]

/** 全部物理表名（与 JPA @Table 一致，共 11 张） */
const TABLE_INVENTORY = [
  ['audit_logs', '审计日志'],
  ['favorites', '用户收藏'],
  ['merchants', '商户资质与资料'],
  ['notifications', '站内消息通知'],
  ['orders', '旅游订单'],
  ['passengers', '订单出行人'],
  ['product_reviews', '产品评价与追评'],
  ['products', '旅游产品'],
  ['recommend_rules', '推荐引擎权重（单行）'],
  ['users', '系统用户'],
  ['view_history', '用户浏览足迹']
]

const tableInventoryParagraphs = [
  new Paragraph({
    text: '数据表清单（共 11 张）',
    heading: HeadingLevel.HEADING_1,
    spacing: { after: 160 }
  }),
  new Paragraph({
    children: [
      new TextRun({
        text:
          '下表为库中全部业务表，与包 com.tour.entity 下 11 个 @Entity 一一对应；后文「二、各表字段」按表分节，均含主键、类型、长度/精度、可空与说明。',
        size: 20,
        color: '333333'
      })
    ],
    spacing: { after: 120 }
  }),
  new Paragraph({
    children: [
      new TextRun({
        text: TABLE_INVENTORY.map((r, i) => `${i + 1}. ${r[0]} — ${r[1]}`).join('\n'),
        size: 22
      })
    ],
    spacing: { after: 300 }
  })
]

const relationshipParagraphs = [
  new Paragraph({
    text: '一、表间关联关系（逻辑外键；是否建物理 FK 视部署而定）',
    heading: HeadingLevel.HEADING_1,
    spacing: { after: 200 }
  }),
  new Paragraph({
    children: [
      new TextRun({
        text:
          '1. users ← orders：orders.user_id → users.user_id（多订单属于一用户）。\n' +
            '2. products ← orders：orders.product_id → products.product_id。\n' +
            '3. users / 商户角色 ← products：products.merchant_id → users.user_id（商户发布产品）。\n' +
            '4. merchants：merchant_id 与对应商户用户 user_id 一致（一对一业务关系）。\n' +
            '5. orders ← passengers：passengers.order_id → orders.order_id（一单多名出行人）。\n' +
            '6. product_reviews：product_id、user_id、order_id 分别关联 products、users、orders；order_id 唯一约束保证一单一评。\n' +
            '7. favorites：user_id + product_id 联合唯一，关联 users 与 products。\n' +
            '8. notifications.user_id → users.user_id。\n' +
            '9. view_history：user_id + product_id 联合唯一，关联 users 与 products。\n' +
            '10. audit_logs.user_id → users.user_id（可空）。\n' +
            '11. recommend_rules：单表单行（id=1），供推荐引擎读取权重。',
        break: 1
      })
    ],
    spacing: { after: 400 }
  })
]

function cell(text, opts = {}) {
  return new TableCell({
    children: [new Paragraph({ children: [new TextRun({ text: String(text), ...opts })] })],
    margins: { top: 80, bottom: 80, left: 120, right: 120 }
  })
}

function buildTableSection(t) {
  const rows = [
    new TableRow({
      children: [
        cell('字段名', { bold: true }),
        cell('数据类型', { bold: true }),
        cell('长度/精度', { bold: true }),
        cell('可空', { bold: true }),
        cell('说明', { bold: true })
      ]
    })
  ]
  for (const c of t.columns) {
    rows.push(
      new TableRow({
        children: [
          cell(c.name),
          cell(c.type),
          cell(c.length ?? '—'),
          cell(c.nullable),
          cell(c.extra || '—')
        ]
      })
    )
  }
  const uniq = t.unique?.length ? `唯一约束：${t.unique.join('；')}` : '无额外唯一约束（除主键外）'
  return [
    new Paragraph({
      text: `${t.title}（${t.table}）`,
      heading: HeadingLevel.HEADING_2,
      spacing: { before: 240, after: 120 }
    }),
    new Paragraph({
      children: [
        new TextRun({ text: `主键：${t.pk}`, italics: true }),
        new TextRun({ text: '    |    ', break: 0 }),
        new TextRun({ text: uniq, italics: true })
      ],
      spacing: { after: 160 }
    }),
    new Table({
      width: { size: 100, type: WidthType.PERCENTAGE },
      rows,
      borders: {
        top: { style: BorderStyle.SINGLE, size: 1, color: 'CCCCCC' },
        bottom: { style: BorderStyle.SINGLE, size: 1, color: 'CCCCCC' },
        left: { style: BorderStyle.SINGLE, size: 1, color: 'CCCCCC' },
        right: { style: BorderStyle.SINGLE, size: 1, color: 'CCCCCC' },
        insideHorizontal: { style: BorderStyle.SINGLE, size: 1, color: 'DDDDDD' },
        insideVertical: { style: BorderStyle.SINGLE, size: 1, color: 'DDDDDD' }
      }
    }),
    new Paragraph({ text: '', spacing: { after: 200 } })
  ]
}

const doc = new Document({
  sections: [
    {
      properties: {},
      children: [
        new Paragraph({
          text: 'Tour 旅游推荐系统 — 数据库表结构及关联说明',
          heading: HeadingLevel.TITLE,
          alignment: AlignmentType.CENTER,
          spacing: { after: 400 }
        }),
        new Paragraph({
          children: [
            new TextRun({
              text: `生成说明：本文档依据后端 JPA 实体（com.tour.entity）整理，MySQL 实际类型可能因 Hibernate ddl-auto 与方言略有差异；LONGTEXT、DATETIME 等与 MySQL 8 一致。标量类型（BIGINT/INT/DOUBLE 等）无「长度」列时填「—」。`,
              size: 20,
              color: '666666'
            })
          ],
          spacing: { after: 300 }
        }),
        ...tableInventoryParagraphs,
        ...relationshipParagraphs,
        new Paragraph({
          text: '二、各表字段明细（主键 · 类型 · 长度 · 可空）',
          heading: HeadingLevel.HEADING_1,
          spacing: { before: 200, after: 200 }
        }),
        ...tables.flatMap(buildTableSection)
      ]
    }
  ]
})

fs.mkdirSync(outDir, { recursive: true })
const buffer = await Packer.toBuffer(doc)
try {
  fs.writeFileSync(outFile, buffer)
  console.log('已生成：', outFile)
} catch (err) {
  if (err && err.code === 'EBUSY') {
    const alt = path.join(outDir, '数据库表结构及关联说明_最新.docx')
    fs.writeFileSync(alt, buffer)
    console.warn('主文件被占用（可能正用 Word 打开），已写入：', alt)
    console.warn('请关闭 Word 后删除或覆盖：', outFile)
  } else {
    throw err
  }
}
