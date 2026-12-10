# 好物盯盘 · 交接文档

> 用途：把手机端的开发进度、配置、待办完整交接给电脑端（人或 AI）。
> 最后更新：2026-12-10

## 一、项目是什么

安卓 App「好物盯盘」：输入商品关键词 → 三平台（京东/淘宝/拼多多）搜索 → 按价格排序 → 点选跳转购买。

- 仓库：`https://github.com/rikilri/pc-watch-app`
- 包名：`com.pcwatch.app`
- 构建：GitHub Actions（`.github/workflows/build.yml`），产物发布到 `build-output` 分支
- APK 下载：`https://raw.githubusercontent.com/rikilri/pc-watch-app/build-output/app-debug.apk`

## 二、当前代码结构

```
app/src/main/java/com/pcwatch/app/
├── SplashActivity.java    启动页（🔒 受 lock/login-layer.json 哈希保护，改前先看 docs/LOGIN-LAYER.md）
├── SplashView.java        启动页视觉（🔒）
├── LoginActivity.java     登录前置页：三平台状态灯 + 一键登录（🔒）
├── LoginDialog.java       平台登录面板 WebView（🔒）
├── LogoView.java          品牌标识（🔒）
├── Auth.java              平台登录态判定（识别 cookie 中的身份字段）
├── SmsCode.java           短信接收器（空壳，不自动填验证码）
├── MainActivity.java      功能页：大盘形势 / 价格曲线 / 最低价商品（已接真实京东数据）
├── SearchActivity.java    检索页：关键词 → 三平台并发搜索 → 按价格升序
├── JdUnion.java           京东联盟 adapter（goods.query，签名 md5）
├── TaobaoUnion.java       淘宝客 adapter（tbk.dg.material.optional）
├── PddUnion.java          拼多多 adapter（pdd.ddk.goods.search）
├── PriceHistory.java      本地价格历史（SharedPreferences，按关键词存 {t,p}）
├── CurveView.java         价格曲线（支持真实数据 + 迷你模式）
├── SuggestFetcher.java    淘宝搜索建议（suggest.taobao.com，公开接口）
└── engine/                规格匹配引擎（未接入主流程，备用）
```

## 三、Key 的存放方式（重要）

**Key 不进代码、不进 App 源码，构建时从 GitHub Secrets 注入 BuildConfig。**

`app/build.gradle.kts` 里：
```kotlin
buildConfigField("String", "JD_APPKEY", "\"${System.getenv("JD_APPKEY") ?: ""}\"")
buildConfigField("String", "JD_SECRET", "\"${System.getenv("JD_SECRET") ?: ""}\"")
buildConfigField("String", "TB_APPKEY", "\"${System.getenv("TB_APPKEY") ?: ""}\"")
buildConfigField("String", "TB_SECRET", "\"${System.getenv("TB_SECRET") ?: ""}\"")
buildConfigField("String", "TB_ADZONE", "\"${System.getenv("TB_ADZONE") ?: ""}\"")
buildConfigField("String", "PDD_CLIENT_ID", "\"${System.getenv("PDD_CLIENT_ID") ?: ""}\"")
buildConfigField("String", "PDD_SECRET", "\"${System.getenv("PDD_SECRET") ?: ""}\"")
```

GitHub 仓库 → Settings → Secrets and variables → Actions，需要这些 Secret：
| 名字 | 状态 |
|---|---|
| `JD_APPKEY` / `JD_SECRET` | ✅ 已填 |
| `TB_APPKEY` / `TB_SECRET` / `TB_ADZONE` | ❌ 待填（淘宝客还没备案） |
| `PDD_CLIENT_ID` / `PDD_SECRET` | ❌ 待填（开放平台应用还没创建） |

## 四、三家平台进度

| 平台 | 状态 | 卡在哪 | 下一步 |
|---|---|---|---|
| 京东 | 🟡 账号审核中（1-3 工作日） | union.jd.com 个人推客身份审核中 | 审核通过后 API 自动可用 |
| 拼多多 | 🟡 接口已通，搜索返回0条 | 授权备案已完成，但 search 返回空 | 可能是新账号索引延迟，或媒体类型（社交平台）限制 |
| 淘宝 | 🔴 未做媒体备案 | pub.alimama.com 推广管理 → 媒体备案（手机 PC 页面操作不了） | 电脑上做媒体备案 → 推广位 → 开放平台应用 |

### 已实测确认的京东返回结构（关键）

```json
{"jd_union_open_goods_query_responce":{
  "code":"0",
  "queryResult":"{\"code\":431,\"message\":\"未完成实名…\"}"
}}
```

- 外层 `code` 恒为 `"0"`（只代表 HTTP 层成功）
- **真正的业务结果在 `queryResult` 字段里，且是 JSON 字符串**，需要二次 `new JSONObject(...)` 解析
- 内层 `code`：`200` 成功 / `431` 未实名 / `403` 无接口权限
- 成功时内层结构：`{"code":200,"data":[{skuId, skuName, priceInfo:{price,lowestPrice}, shopInfo:{shopName}, materialUrl, goodsSales}]}`

### 京东 403 的根因（2026-12-10 查明）

**联盟会员审核通过 ≠ API 可用。** 必须单独申请「开放平台 API 权限」：

```
https://union.jd.com/openplatform/groupApply
表单：联盟ID / 企业名称(填"个人") / 推广模式(选"导购") / 用户体量简介(≤50字)
     / 预估接入时间 / 预估次月订单量 / 补充描述(≤50字) / 流量证明(≥1张图) / 联系人手机号
流程：填写申请表 → 待审批 → 待开通
```

详见 `docs/JD-API-APPLY.md`。审批期间 API 仍返回 403，属正常。

### 拼多多已实测确认的完整链路（2026-12-10）

按顺序踩过的 5 个坑，全部已解决：

| # | 错误 | 原因 | 解决 |
|---|---|---|---|
| 1 | code 50001「非多多客」 | client_id 未绑定多多进宝账号 | 到 https://jinbao.pinduoduo.com/third-party/rank 输入 client_id 绑定 |
| 2 | 50001「未传入授权备案参数」 | 没做授权备案 | 见下面「授权备案流程」 |
| 3 | 50001「pageSize 范围 10-100」 | 参数校验顺序在前 | page_size 传 10~100 |
| 4 | 21002「p_id 不能为空」 | 接口要 `p_id` 不是 `p_id_list` | 改参数名 |
| 5 | 10002「缺少 goodsId/goodsSign」 | 生成备案链接必须带一个商品 | 先用 recommend.get 拿 goods_sign |

**授权备案正确流程**（关键，网上教程都不完整）：
```python
# 1. 拿一个商品（recommend 不需要备案）
r = call({"type":"pdd.ddk.goods.recommend.get","channel_type":"0","limit":"3","offset":"0"})
goods_sign = r["goods_basic_detail_response"]["list"][0]["goods_sign"]

# 2. 生成授权备案链接（注意 p_id 是单个、必须带 goods_sign、channel_type=10）
r = call({
    "type":"pdd.ddk.goods.promotion.url.generate",
    "p_id": PID,                      # 单个 pid，不是 list
    "goods_sign": goods_sign,         # 必须
    "custom_parameters": json.dumps({"uid": UNION_ID}),
    "channel_type": "10",             # 10 = 授权备案
    "generate_authority_url": "true",
})
url = r["goods_promotion_url_generate_response"]["goods_promotion_url_list"][0]["mobile_url"]
# 3. 手机上打开 url → 唤起拼多多 App → 点「确认授权」
```

**当前状态**：授权备案已完成（不再报备案错误），`pdd.ddk.goods.recommend.get` 正常返回商品，
但 `pdd.ddk.goods.search` 返回 0 条（`total_count: 0`），接口本身无报错。

可能原因（待验证）：
1. 媒体备案类型是「他方平台/社交平台」，可能限制搜索范围
2. 新账号搜索索引延迟
3. search 需要「多多客工具权限包」（当前应用是「多多客联盟」类型）

### 淘宝 / 拼多多 接口要点

| 平台 | 接口 | 参数 | 返回字段 |
|---|---|---|---|
| 淘宝 | `taobao.tbk.dg.material.optional` | `q`, `adzone_id`, `page_no`, `page_size` | `tbk_dg_material_optional_response.result_list.map_data[]`（title / zk_final_price / shop_title / num_iid / volume） |
| 拼多多 | `pdd.ddk.goods.search` | `keyword`, `page`, `page_size` | `goods_search_response.goods_list[]`（goods_name / min_group_price【分】/ mall_name / goods_sign） |

签名规则（两家相同）：所有参数按 key 字典序拼接 → 首尾加 secret → MD5 大写。

## 五、构建与验证命令

```bash
# 自检（改代码后必跑，会校验登录层哈希）
node scripts/selfcheck.mjs

# 触发构建（push 后 GitHub Actions 自动跑）
git add -A && git commit -m "xxx" && git push origin main

# 取最新 APK
git fetch origin "+refs/heads/build-output:refs/heads/bo" 
git show bo:app-debug.apk > app-debug.apk

# 查构建日志
git fetch origin "+refs/heads/ci-logs:refs/heads/ci"
git show ci:ci.log | grep -E "error:|BUILD"
```

## 六、踩过的坑（别再踩）

1. **登录层被哈希锁住**：改 `SplashActivity/SplashView/LoginActivity/LoginDialog/LogoView` 会构建失败，必须同步更新 `lock/login-layer.json`
2. **京东 `goodsResp` 是字符串不是对象**：按对象解析会 NPE，必须兼容字符串/对象两种
3. **外层 code 恒为 0**：不能只看外层，要看 `queryResult` 里的内层 code
4. **GitHub 定时任务会往 main 推 commit**（价格刷新），push 前要先 `git pull --rebase`
5. **jsDelivr 有缓存**：APK 更新后用 `purge.jsdelivr.net` 刷，或者直接用 `raw.githubusercontent.com`
6. **vivo 超级守护会拦安装**：自建 App 没 ICP 备案，需要在拦截页点「授权本次安装」

## 七、下一步优先级

1. **拼多多**：电脑上创建多多客应用 → 拿 client_id/client_secret → 填 Secrets
2. **京东**：等审核（不用操作）
3. **淘宝**：媒体备案（最麻烦，最后做）
4. 三家都通后：MainActivity 的大盘/曲线数据源从「只看京东」改成「三家聚合最低价」

## 八、电脑端接手怎么做

```bash
git clone https://github.com/rikilri/pc-watch-app.git
cd pc-watch-app
cat HANDOFF.md        # 就是这份
node scripts/selfcheck.mjs
```

拿到代码后，把这个文档发给电脑端的 AI（或人），就能无缝接上。
