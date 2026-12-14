// 诊断：图片加载情况 + 聊天页布局尺寸 + 动态详情评论交互
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9364
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\_shots_debug'
import { mkdirSync } from 'node:fs'
mkdirSync(SHOTS, { recursive: true })

setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 240000)

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  page.onEvent((msg) => {
    if (msg.method === 'Network.loadingFailed') console.log('[net fail]', JSON.stringify(msg.params).slice(0, 300))
    if (msg.method === 'Network.responseReceived' && msg.params.response && msg.params.response.status >= 400) {
      console.log('[http ' + msg.params.response.status + ']', msg.params.response.url.slice(0, 160))
    }
  })
  await page.send('Network.enable', {})

  await page.goto(BASE + '/#/pages/login/login', 3000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(3000)

  console.log('=== 首页图片加载情况 ===')
  const imgs = await page.evaluate(`(() => {
    return Array.from(document.querySelectorAll('img')).map(i => ({
      src: (i.currentSrc || i.src || '').slice(-70),
      natural: i.naturalWidth + 'x' + i.naturalHeight,
      client: i.clientWidth + 'x' + i.clientHeight,
      complete: i.complete
    }));
  })()`)
  console.log(JSON.stringify(imgs, null, 1).slice(0, 3000))
  await page.screenshot(SHOTS + '\\home-images.png')

  // 活动详情页图片
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[1].click()`)
  await page.waitFor(`document.querySelectorAll('.activity-card').length > 0`, 60000)
  await sleep(1500)
  await page.evaluate(`(() => { const c = Array.from(document.querySelectorAll('.activity-card')).find(x => x.textContent.includes('答辩演示·社团开放日')); if (c) c.click(); return !!c })()`)
  await sleep(2500)
  const imgs2 = await page.evaluate(`Array.from(document.querySelectorAll('img')).map(i => ({ src: (i.currentSrc||i.src||'').slice(-60), natural: i.naturalWidth+'x'+i.naturalHeight }))`)
  console.log('=== 活动详情图片 ===')
  console.log(JSON.stringify(imgs2, null, 1))
  await page.screenshot(SHOTS + '\\activity-detail.png')

  // 动态详情页
  await page.evaluate(`location.hash = '#/pages/index/index'`)
  await sleep(2500)
  await page.evaluate(`document.querySelectorAll('.post-card')[0].click()`)
  await page.waitFor(`document.body.textContent.includes('评论')`, 60000)
  await sleep(2000)
  const detailLayout = await page.evaluate(`(() => {
    const page = document.querySelector('.page');
    const bar = document.querySelector('.bottom-bar');
    return {
      bodyH: document.body.scrollHeight, winH: innerHeight,
      pageH: page ? page.scrollHeight : null,
      barTop: bar ? Math.round(bar.getBoundingClientRect().top) : null,
      barBottom: bar ? Math.round(bar.getBoundingClientRect().bottom) : null,
      hasSheet: !!document.querySelector('.comment-sheet')
    };
  })()`)
  console.log('=== 动态详情布局 ===', JSON.stringify(detailLayout))
  await page.screenshot(SHOTS + '\\post-detail.png')

  // 聊天页布局
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[3].click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/list') >= 0`, 40000)
  await sleep(1500)
  await page.evaluate(`document.querySelector('.chat-row').click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0`, 40000)
  await sleep(2500)
  const chatLayout = await page.evaluate(`(() => {
    const page = document.querySelector('.page');
    const scroll = document.querySelector('.message-scroll');
    const inputBar = document.querySelector('.input-bar');
    const r = (el) => el ? { top: Math.round(el.getBoundingClientRect().top), bottom: Math.round(el.getBoundingClientRect().bottom), h: Math.round(el.getBoundingClientRect().height) } : null;
    return {
      winH: innerHeight,
      bodyH: document.body.scrollHeight,
      docH: document.documentElement.scrollHeight,
      scrollY: window.scrollY,
      page: r(page), scroll: r(scroll), inputBar: r(inputBar),
      uniPageBody: r(document.querySelector('uni-page-body')),
      uniPage: r(document.querySelector('uni-page'))
    };
  })()`)
  console.log('=== 聊天页布局 ===', JSON.stringify(chatLayout, null, 1))
  await page.screenshot(SHOTS + '\\chat.png')
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
