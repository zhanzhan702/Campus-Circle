// 响应式布局验证：1440 桌面 / 1024 笔记本 / 390 手机；检查版心、两栏/两列、tabBar 导航坞与底部固定栏
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
const PORT = 9393
const BASE = 'http://localhost:5181'
const checks = []
function check(name, ok, extra) { checks.push(ok); console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra !== undefined ? ' -> ' + JSON.stringify(extra) : '')) }
setTimeout(() => { console.log('TIMEOUT'); process.exit(3) }, 300000)

// 动态取当前演示活动 / 动态 id（重新导入演示数据后 id 会变化）
const lr = await (await fetch('http://localhost:3100/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ account: '20240101', password: '123456' }) })).json()
const ar = await (await fetch('http://localhost:3100/api/activities?keyword=' + encodeURIComponent('答辩演示·社团开放日'), { headers: { Authorization: 'Bearer ' + lr.token } })).json()
const pr = await (await fetch('http://localhost:3100/api/posts?page=1&pageSize=30', { headers: { Authorization: 'Bearer ' + lr.token } })).json()
const DEMO_ACTIVITY_ID = ar.list[0].id
const FIRST_POST_ID = pr.list[0].id
const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  const viewport = async (width, height, dpr, mobile) => { await page.send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: dpr, mobile }); await sleep(500) }
  const info = () => page.evaluate(`(() => {
    const $ = (s) => document.querySelector(s); const r = (s) => { const e = $(s); if (!e) return null; const b = e.getBoundingClientRect(); return { x: Math.round(b.x), y: Math.round(b.y), w: Math.round(b.width), h: Math.round(b.height) } };
    return { sw: document.documentElement.scrollWidth, iw: innerWidth, body: r('uni-page-body'), tab: r('.uni-tabbar'), content: r('.content') };
  })()`)

  // ---------- 1440 桌面 ----------
  await viewport(1440, 960, 1, false)
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  let i = await info()
  check('1440 登录页版心 780px 居中', i.body.w === 780 && i.body.x === Math.round((1440 - 780) / 2), i.body)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(2200)
  i = await info()
  const home = await page.evaluate(`(() => { const s = document.querySelector('.home-side').getBoundingClientRect(); const m = document.querySelector('.home-main').getBoundingClientRect(); return { display: getComputedStyle(document.querySelector('.home-layout')).display, side:{x:Math.round(s.x),y:Math.round(s.y),w:Math.round(s.width)}, main:{x:Math.round(m.x),y:Math.round(m.y),w:Math.round(m.width)} } })()`)
  check('1440 首页版心 1200px', i.body.w === 1200, i.body)
  check('首页桌面端两栏：信息流在左、近期活动在右', home.display === 'grid' && home.main.y === home.side.y && home.main.x < home.side.x && home.side.w === 360, home)
  check('tabBar 收拢为居中导航坞（760px）', i.tab.w === 760 && Math.abs(i.tab.x - 340) <= 1, i.tab)
  check('1440 无横向溢出', i.sw === i.iw, { sw: i.sw, iw: i.iw })

  await page.evaluate(`location.hash = '#/pages/activity/list'`); await sleep(2000)
  i = await info()
  const grid = await page.evaluate(`(() => { const g = document.querySelector('.activity-grid'); const cards = Array.from(document.querySelectorAll('.activity-card')); const rects = cards.slice(0,3).map(c => { const b = c.getBoundingClientRect(); return { x: Math.round(b.x), y: Math.round(b.y), w: Math.round(b.width) } }); return { display: getComputedStyle(g).display, cols: getComputedStyle(g).gridTemplateColumns.split(' ').length, rects, cover: (() => { const b = document.querySelector('.activity-card .cover').getBoundingClientRect(); return { w: Math.round(b.width), h: Math.round(b.height), ratio: +(b.width / b.height).toFixed(2) } })() } })()`)
  check('活动列表桌面端两列卡片栅格（前两张同一行、第三张换行）', grid.display === 'grid' && grid.cols === 2 && grid.rects[0].y === grid.rects[1].y && grid.rects[2].y > grid.rects[0].y, grid)
  check('活动封面按原图 750×420 比例显示（不再拉成扁长条）', Math.abs(grid.cover.ratio - 1.79) < 0.05 && grid.cover.h > 250, grid.cover)
  check('活动列表版心 1120px', i.body.w === 1120, i.body)

  await page.evaluate(`location.hash = '#/pages/activity/detail?id=${DEMO_ACTIVITY_ID}'`); await sleep(2000)
  i = await info()
  const bar = await page.evaluate(`(() => { const b = document.querySelector('.bottom-bar').getBoundingClientRect(); return { x: Math.round(b.x), w: Math.round(b.width), y: Math.round(b.y) } })()`)
  check('活动详情版心 900 + 固定底栏同宽对齐', i.body.w === 900 && bar.w === 900 && bar.x === 270, { body: i.body, bar })
  await page.evaluate(`history.back()`); await sleep(1200)

  await page.evaluate(`location.hash = '#/pages/message/list'`); await sleep(1500)
  i = await info()
  check('消息页桌面版心 900px', i.body.w === 900, i.body)

  await page.evaluate(`location.hash = '#/pages/post/detail?id=${FIRST_POST_ID}'`); await sleep(1600)
  i = await info()
  const postBar = await page.evaluate(`(() => { const b = document.querySelector('.bottom-bar').getBoundingClientRect(); return { x: Math.round(b.x), w: Math.round(b.width) } })()`)
  check('动态详情版心 900 + 固定评论栏同宽对齐', i.body.w === 900 && postBar.w === 900 && postBar.x === 270, { body: i.body, postBar })
  await page.evaluate(`history.back()`); await sleep(1000)

  // ---------- 1024 笔记本 ----------
  await viewport(1024, 768, 1, false)
  await page.evaluate(`location.hash = '#/pages/index/index'`); await sleep(1600)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 30000)
  i = await info()
  const home1024 = await page.evaluate(`(() => { const m = document.querySelector('.home-main').getBoundingClientRect(); const s = document.querySelector('.home-side').getBoundingClientRect(); return { mainW: Math.round(m.width), sideW: Math.round(s.width), display: getComputedStyle(document.querySelector('.home-layout')).display } })()`)
  check('1024 仍为桌面两栏且无横向溢出', home1024.display === 'grid' && home1024.mainW > 400 && home1024.sideW === 360 && i.sw === i.iw, { home1024, sw: i.sw, iw: i.iw })
  check('1024 tabBar 居中导航坞宽度 760px', i.tab.w === 760 && Math.abs(i.tab.x - 132) <= 1, i.tab)

  // ---------- 390 手机 ----------
  await viewport(390, 844, 2, true)
  await page.evaluate(`location.reload()`)
  await sleep(2600)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 60000)
  await sleep(1500)
  i = await info()
  const mobile = await page.evaluate(`(() => { const m = document.querySelector('.home-main').getBoundingClientRect(); const s = document.querySelector('.home-side').getBoundingClientRect(); const t = document.querySelector('.uni-tabbar').getBoundingClientRect(); return { display: getComputedStyle(document.querySelector('.home-layout')).display, sideTop: Math.round(s.top), mainTop: Math.round(m.top), tabW: Math.round(t.width), tabX: Math.round(t.x) } })()`)
  check('390 手机首页仍为原单栏布局（近期活动在动态之前、无两栏）', mobile.display === 'block' && mobile.sideTop < mobile.mainTop && i.sw === i.iw, mobile)
  check('390 手机 tabBar 仍贴底通栏', mobile.tabW === 390 && mobile.tabX === 0, { tabW: mobile.tabW, tabX: mobile.tabX })
  await page.evaluate(`location.hash = '#/pages/activity/list'`); await sleep(1800)
  const mg = await page.evaluate(`(() => { const g = document.querySelector('.activity-grid'); const c = document.querySelectorAll('.activity-card'); return { display: getComputedStyle(g).display, cols: getComputedStyle(g).gridTemplateColumns, first2y: [Math.round(c[0].getBoundingClientRect().y), Math.round(c[1].getBoundingClientRect().y)], w: Math.round(document.querySelector('uni-page-body').getBoundingClientRect().width) } })()`)
  check('390 手机活动列表为单列、版心 390', mg.display === 'block' && mg.w === 390, mg)

  const failed = checks.filter((c) => !c).length
  console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
  if (failed) process.exitCode = 1
} catch (e) { console.error('ERR', e.message); process.exitCode = 1 } finally { killChrome(proc, userDataDir); await sleep(300); process.exit(process.exitCode || 0) }
