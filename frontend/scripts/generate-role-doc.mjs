/**
 * 生成《在线旅游系统-角色页面与接口说明》.docx
 * 运行：在 frontend 目录执行 node scripts/generate-role-doc.mjs
 */
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'
import {
  Document,
  Packer,
  Paragraph,
  TextRun,
  HeadingLevel,
  Table,
  TableRow,
  TableCell,
  WidthType,
  AlignmentType,
  BorderStyle,
  ShadingType,
  VerticalAlign
} from 'docx'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const outDir = path.join(__dirname, '..', '..', 'docs')
const outFile = path.join(outDir, '在线旅游系统-角色页面与接口说明.docx')

function h1(text) {
  return new Paragraph({
    heading: HeadingLevel.HEADING_1,
    spacing: { before: 240, after: 120 },
    children: [new TextRun({ text, bold: true, size: 32 })]
  })
}

function h2(text) {
  return new Paragraph({
    heading: HeadingLevel.HEADING_2,
    spacing: { before: 200, after: 100 },
    children: [new TextRun({ text, bold: true, size: 26 })]
  })
}

function h3(text) {
  return new Paragraph({
    heading: HeadingLevel.HEADING_3,
    spacing: { before: 160, after: 80 },
    children: [new TextRun({ text, bold: true, size: 22 })]
  })
}

function p(text, opts = {}) {
  return new Paragraph({
    spacing: { after: 120 },
    children: [new TextRun({ text, size: 22, ...opts })]
  })
}

function bullet(lines) {
  return lines.map(
    (line) =>
      new Paragraph({
        spacing: { after: 80 },
        bullet: { level: 0 },
        children: [new TextRun({ text: line, size: 22 })]
      })
  )
}

function table3(headers, rows) {
  const border = {
    top: { style: BorderStyle.SINGLE, size: 1, color: '999999' },
    bottom: { style: BorderStyle.SINGLE, size: 1, color: '999999' },
    left: { style: BorderStyle.SINGLE, size: 1, color: '999999' },
    right: { style: BorderStyle.SINGLE, size: 1, color: '999999' }
  }
  const cell = (text, header = false) =>
    new TableCell({
      borders: border,
      shading: header ? { fill: 'E8F4F2', type: ShadingType.CLEAR } : undefined,
      verticalAlign: VerticalAlign.CENTER,
      width: { size: 33, type: WidthType.PERCENTAGE },
      children: [
        new Paragraph({
          children: [new TextRun({ text, bold: header, size: 20 })]
        })
      ]
    })
  const headerRow = new TableRow({
    children: headers.map((h) => cell(h, true))
  })
  const dataRows = rows.map((r) => new TableRow({ children: r.map((c) => cell(String(c))) }))
  return new Table({
    width: { size: 100, type: WidthType.PERCENTAGE },
    rows: [headerRow, ...dataRows]
  })
}

const children = [
  new Paragraph({
    alignment: AlignmentType.CENTER,
    spacing: { after: 200 },
    children: [
      new TextRun({
        text: '在线旅游推荐系统 — 角色、页面与接口说明',
        bold: true,
        size: 36
      })
    ]
  }),
  p('文档说明：角色代码 USER=普通用户；PROVIDER/MERCHANT=商家；ADMIN=管理员。接口路径相对前端 baseURL（一般为 /api）。除登录注册外需 Bearer Token；GET /products、/products/search、/recommendations 可匿名。商家访问 /products、/orders 会重定向到商户工作台。'),

  h1('第一部分：普通用户（USER）'),
  h2('1.1 可访问页面'),
  table3(
    ['路由', '组件', '作用'],
    [
      ['/', 'RecommendView.vue', '首页推荐、热门、上架产品'],
      ['/products', 'ProductQueryView.vue', '产品大厅：搜索、卡片、评价'],
      ['/orders', 'OrderView.vue', '我的订单、支付、评价、下单弹窗'],
      ['/favorites', 'FavoritesView.vue', '我的收藏'],
      ['/order/create/:productId', 'OrderCreate.vue', '详情式下单、出行人、支付'],
      ['/profile', 'ProfileView.vue', '个人资料、偏好、最近浏览'],
      ['/notifications', 'NotificationsView.vue', '消息中心'],
      ['/login', 'LoginView.vue', '登录/注册（公开）']
    ]
  ),
  p('侧栏：首页推荐、产品列表、我的订单、消息中心、我的收藏、个人中心。'),

  h2('1.2 主要接口（按页面）'),
  h3('RecommendView（/）'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['recommendationApi.personalized()', 'GET /recommendations/personalized', '个性化推荐'],
      ['recommendationApi.trending()', 'GET /recommendations/trending', '热门'],
      ['productApi.list()', 'GET /products', '产品列表']
    ]
  ),
  h3('ProductQueryView（/products）'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['productApi.search', 'GET /products/search', '高级搜索'],
      ['productApi.list', 'GET /products', '列表数据'],
      ['productApi.reviews', 'GET /products/{id}/reviews', '评价（子组件）']
    ]
  ),
  h3('OrderView / OrderCreate'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['orderApi.list', 'GET /orders', '订单列表'],
      ['orderApi.create', 'POST /orders', '创建（含 passengers）'],
      ['orderApi.pay', 'PUT /orders/{id}/pay', '支付'],
      ['reviewApi.reviewedOrderIds', 'GET /reviews/reviewed-order-ids', '已评价订单'],
      ['reviewApi.create', 'POST /reviews', '发表评价'],
      ['productApi.get', 'GET /products/{id}', '详情（OrderCreate）'],
      ['productApi.recordView', 'POST /products/{id}/view', '浏览上报']
    ]
  ),
  h3('FavoritesView'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['favoriteApi.list', 'GET /favorites', '收藏列表'],
      ['favoriteApi.toggle', 'POST /favorites/{productId}', '切换收藏']
    ]
  ),
  h3('ProfileView'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['userApi.me', 'GET /users/me', '当前用户'],
      ['userApi.updateProfile', 'POST /users/updateProfile', '更新资料与偏好'],
      ['userApi.recentViews', 'GET /users/me/recent-views', '最近浏览（USER）']
    ]
  ),
  h3('NotificationsView / MainLayout'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['notificationApi.list', 'GET /notifications', '消息列表'],
      ['notificationApi.unreadCount', 'GET /notifications/unread-count', '未读数'],
      ['markRead / readAll', 'PUT /notifications/...', '已读']
    ]
  ),
  h3('登录'),
  table3(
    ['封装方法', 'HTTP', '说明'],
    [
      ['authApi.login', 'POST /auth/login', '登录'],
      ['authApi.register', 'POST /auth/register', '注册']
    ]
  ),

  h1('第二部分：商家（PROVIDER / MERCHANT）'),
  h2('2.1 可访问页面'),
  table3(
    ['路由', '组件', '作用'],
    [
      ['/（重定向）', '-', '进入 /provider/dashboard'],
      ['/provider/dashboard', 'AdminDashboard.vue', '数据看板（与管理员共用组件）'],
      ['/provider/products', 'ProviderProducts.vue', '我的产品（富文本+图片对话框）'],
      ['/provider/orders', 'ProviderOrders.vue', '订单处理、收入统计'],
      ['/notifications', 'NotificationsView.vue', '消息'],
      ['/profile', 'ProfileView.vue', '个人中心']
    ]
  ),
  p('不可访问：/users、/admin/**、/favorites；/products 与 /orders 会重定向到商户路径。侧栏：数据看板、我的产品、订单处理、消息中心、个人中心。'),

  h2('2.2 主要接口'),
  table3(
    ['页面', '封装方法', 'HTTP', '说明'],
    [
      ['看板', 'statsApi.dashboard', 'GET /stats/dashboard', '商户维度统计'],
      ['看板', 'orderApi.list', 'GET /orders', '订单摘要'],
      ['我的产品', 'productApi.list/create/update/remove', 'GET/POST/PUT/DELETE /products', '产品维护'],
      ['订单处理', 'orderApi.statsRevenue', 'GET /orders/stats/revenue', '收入'],
      ['订单处理', 'orderApi.list / update', 'GET/PUT /orders', '列表与改状态'],
      ['通用', 'notifications、users/me、updateProfile', '同用户', '消息与资料']
    ]
  ),

  h1('第三部分：管理员（ADMIN）'),
  h2('3.1 可访问页面'),
  table3(
    ['路由', '组件', '作用'],
    [
      ['/（重定向）', '-', '进入 /admin/dashboard'],
      ['/admin/dashboard', 'AdminDashboard.vue', '全站数据看板'],
      ['/admin/products', 'ProductManage.vue', '全站产品管理'],
      ['/admin/orders', 'OrderManage.vue', '订单监控、退款'],
      ['/admin/logs', 'AuditView.vue', '操作日志'],
      ['/users', 'UserManageView.vue', '用户管理'],
      ['/products', 'ProductQueryView.vue', 'C 端大厅+管理员可维护'],
      ['/orders', 'OrderView.vue', '订单+管理员操作'],
      ['/notifications', 'NotificationsView.vue', '消息'],
      ['/profile', 'ProfileView.vue', '个人中心']
    ]
  ),
  p('不可访问 /provider/**。侧栏在普通用户菜单基础上增加：数据看板、产品管理、订单监控、操作日志。'),

  h2('3.2 主要接口'),
  table3(
    ['页面', '封装方法', 'HTTP', '说明'],
    [
      ['看板', 'statsApi.dashboard', 'GET /stats/dashboard', '全站统计'],
      ['看板', 'orderApi.list、auditApi.list', 'GET /orders、GET /audits', '订单与日志摘要'],
      ['产品管理', 'userApi.list、productApi.*', '/users、/products', '商户选择与产品 CRUD'],
      ['订单监控', 'orderApi.*、reviewApi', '/orders、/reviews', '列表与退款等'],
      ['日志', 'auditApi.list', 'GET /audits', '分页审计'],
      ['用户', 'userApi CRUD', '/users', '用户管理'],
      ['产品大厅', 'productApi.search 等', '同前', '搜索+可选维护']
    ]
  ),

  h1('第四部分：页面访问矩阵（简）'),
  table3(
    ['路径', 'USER', '商家', 'ADMIN'],
    [
      ['/', '是', '重定向', '重定向'],
      ['/products', '是', '重定向', '是'],
      ['/orders', '是', '重定向', '是'],
      ['/favorites', '是', '否', '否'],
      ['/provider/dashboard', '否', '是', '否'],
      ['/provider/products', '否', '是', '否'],
      ['/admin/dashboard', '否', '否', '是']
    ]
  ),

  h1('第五部分：核心后端模块与路径'),
  table3(
    ['模块', '路径前缀', '说明'],
    [
      ['认证', '/auth/login、/auth/register', '登录注册'],
      ['用户', '/users、/users/me、updateProfile、recent-views', '用户与资料'],
      ['产品', '/products、search、{id}、view、audit', '产品与审核'],
      ['订单', '/orders 及 pay/cancel/refund、stats/revenue', '订单全流程'],
      ['推荐', '/recommendations/*', '个性化/热门/相似'],
      ['收藏', '/favorites/*', '仅 USER'],
      ['评价', '/reviews、/products/{id}/reviews', '评价'],
      ['通知', '/notifications/*', '站内信'],
      ['审计', '/audits', '仅管理员'],
      ['统计', '/stats/dashboard', '看板']
    ]
  ),

  p('— 文档结束 —', { italics: true })
]

const doc = new Document({
  sections: [
    {
      properties: {},
      children
    }
  ]
})

if (!fs.existsSync(outDir)) {
  fs.mkdirSync(outDir, { recursive: true })
}

const buffer = await Packer.toBuffer(doc)
fs.writeFileSync(outFile, buffer)
console.log('已生成:', outFile)
