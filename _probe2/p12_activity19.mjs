// 针对活动 19（报名中）的按钮状态复核：从活动列表点击进入
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9363
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\_shots_defense'
import { mkdirSync } from 'node:fs'
mkdirSync(SHOTS, { recursive: true })

setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 180000)

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1500)

  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[1].click()`)
  await page.waitFor(`document.querySelectorAll('.activity-card').length > 0`, 60000)
  await sleep(1200)
  const clicked = await page.evaluate(`(() => {
    const cards = Array.from(document.querySelectorAll('.activity-card'));
    const target = cards.find(c => c.textContent.includes('答辩演示·志愿服务报名'));
    if (target) { target.click(); return true }
    return false
  })()`)
  console.log('card clicked:', clicked)
  await page.waitFor(`location.hash.indexOf('pages/activity/detail') >= 0`, 40000)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 40000)
  await sleep(1800)
  const text = await page.evaluate(`document.body.textContent`)
  const hash = await page.evaluate('location.hash')
  console.log('hash:', hash)
  console.log('contains 19 title:', text.includes('答辩演示·志愿服务报名'))
  console.log('contains 立即报名:', text.includes('立即报名'))
  console.log('contains 报名已截止:', text.includes('报名已截止'))
  await page.screenshot(SHOTS + '\\02b-activity-19.png')
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
