// 调试首页渲染
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9356
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots'

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  await page.goto(BASE + '/#/pages/login/login', 6000)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await sleep(9000)
  console.log('hash:', await page.evaluate('location.hash'))
  console.log('body:', (await page.evaluate('document.body.textContent')).replace(/\s+/g, ' ').slice(0, 500))
  console.log('--- console ---')
  page.consoleMessages().slice(-30).forEach((l) => console.log(l))
  await page.screenshot(SHOTS + '\\debug-index.png')
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
}
