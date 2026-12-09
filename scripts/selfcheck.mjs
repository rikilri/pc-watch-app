#!/usr/bin/env node
/**
 * 自检系统：任何一项不过 → 退出码 1，CI 直接失败，禁止出包。
 * 检查项：
 *  1) UI 契约：六大板块是否都在源码里、字段是否齐全
 *  2) 型号校验器：用固定样本验证 4070 不会误收 4060/水冷/二手
 *  3) 价格区间：异常报价必须被拒
 *  4) 构建完整性：Manifest 关键权限、MainActivity 是否含板块标题
 *  5) 数据新鲜度：本地价格文件是否过期（可跳过）
 */
import { readFileSync, existsSync } from 'node:fs'

const contract = JSON.parse(readFileSync('spec/ui-contract.json', 'utf8'))
const mainSrc = readFileSync('app/src/main/java/com/pcwatch/app/MainActivity.java', 'utf8')
const matcherSrc = readFileSync('app/src/main/java/com/pcwatch/app/Matcher.java', 'utf8')
const manifest = readFileSync('app/src/main/AndroidManifest.xml', 'utf8')

const errors = []
const notes = []

// ── 1. UI 契约 ─────────────────────────────
const REQUIRED_SECTIONS = contract.sections.map((s) => s.name)
const SECTION_CN = {
  '大盘形势': '① 大盘形势',
  '价格曲线': '② 价格曲线',
  '下个周期形势': '③ 下个周期形势',
  '最低价商品': '④ 最低价商品',
  '三平台比价': '⑤ 三平台比价'
}
for (const s of contract.sections) {
  const cn = SECTION_CN[s.name]
  if (!cn) continue
  if (!mainSrc.includes(cn)) errors.push(`UI 契约：板块「${s.name}」在 MainActivity 中缺失`)
  for (const field of s.requiredFields || []) {
    if (!mainSrc.includes(field) && !mainSrc.includes(field.replace(/ /g, ''))) {
      // 字段可能由常量拼接，宽松匹配：去掉空格再找
      errors.push(`UI 契约：板块「${s.name}」缺字段「${field}」`)
    }
  }
}
if (!mainSrc.includes('选择商品') && !mainSrc.includes('添加商品')) {
  errors.push('UI 契约：缺少商品选择器入口')
}

// ── 1b. 页面契约：启动页 / 登录页 / 主页 ──────
import { readFileSync as rf } from 'node:fs'
const splashSrc = rf('app/src/main/java/com/pcwatch/app/SplashActivity.java', 'utf8')
const loginSrc = rf('app/src/main/java/com/pcwatch/app/LoginActivity.java', 'utf8')
const logosSrc = rf('app/src/main/java/com/pcwatch/app/LogoView.java', 'utf8')
const authSrc = rf('app/src/main/java/com/pcwatch/app/Auth.java', 'utf8')
const dlgSrc = rf('app/src/main/java/com/pcwatch/app/LoginDialog.java', 'utf8')
for (const sc of contract.screens || []) {
    const src = sc.id === 'splash'
    ? (rf('app/src/main/java/com/pcwatch/app/SplashView.java','utf8') + splashSrc)
    : sc.id === 'login' ? (loginSrc + authSrc + dlgSrc) : mainSrc
  for (const str of sc.requiredStrings || []) {
    const hay = (str === '好物' || str === 'DP') ? logosSrc : src
    if (!hay.includes(str)) errors.push(`页面契约：${sc.name} 缺内容「${str}」`)
  }
}
if (!loginSrc.includes('phoneLabel = new TextView(this)')) {
  errors.push('LoginActivity: phoneLabel 未创建就被使用（会 NPE 闪退）')
}

if (!logosSrc.includes('mark_haowu')) errors.push('LogoView 未接入「好物」标识（mark_haowu）')
const splashView = rf('app/src/main/java/com/pcwatch/app/SplashView.java', 'utf8')
for (const s2 of ['盯好物', '买好价', '上好物盯盘', '好物盯盘']) {
  if (!splashView.includes(s2)) errors.push(`启动页缺少文案「${s2}」`)
}
if (!manifest.includes('SplashActivity') || !manifest.includes('LoginActivity')) {
  errors.push('Manifest 未注册启动页/登录页')
}
if (!manifest.includes('@mipmap/ic_launcher')) errors.push('Manifest 未设置应用图标')

// ── 1c. 自定义 View 必须继承自 View 且已 import ────
import { readdirSync } from 'node:fs'
const javaDir = 'app/src/main/java/com/pcwatch/app'
for (const f of readdirSync(javaDir)) {
  if (!f.endsWith('.java')) continue
  const src = rf(`${javaDir}/${f}`, 'utf8')
  if (/extends View\b/.test(src) && !src.includes('import android.view.View;')) {
    errors.push(`${f}: 继承 View 但缺少 import android.view.View;`)
  }
}

// ── 1d. lambda 里不得复用外层同名变量（曾导致编译失败） ────
const svcSrc = rf('app/src/main/java/com/pcwatch/app/PriceService.java', 'utf8')
const lambdaBlock = svcSrc.split('fetchProduct(kw, platforms -> {')[1] || ''
const lambdaShadow = /for \(int i =/.test(lambdaBlock.split('});')[0])
if (lambdaShadow) errors.push('PriceService: lambda 内复用了外层变量 i，会导致编译失败')

// ── 2. 型号校验器（核心防错） ────────────────
function acceptJd(keyword, title, price) {
  // 与 Matcher.java 同规则的最小 JS 复刻，用于离线回归
  const EXCLUDE = ['二手','拆机','矿卡','维修','配件','水冷头','水冷块','散热器','散热片','支架','转接','延长线','主板','套装','整机','笔记本','显卡坞','模型','手办','贴纸']
  const t = title.toLowerCase().replace(/\s/g, '')
  const k = keyword.toLowerCase()
  for (const bad of EXCLUDE) if (title.includes(bad)) return false
  const CONF = {
    '4070': ['4060','4070ti','4080','4090','5070','5060','3070','3080','移动版'],
    '4060': ['4070','4050','3060','4060ti','5060']
  }
  for (const key of Object.keys(CONF)) {
    if (k.includes(key)) for (const bad of CONF[key]) {
      if (t.includes(bad) && !k.replace(/\s/g,'').includes(bad)) return false
    }
  }
  const num = (k.match(/\d{4,5}/) || [])[0]
  if (num && !t.includes(num)) return false
  if (k.includes('super') && !t.includes('super')) return false
  const RANGE = { '4070 super': [2500, 7000], '4070': [2000, 6500], '4060': [1200, 3500], '9800x3d': [2000, 5000] }
  for (const key of Object.keys(RANGE)) {
    if (k.includes(key)) {
      const [lo, hi] = RANGE[key]
      if (price < lo || price > hi) return false
    }
  }
  return true
}

const cases = [
  { kw: 'RTX 4070 SUPER 金属大师', title: '影驰 RTX 4070 SUPER 金属大师 OC 12GB', price: 4129, want: true,  why: '正品应通过' },
  { kw: 'RTX 4070 SUPER 金属大师', title: '影驰 RTX 4060 金属大师 8GB',          price: 2199, want: false, why: '4060 必须被拒' },
  { kw: 'RTX 4070 SUPER 金属大师', title: 'RTX 4070 Ti SUPER 金属大师 16GB',      price: 5999, want: false, why: 'Ti 版必须被拒' },
  { kw: 'RTX 4070 SUPER 金属大师', title: '显卡水冷头 适配 4070 SUPER',           price: 399,  want: false, why: '水冷头必须被拒' },
  { kw: 'RTX 4070 SUPER 金属大师', title: '二手 影驰 4070 SUPER 金属大师',        price: 2600, want: false, why: '二手必须被拒' },
  { kw: 'RTX 4070 SUPER 金属大师', title: '影驰 4070 SUPER 金属大师 显卡支架',    price: 59,   want: false, why: '支架必须被拒' },
  { kw: 'RTX 4070 SUPER 金属大师', title: '影驰 RTX 4070 SUPER 金属大师 OC',      price: 199,  want: false, why: '价格异常必须被拒' },
  { kw: 'AMD 9800X3D 盒装',        title: 'AMD 锐龙 7 9800X3D 盒装 CPU',          price: 2879, want: true,  why: '正品应通过' },
  { kw: 'AMD 9800X3D 盒装',        title: 'AMD 锐龙 7 7800X3D 盒装 CPU',          price: 2199, want: false, why: '7800X3D 必须被拒' }
]
for (const c of cases) {
  const got = acceptJd(c.kw, c.title, c.price)
  if (got !== c.want) errors.push(`型号校验：${c.why} —— 「${c.title}」期望 ${c.want} 实得 ${got}`)
}

// ── 3. Matcher.java 结构守则：禁止嵌套数组字面量（曾导致编译失败） ────
if (matcherSrc.includes('new String[]{')) {
  errors.push('Matcher.java 使用了嵌套数组字面量（new String[]{...}），必须改成扁平 String[][]')
}
for (const token of ['CONFUSABLE', 'RANGE', 'EXCLUDE', 'pickLowest']) {
  if (!matcherSrc.includes(token)) errors.push(`Matcher.java 缺少规则表：${token}`)
}

// ── 3b. Matcher.java 是否真的覆盖这些规则 ────
if (!matcherSrc.includes('pickLowest(String keyword, List<JSONObject> candidates, String platform)')) {
  errors.push('Matcher.pickLowest 未接收 platform（渠道可信度过滤会失效）')
}
for (const token of ['EXCLUDE', 'CONFUSABLE', 'RANGE', 'pickLowest', 'TRUST']) {
  if (!matcherSrc.includes(token)) errors.push(`Matcher.java 缺少关键规则：${token}`)
}

// ── 4. 构建完整性 ──────────────────────────
for (const perm of ['FOREGROUND_SERVICE_DATA_SYNC', 'POST_NOTIFICATIONS', 'INTERNET']) {
  if (!manifest.includes(perm)) errors.push(`Manifest 缺少权限：${perm}`)
}
if (!loginSrc.includes('shouldOverrideUrlLoading') && !dlgSrc.includes('shouldOverrideUrlLoading')) {
  errors.push('缺少自定义 scheme 拦截，拼多多等页面会报 ERR_UNKNOWN_URL_SCHEME')
}

// ── 5. 数据新鲜度（可选） ───────────────────
if (existsSync('data/prices.json')) {
  const d = JSON.parse(readFileSync('data/prices.json', 'utf8'))
  const at = Date.parse(d.updatedAt || '')
  if (Number.isFinite(at)) {
    const hours = (Date.now() - at) / 3600000
    if (hours > 24) notes.push(`数据已 ${hours.toFixed(1)} 小时未更新（非致命，App 会显示黄字）`)
  }
}

console.log(`自检：契约 ${contract.sections.length} 个板块 · 用例 ${cases.length} 条`)
console.log(`错误 ${errors.length}｜提示 ${notes.length}`)
for (const e of errors) console.log('  ✗', e)
for (const n of notes) console.log('  ⚠', n)
process.exit(errors.length ? 1 : 0)
