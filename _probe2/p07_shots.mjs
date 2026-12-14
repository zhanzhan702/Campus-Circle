// 报告用截图：三角色完整流程（干净种子数据）
import { mkdirSync, writeFileSync } from 'node:fs'
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9358
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
const LOG = 'D:\\Code\\vite\\期末项目考核\\_probe2\\logs\\shots.log'
mkdirSync(SHOTS, { recursive: true })
mkdirSync('D:\\Code\\vite\\期末项目考核\\_probe2\\logs', { recursive: true })
const lines = []
function log(...args) {
  const text = args.map((a) => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ')
  lines.push(text)
  writeFileSync(LOG, lines.join('\n'))
  console.log(text)
}
setTimeout(() => { log('GLOBAL TIMEOUT'); process.exit(3) }, 600000)

async function shot(page, name) {
  await sleep(700)
  await page.screenshot(SHOTS + '\\' + name + '.png')
  log('shot:', name)
}

async function login(page, account, password) {
  await page.goto(BASE + '/#/pages/login/login', 2000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', account)
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: password })
  await sleep(300)
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1500)
}

async function logout(page) {
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 40000)
  await sleep(800)
  await page.tapText('退出登录', 'uni-view')
  await sleep(900)
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 30000)
}

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')

  // ---------- 学生 ----------
  await page.goto(BASE + '/#/pages/login/login', 4000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await sleep(1200)
  await shot(page, '01-login')

  await login(page, '20240101', '123456')
  await shot(page, '02-home')

  // 下滑看信息流
  await page.evaluate(`window.scrollTo({ top: 620, behavior: 'smooth' })`)
  await sleep(1200)
  await shot(page, '03-home-feed')

  // 话题/搜索页
  await page.evaluate(`window.scrollTo({ top: 0, behavior: 'instant' })`)
  await page.evaluate(`(() => {
    const el = Array.from(document.querySelectorAll('uni-text')).find(n => n.textContent.trim() === '全部话题 ›');
    if (el) el.click();
    return !!el;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/topic/topic') >= 0`, 40000)
  await sleep(1500)
  await shot(page, '04-topics')
  await page.evaluate(`history.back()`)
  await sleep(1200)

  // 动态详情
  await page.evaluate(`window.scrollTo({ top: 620, behavior: 'instant' })`)
  await sleep(600)
  await page.evaluate(`document.querySelectorAll('.post-card')[0].click()`)
  await page.waitFor(`location.hash.indexOf('pages/post/detail') >= 0`, 40000)
  await sleep(2000)
  await shot(page, '05-post-detail')

  // 评论弹层
  await page.tapText('写评论', '*')
  await sleep(1200)
  await shot(page, '06-comment-sheet')
  await page.evaluate(`document.querySelector('.comment-sheet .close-btn').click()`)
  await sleep(800)
  await page.evaluate(`history.back()`)
  await sleep(1200)

  // 发布页（填写但不提交）
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[2].click()`)
  await page.waitFor(`location.hash.indexOf('pages/publish/publish') >= 0`, 40000)
  await sleep(1200)
  await page.typeInto('textarea', '社团招新嘉年华现场太热闹啦！加入了摄影协会，期待以后的外拍活动 📷\n#社团招新 #校园日常')
  await page.evaluate(`(() => {
    const topics = Array.from(document.querySelectorAll('.topic-chip'));
    if (topics[2]) topics[2].click();
    return true;
  })()`)
  await sleep(900)
  await shot(page, '07-publish')

  // 真正提交，用于后面的管理员审核截图
  await page.tapText('发布动态', 'uni-view')
  await sleep(2500)
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 40000)
  await sleep(1500)

  // 活动列表
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[1].click()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/list') >= 0`, 40000)
  await page.waitFor(`document.querySelectorAll('.activity-card').length > 0`, 40000)
  await sleep(1500)
  await shot(page, '08-activity-list')

  // 活动详情（找可报名的活动）
  await page.evaluate(`(() => {
    const cards = Array.from(document.querySelectorAll('.activity-card'));
    const target = cards.find(c => c.textContent.includes('报名中')) || cards[0];
    target.click();
    return true;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/detail') >= 0`, 40000)
  await sleep(2000)
  await shot(page, '09-activity-detail')

  const canSignup = await page.evaluate(`document.body.textContent.includes('立即报名')`)
  if (canSignup) {
    await page.tapText('立即报名', 'uni-view')
    await page.waitFor(`location.hash.indexOf('pages/activity/signup') >= 0`, 40000)
    await sleep(1500)
    await shot(page, '10-activity-signup')
    await page.evaluate(`history.back()`)
    await sleep(1200)
  }
  await page.evaluate(`history.back()`)
  await sleep(1200)

  // 消息中心
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[3].click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/list') >= 0`, 40000)
  await sleep(2000)
  await shot(page, '11-message')
  await page.evaluate(`(() => {
    const tabs = Array.from(document.querySelectorAll('.tab-item'));
    const t = tabs.find(n => n.textContent.includes('系统通知'));
    if (t) t.click();
    return !!t;
  })()`)
  await sleep(1500)
  await shot(page, '12-notice')

  // 私信详情
  await page.evaluate(`(() => {
    const tabs = Array.from(document.querySelectorAll('.tab-item'));
    const t = tabs.find(n => n.textContent.trim().startsWith('私信'));
    if (t) t.click();
    return !!t;
  })()`)
  await sleep(1000)
  await page.evaluate(`document.querySelector('.chat-row').click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0`, 40000)
  await sleep(2200)
  await shot(page, '13-chat')
  await page.evaluate(`history.back()`)
  await sleep(1200)

  // 我的
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/mine') >= 0`, 40000)
  await sleep(2000)
  await shot(page, '14-mine')

  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('我的报名'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/enrollments') >= 0`, 40000)
  await sleep(1800)
  await shot(page, '15-my-enrollments')
  await page.evaluate(`history.back()`)
  await sleep(1200)

  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('我的收藏'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/favorites') >= 0`, 40000)
  await sleep(1800)
  await shot(page, '16-my-favorites')

  // 个人主页
  await page.evaluate(`location.hash = '#/pages/user/home?id=3'`)
  await page.waitFor(`document.body.textContent.includes('TA 的动态')`, 40000)
  await sleep(2000)
  await shot(page, '17-user-home')

  // ---------- 管理员 ----------
  await logout(page)
  await login(page, 'admin', '123456')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('管理员功能')`, 40000)
  await sleep(1000)
  await shot(page, '18-mine-admin')

  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('内容审核'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/admin/review') >= 0`, 40000)
  await page.waitFor(`document.querySelectorAll('.review-card').length > 0`, 40000)
  await sleep(1500)
  await shot(page, '19-admin-review')
  // 审核通过
  await page.evaluate(`(() => {
    const btn = Array.from(document.querySelectorAll('.review-card .act')).find(n => n.textContent.trim() === '通过');
    if (btn) btn.click();
    return !!btn;
  })()`)
  await sleep(2500)

  await page.evaluate(`location.hash = '#/pages/admin/users'`)
  await page.waitFor(`document.body.textContent.includes('共')`, 40000)
  await sleep(1800)
  await shot(page, '20-admin-users')

  await page.evaluate(`location.hash = '#/pages/admin/notices'`)
  await page.waitFor(`document.body.textContent.includes('公告管理')`, 40000)
  await sleep(1800)
  await shot(page, '21-admin-notices')

  // ---------- 教师 ----------
  await logout(page)
  await login(page, 'teacher', '123456')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('教师功能')`, 40000)
  await sleep(1000)
  await shot(page, '22-mine-teacher')

  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('活动管理'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/teacher/activity-manage') >= 0`, 40000)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 40000)
  await sleep(2000)
  await shot(page, '23-teacher-manage')
  await page.tapText('签到统计', 'uni-view')
  await sleep(1200)
  await shot(page, '24-teacher-statistics')

  await page.evaluate(`location.hash = '#/pages/teacher/activity-edit'`)
  await page.waitFor(`document.body.textContent.includes('发布活动')`, 40000)
  await sleep(1500)
  await shot(page, '25-teacher-publish')

  // ---------- 回到学生首页（审核通过后的动态） ----------
  await logout(page)
  await login(page, '20240101', '123456')
  await sleep(1800)
  await shot(page, '26-home-after-approve')

  const errs = page.consoleMessages().filter((l) => (l.startsWith('[error]') || l.startsWith('[exception]')) && l.indexOf('401') < 0)
  log('控制台错误:', errs.length)
  errs.slice(0, 8).forEach((l) => log(l))
  log('=== 截图完成 ===')
} catch (err) {
  log('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
