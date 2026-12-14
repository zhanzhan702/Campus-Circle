// 调试评论弹层输入框选择器
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9355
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
  await sleep(1500)
  await page.evaluate(`document.querySelectorAll('.post-card')[0].click()`)
  await page.waitFor(`location.hash.indexOf('pages/post/detail') >= 0`, 60000)
  await sleep(2500)
  await page.tapText('写评论', '*')
  await sleep(1500)
  console.log('sheet html:', await page.evaluate(`(() => {
    const sheet = document.querySelector('.comment-sheet');
    return sheet ? sheet.outerHTML.slice(0, 1600) : 'NO SHEET';
  })()`))
  console.log('inputs:', await page.evaluate(`Array.from(document.querySelectorAll('input')).map(i => i.className)`))
  await page.screenshot(SHOTS + '\\debug-comment.png')
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
}
