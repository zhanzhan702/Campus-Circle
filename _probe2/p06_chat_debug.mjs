// 调试私信发送
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9357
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
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(1000)
  await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[3].click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/list') >= 0`, 30000)
  await page.waitFor(`document.querySelectorAll('.chat-row').length > 0`, 40000)
  await sleep(1000)
  await page.evaluate(`document.querySelector('.chat-row').click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0`, 40000)
  await sleep(2500)
  console.log('chat body:', (await page.evaluate('document.body.textContent')).replace(/\s+/g, ' ').slice(0, 300))
  console.log('inputs:', await page.evaluate(`Array.from(document.querySelectorAll('input')).map(i => i.className)`))
  console.log('chat-input html:', await page.evaluate(`(() => {
    const el = document.querySelector('.chat-input');
    return el ? el.outerHTML.slice(0, 400) : 'NO .chat-input';
  })()`))
  await page.screenshot(SHOTS + '\\debug-chat.png')
  console.log('console errors:', page.consoleMessages().filter(l => l.startsWith('[error]') || l.startsWith('[exception]')).slice(-6))
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
}
