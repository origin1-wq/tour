# -*- coding: utf-8 -*-
"""生成项目功能说明 Word 文档"""
from pathlib import Path

from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH

base = Path(__file__).resolve().parent.parent / "docs"
out_path = base / "旅游项目系统功能说明.docx"
out_path_alt = base / "tour-system-features.docx"  # 英文文件名，避免部分终端乱码
out_path.parent.mkdir(parents=True, exist_ok=True)

doc = Document()
style = doc.styles["Normal"]
style.font.name = "宋体"
style.font.size = Pt(11)
style.element.rPr.rFonts.set("{http://schemas.openxmlformats.org/wordprocessingml/2006/main}eastAsia", "宋体")


def add_title(text: str):
    p = doc.add_heading(text, level=0)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER


def add_h1(text: str):
    doc.add_heading(text, level=1)


def add_h2(text: str):
    doc.add_heading(text, level=2)


def add_p(text: str):
    doc.add_paragraph(text)


def add_bullet(items: list[str]):
    for t in items:
        doc.add_paragraph(t, style="List Bullet")


add_title("旅游项目在线推荐与多商户管理系统")
add_p("文档说明：本文档对当前代码仓库中的前后端功能进行逐项说明，便于产品、测试或新成员快速理解系统能力。")
add_p("生成日期：2026年3月28日（基于仓库当前实现）。")

add_h1("一、项目定位与架构概览")
add_p(
    "本系统是一个「旅游产品展示 + 用户下单支付 + 多角色权限 + 多商户数据隔离」的 Web 应用。"
    "前端为 Vue 3 + Element Plus + Vite；后端为 Spring Boot 2.7 + JPA + MySQL（亦可配合 H2 调试）。"
    "用户登录后通过请求头携带 Token（当前实现为用户 ID 字符串）访问受保护接口。"
)

add_h1("二、用户角色说明")
add_p("系统通过用户表中的角色字段区分权限，常见角色如下：")
add_bullet(
    [
        "普通用户（USER）：浏览上架产品、创建与支付自己的订单、申请退款、维护个人资料。",
        "管理员（ADMIN）：全平台数据可见与可管，包括用户、产品、订单、审核、操作日志等。",
        "商户（MERCHANT）：仅能管理 merchant_id 等于自身用户 ID 的产品与订单；可查看本商户收入统计；不能作为消费者下单。",
        "服务提供商（PROVIDER）：在数据隔离与商户侧功能上与 MERCHANT 共用同一套后端规则（merchant_id = 用户 ID），便于兼容旧账号。",
    ]
)

add_h1("三、前端页面与功能解析")

add_h2("1. 登录 / 注册（/login）")
add_bullet(
    [
        "支持用户名密码登录；登录成功后写入本地 Token 并拉取当前用户信息。",
        "注册时可选择角色：普通用户、商户、服务提供商（具体以后端校验为准）。",
        "已登录用户访问登录页会被重定向到系统首页（并按角色跳到默认工作台）。",
    ]
)

add_h2("2. 服务商注册页（/provider-register）")
add_bullet(
    [
        "独立的商户/服务商注册入口（若页面与登录页注册能力重复，可按业务只保留其一）。",
    ]
)

add_h2("3. 布局与导航（Layout + 侧栏）")
add_bullet(
    [
        "主框架包含顶栏、侧栏菜单与内容区；菜单项随当前用户角色动态变化。",
        "管理员可看到：首页、产品、订单、个人中心以及「平台管理、产品管理、订单监控、操作日志」等。",
        "商户/服务提供商可看到：首页、产品列表、我的订单、我的产品、订单处理、个人中心。",
        "普通用户侧栏为：首页、产品、我的订单、个人中心。",
    ]
)

add_h2("4. 首页推荐（/）")
add_bullet(
    [
        "展示推荐旅游产品列表（调用推荐接口，一般为已上架且已绑定商户的商品抽样展示）。",
        "不同角色进入根路径「/」时，路由会将其导向各自默认页（如管理员进管理台、商户进我的产品等）。",
    ]
)

add_h2("5. 产品列表 / 查询（/products）")
add_bullet(
    [
        "上半部分为产品卡片展示（可预订入口）。",
        "下半部分为表格：支持分页；管理员与商户可「新增/编辑」产品；仅管理员可「删除」与「审核通过/强制下架」。",
        "商户在此只能看到并维护归属自己的商品；游客与普通用户只看到已上架且已关联商户的商品。",
        "支持本地上传图片作为产品图（以 Base64 等形式提交，需注意请求体大小与数据库字段类型）。",
    ]
)

add_h2("6. 我的订单（/orders）")
add_bullet(
    [
        "列出当前登录用户作为买家产生的订单。",
        "一般可进行支付、取消（按业务状态机与后端校验）、查看状态等（以 OrderView 实际按钮为准）。",
    ]
)

add_h2("7. 创建订单（/order/create/:productId）")
add_bullet(
    [
        "根据路由中的产品 ID 拉取产品信息，填写数量后提交创建订单。",
        "创建成功后进入支付流程（模拟支付）。若产品未上架、库存不足或未关联商户，后端会拒绝。",
    ]
)

add_h2("8. 个人中心（/profile）")
add_bullet(
    [
        "展示用户基本信息与角色标签。",
        "普通用户可维护邮箱、真实姓名、性别、身份证等；商户/服务提供商可维护公司、地址、联系人等扩展信息。",
        "支持上传头像（图片转 Base64 保存）。",
    ]
)

add_h2("9. 用户管理（/users，仅管理员）")
add_bullet(
    [
        "用户列表分页、新增用户、编辑用户（含角色）、删除用户（一般禁止删自己）。",
        "用于平台创建管理员、商户账号或普通用户。",
    ]
)

add_h2("10. 管理员仪表板（/admin/dashboard）")
add_bullet(
    [
        "汇总展示用户数、产品数、订单数、以及基于订单列表累加的营业额等统计（实现为前端聚合接口数据）。",
        "展示最近订单与最近操作日志片段，用于运营概览。",
    ]
)

add_h2("11. 管理员产品管理（/admin/products）")
add_bullet(
    [
        "全量产品列表与维护。",
        "新增产品时必须选择「所属商户用户」（MERCHANT 或 PROVIDER 角色的用户 ID），以满足多商户归属。",
        "编辑时可调整归属商户、价格、库存、状态等。",
    ]
)

add_h2("12. 管理员订单监控（/admin/orders）")
add_bullet(
    [
        "查看全平台订单，支持管理员维度的状态维护或删除等（以页面与后端接口为准）。",
    ]
)

add_h2("13. 操作日志（/admin/logs）")
add_bullet(
    [
        "查看审计日志列表，用于追踪关键操作（创建用户、产品、订单、支付、退款等）。",
    ]
)

add_h2("14. 我的产品（/provider/products，商户与 PROVIDER）")
add_bullet(
    [
        "商户维护自有产品：新增后通常处于待审核状态，由管理员审核上架。",
        "列表数据已由后端按 merchant_id 过滤，仅显示本商户商品。",
    ]
)

add_h2("15. 订单处理（/provider/orders，商户与 PROVIDER）")
add_bullet(
    [
        "列表仅展示 merchant_id 等于当前用户的订单。",
        "展示「已成交订单数」与「收入合计」：统计口径为订单状态为已支付、已完成的金额与笔数（与后端 /api/orders/stats/revenue 一致）。",
        "支持编辑订单状态（如履约进度、完成、配合退款流程等），后端会校验只能改本商户订单。",
    ]
)

add_h1("四、后端接口与业务逻辑（按模块）")

add_h2("1. 认证 /auth")
add_bullet(
    [
        "POST /api/auth/register：注册，返回 Token（用户 ID）。",
        "POST /api/auth/login：登录校验密码，返回 Token 与角色等信息。",
    ]
)

add_h2("2. 用户 /users")
add_bullet(
    [
        "GET /api/users：管理员列出全部用户。",
        "POST /api/users：管理员创建用户。",
        "PUT /api/users/{id}：管理员更新用户。",
        "DELETE /api/users/{id}：管理员删除用户。",
        "GET /api/users/me：当前登录用户详情。",
        "POST /api/users/updateProfile：当前用户更新个人资料（头像、联系方式等）。",
    ]
)

add_h2("3. 产品 /products")
add_bullet(
    [
        "GET /api/products：产品列表；支持 keyword；按角色过滤（游客/用户只看合规上架品；商户只看自己的；管理员看全量）。",
        "POST /api/products：管理员或商户创建；管理员必须带 merchantId；商户创建则自动归属自己。",
        "PUT /api/products/{id}：更新；商户仅能改自己的产品；管理员可改任意产品并可调整 merchantId。",
        "DELETE /api/products/{id}：删除；商户仅能删自己的产品。",
        "PUT /api/products/{id}/audit：管理员审核上下架状态。",
    ]
)

add_h2("4. 订单 /orders")
add_bullet(
    [
        "GET /api/orders/stats/revenue：商户/服务提供商查看本商户收入统计。",
        "GET /api/orders：管理员看全部；商户看 merchant_id=自己；普通用户看 buyer 订单。",
        "POST /api/orders：普通用户创建订单；产品须已上架且已关联商户；管理员与商户账号不可下单。",
        "PUT /api/orders/{id}/pay：买家支付待支付订单并扣减库存。",
        "PUT /api/orders/{id}/cancel：买家对已支付订单发起退款申请（进入退款中等状态，以后端为准）。",
        "PUT /api/orders/{id}/refund：管理员或归属商户处理退款（同意则恢复库存等）。",
        "PUT /api/orders/{id}：更新订单（如状态）；管理员任意；商户仅能更新自己的订单。",
        "DELETE /api/orders/{id}：管理员删除订单。",
    ]
)

add_h2("5. 推荐 /recommendations")
add_bullet(
    [
        "GET /api/recommendations：从已上架且已绑定商户的商品中抽取推荐列表。",
    ]
)

add_h2("6. 审计 /audits")
add_bullet(
    [
        "GET /api/audits：查询操作日志（用于管理台与仪表板）。",
        "POST /api/audits：如有写入接口则用于记录日志（以实际 Controller 为准）。",
    ]
)

add_h2("7. 商户实体 /merchants（若与 User 商户并存）")
add_p(
    "代码中存在基于 MerchantEntity 的 /api/merchants 控制器，用于另一套「商户档案」CRUD 及按商户维度的收入查询等；"
    "与「用户角色 MERCHANT + product.merchant_id」可同时存在。若业务只保留用户表商户，可在后续迭代中合并概念。"
)

add_h1("五、多商户与数据安全要点")
add_bullet(
    [
        "产品与订单均带有 merchant_id（订单创建时从产品继承），实现租户级隔离。",
        "除全局管理员外，商户接口层必须校验资源归属，避免通过篡改 ID 访问他人数据。",
        "前端路由对 /admin/*、/provider/* 等做了角色拦截，但真正安全以服务端校验为准。",
        "敏感字段（如密码）不应在 JSON 中返回给前端（依赖实体序列化配置）。",
    ]
)

add_h1("六、默认演示账号（以 DataInitializer 为准）")
add_bullet(
    [
        "admin / admin123 — 管理员",
        "user / user123 — 普通用户",
        "provider / provider123 — 服务提供商",
        "merchant / merchant123 — 商户",
    ]
)

add_p("")
add_p("—— 文档结束 ——")

doc.save(str(out_path))
doc.save(str(out_path_alt))
print(out_path)
print(out_path_alt)
