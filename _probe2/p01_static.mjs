// 静态页面截图：注册页 / 关于页
import { mkdirSync } from 'node:fs'
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9352
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots'
mkdirSync(SHOTS, { recursive: true })

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 8000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)

  await page.evaluate(`location.hash = '#/pages/register/register'`)
  await page.waitFor(`document.body.textContent.includes('注册新账号')`, 30000)
  await sleep(900)
  await page.screenshot(SHOTS + '\\00-register.png')
  console.log('注册页截图完成')

  await page.evaluate(`location.hash = '#/pages/about/about'`)
  await page.waitFor(`document.body.textContent.includes('校园信息与活动交互平台')`, 30000)
  await sleep(900)
  await page.screenshot(SHOTS + '\\00-about.png')
  console.log('关于页截图完成')

  const errs = page.consoleMessages().filter((l) => l.startsWith('[error]') || l.startsWith('[exception]'))
  console.log('控制台错误:', errs.length)
  errs.slice(0, 10).forEach((l) => console.log(l))
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
}
