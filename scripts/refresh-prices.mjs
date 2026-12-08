// 定时抓取：把每个 watchlist 商品的价格写进 data/prices.json。
// 只依赖 Node 内置能力；任何一步失败都保留上一次的数据并标 stale，绝不写假数据。
import { readFileSync, writeFileSync, existsSync } from 'node:fs'

const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36'
const watch = JSON.parse(readFileSync('data/watchlist.json', 'utf8'))
const OUT = 'data/prices.json'
const prev = existsSync(OUT) ? JSON.parse(readFileSync(OUT, 'utf8')) : { items: [] }
const prevById = new Map((prev.items || []).map((it) => [it.id, it]))

async function getJson(url, timeoutMs = 10000) {
  const res = await fetch(url, {
    headers: { 'user-agent': UA, referer: 'https://item.jd.com/' },
    signal: AbortSignal.timeout(timeoutMs),
  })
  if (!res.ok) throw new Error(`HTTP ${res.status}`)
  const text = await res.text()
  return JSON.parse(text.trim().replace(/^[^[{]*/, '').replace(/[)\]};]*$/, ''))
}

/** 京东联盟官方接口（有 Key 时优先使用；合法、稳定、不受地域限制） */
async function jdUnion(sku) {
  const { JD_UNION_APP_KEY: appKey, JD_UNION_APP_SECRET: appSecret, JD_UNION_ACCESS_TOKEN: accessToken } = process.env
  if (!appKey || !appSecret) return null
  const crypto = await import('node:crypto')
  const md5 = (x) => crypto.createHash('md5').update(x, 'utf8').digest('hex').toUpperCase()
  const ts = (() => {
    const d = new Date(Date.now() + 8 * 3600e3)
    const p = (n) => String(n).padStart(2, '0')
    return `${d.getUTCFullYear()}-${p(d.getUTCMonth() + 1)}-${p(d.getUTCDate())} ${p(d.getUTCHours())}:${p(d.getUTCMinutes())}:${p(d.getUTCSeconds())}`
  })()
  const params = {
    method: 'jd.union.open.goods.query',
    app_key: appKey,
    access_token: accessToken || '',
    timestamp: ts,
    format: 'json',
    v: '1.0',
    sign_method: 'md5',
    '360buy_param_json': JSON.stringify({ goodsReqDTO: { skuIds: [sku], pageIndex: 1, pageSize: 5 } }),
  }
  const joined = Object.keys(params).filter((k) => params[k] !== '').sort().map((k) => `${k}${params[k]}`).join('')
  params.sign = md5(`${appSecret}${joined}${appSecret}`)
  const url = `https://api.jd.com/routerjson?${new URLSearchParams(params)}`
  const res = await fetch(url, { signal: AbortSignal.timeout(12000) })
  if (!res.ok) throw new Error(`联盟 HTTP ${res.status}`)
  const body = await res.json()
  const payload = body?.jd_union_open_goods_query_response?.result
  const data = typeof payload === 'string' ? JSON.parse(payload) : payload
  const row = data?.data?.[0]
  if (!row) return { platform: 'jd', name: '京东', price: null, buyable: false, reason: '联盟未返回该商品（可能下架）', evidence: null }
  const price = Number(row?.priceInfo?.lowestPrice ?? row?.priceInfo?.price)
  const onSale = row?.isJdSale !== false
  return {
    platform: 'jd',
    name: '京东',
    price: Number.isFinite(price) && price > 0 ? Math.round(price) : null,
    buyable: Boolean(onSale && Number.isFinite(price) && price > 0),
    link: row?.materialUrl?.startsWith('http') ? row.materialUrl : `https://item.jd.com/${sku}.html`,
    reason: onSale ? '联盟接口：在售' : '联盟接口：已下架',
    evidence: { commission: row?.commissionInfo?.commissionShare },
  }
}

/** 京东公开接口：价格 + 库存状态（34 = 有货） */
async function jd(sku) {
  const evidence = {}
  let price = null
  let stockState = null
  try {
    const rows = await getJson(`https://p.3.cn/prices/mgets?skuIds=J_${sku}&type=1`)
    const row = Array.isArray(rows) ? rows[0] : rows
    const p = Number(row?.p ?? row?.op)
    if (Number.isFinite(p) && p > 0) price = Math.round(p)
    evidence.price = row
  } catch (e) {
    evidence.priceError = e.cause?.code || e.message
  }
  try {
    const st = await getJson(
      `https://c0.3.cn/stock?skuId=${sku}&area=1_72_2799_0&venderId=0&cat=670,677,679&buyNum=1&choseSuitSkuIds=&extraParam=%7B%7D`,
    )
    stockState = Number(st?.StockState)
    evidence.stock = { StockState: stockState, name: st?.StockStateName }
  } catch (e) {
    evidence.stockError = e.cause?.code || e.message
  }
  const buyable = Number.isFinite(price) && stockState === 34
  return {
    platform: 'jd',
    name: '京东',
    price,
    stockState,
    buyable,
    link: `https://item.jd.com/${sku}.html`,
    reason: buyable ? '有货（库存状态 34）' : Number.isFinite(price) ? `库存状态 ${stockState ?? '未知'}` : '拿不到价格',
    evidence,
  }
}

/** 淘宝客：有 Key 才启用（官方授权数据） */
async function tbUnion(itemId) {
  const { TBK_APP_KEY: appKey, TBK_APP_SECRET: appSecret } = process.env
  if (!appKey || !appSecret || !itemId) return null
  const crypto = await import('node:crypto')
  const md5 = (x) => crypto.createHash('md5').update(x, 'utf8').digest('hex').toUpperCase()
  const d = new Date(Date.now() + 8 * 3600e3)
  const p2 = (n) => String(n).padStart(2, '0')
  const ts = `${d.getUTCFullYear()}-${p2(d.getUTCMonth() + 1)}-${p2(d.getUTCDate())} ${p2(d.getUTCHours())}:${p2(d.getUTCMinutes())}:${p2(d.getUTCSeconds())}`
  const params = {
    method: 'taobao.tbk.item.info.get', app_key: appKey, timestamp: ts, format: 'json',
    v: '2.0', sign_method: 'md5', fields: 'num_iid,title,zk_final_price,nick,volume', num_iids: String(itemId),
  }
  const joined = Object.keys(params).sort().map((k) => `${k}${params[k]}`).join('')
  params.sign = md5(`${appSecret}${joined}${appSecret}`)
  const res = await fetch(`https://eco.taobao.com/router/rest?${new URLSearchParams(params)}`, { signal: AbortSignal.timeout(12000) })
  const body = await res.json()
  const row = body?.tbk_item_info_get_response?.results?.n_tbk_item?.[0]
  if (!row) return { platform: 'taobao', name: '淘宝', price: null, buyable: false, reason: '淘宝客未返回该商品' }
  const price = Number(row.zk_final_price)
  return { platform: 'taobao', name: '淘宝', price: Number.isFinite(price) ? Math.round(price) : null, buyable: Number.isFinite(price) && price > 0, link: `https://item.taobao.com/item.htm?id=${itemId}`, reason: '淘宝客：价格有效（无库存字段）' }
}

/** 多多进宝：有 Key 才启用 */
async function pddUnion(goodsId) {
  const { PDD_CLIENT_ID: clientId, PDD_CLIENT_SECRET: clientSecret } = process.env
  if (!clientId || !clientSecret || !goodsId) return null
  const crypto = await import('node:crypto')
  const md5 = (x) => crypto.createHash('md5').update(x, 'utf8').digest('hex').toUpperCase()
  const params = {
    type: 'pdd.ddk.goods.detail', client_id: clientId,
    timestamp: String(Math.floor(Date.now() / 1000)), data_type: 'JSON',
    goods_id_list: JSON.stringify([Number(goodsId)]),
  }
  const joined = Object.keys(params).sort().map((k) => `${k}${params[k]}`).join('')
  params.sign = md5(`${clientSecret}${joined}${clientSecret}`)
  const res = await fetch(`https://gw-api.pinduoduo.com/api/router?${new URLSearchParams(params)}`, { signal: AbortSignal.timeout(12000) })
  const body = await res.json()
  const row = body?.goods_detail_response?.goods_details?.[0]
  if (!row) return { platform: 'pdd', name: '拼多多', price: null, buyable: false, reason: '多多进宝未返回该商品' }
  const price = Number(row.min_group_price) / 100
  return { platform: 'pdd', name: '拼多多', price: Number.isFinite(price) ? Math.round(price) : null, buyable: Number.isFinite(price) && price > 0 && row?.quantity !== 0, link: `https://mobile.yangkeduo.com/goods.html?goods_id=${goodsId}`, reason: '多多进宝：在售' }
}

/** 第三级兜底：直接抓商品页，从 JSON-LD / 内联 JSON / 文本里找价格 */
async function jdPage(sku) {
  const evidence = {}
  try {
    const res = await fetch(`https://item.jd.com/${sku}.html`, {
      headers: { 'user-agent': UA, referer: 'https://www.jd.com/' },
      signal: AbortSignal.timeout(12000),
    })
    evidence.status = res.status
    if (!res.ok) return { platform: 'jd', name: '京东', price: null, buyable: false, reason: `商品页 HTTP ${res.status}`, evidence }
    const html = await res.text()
    evidence.bytes = html.length
    const cands = []
    const jsonLd = html.match(/"price"\s*:\s*"?(\d+(?:\.\d+)?)"?/i)
    if (jsonLd) cands.push(Number(jsonLd[1]))
    const yuan = html.match(/[¥￥]\s*([\d,]{3,9}(?:\.\d{1,2})?)/)
    if (yuan) cands.push(Number(yuan[1].replace(/,/g, '')))
    const usable = cands.filter((n) => Number.isFinite(n) && n > 50 && n < 200000)
    evidence.candidates = usable.slice(0, 5)
    const soldOut = /已下架|到货通知|暂无报价/.test(html)
    if (!usable.length || soldOut) {
      return { platform: 'jd', name: '京东', price: null, buyable: false, reason: soldOut ? '商品页显示下架/无货' : '商品页没有可读价格（前端渲染）', evidence }
    }
    return {
      platform: 'jd', name: '京东',
      price: Math.round(usable[0]),
      buyable: true,
      link: `https://item.jd.com/${sku}.html`,
      reason: '页面解析（兜底源，可能滞后）',
      evidence,
    }
  } catch (e) {
    return { platform: 'jd', name: '京东', price: null, buyable: false, reason: `页面抓取失败：${e.cause?.code || e.message}`, evidence }
  }
}

/** 给一条平台结果打上可信度标签：官方接口 3 / 公开接口 2 / 页面解析 1 */
function tagPlatform(x, source) {
  const conf = { union: 3, public_api: 2, page_parse: 1, user_report: 1 }[source] || 1
  return {
    platform: x.platform,
    name: x.name,
    price: Number.isFinite(x.price) ? x.price : null,
    link: x.link || null,
    buyable: Boolean(x.buyable && Number.isFinite(x.price)),
    reason: x.reason,
    source,
    confidence: conf,
    observedAt: new Date().toISOString(),
    verifiedBy: 0,
  }
}

const items = []
for (const it of watch.items) {
  const before = prevById.get(it.id)
  try {
    // 三个平台各自取价（有 Key 的走官方接口，没有的标记未配置）
    const tb = await tbUnion(it.taobaoItemId).catch(() => null)
    const pdd = await pddUnion(it.pddGoodsId).catch(() => null)
    const union = await jdUnion(it.sku).catch(() => null)
    let j = union && union.price ? union : null
    if (!j) {
      const pub = await jd(it.sku)
      j = pub.price ? pub : null
      if (!j) {
        const page = await jdPage(it.sku)
        j = page.price ? page : pub   // 全失败时保留公开接口的原因
      }
    }
    const all = [j, tb, pdd].filter(Boolean)
    const srcOf = (x) => (x === j ? (union && j === union ? 'union' : j.reason?.includes('页面解析') ? 'page_parse' : 'public_api') : x === tb ? 'union' : 'union')
    const platformsOut = all
      .map((x) => tagPlatform(x, srcOf(x)))
      .filter((x) => x.buyable)
      .sort((a, b) => a.price - b.price)
    const excludedOut = all
      .filter((x) => !(x.buyable && Number.isFinite(x.price)))
      .map((x) => ({ platform: x.platform, name: x.name, reason: x.reason, observedAt: new Date().toISOString() }))
    if (!tb) excludedOut.push({ platform: 'taobao', name: '淘宝', reason: '未配置淘宝客 Key 或商品 ID' })
    if (!pdd) excludedOut.push({ platform: 'pdd', name: '拼多多', reason: '未配置多多进宝 Key 或商品 ID' })

    const ok = j.buyable
    items.push({
      id: it.id,
      sku: it.sku,
      name: it.name,
      short: it.short,
      link: j.link,
      updatedAt: new Date().toISOString(),
      stale: !ok,
      buyable: ok,
      price: ok ? j.price : null,
      lastGoodPrice: ok ? j.price : before?.lastGoodPrice ?? before?.price ?? null,
      reason: j.reason,
      platforms: platformsOut,
      excluded: excludedOut,
      // 失败时留下原始证据，方便定位是"没网""被限流"还是"商品下架"
      evidence: ok ? undefined : j.evidence,
    })
  } catch (e) {
    items.push({
      id: it.id,
      sku: it.sku,
      name: it.name,
      short: it.short,
      link: `https://item.jd.com/${it.sku}.html`,
      updatedAt: new Date().toISOString(),
      stale: true,
      buyable: false,
      price: null,
      lastGoodPrice: before?.lastGoodPrice ?? before?.price ?? null,
      reason: `抓取异常：${e.message}`,
      platforms: [],
      excluded: [{ platform: 'jd', name: '京东', reason: `抓取异常：${e.message}` }],
    })
  }
}

const prevHealth = prev.health || { consecutiveFailures: 0, lastOkAt: null }
const okNow = items.some((i) => i.buyable)
const health = {
  status: okNow ? 'ok' : prevHealth.consecutiveFailures + 1 >= 3 ? 'fail' : 'warn',
  consecutiveFailures: okNow ? 0 : (prevHealth.consecutiveFailures || 0) + 1,
  lastOkAt: okNow ? new Date().toISOString() : prevHealth.lastOkAt || null,
}

const out = {
  schema: 1,
  updatedAt: new Date().toISOString(),
  source: 'github-actions',
  health,
  items,
}
writeFileSync(OUT, `${JSON.stringify(out, null, 2)}\n`, 'utf8')

const okCount = items.filter((i) => i.buyable).length
console.log(`刷新完成：${okCount}/${items.length} 个商品有货可买`)
for (const i of items) console.log(`  ${i.short}: ${i.buyable ? '¥' + i.price : '不可买'} — ${i.reason}`)
