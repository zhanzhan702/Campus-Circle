// 冒烟测试：校园圈登录页能否渲染
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9351
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots'
import { mkdirSync } from 'node:fs'
mkdirSync(SHOTS, { recursive: true })

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 8000)
  await page.waitFor(`document.body && document.body.textContent.includes('账号登录')`, 60000)
  await sleep(1200)
  console.log('标题:', await page.evaluate('document.title'))
  console.log('文本片段:', (await page.evaluate('document.body.textContent')).replace(/\s+/g, ' ').slice(0, 260))
  await page.screenshot(SHOTS + '\\00-login.png')
  console.log('截图已保存')
  const errs = page.consoleMessages().filter((l) => l.startsWith('[error]') || l.startsWith('[exception]'))
  console.log('--- 控制台错误 ' + errs.length + ' 条 ---')
  errs.slice(0, 20).forEach((l) => console.log(l))
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
}
