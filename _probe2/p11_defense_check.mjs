// 答辩前页面自检：确认演示数据在 H5 端可见（不执行签到，避免消耗演示状态）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9362
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\_shots_defense'
import { mkdirSync } from 'node:fs'
mkdirSync(SHOTS, { recursive: true })

const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 240000)

async function login(page, account, password) {
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', account)
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: password })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1800)
}

async function logout(page) {
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 40000)
  await sleep(700)
  await page.tapText('退出登录', 'uni-view')
  await sleep(800)
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 30000)
}

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')

  // 学生：我的报名里应有进行中活动 + 去签到
  await login(page, '20240101', '123456')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('退出登录')`, 40000)
  await sleep(1000)
  await page.evaluate(`(() => { const t = Array.from(document.querySelectorAll('.menu-item')).find(n => n.textContent.includes('我的报名')); if (t) t.click(); return !!t })()`)
  await page.waitFor(`location.hash.indexOf('pages/mine/enrollments') >= 0`, 40000)
  await sleep(1800)
  const mineText = await page.evaluate(`document.body.textContent`)
  check('我的报名含「答辩演示·社团开放日」', mineText.includes('答辩演示·社团开放日'))
  check('我的报名出现「去签到」按钮', mineText.includes('去签到'))
  await page.screenshot(SHOTS + '\\01-my-enrollments.png')

  // 活动详情页：进行中活动应有「去签到」
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=18'`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 40000)
  await sleep(1500)
  const detailText = await page.evaluate(`document.body.textContent`)
  check('活动详情 18 显示去签到', detailText.includes('去签到'))
  await page.screenshot(SHOTS + '\\02-activity-18.png')

  // 报名中活动 19 应有「立即报名」
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=19'`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 40000)
  await sleep(1200)
  const detail19 = await page.evaluate(`document.body.textContent`)
  check('活动详情 19 显示立即报名', detail19.includes('立即报名'))

  // 学生发布待审核已由脚本准备，管理员审核页应有待审内容
  await logout(page)
  await login(page, 'admin', '123456')
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
  await page.waitFor(`document.body.textContent.includes('管理员功能')`, 40000)
  await sleep(800)
  await page.evaluate(`(() => { const t = Array.from(document.querySelectorAll('.menu-item')).find(n => n.textContent.includes('内容审核')); if (t) t.click(); return !!t })()`)
  await page.waitFor(`location.hash.indexOf('pages/admin/review') >= 0`, 40000)
  await sleep(1500)
  const reviewText = await page.evaluate(`document.body.textContent`)
  check('管理员审核页有待审核内容', reviewText.includes('答辩演示'))
  await page.screenshot(SHOTS + '\\03-admin-review.png')

  // 教师：演示活动在「我发布的活动」里
  await logout(page)
  await login(page, 'teacher', '123456')
  await page.evaluate(`location.hash = '#/pages/teacher/activity-manage'`)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 40000)
  await sleep(1500)
  const teacherText = await page.evaluate(`document.body.textContent`)
  check('教师活动管理含答辩演示活动', teacherText.includes('答辩演示·社团开放日'))
  await page.screenshot(SHOTS + '\\04-teacher-manage.png')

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
