// 补充截图：报名表单 / 签到页 / 评价页
import { mkdirSync } from 'node:fs'
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9359
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
const LOG = 'D:\\Code\\vite\\期末项目考核\\_probe2\\logs\\shots2.log'
import { writeFileSync } from 'node:fs'
const lines = []
function log(...args) {
  const text = args.map((a) => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ')
  lines.push(text)
  writeFileSync(LOG, lines.join('\n'))
  console.log(text)
}
setTimeout(() => { log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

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
  await sleep(1200)

  // 通过接口拿活动 ID 列表，挑一个可报名活动
  const acts = await page.evaluate(
    `(async () => {
      const raw = JSON.parse(localStorage.getItem('campus_auth') || '{}');
      const cache = raw.data || raw;
      const res = await fetch('http://localhost:3100/api/activities?page=1&pageSize=30', {
        headers: { Authorization: 'Bearer ' + cache.token }
      });
      return (await res.json()).list.map(a => ({ id: a.id, title: a.title, status: a.displayStatus, enrolled: a.enrolled }));
    })()`,
    true
  )
  log('activities:', acts.map((a) => a.id + ':' + a.status + ':' + a.enrolled).join(', '))
  const signupTarget = acts.find((a) => a.status === 'signup' && !a.enrolled)
  const ongoingTarget = acts.find((a) => a.status === 'ongoing')
  const finishedTarget = acts.find((a) => a.status === 'finished')

  if (signupTarget) {
    await page.goto(BASE + '/#/pages/activity/signup?id=' + signupTarget.id, 4000)
    await page.waitFor(`document.body.textContent.includes('填写报名信息')`, 60000)
    await sleep(1500)
    await page.screenshot(SHOTS + '\\10-activity-signup.png')
    log('shot: 10-activity-signup', signupTarget.title)
  }
  if (ongoingTarget) {
    await page.goto(BASE + '/#/pages/activity/signin?id=' + ongoingTarget.id, 4000)
    await page.waitFor(`document.body.textContent.includes('活动签到')`, 60000)
    await sleep(1200)
    await page.evaluate(`(() => { const el = document.querySelector('.code-input input'); if (el) el.focus(); return true })()`)
    await page.send('Input.insertText', { text: '2026' })
    await sleep(600)
    await page.screenshot(SHOTS + '\\10b-activity-signin.png')
    log('shot: 10b-activity-signin', ongoingTarget.title)
  }
  if (finishedTarget) {
    await page.goto(BASE + '/#/pages/activity/evaluate?id=' + finishedTarget.id, 4000)
    await page.waitFor(`document.body.textContent.includes('活动评价')`, 60000)
    await sleep(1200)
    await page.evaluate(`(() => {
      const nodes = Array.from(document.querySelectorAll('.star'));
      if (nodes[3]) nodes[3].click();
      return true;
    })()`)
    await page.typeInto('.textarea textarea', '活动组织得很有序，希望以后还能参加！')
    await sleep(600)
    await page.screenshot(SHOTS + '\\10c-activity-evaluate.png')
    log('shot: 10c-activity-evaluate', finishedTarget.title)
  }

  // 关于页
  await page.goto(BASE + '/#/pages/about/about', 3000)
  await page.waitFor(`document.body.textContent.includes('校园信息与活动交互平台')`, 60000)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\27-about.png')
  log('shot: 27-about')
  log('=== 补充截图完成 ===')
} catch (err) {
  log('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
