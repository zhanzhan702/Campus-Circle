// 重拍教师端页面（修复卡片布局后）
import { mkdirSync, writeFileSync } from 'node:fs'
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9360
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
const LOG = 'D:\\Code\\vite\\期末项目考核\\_probe2\\logs\\shots3.log'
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
  await page.typeInto('input.uni-input-input', 'teacher')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1200)

  await page.goto(BASE + '/#/pages/teacher/activity-manage', 3000)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 60000)
  await sleep(2000)
  await page.screenshot(SHOTS + '\\23-teacher-manage.png')
  log('shot 23')

  await page.tapText('签到统计', 'uni-view')
  await sleep(1200)
  await page.screenshot(SHOTS + '\\24-teacher-statistics.png')
  log('shot 24')

  await page.goto(BASE + '/#/pages/teacher/activity-edit', 3000)
  await page.waitFor(`document.body.textContent.includes('发布活动')`, 60000)
  await sleep(1500)
  await page.screenshot(SHOTS + '\\25-teacher-publish.png')
  log('shot 25')
  log('=== done ===')
} catch (err) {
  log('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
