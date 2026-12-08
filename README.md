# 配件盯盘 · 最小壳 App

内嵌 WebView 登录京东网页版 → 把 Cookie 交给价格服务 → 后台每 15 分钟拉一次价格。

## 它解决什么

- 用户**只在这个 App 里登录一次京东**（网页版，不是导入 Cookie）
- Cookie 存在手机本地，App 直接把 Cookie `POST` 给价格服务
- 之后价格由服务端后台抓取（已实现：`service/web/*`），**用户不再需要任何操作**
- 登录过期 → 通知栏提示「登录已过期，点此重新登录」→ 点一下回到 App 重新登录

## 怎么出 APK（不需要本地装 Android Studio）

1. 在 GitHub 新建一个仓库（私有也行）
2. 把本目录所有文件推上去（手机上可用 GitHub 网页上传 zip 解压后的文件，或用任何 Git 客户端）
3. 进仓库 → Actions → 选 `build-apk` → Run workflow
4. 跑完在 Artifacts 下载 `pc-watch-debug-apk.zip`，里面是 `app-debug.apk`
5. 手机安装该 APK（允许「安装未知来源应用」）

## 首次使用

1. 手机和价格服务在同一网络（服务跑在电脑/云上）
2. App 顶部填价格服务地址，例如 `http://192.168.1.23:8788`
3. 点「打开京东登录」→ 在网页里登录 → 点「保存登录态」
4. 点「刷新价格」，看到 `京东 ¥2879 · 有货` 就通了
5. 打开后台常驻（服务已在 Manifest 声明），通知栏会持续显示最新价格

## 代码结构

| 文件 | 作用 |
|---|---|
| `MainActivity.java` | WebView 登录、抓 Cookie、POST 给服务、手动刷新 |
| `PriceService.java` | 前台服务，每 15 分钟拉一次 `/quote`，写通知栏 |
| `network_security_config.xml` | 允许访问局域网 http 服务 |

服务端接口（已实现）：`POST /login?platform=jd`、`GET /quote?sku=`、`GET /sessions`。
