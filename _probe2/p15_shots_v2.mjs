// 重拍报告用截图：动态详情（新底部评论输入栏）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const PORT = 9366
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 240000)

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
  await sleep(2000)

  // 通过接口找一条有评论、有图片的动态
  const postId = await page.evaluate(`(async () => {
    const raw = JSON.parse(localStorage.getItem('campus_auth') || '{}');
    const cache = raw.data || raw;
    const res = await fetch('http://localhost:3100/api/posts?page=1&pageSize=40', {
      headers: { Authorization: 'Bearer ' + cache.token }
    });
    const list = (await res.json()).list || [];
    const hit = list.find(p => (p.commentCount || 0) >= 3 && p.images && p.images.length > 0 && p.user && p.user.name !== '林晓雨');
    const fallback = list.find(p => (p.commentCount || 0) >= 2);
    return (hit || fallback || list[0]).id;
  })()`, true)
  console.log('postId:', postId)

  await page.evaluate(`location.hash = '#/pages/post/detail?id=' + ${postId}`)
  await page.waitFor(`location.hash.indexOf('pages/post/detail') >= 0`, 40000)
  await page.waitFor(`document.body.textContent.includes('评论')`, 60000)
  await sleep(2500)

  // 截图 1：详情 + 评论列表 + 底部输入栏
  await page.evaluate(`window.scrollTo({ top: 460, behavior: 'instant' })`)
  await sleep(1200)
  await page.screenshot(SHOTS + '\\05-post-detail.png')
  console.log('shot 05-post-detail')

  // 截图 2：点某条评论「回复」，输入文字（不发送），展示回复提示条
  await page.evaluate(`(() => {
    const actions = Array.from(document.querySelectorAll('.comment-item .mini-action'));
    const t = actions.find(n => n.textContent.trim() === '回复');
    if (t) t.click();
    return !!t;
  })()`)
  await sleep(700)
  await page.typeInto('.bottom-bar .comment-input .uni-input-input', '一起加油，期待下次活动～')
  await sleep(800)
  await page.screenshot(SHOTS + '\\06-comment-sheet.png')
  console.log('shot 06-comment-sheet（底部输入栏 + 回复提示）')
  console.log('=== done ===')
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
