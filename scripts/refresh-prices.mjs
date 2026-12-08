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

const items = []
for (const it of watch.items) {
  const before = prevById.get(it.id)
  try {
    const j = await jd(it.sku)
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
      platforms: ok
        ? [{ platform: 'jd', name: '京东', price: j.price, link: j.link, buyable: true, reason: j.reason }]
        : [],
      excluded: ok ? [] : [{ platform: 'jd', name: '京东', reason: j.reason }],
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

const out = {
  schema: 1,
  updatedAt: new Date().toISOString(),
  source: 'github-actions',
  items,
}
writeFileSync(OUT, `${JSON.stringify(out, null, 2)}\n`, 'utf8')

const okCount = items.filter((i) => i.buyable).length
console.log(`刷新完成：${okCount}/${items.length} 个商品有货可买`)
for (const i of items) console.log(`  ${i.short}: ${i.buyable ? '¥' + i.price : '不可买'} — ${i.reason}`)
