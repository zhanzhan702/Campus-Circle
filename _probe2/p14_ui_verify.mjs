// UI 修复验证：图片加载 / 动态详情底部评论输入 / 聊天页布局
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const PORT = 9365
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\_shots_ui'
mkdirSync(SHOTS, { recursive: true })

const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 3000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(3500)

  // ---------- 1. 首页图片 ----------
  await page.evaluate(`window.scrollTo({ top: 900, behavior: 'instant' })`)
  await sleep(2000)
  const imgStat = await page.evaluate(`(() => {
    const imgs = Array.from(document.querySelectorAll('img'));
    const grid = imgs.filter(i => (i.currentSrc || i.src).indexOf('/uploads/') >= 0);
    return {
      total: imgs.length,
      uploads: grid.length,
      broken: grid.filter(i => !i.complete || i.naturalWidth === 0).length,
      sample: grid.slice(-6).map(i => (i.currentSrc || i.src).slice(-40) + ' ' + i.naturalWidth + 'x' + i.naturalHeight)
    };
  })()`)
  check('首页 /uploads 图片全部加载成功', imgStat.uploads >= 4 && imgStat.broken === 0, imgStat.sample)
  await page.screenshot(SHOTS + '\\01-home-images.png')

  // ---------- 2. 动态详情：底部输入框评论 + 回复 ----------
  await page.evaluate(`window.scrollTo({ top: 0, behavior: 'instant' })`)
  await sleep(600)
  const hasGridPost = await page.evaluate(`(() => {
    const cards = Array.from(document.querySelectorAll('.post-card'));
    const withImg = cards.find(c => c.querySelector('.image-grid'));
    if (withImg) { withImg.click(); return true }
    return false
  })()`)
  if (!hasGridPost) {
    await page.evaluate(`document.querySelectorAll('.post-card')[0].click()`)
  }
  await page.waitFor(`location.hash.indexOf('pages/post/detail') >= 0`, 40000)
  await page.waitFor(`document.body.textContent.includes('评论')`, 40000)
  await sleep(2500)

  const detailStat = await page.evaluate(`(() => {
    const bar = document.querySelector('.bottom-bar');
    const input = document.querySelector('.bottom-bar .comment-input');
    const imgs = Array.from(document.querySelectorAll('img')).filter(i => (i.currentSrc||i.src).indexOf('/uploads/') >= 0);
    return {
      hasBar: !!bar, hasInput: !!input,
      barBottom: bar ? Math.round(bar.getBoundingClientRect().bottom) : null,
      winH: innerHeight,
      imgCount: imgs.length,
      imgBroken: imgs.filter(i => !i.complete || i.naturalWidth === 0).length
    };
  })()`)
  check('动态详情有底部评论输入框且固定可见', detailStat.hasBar && detailStat.hasInput && detailStat.barBottom <= detailStat.winH + 1, detailStat)
  check('动态详情图片正常显示', detailStat.imgBroken === 0, detailStat.imgCount)

  // 直接输入评论并发送
  await page.typeInto('.bottom-bar .comment-input .uni-input-input', '自动化测试评论：底部输入框直接发送')
  await sleep(500)
  await page.screenshot(SHOTS + '\\02-post-detail-input.png')
  await page.evaluate(`document.querySelector('.bottom-bar .send-btn').click()`)
  await sleep(2200)
  const afterComment = await page.evaluate(`document.body.textContent`)
  check('输入框直接发送评论成功', afterComment.includes('自动化测试评论：底部输入框直接发送'))
  await page.screenshot(SHOTS + '\\03-post-detail-commented.png')

  // 点击某条评论的「回复」 -> 输入框出现回复提示 -> 输入并发送
  await page.evaluate(`(() => {
    const actions = Array.from(document.querySelectorAll('.comment-item .mini-action'));
    const t = actions.find(n => n.textContent.trim() === '回复');
    if (t) t.click();
    return !!t
  })()`)
  await sleep(900)
  const chipText = await page.evaluate(`(() => { const c = document.querySelector('.reply-chip'); return c ? c.textContent.trim() : '' })()`)
  check('点回复后出现回复提示', chipText.indexOf('回复 @') >= 0, chipText)
  await page.typeInto('.bottom-bar .comment-input .uni-input-input', '自动化测试回复：收到你的评论啦')
  await sleep(400)
  await page.screenshot(SHOTS + '\\04-post-detail-reply.png')
  await page.evaluate(`document.querySelector('.bottom-bar .send-btn').click()`)
  await sleep(2200)
  const afterReply = await page.evaluate(`document.body.textContent`)
  check('输入框发送回复成功（显示 回复 @）', afterReply.includes('回复 @') && afterReply.includes('自动化测试回复：收到你的评论啦'))

  // ---------- 3. 聊天页布局 ----------
  await page.evaluate(`history.back()`)
  await sleep(1500)
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[3].click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/list') >= 0`, 40000)
  await sleep(1500)
  await page.evaluate(`document.querySelector('.chat-row').click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0`, 40000)
  await sleep(2500)
  const chatStat = await page.evaluate(`(() => {
    const page = document.querySelector('.page');
    const scroll = document.querySelector('.message-scroll');
    const bar = document.querySelector('.input-bar');
    const r = (el) => el ? { top: Math.round(el.getBoundingClientRect().top), bottom: Math.round(el.getBoundingClientRect().bottom), h: Math.round(el.getBoundingClientRect().height) } : null;
    return {
      winH: innerHeight,
      bodyH: document.body.scrollHeight,
      pageH: page ? Math.round(page.getBoundingClientRect().height) : null,
      pageBottom: page ? Math.round(page.getBoundingClientRect().bottom) : null,
      scroll: r(scroll),
      inputBar: r(bar),
      scrollInternal: scroll ? scroll.scrollHeight > scroll.clientHeight : null
    };
  })()`)
  check('聊天页高度不超过屏幕', chatStat.pageBottom <= chatStat.winH + 1 && chatStat.bodyH <= chatStat.winH + 1, chatStat)
  check('聊天输入栏在屏幕内可见', chatStat.inputBar && chatStat.inputBar.bottom <= chatStat.winH + 1, chatStat.inputBar)
  await page.typeInto('.chat-input .uni-input-input', '自动化测试：聊天布局验证')
  await sleep(500)
  await page.evaluate(`document.querySelector('.send-btn').click()`)
  await sleep(2200)
  const chatText = await page.evaluate(`document.body.textContent`)
  check('聊天发送消息成功', chatText.includes('自动化测试：聊天布局验证'))
  await page.screenshot(SHOTS + '\\05-chat.png')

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
