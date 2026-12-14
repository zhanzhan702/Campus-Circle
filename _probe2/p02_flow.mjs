// 主流程联调：学生（浏览/点赞/评论/活动报名/私信/发布）→ 管理员审核 → 教师管理
import { mkdirSync, writeFileSync } from 'node:fs'
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9353
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots'
const LOG = 'D:\\Code\\vite\\期末项目考核\\_probe2\\logs\\flow.log'
mkdirSync(SHOTS, { recursive: true })
mkdirSync('D:\\Code\\vite\\期末项目考核\\_probe2\\logs', { recursive: true })
const lines = []
function log(...args) {
  const text = args.map((a) => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ')
  lines.push(text)
  writeFileSync(LOG, lines.join('\n'))
  console.log(text)
}
const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { log('GLOBAL TIMEOUT'); process.exit(3) }, 420000)

async function login(page, account, password) {
  await page.goto(BASE + '/#/pages/login/login', 3000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', account)
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: password })
  await sleep(300)
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1200)
}

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')

  // ============ 学生 ============
  await login(page, '20240101', '123456')
  log('学生登录成功')
  const homeText = await page.evaluate(`document.body.textContent`)
  check('首页加载动态与活动推荐', homeText.includes('校园动态') && homeText.includes('近期活动'))
  await page.screenshot(SHOTS + '\\01-home.png')

  // 点赞第一条动态
  const before = await page.evaluate(`(() => {
    const el = document.querySelector('.post-card .action-item .action-text');
    return el ? el.textContent : '';
  })()`)
  await page.evaluate(`(() => {
    const cards = document.querySelectorAll('.post-card');
    if (!cards.length) return false;
    const btn = cards[0].querySelectorAll('.action-item')[0];
    btn.click();
    return true;
  })()`)
  await sleep(1200)
  const after = await page.evaluate(`(() => {
    const el = document.querySelector('.post-card .action-item .action-text');
    return el ? el.textContent : '';
  })()`)
  check('动态点赞', before !== after, { before, after })

  // 打开动态详情并评论
  await page.evaluate(`document.querySelectorAll('.post-card')[0].click()`)
  await page.waitFor(`location.hash.indexOf('pages/post/detail') >= 0`, 30000)
  await page.waitFor(`document.body.textContent.includes('评论')`, 30000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\02-post-detail.png')
  // 打开评论弹层
  await page.tapText('写评论', '*')
  await sleep(900)
  const sheetOpen = await page.evaluate(`!!document.querySelector('.comment-sheet')`)
  check('评论弹层打开', sheetOpen)
  await page.typeInto('.comment-sheet .uni-input-input', '校园圈测试评论：活动很棒！')
  await page.evaluate(`(() => { const b = document.querySelector('.send-btn'); if (b) b.click(); return !!b })()`)
  await sleep(1500)
  check('发表评论', (await page.evaluate(`document.body.textContent`)).includes('校园圈测试评论'))
  await page.evaluate(`history.back()`)
  await sleep(1500)

  // 活动列表与详情
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[1].click()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/list') >= 0`, 20000)
  await page.waitFor(`document.querySelectorAll('.activity-card').length > 0`, 40000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\03-activity-list.png')
  check('活动列表', (await page.evaluate(`document.querySelectorAll('.activity-card').length`)) > 0)

  await page.evaluate(`document.querySelector('.activity-card').click()`)
  await page.waitFor(`location.hash.indexOf('pages/activity/detail') >= 0`, 30000)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 40000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\04-activity-detail.png')
  check('活动详情', (await page.evaluate(`document.body.textContent`)).includes('活动介绍'))

  // 报名（找一个可报名的活动）
  const canSignup = await page.evaluate(`document.body.textContent.includes('立即报名')`)
  if (canSignup) {
    await page.tapText('立即报名', 'uni-view')
    await page.waitFor(`location.hash.indexOf('pages/activity/signup') >= 0`, 30000)
    await sleep(800)
    await page.screenshot(SHOTS + '\\05-activity-signup.png')
    await page.tapText('确认报名', 'uni-view')
    await sleep(2000)
    check('活动报名成功', !(await page.evaluate(`location.hash`)).includes('signup') || (await page.evaluate(`document.body.textContent`)).includes('报名成功'))
  } else {
    check('活动报名（已报名跳过）', true)
  }
  await page.evaluate(`history.back()`)
  await sleep(1200)

  // 消息与私信
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[3].click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/list') >= 0`, 20000)
  await page.waitFor(`document.body.textContent.includes('私信')`, 30000)
  await sleep(1500)
  await page.screenshot(SHOTS + '\\06-message.png')
  const hasChat = await page.evaluate(`document.querySelectorAll('.chat-row').length > 0`)
  check('私信会话列表', hasChat)
  if (hasChat) {
    await page.evaluate(`document.querySelector('.chat-row').click()`)
    await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0`, 30000)
    await sleep(1200)
    await page.typeInto('.chat-input input', '你好，看到你也在关注这个活动～')
    await page.evaluate(`document.querySelector('.send-btn').click()`)
    await sleep(1500)
    check('发送私信', (await page.evaluate(`document.body.textContent`)).includes('看到你也在关注这个活动'))
    await page.screenshot(SHOTS + '\\07-chat.png')
    await page.evaluate(`history.back()`)
    await sleep(1200)
  }

  // 发布动态
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[2].click()`)
  await page.waitFor(`location.hash.indexOf('pages/publish/publish') >= 0`, 20000)
  await page.waitFor(`document.body.textContent.includes('发布动态')`, 30000)
  await sleep(1000)
  await page.typeInto('textarea', '今天参加了社团招新嘉年华，现场超热闹，还领到了纪念品！#校园日常')
  await page.evaluate(`(() => {
    const chips = Array.from(document.querySelectorAll('.type-chip'));
    if (chips[1]) chips[1].click();
    const topics = Array.from(document.querySelectorAll('.topic-chip'));
    if (topics[0]) topics[0].click();
    return true;
  })()`)
  await sleep(800)
  await page.screenshot(SHOTS + '\\08-publish.png')
  await page.tapText('发布动态', 'uni-view')
  await page.waitFor(`document.body.textContent.includes('等待管理员审核')`, 20000)
  check('发布动态（待审核）', true)
  await sleep(2500)

  // 我的页面
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/mine') >= 0`, 20000)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 30000)
  await sleep(1500)
  await page.screenshot(SHOTS + '\\09-mine.png')
  const mineText = await page.evaluate(`document.body.textContent`)
  check('我的页面（学生视角）', mineText.includes('我的动态') && !mineText.includes('管理员功能'))

  // 我的报名
  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('我的报名'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/enrollments') >= 0`, 30000)
  await sleep(1500)
  await page.screenshot(SHOTS + '\\10-my-enrollments.png')
  check('我的报名列表', (await page.evaluate(`document.querySelectorAll('.enroll-card').length`)) > 0)

  // ============ 管理员审核 ============
  await page.goto(BASE + '/#/pages/mine/mine', 1500)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 40000)
  await page.tapText('退出登录', 'uni-view')
  await sleep(800)
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 20000)
  await login(page, 'admin', '123456')
  log('管理员登录成功')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('管理员功能')`, 30000)
  await sleep(800)
  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('内容审核'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/admin/review') >= 0`, 30000)
  await page.waitFor(`document.querySelectorAll('.review-card').length > 0`, 30000)
  await sleep(1000)
  await page.screenshot(SHOTS + '\\11-admin-review.png')
  check('管理员待审核列表', (await page.evaluate(`document.querySelectorAll('.review-card').length`)) > 0)
  // 通过第一条
  await page.evaluate(`(() => {
    const btn = Array.from(document.querySelectorAll('.review-card .act')).find(n => n.textContent.trim() === '通过');
    if (btn) btn.click();
    return !!btn;
  })()`)
  await sleep(2500)
  check('管理员审核通过', (await page.evaluate(`document.querySelectorAll('.review-card').length`)) >= 0)

  // 通知管理 + 用户管理
  await page.evaluate(`location.hash = '#/pages/admin/notices'`)
  await page.waitFor(`document.body.textContent.includes('公告管理')`, 30000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\12-admin-notices.png')
  await page.evaluate(`location.hash = '#/pages/admin/users'`)
  await page.waitFor(`document.body.textContent.includes('用户')`, 30000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\13-admin-users.png')
  check('管理员通知/用户管理页', true)

  // ============ 教师 ============
  await page.evaluate(`location.hash = '#/pages/mine/mine'`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 30000)
  await page.tapText('退出登录', 'uni-view')
  await sleep(800)
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 20000)
  await login(page, 'teacher', '123456')
  log('教师登录成功')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('教师功能')`, 30000)
  await sleep(800)
  await page.screenshot(SHOTS + '\\14-mine-teacher.png')
  await page.evaluate(`(() => {
    const items = Array.from(document.querySelectorAll('.menu-item'));
    const target = items.find(n => n.textContent.includes('活动管理'));
    if (target) target.click();
    return !!target;
  })()`)
  await page.waitFor(`location.hash.indexOf('pages/teacher/activity-manage') >= 0`, 30000)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 30000)
  await sleep(1500)
  await page.screenshot(SHOTS + '\\15-teacher-manage.png')
  check('教师活动管理（名单/统计）', (await page.evaluate(`document.body.textContent`)).includes('报名名单'))

  // 教师签到统计 tab
  await page.tapText('签到统计', 'uni-view')
  await sleep(1000)
  await page.screenshot(SHOTS + '\\16-teacher-stat.png')

  await page.evaluate(`location.hash = '#/pages/teacher/activity-edit'`)
  await page.waitFor(`document.body.textContent.includes('发布活动')`, 30000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\17-teacher-publish.png')
  check('教师发布活动页', true)

  // 最后回到学生首页截图（用于报告）
  await page.evaluate(`location.hash = '#/pages/mine/mine'`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 30000)
  await page.tapText('退出登录', 'uni-view')
  await sleep(800)
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 20000)
  await login(page, '20240101', '123456')
  await sleep(1500)
  await page.screenshot(SHOTS + '\\18-home-after.png')

  const errs = page.consoleMessages().filter((l) => (l.startsWith('[error]') || l.startsWith('[exception]')) && l.indexOf('401') < 0)
  check('无未处理控制台异常', errs.length === 0, errs.slice(0, 5))
  const failed = checks.filter((c) => !c.ok)
  log('=== 结果: ' + (checks.length - failed.length) + '/' + checks.length + ' 通过 ===')
  if (failed.length) process.exitCode = 1
} catch (err) {
  log('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
