#!/usr/bin/env node
/**
 * 构建前自检。任何一项不过 → 退出码 1，CI 直接失败，禁止出包。
 *
 * 检查项：
 *  1) 登录前置层保护：文件哈希必须与 lock/login-layer.json 一致
 *  2) 登录前置层存在性：启动页 / 登录页 / 平台清单 关键内容不得缺失
 *  3) 功能页状态：必须保持"清空"（不得偷偷把业务逻辑塞回去）
 *  4) 清单完整性：Manifest 关键 activity 存在
 */
import { readFileSync, existsSync } from 'node:fs';
import crypto from 'node:crypto';

const errors = [];
const notes = [];

const read = (p) => (existsSync(p) ? readFileSync(p, 'utf8') : '');
const SRC = 'app/src/main/java/com/pcwatch/app/';

// ── 1) 登录前置层哈希锁 ──
const LOCK = 'lock/login-layer.json';
if (!existsSync(LOCK)) {
  errors.push(`缺少 ${LOCK}（登录前置层保护文件）`);
} else {
  const lock = JSON.parse(readFileSync(LOCK, 'utf8'));
  const files = lock.files || {};
  if (Object.keys(files).length === 0) errors.push('lock 文件里没有任何受保护文件');
  for (const [file, hash] of Object.entries(files)) {
    if (!existsSync(file)) { errors.push(`受保护的登录层文件缺失：${file}`); continue; }
    const now = crypto.createHash('sha256').update(readFileSync(file)).digest('hex');
    if (now !== hash) {
      errors.push(`登录前置层被修改：${file}\n    → 确需改动时，同步更新 lock/login-layer.json，并在提交信息写明原因`);
    }
  }
}

// ── 2) 登录前置层关键内容 ──
const splash = read(SRC + 'SplashActivity.java') + read(SRC + 'SplashView.java');
for (const s of ['好物盯盘', '盯好物', '买好价']) {
  if (!splash.includes(s)) errors.push(`启动页缺少品牌文案「${s}」`);
}
const login = read(SRC + 'LoginActivity.java') + read(SRC + 'LoginDialog.java') + read(SRC + 'Auth.java');
for (const s of ['好物盯盘', '京东', '淘宝', '拼多多', '一键登录']) {
  if (!login.includes(s)) errors.push(`登录页缺少「${s}」`);
}
if (!login.includes('phoneLabel = new TextView')) {
  errors.push('LoginActivity: phoneLabel 未创建就被使用（会 NPE 闪退）');
}

// ── 3) 功能页必须保持清空 ──
const main = read(SRC + 'MainActivity.java');
if (!main) {
  errors.push('MainActivity.java 缺失');
} else {
  const required = ['大盘形势', '今日最低价', '较上次', '昨日均价', '本周低点', '区间振幅',
                    '历史底价', '底价差价', '价格曲线', '年度', '月度', '周度',
                    '下个周期形势', '最低价商品', '容量 / 尺寸', '直达商品页', '复制链接', '刷新'];
  for (const r of required) {
    if (!main.includes(r)) errors.push(`功能页缺少「${r}」`);
  }
  // 比价引擎阶段：允许纯逻辑，禁止任何网络抓取
  for (const banned of ['WebView', 'PriceService', 'CookieManager', 'evaluateJavascript',
                       'HttpURLConnection', 'java.net', 'OkHttp']) {
    if (main.includes(banned)) errors.push(`功能页不应包含网络抓取逻辑：${banned}`);
  }
  notes.push('功能页 = 比价引擎（假数据，未接真实数据源）');
}

// ── 3.5) 图标锁定：除明确要求外不得改动 ──
try {
  const iconLock = JSON.parse(readFileSync('lock/icon.json', 'utf8'));
  for (const [file, hash] of Object.entries(iconLock.files || {})) {
    if (!existsSync(file)) { errors.push(`锁定的图标文件缺失：${file}`); continue; }
    const now = crypto.createHash('sha256').update(readFileSync(file)).digest('hex');
    if (now !== hash) {
      errors.push(`App 图标已锁定，但被改动：${file}\n    → 除用户明确要求改图标外，不要改。确需改时同步更新 lock/icon.json 并说明原因`);
    }
  }
} catch (e) {
  errors.push('无法读取 lock/icon.json：' + e.message);
}

// ── 4) 引擎类存在性 ──
const eng = SRC + 'engine/';
for (const cls of ['Product', 'SpecQuery', 'Brands', 'SpecEngine', 'CompareEngine', 'DemoData', 'Category', 'Dimension', 'Term', 'Categories', 'MatchResult']) {
  if (!existsSync(eng + cls + '.java')) errors.push(`引擎类缺失：${cls}.java`);
}
if (!read(SRC + 'MainActivity.java').includes('JdUnion.search')) {
  errors.push('MainActivity 未调用 JdUnion.search（实时数据未接入）');
}
if (!existsSync(SRC + 'PriceHistory.java')) errors.push('缺少 PriceHistory.java（价格历史）');

// ── 5) 清单完整性 ──
const manifest = read('app/src/main/AndroidManifest.xml');
for (const a of ['.SplashActivity', '.LoginActivity', '.MainActivity']) {
  if (!manifest.includes(a)) errors.push(`Manifest 缺少 ${a}`);
}
if (manifest.includes('.PriceService') || manifest.includes('.BootReceiver')) {
  errors.push('Manifest 仍声明了已删除的 PriceService / BootReceiver');
}

// ── 输出 ──
for (const n of notes) console.log('  · ' + n);
if (errors.length === 0) {
  const iconCount = Object.keys(JSON.parse(readFileSync('lock/icon.json','utf8')).files).length;
  console.log(`自检通过：登录层 ${Object.keys(JSON.parse(readFileSync(LOCK, 'utf8')).files).length} 个文件受保护 · 图标 ${iconCount} 个文件已锁定 · 清单完整`);
  process.exit(0);
}
console.error(`自检失败（${errors.length} 项）：`);
for (const e of errors) console.error('  ✗ ' + e);
process.exit(1);
