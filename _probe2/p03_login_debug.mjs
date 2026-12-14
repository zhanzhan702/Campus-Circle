// 调试登录流程
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9354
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
  await sleep(300)
  console.log('输入值:', await page.evaluate(`Array.from(document.querySelectorAll('input.uni-input-input')).map(i => i.value)`))
  await page.click('.login-btn')
  await sleep(4000)
  console.log('hash:', await page.evaluate('location.hash'))
  console.log('storage:', await page.evaluate(`localStorage.getItem('campus_auth')`))
  console.log('body:', (await page.evaluate('document.body.textContent')).replace(/\s+/g, ' ').slice(0, 300))
  await page.screenshot(SHOTS + '\\debug-login.png')
  console.log('--- console ---')
  page.consoleMessages().slice(-25).forEach((l) => console.log(l))
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
}
