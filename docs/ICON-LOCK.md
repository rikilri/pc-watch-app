# App 图标（已锁定）

## 状态
**已锁定。** 除用户明确要求更换图标外，任何改动都会被构建自检拦截。

## 锁定清单
`lock/icon.json` 记录以下文件的 SHA-256：

| 文件 | 尺寸 | 用途 |
|---|---|---|
| `docs/icon-master.png` | 1024×1024 | **母版**（唯一权威版本） |
| `app/src/main/res/mipmap-mdpi/ic_launcher.png` | 48×48 | 桌面图标 mdpi |
| `app/src/main/res/mipmap-hdpi/ic_launcher.png` | 72×72 | 桌面图标 hdpi |
| `app/src/main/res/mipmap-xhdpi/ic_launcher.png` | 96×96 | 桌面图标 xhdpi |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher.png` | 144×144 | 桌面图标 xxhdpi |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` | 192×192 | 桌面图标 xxxhdpi |
| `app/src/main/res/drawable-nodpi/mark_haowu.png` | 512×512 | App 内品牌标识（顶部 logo） |

## 设计规格（母版参数）
- 底：白 → 浅粉(`#FFE9F1`) → 浅蓝(`#D6E4FF`) 对角渐变，圆角 232/1024
- 字：「好物」二字，蓝(`#3A5CC8`) → 粉(`#F7548C`) 对角渐变
- 字重：Noto Sans CJK Bold，字宽占画布 72%
- **笔画圆润处理**：4 倍超采样 → 高斯模糊(σ=34) → 阈值(122) → 轻微膨胀，得到圆体观感

## 改动流程（仅在用户明确要求时）
1. 修改 `docs/icon-master.png`（或重新生成）
2. 由母版重新导出 5 个 mipmap + mark_haowu.png
3. 更新 `lock/icon.json` 里对应哈希
4. 跑 `node scripts/selfcheck.mjs` 必须通过
5. 提交信息写明"用户要求更换图标"

## 平台上传用
拼多多/淘宝/京东开放平台创建应用时，用 `docs/icon-master.png` 导出的 **512×512** 版本。
