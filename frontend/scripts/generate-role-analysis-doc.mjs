/**
 * 按管理员 / 商家 / 用户 三角色输出页面、接口与功能点 Word 文档
 * 运行：npm run docs:roles（在 frontend 目录）
 */
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'
import { Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType } from 'docx'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const outDir = path.resolve(__dirname, '../../docs')
const outFile = path.join(outDir, '系统角色功能与接口分析（管理员·商家·用户）.docx')

function p(text, opts = {}) {
  return new Paragraph({
    children: [new TextRun({ text, size: opts.size ?? 22, ...opts })],
    spacing: { after: opts.after ?? 120, line: 276 },
    ...(opts.heading != null ? { heading: opts.heading } : {})
  })
}

function bullets(lines, title = null) {
  const out = []
  if (title) out.push(p(title, { bold: true, after: 80 }))
  for (const line of lines) {
    out.push(
      new Paragraph({
        children: [new TextRun({ text: '• ' + line, size: 22 })],
        spacing: { after: 100 },
        indent: { left: 360 }
      })
    )
  }
  return out
}

const children = [
  new Paragraph({
    text: '在线旅游产品推荐系统',
    heading: HeadingLevel.TITLE,
    alignment: AlignmentType.CENTER,
    spacing: { after: 200 }
  }),
  new Paragraph({
    text: '角色功能、页面与接口分析（管理员 / 商家 / 用户）',
    heading: HeadingLevel.HEADING_1,
    alignment: AlignmentType.CENTER,
    spacing: { after: 400 }
  }),
  p(
    '说明：本文档基于前端路由（Vue Router）、侧边栏菜单、各视图组件及后端 Controller（REST，前缀均为 /api）梳理。实际权限以服务端校验为准；表中「商家」包含 MERCHANT 与 PROVIDER 两种角色（代码中合称商户/服务商）。',
    { size: 20, color: '555555', after: 300 }
  ),

  p('一、管理员（ADMIN）', { heading: HeadingLevel.HEADING_1, bold: true, after: 200 }),
  p('1.1 角色说明', { heading: HeadingLevel.HEADING_2, after: 160 }),
  p(
    '管理员负责全站用户与产品生命周期、订单监控与退款审核、审计日志查看、推荐引擎权重配置等。登录后访问根路径「/」会重定向至 /admin/dashboard。',
    { after: 200 }
  ),
  p('1.2 可访问页面（路由与视图）', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '/admin/dashboard — AdminDashboard.vue：数据看板（全站用户数、订单数、营收、订单趋势折线图；仅 ADMIN 调用 stats/dashboard 返回 adminDashboard 数据）。',
      '/products — ProductQueryView.vue：产品大厅（与普通用户共用高级搜索、产品卡片、详情侧栏；管理员可浏览全站上架逻辑由后端列表过滤决定）。',
      '/admin/products — ProductManage.vue：产品管理（全量产品 CRUD、指定商户归属 merchantId、审核上架 productApi.audit）。',
      '/orders — OrderView.vue：全部订单列表（与普通用户界面同组件但含管理员操作：编辑订单状态、删除订单；含审计日志卡片仅管理员可见）。',
      '/admin/orders — OrderManage.vue：订单监控（退款审批、代付演示等；含用户代评价入口等扩展）。',
      '/users — UserManageView.vue：用户管理（增删改查用户、角色分配）。',
      '/admin/logs — AuditView.vue：操作日志分页列表（auditApi.list）。',
      '/admin/recommend-rules — RecommendRulesView.vue：推荐引擎四维权重滑块配置（getRules / updateRules，和为 100）。',
      '/notifications — NotificationsView.vue：消息中心（未读数、标记已读）。',
      '/profile — ProfileView.vue：个人中心（管理员自身资料；无商户资质上传区块）。'
    ],
    '页面清单：'
  ),
  p('1.3 主要调用接口（REST）', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '认证：POST /api/auth/login、register（仅注册页使用）。',
      '统计：GET /api/stats/dashboard（返回管理员全站指标）。',
      '用户：GET /api/users（列表）、POST /api/users（创建）、PUT/DELETE /api/users/{id}；GET /api/users/me、POST /api/users/updateProfile（自身资料）。',
      '产品：GET /api/products（全量/按角色过滤）、GET /api/products/search、GET /api/products/{id}、POST/PUT/DELETE /api/products、PUT /api/products/{id}/audit?status=（审核上下架）；创建时可指定 merchantId。',
      '订单：GET /api/orders（全量）、PUT /api/orders/{id}（改状态）、DELETE /api/orders/{id}、PUT /api/orders/{id}/refund?approve=（退款处理）等。',
      '审计：GET /api/audits?page&size。',
      '推荐规则：GET/PUT /api/recommendations/rules（仅管理员）。',
      '消息：GET /api/notifications、PUT /api/notifications/{id}/read、PUT /api/notifications/read-all。',
      '评价：可查看全站评价数据需经产品/订单接口间接访问；商户管理不直接依赖评价写入。'
    ],
    '接口清单：'
  ),
  p('1.4 功能点摘要', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '全站数据可视化：总用户、总订单、总营收、订单量趋势。',
      '产品全生命周期：创建/编辑/删除、归属商户、审核 PENDING→ON_SHELF/OFF_SHELF。',
      '用户账号管理：UserManageView 拉取 GET /users，创建/编辑/删除用户；可筛选商户账号供产品挂靠。',
      '订单监控与退款：OrderManage 与 OrderView 中管理员可改订单状态、删除订单；OrderManage 侧重退款审批与监控场景。',
      '安全审计：AuditView 分页拉取 GET /audits，查看操作者、动作、明细与时间。',
      '推荐策略：RecommendRulesView 读取/发布四维权重（和为 100），写入 recommend_rules 并清空推荐缓存。',
      '消息：NotificationsView 与通知接口，未读角标在 MainLayout 头部铃铛。'
    ],
    '功能点：'
  ),
  p('1.5 与其它角色的差异', { heading: HeadingLevel.HEADING_2, after: 160 }),
  p(
    '管理员在 ProductQueryView 浏览产品大厅时，列表接口仍按角色过滤；在 ProductManage 可见全部状态与 merchantId。不能使用商户专属 merchantList 工作台接口作为业务主路径（可用但不作为菜单入口）。',
    { after: 200 }
  ),

  p('二、商家（MERCHANT / PROVIDER）', { heading: HeadingLevel.HEADING_1, bold: true, after: 200 }),
  p('2.1 角色说明', { heading: HeadingLevel.HEADING_2, after: 160 }),
  p(
    '商户/服务商可维护自有产品、处理本商户订单、查看经营数据；不可访问 C 端「产品大厅」独立路由与「我的订单」用户视图——路由会将 /products、/orders 重定向到 /provider/products、/provider/orders。登录后首页「/」重定向至 /provider/dashboard。',
    { after: 200 }
  ),
  p('2.2 可访问页面', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '/provider/dashboard — AdminDashboard.vue（与管理员共用组件）：stats/dashboard 返回 merchantDashboard（商户订单数、营收、趋势等）。',
      '/provider/products — ProviderProducts.vue：我的产品（productApi.merchantList 含库存告警 stockWarnCount、列表行库存 < 阈值标红；merchantApi.list 控制资质 REJECTED 时禁用「新增产品」；富文本行程、轮播图 Base64 等）。',
      '/provider/orders — ProviderOrders.vue：订单处理（本商户订单列表、收入统计 orderApi.statsRevenue、ECharts 趋势与饼图、订单状态编辑等）。',
      '/notifications — 消息中心。',
      '/profile — ProfileView.vue：个人中心 + **商户资质**卡片（merchantApi.list 展示 auditStatus、licenseUrl；uploadQualification 上传营业执照 multipart）。',
      '禁止：/favorites（收藏）、/users、/admin/*（路由守卫拦截）。'
    ],
    '页面清单：'
  ),
  p('2.3 主要调用接口', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      'GET /api/stats/dashboard（商户维度数据）。',
      'GET /api/products/merchant（产品列表 + stockWarnCount + stockWarnThreshold）。',
      'GET /api/products、GET /api/products/{id}（编辑前拉取详情）、POST/PUT/DELETE /api/products（创建时后端校验商户资质 auditStatus≠REJECTED）。',
      'GET /api/orders（后端过滤为当前商户相关订单）、GET /api/orders/stats/revenue（商户收入统计 DTO）。',
      'PUT /api/orders/{id} 等（商户侧订单处理权限由后端控制）。',
      'GET /api/merchants（自身或列表，MERCHANT/PROVIDER 取本人商户档案）。',
      'POST /api/merchants/qualifications（multipart 上传营业执照）。',
      'GET /api/uploads/...（静态资源读营业执照图片，匿名可读）。'
    ],
    '接口清单：'
  ),
  p('2.4 功能点摘要', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '产品发布与维护：ProviderProducts 富文本行程、多图轮播（演示用 Base64），提交后 PENDING 待管理员审核。',
      '库存预警：merchantList 返回 stockWarnCount；表格列 stock < 阈值时 el-tag 警示。',
      '资质合规：ProfileView 上传执照 multipart；auditStatus=REJECTED 时禁用「新增产品」。',
      '经营分析：ProviderOrders 使用 orderApi.statsRevenue（汇总、近 7 日趋势、产品销售额占比）+ ECharts。',
      '订单：分页列表、编辑订单状态（以后端权限为准）。',
      '消息与个人资料：公司名、营业地址、联系人；共用消息中心。'
    ],
    '功能点：'
  ),
  p('2.5 注册入口', { heading: HeadingLevel.HEADING_2, after: 160 }),
  p(
    '/provider-register（ProviderRegisterView）可注册商户/服务商账号（authApi.register），与管理员后台创建用户互为补充。',
    { after: 200 }
  ),

  p('三、普通用户（USER）', { heading: HeadingLevel.HEADING_1, bold: true, after: 200 }),
  p('3.1 角色说明', { heading: HeadingLevel.HEADING_2, after: 160 }),
  p(
    '普通用户为 C 端消费者：浏览推荐与产品大厅、下单支付、订单与评价、收藏与消息、个人画像（城市/生日/出行偏好）用于个性化推荐。',
    { after: 200 }
  ),
  p('3.2 可访问页面', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '/ — RecommendView.vue：首页推荐（个性化推荐、热门、搜索池；依赖 recommendationApi、productApi）。',
      '/products — ProductQueryView.vue：产品大厅（高级搜索 productApi.search、ProductShow 详情、ProductReviewsSection 评价与星级统计）。',
      '/orders — OrderView.vue：我的订单（支付、批量取消待支付、评价、修改评价、追评、商户订单无关）。',
      '/order/create/:productId — OrderCreate.vue：填写出行人、下单。',
      '/favorites — FavoritesView.vue：收藏列表、猜你喜欢、批量删除收藏。',
      '/notifications — 消息中心。',
      '/profile — ProfileView.vue：个人中心、个性化旅游名片（城市级联、生日、出行偏好标签）、最近浏览（userApi.recentViews）。'
    ],
    '页面清单：'
  ),
  p('3.3 主要调用接口', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '推荐：GET /api/recommendations/personalized、trending、GET /api/recommendations/similar/{productId}。',
      '产品：GET /api/products/search、GET /api/products/{id}、POST /api/products/{id}/view（浏览上报）。',
      '评价：GET /api/products/{productId}/reviews、GET /api/products/{productId}/reviews/stats；POST /api/reviews；GET /api/reviews/mine、PUT /api/reviews/{id}、POST /api/reviews/{id}/append。',
      '订单：GET /api/orders、POST /api/orders、PUT /api/orders/{id}/pay、cancel、PUT /api/orders/batch/cancel、等。',
      '收藏：GET /api/favorites、GET /api/favorites/similar、POST /api/favorites/{productId}、DELETE /api/favorites/batch。',
      '用户画像：POST /api/users/updateProfile；GET /api/users/me/recent-views。',
      '消息：GET /api/notifications/unread-count、list、read、read-all。'
    ],
    '接口清单：'
  ),
  p('3.4 功能点摘要', { heading: HeadingLevel.HEADING_2, after: 160 }),
  ...bullets(
    [
      '个性化推荐：RecommendView 拉取 personalized + trending；推荐算法读取 RecommendRule 权重；画像为空走热门文案。',
      '高级搜索：ProductQueryView 组合 keyword、category、destinationCity、featureTags、min/maxPrice、sortBy；详情区 ProductShow + ProductReviewsSection（评价列表、星级统计 el-progress）。',
      '下单与支付：OrderCreate 提交订单 orderApi.create；OrderView PaymentDialog 支付；批量取消 PUT /orders/batch/cancel。',
      '评价：reviewApi.create；mine 拉取已评订单元数据；7 天内 update；未追评 append；产品侧 reviews + reviewStats。',
      '收藏：favoriteApi.toggle/list/similar/batchDelete；相似品推荐。',
      '个人中心：头像上传、资料修改 userApi.updateProfile；旅游名片保存后用于推荐；recentViews 最近浏览产品表。'
    ],
    '功能点：'
  ),
  p('3.5 公共入口页', { heading: HeadingLevel.HEADING_2, after: 160 }),
  p(
    '/login（LoginView）：登录 authApi.login；/provider-register：注册。二者为 PUBLIC_PATHS，带 Token 访问会重定向首页。',
    { after: 200 }
  ),

  p('四、跨角色公共说明', { heading: HeadingLevel.HEADING_1, bold: true, after: 200 }),
  ...bullets(
    [
      'HTTP 客户端：前端 axios baseURL 为 /api（Vite 代理至后端 8080）；请求头携带 Bearer Token。',
      'AuthInterceptor：多数接口需登录；部分 GET（如产品列表、推荐）可匿名或可选 Token。',
      '未登录访问受保护路由会跳转 /login；Provider 访问 /admin/*、普通用户访问 /provider/*、非 USER 访问 /favorites 会被重定向。',
      '评价、产品浏览、订单等写操作含审计日志与部分限流（如 Review 创建）。'
    ],
    '公共说明：'
  ),

  p('五、附录：后端 Controller 与路径前缀一览', { heading: HeadingLevel.HEADING_1, bold: true, after: 200 }),
  ...bullets(
    [
      'AuthController → /api/auth/register, /api/auth/login',
      'UserController → /api/users、/api/users/me、/api/users/me/recent-views、/api/users/updateProfile',
      'ProductController → /api/products、/merchant、/search、/{id}、/{id}/view、/{id}/audit',
      'OrderController → /api/orders、/stats/revenue、/batch/cancel、/{id}/pay、cancel、refund、CRUD',
      'ReviewController → /api/reviews、/api/products/{id}/reviews、reviews/stats、/api/reviews/mine、PUT/append',
      'RecommendationController → /api/recommendations、/personalized、trending、similar/{id}、/rules',
      'FavoriteController → /api/favorites、/similar、/batch、/{productId}/check',
      'NotificationController → /api/notifications、unread-count、read',
      'MerchantController → /api/merchants、/qualifications、/{id}/revenue',
      'StatsController → /api/stats/dashboard',
      'AuditController → /api/audits'
    ],
    '前缀：'
  ),
  p('文档结束。生成于项目脚本 generate-role-analysis-doc.mjs，可随项目迭代重新执行 npm run docs:roles 更新。', {
    size: 20,
    italics: true,
    color: '666666',
    after: 200
  })
]

const doc = new Document({
  sections: [{ properties: {}, children }]
})

fs.mkdirSync(outDir, { recursive: true })
const buffer = await Packer.toBuffer(doc)
fs.writeFileSync(outFile, buffer)
console.log('已生成：', outFile)
