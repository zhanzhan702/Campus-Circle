// 录制「校园圈」演示视频：定时截图 + 脚本化操作（约 2 分钟）
import { mkdirSync, writeFileSync, rmSync, existsSync } from 'node:fs'
import path from 'node:path'
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9361
const BASE = 'http://localhost:5181'
const OUT = 'D:\\Code\\vite\\期末项目考核\\_video'
const FRAMES = path.join(OUT, 'frames')
const LOG = 'D:\\Code\\vite\\期末项目考核\\_probe2\\logs\\video.log'

if (existsSync(FRAMES)) rmSync(FRAMES, { recursive: true, force: true })
mkdirSync(FRAMES, { recursive: true })
mkdirSync('D:\\Code\\vite\\期末项目考核\\_probe2\\logs', { recursive: true })
const lines = []
function log(...args) {
  const text = args.map((a) => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ')
  lines.push(text)
  writeFileSync(LOG, lines.join('\n'))
  console.log(text)
}
setTimeout(() => { log('GLOBAL TIMEOUT'); process.exit(3) }, 480000)

const { proc, userDataDir } = launchChrome(PORT)
const frames = []

async function login(page, account, password) {
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await sleep(1600)
  await page.typeInto('input.uni-input-input', account)
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: password })
  await sleep(700)
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 150000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 150000)
  await sleep(2400)
}

async function logout(page) {
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 60000)
  await sleep(1200)
  await page.tapText('退出登录', 'uni-view')
  await sleep(1000)
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 30000)
  await sleep(600)
}

try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 6000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await sleep(1500)

  // 开始录屏：定时截图（每帧约 80~120ms，按时间戳编码，播放速度与真实时间一致）
  let recording = true
  const recordLoop = (async () => {
    while (recording) {
      try {
        const t = Date.now()
        const { data } = await page.send('Page.captureScreenshot', {
          format: 'jpeg',
          quality: 65,
          captureBeyondViewport: false
        })
        const index = frames.length
        const file = path.join(FRAMES, 'f' + String(index).padStart(5, '0') + '.jpg')
        writeFileSync(file, Buffer.from(data, 'base64'))
        frames.push({ file, t: t / 1000 })
      } catch (e) {
        /* 忽略单帧失败 */
      }
      await sleep(10)
    }
  })()
  log('录屏已开始')
  await sleep(1200)

  // ============ 学生：登录 ============
  await page.evaluate(`(() => {
    const chips = Array.from(document.querySelectorAll('.demo-chip'));
    if (chips[0]) chips[0].click();
    return true;
  })()`)
  await sleep(1400)
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 150000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 150000)
  await sleep(3200)

  // 首页滑动
  await page.evaluate(`window.scrollTo({ top: 560, behavior: 'smooth' })`)
  await sleep(2200)
  await page.evaluate(`window.scrollTo({ top: 0, behavior: 'smooth' })`)
  await sleep(1600)

  // 点赞第一条动态
  await page.evaluate(`(() => {
    const cards = document.querySelectorAll('.post-card');
    if (!cards.length) return false;
    cards[0].querySelectorAll('.action-item')[0].click();
    return true;
  })()`)
  await sleep(1800)

  // 动态详情 + 评论弹层
  await page.evaluate(`window.scrollTo({ top: 560, behavior: 'instant' })`)
  await sleep(500)
  await page.evaluate(`document.querySelectorAll('.post-card')[0].click()`)
  await page.waitFor(`location.hash.indexOf('pages/post/detail') >= 0`, 60000)
  await sleep(2600)
  await page.evaluate(`window.scrollTo({ top: 420, behavior: 'smooth' })`)
  await sleep(1600)
  // 底部固定输入框直接输入评论并发送
  await page.typeInto('.bottom-bar .comment-input .uni-input-input', '这波安利收下了，明天就去食堂试试！')
  await sleep(1200)
  await page.evaluate(`document.querySelector('.bottom-bar .send-btn').click()`)
  await sleep(2400)
  await page.evaluate(`history.back()`)
  await sleep(1600)

  log('学生登录完成 / 首页与动态详情演示完成')

  // ============ 活动 ============
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[1].click()`)
  await page.waitFor(`document.querySelectorAll('.activity-card').length > 0`, 60000)
  await sleep(2800)
  await page.evaluate(`(() => {
    const cards = Array.from(document.querySelectorAll('.activity-card'));
    const target = cards.find(c => c.textContent.includes('报名中')) || cards[0];
    target.click();
    return true;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/detail') >= 0`, 60000)
  await sleep(3200)
  await page.evaluate(`window.scrollTo({ top: 520, behavior: 'smooth' })`)
  await sleep(2200)
  await page.evaluate(`history.back()`)
  await sleep(1500)

  log('活动演示完成')

  // ============ 消息 ============
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[3].click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/list') >= 0`, 60000)
  await sleep(2400)
  await page.evaluate(`(() => {
    const tabs = Array.from(document.querySelectorAll('.tab-item'));
    const t = tabs.find(n => n.textContent.includes('系统通知'));
    if (t) t.click();
    return !!t;
  })()`)
  await sleep(2600)
  await page.evaluate(`(() => {
    const tabs = Array.from(document.querySelectorAll('.tab-item'));
    const t = tabs.find(n => n.textContent.trim().startsWith('私信'));
    if (t) t.click();
    return !!t;
  })()`)
  await sleep(1600)
  await page.evaluate(`document.querySelector('.chat-row').click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0`, 60000)
  await sleep(2600)
  await page.typeInto('.chat-input .uni-input-input', '你好，我也想报名迎新志愿者，请问还有名额吗？')
  await sleep(1000)
  await page.evaluate(`document.querySelector('.send-btn').click()`)
  await sleep(2400)
  await page.evaluate(`history.back()`)
  await sleep(1500)

  log('消息演示完成')

  // ============ 发布 ============
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[2].click()`)
  await page.waitFor(`location.hash.indexOf('pages/publish/publish') >= 0`, 60000)
  await sleep(1800)
  await page.typeInto('textarea', '社团招新嘉年华太热闹了！加入了摄影协会，期待以后的外拍活动～')
  await sleep(700)
  await page.evaluate(`(() => {
    const topics = Array.from(document.querySelectorAll('.topic-chip'));
    if (topics[2]) topics[2].click();
    return true;
  })()`)
  await sleep(1800)
  await page.tapText('发布动态', 'uni-view')
  await page.waitFor(`document.body.textContent.includes('等待管理员审核')`, 30000)
  await sleep(2400)

  log('发布演示完成')

  // ============ 我的 ============
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 60000)
  await sleep(2600)
  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const t = items.find(n => n.textContent.includes('我的报名'));
    if (t) t.click();
    return !!t;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/enrollments') >= 0`, 60000)
  await sleep(2400)
  await page.evaluate(`history.back()`)
  await sleep(1500)

  log('我的页面演示完成')

  // ============ 管理员：审核 ============
  await logout(page)
  await login(page, 'admin', '123456')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('管理员功能')`, 60000)
  await sleep(1600)
  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const t = items.find(n => n.textContent.includes('内容审核'));
    if (t) t.click();
    return !!t;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/admin/review') >= 0`, 60000)
  await sleep(2600)
  await page.evaluate(`(() => {
    const btn = Array.from(document.querySelectorAll('.review-card .act')).find(n => n.textContent.trim() === '通过');
    if (btn) btn.click();
    return !!btn;
  })()`)
  await sleep(2600)

  log('管理员审核演示完成')

  // ============ 教师：活动管理 ============
  await logout(page)
  await login(page, 'teacher', '123456')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('教师功能')`, 60000)
  await sleep(1000)
  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const t = items.find(n => n.textContent.includes('活动管理'));
    if (t) t.click();
    return !!t;
  })()`)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 60000)
  await sleep(2800)
  await page.evaluate(`window.scrollTo({ top: 300, behavior: 'smooth' })`)
  await sleep(2000)
  await page.tapText('签到统计', 'uni-view')
  await sleep(2200)

  // 结束录屏
  recording = false
  await recordLoop
  await sleep(300)
  log('录屏帧数:', frames.length)

  // 生成 concat 列表：main 段（每帧持续到下一帧）
  const norm = (p) => p.replace(/\\/g, '/')
  const mainLines = []
  for (let i = 0; i < frames.length; i++) {
    const next = i + 1 < frames.length ? frames[i + 1].t : frames[i].t + 0.3
    const duration = Math.max(0.05, Math.min(1.5, next - frames[i].t))
    mainLines.push(`file '${norm(frames[i].file)}'`)
    mainLines.push(`duration ${duration.toFixed(3)}`)
  }
  const last = frames[frames.length - 1]
  mainLines.push(`file '${norm(last.file)}'`)
  mainLines.push('duration 1.2')
  writeFileSync(path.join(OUT, 'list_main.txt'), mainLines.join('\n'))
  log('list_main.txt 已生成')
  log('=== 录制完成 ===')
} catch (err) {
  log('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
