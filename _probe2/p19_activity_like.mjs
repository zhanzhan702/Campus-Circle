// 活动点赞功能验证：详情点赞/取消、列表点赞数、底栏布局、截图更新
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const PORT = 9373
const BASE = 'http://localhost:5181'
const API = 'http://localhost:3100'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

async function apiDetail(token, id) {
  const res = await fetch(API + '/api/activities/' + id, { headers: { Authorization: 'Bearer ' + token } })
  return res.json()
}
async function loginApi(account, password) {
  const res = await fetch(API + '/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ account, password })
  })
  return (await res.json()).token
}
const token = await loginApi('20240101', '123456')
// 找到演示活动
const list = await (await fetch(API + '/api/activities?keyword=' + encodeURIComponent('答辩演示·社团开放日') + '&page=1&pageSize=5',
  { headers: { Authorization: 'Bearer ' + token } })).json()
const demo = list.list[0]
check('演示活动存在', !!demo, { id: demo && demo.id, title: demo && demo.title })
const activityId = demo.id

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1800)

  // 活动列表：卡片显示点赞数 + 截图 08
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[1].click()`)
  await page.waitFor(`document.querySelectorAll('.activity-card').length > 0`, 60000)
  await sleep(1800)
  const cardLike = await page.evaluate(`(() => {
    const card = Array.from(document.querySelectorAll('.activity-card')).find(c => c.textContent.includes('答辩演示·社团开放日'));
    if (!card) return null;
    const info = card.querySelector('.like-info');
    return { text: info ? info.textContent.trim() : '', hasHeart: !!card.querySelector('.like-info .so-icon') };
  })()`)
  const clean = (t) => (t || '').replace(/[\ue000-\uf8ff]/g, '').trim()
  check('活动卡片显示点赞数', !!cardLike && cardLike.hasHeart && /^\d+$/.test(clean(cardLike.text)), cardLike)
  await page.screenshot(SHOTS + '\\08-activity-list.png')
  console.log('shot 08-activity-list')

  // 进入详情
  await page.evaluate(`(() => {
    const card = Array.from(document.querySelectorAll('.activity-card')).find(c => c.textContent.includes('答辩演示·社团开放日'));
    if (card) card.click();
    return !!card;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/detail') >= 0`, 40000)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(1800)

  const barInfo = await page.evaluate(`(() => {
    const bar = document.querySelector('.bottom-bar');
    const actions = Array.from(bar.querySelectorAll('.bottom-action')).map(a => ({ text: a.textContent.trim(), w: Math.round(a.getBoundingClientRect().width) }));
    const btns = Array.from(bar.querySelectorAll('.btn')).map(b => ({ text: b.textContent.trim(), w: Math.round(b.getBoundingClientRect().width), right: Math.round(b.getBoundingClientRect().right) }));
    return { actions, btns, winW: innerWidth, barRight: Math.round(bar.getBoundingClientRect().right) };
  })()`)
  console.log('底栏:', JSON.stringify(barInfo))
  check('底栏新增点赞按钮（心形 + 数量）', barInfo.actions.length >= 3 && /^\d+$/.test(clean(barInfo.actions[0].text)) && barInfo.btns.every(b => b.right <= barInfo.winW + 1), barInfo)

  // 点击点赞
  const before = await apiDetail(token, activityId)
  await page.evaluate(`document.querySelectorAll('.bottom-bar .bottom-action')[0].click()`)
  await sleep(1500)
  const afterLike = await page.evaluate(`(() => {
    const a = document.querySelectorAll('.bottom-bar .bottom-action')[0];
    return { text: a.textContent.trim(), color: getComputedStyle(a.querySelector('.so-icon')).color };
  })()`)
  const d1 = await apiDetail(token, activityId)
  const expectLiked = !before.liked
  check('点击点赞后状态翻转且数量与接口一致', clean(afterLike.text) === String(d1.likeCount) && d1.liked === expectLiked && d1.likeCount === (before.likeCount + (expectLiked ? 1 : -1)), { before: { liked: before.liked, likeCount: before.likeCount }, after: { liked: d1.liked, likeCount: d1.likeCount }, ui: clean(afterLike.text), color: afterLike.color })
  await page.screenshot(SHOTS + '\\09-activity-detail.png')
  console.log('shot 09-activity-detail（含点赞按钮）')

  // 取消点赞
  await page.evaluate(`document.querySelectorAll('.bottom-bar .bottom-action')[0].click()`)
  await sleep(1500)
  const d2 = await apiDetail(token, activityId)
  const afterUnlike = await page.evaluate(`document.querySelectorAll('.bottom-bar .bottom-action')[0].textContent.trim()`)
  check('再次点击状态翻转', clean(afterUnlike) === String(d2.likeCount) && d2.liked === !d1.liked, { afterUnlike: clean(afterUnlike), api: { liked: d2.liked, likeCount: d2.likeCount } })

  // 再点一次点赞，保持演示数据有 1 个赞，并返回列表验证卡片计数
  await page.evaluate(`document.querySelectorAll('.bottom-bar .bottom-action')[0].click()`)
  await sleep(1500)
  await page.evaluate(`history.back()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/list') >= 0`, 30000)
  await sleep(2000)
  const cardLike2 = await page.evaluate(`(() => {
    const card = Array.from(document.querySelectorAll('.activity-card')).find(c => c.textContent.includes('答辩演示·社团开放日'));
    return card ? card.querySelector('.like-info').textContent.trim() : '';
  })()`)
  const d3 = await apiDetail(token, activityId)
  check('返回列表后卡片点赞数与接口一致', clean(cardLike2) === String(d3.likeCount), { card: clean(cardLike2), api: d3.likeCount })
  await page.screenshot(SHOTS + '\\08-activity-list.png')
  console.log('shot 08-activity-list（点赞后）')

  const failed = checks.filter((c) => !c.ok).length
  console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
  if (failed) process.exitCode = 1
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
