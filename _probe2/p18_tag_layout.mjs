// 验证活动详情标签行在窄容器内单行显示、自动换行、报名人数独立成行
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const PORT = 9372
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

const ACTIVITY_ID = 6 // 程序设计竞赛校赛：学术讲座 / +25 积分 / 需签到 / 签到码 202606 / 20 人已报名 / 限 120

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')

  async function login(account, password) {
    await page.goto(BASE + '/#/pages/login/login', 2500)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
    await page.typeInto('input.uni-input-input', account)
    await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
    await page.send('Input.insertText', { text: password })
    await page.click('.login-btn')
    await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
    await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
    await sleep(1500)
  }
  async function logout() {
    await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
    await page.waitFor(`document.body.textContent.includes('退出登录')`, 40000)
    await sleep(700)
    await page.tapText('退出登录', 'uni-view')
    await sleep(800)
    await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 30000)
  }
  async function measure() {
    return page.evaluate(`(() => {
      const tags = Array.from(document.querySelectorAll('.tag-row .tag')).map(el => {
        const r = el.getBoundingClientRect();
        const cs = getComputedStyle(el);
        return { text: el.textContent.trim(), h: Math.round(r.height), w: Math.round(r.width), whiteSpace: cs.whiteSpace, flexShrink: cs.flexShrink };
      });
      const row = document.querySelector('.tag-row');
      const count = document.querySelector('.count-row .signup-count');
      const cr = count ? count.getBoundingClientRect() : null;
      return {
        tags,
        rowH: row ? Math.round(row.getBoundingClientRect().height) : null,
        rowWrap: row ? getComputedStyle(row).flexWrap : null,
        count: count ? { text: count.textContent.trim(), h: Math.round(cr.height), whiteSpace: getComputedStyle(count).whiteSpace } : null,
        countTop: cr ? Math.round(cr.top) : null,
        rowBottom: row ? Math.round(row.getBoundingClientRect().bottom) : null
      };
    })()`)
  }

  // 教师视角（含签到码，标签最多）
  await login('teacher', '123456')
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${ACTIVITY_ID}`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(2200)
  const teacherView = await measure()
  console.log('教师视角:', JSON.stringify(teacherView))
  check('教师视角标签均单行（nowrap、不收缩、高度≈21px）', teacherView.tags.length >= 4 && teacherView.tags.every(t => t.whiteSpace === 'nowrap' && t.h <= 26), teacherView.tags.map(t => t.text + ':' + t.h))
  check('标签行允许换行（flex-wrap: wrap）', teacherView.rowWrap === 'wrap')
  check('报名人数独立成行且单行显示', !!teacherView.count && teacherView.count.whiteSpace === 'nowrap' && teacherView.count.h <= 22 && teacherView.countTop >= teacherView.rowBottom - 2, teacherView.count)
  await page.screenshot(SHOTS + '\\activity-detail-teacher.png')
  console.log('shot activity-detail-teacher')

  // 学生视角（报告用图 09-activity-detail）
  await logout()
  await login('20240101', '123456')
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${ACTIVITY_ID}`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(2200)
  const studentView = await measure()
  console.log('学生视角:', JSON.stringify(studentView))
  check('学生视角标签单行且无签到码标签', studentView.tags.every(t => t.whiteSpace === 'nowrap' && t.h <= 26) && !studentView.tags.some(t => t.text.indexOf('签到码') >= 0), studentView.tags.map(t => t.text))
  await page.screenshot(SHOTS + '\\09-activity-detail.png')
  console.log('shot 09-activity-detail（学生视角）')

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
