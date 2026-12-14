// 验证：签到码仅教师（创建者）/管理员可见，教师活动管理页可查看
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const PORT = 9369
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

async function login(page, account, password) {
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

  // 找一个教师创建的进行中活动 id
  await page.goto(BASE + '/#/pages/login/login', 3000)
  const ids = await page.evaluate(`(async () => {
    const res = await fetch('http://localhost:3100/api/auth/login', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ account: 'teacher', password: '123456' })
    });
    const { token } = await res.json();
    const r2 = await fetch('http://localhost:3100/api/activities?mine=1&page=1&pageSize=20', {
      headers: { Authorization: 'Bearer ' + token }
    });
    const list = (await r2.json()).list || [];
    const hit = list.find(a => a.title.indexOf('社团开放日') >= 0) || list[0];
    return { id: hit.id, title: hit.title };
  })()`, true)
  console.log('teacher activity:', JSON.stringify(ids))

  // 教师：活动管理页应显示签到码
  await login(page, 'teacher', '123456')
  await page.evaluate(`location.hash = '#/pages/teacher/activity-manage'`)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 60000)
  await sleep(2200)
  let text = await page.evaluate(`document.body.textContent`)
  check('教师活动管理页显示签到码', text.includes('签到码 1234'), { id: ids.id })
  await page.screenshot(SHOTS + '\\23-teacher-manage.png')
  console.log('shot 23-teacher-manage')

  // 教师：活动详情页应显示签到码
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${ids.id}`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(1800)
  text = await page.evaluate(`document.body.textContent`)
  check('教师活动详情页显示签到码', text.includes('签到码 1234'))

  // 学生：活动详情不显示签到码
  await logout(page)
  await login(page, '20240101', '123456')
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${ids.id}`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(1800)
  text = await page.evaluate(`document.body.textContent`)
  check('学生活动详情不显示签到码', !text.includes('签到码'))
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
