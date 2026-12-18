// 方案 B 验证：WebSocket 私信 / 系统通知实时推送（双浏览器会话：学生、教师）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const API = 'http://localhost:3100'
const BASE = 'http://localhost:5181'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\_shots_ui'
mkdirSync(SHOTS, { recursive: true })
const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra !== undefined ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 420000)

async function apiLogin(account, password) {
  const res = await fetch(API + '/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ account, password })
  })
  return res.json()
}
async function api(token, method, path, body) {
  const opts = { method, headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' } }
  if (body !== undefined) opts.body = JSON.stringify(body)
  const res = await fetch(API + path, opts)
  let data = null
  try { data = await res.json() } catch (e) {}
  return { status: res.status, data }
}
function fmt(d) {
  const p = (n) => String(n).padStart(2, '0')
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds())
}
const parseBadge = (text) => {
  if (!text) return 0
  const t = String(text).trim()
  if (t.indexOf('99') >= 0) return 99
  const n = parseInt(t, 10)
  return Number.isFinite(n) ? n : 0
}

// ---------- 准备：登录、会话 ----------
const studentLogin = await apiLogin('20240101', '123456')
const teacherLogin = await apiLogin('teacher', '123456')
const studentToken = studentLogin.token
const teacherToken = teacherLogin.token
const studentId = studentLogin.user.id
const convRes = await api(teacherToken, 'POST', '/api/messages/conversations/with/' + studentId, {})
const convId = convRes.data.id
check('准备测试会话', !!convId, { convId, studentId })

const sChrome = launchChrome(9376)
const tChrome = launchChrome(9377)
try {
  await waitDevtools(9376)
  await waitDevtools(9377)
  const sPage = await newPage(9376, 'about:blank')
  const tPage = await newPage(9377, 'about:blank')

  async function loginUi(page, account) {
    await page.goto(BASE + '/#/pages/login/login', 2500)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
    await page.typeInto('input.uni-input-input', account)
    await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
    await page.send('Input.insertText', { text: '123456' })
    await page.click('.login-btn')
    await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
    await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
    await sleep(1500)
  }
  async function gotoChat(page, name) {
    await page.evaluate(`location.hash = '#/pages/message/chat?id=${convId}&name=${encodeURIComponent(name)}'`)
    await page.waitFor(`!!document.querySelector('.chat-input input')`, 60000)
    await sleep(1500)
  }
  async function chatMetrics(page) {
    return page.evaluate(`(() => {
      const texts = Array.from(document.querySelectorAll('.bubble-text')).map(e => e.textContent.trim());
      const res = performance.getEntriesByType('resource').map(e => e.name);
      return {
        bubbles: texts.length,
        texts,
        msgGets: res.filter(n => n.includes('/api/messages/conversations/${convId}/messages')).length,
        wsEntries: res.filter(n => n.includes('/ws')).length
      };
    })()`)
  }

  // ---------- 学生进入聊天页 ----------
  await loginUi(sPage, '20240101')
  await gotoChat(sPage, '陈思远')
  const s0 = await chatMetrics(sPage)
  console.log('学生进入聊天页:', JSON.stringify({ bubbles: s0.bubbles, msgGets: s0.msgGets, wsEntries: s0.wsEntries }))
  await sleep(800)
  const idleBefore = (await chatMetrics(sPage)).msgGets
  await sleep(7000)
  const idleAfter = (await chatMetrics(sPage)).msgGets
  check('聊天页静置 7 秒无轮询请求（原 6 秒 setInterval 已移除）', idleAfter === idleBefore, { idleBefore, idleAfter })
  await sPage.screenshot(SHOTS + '\\ws-chat-student-before.png')

  // ---------- 教师进入聊天页并发送私信 ----------
  await loginUi(tPage, 'teacher')
  await gotoChat(tPage, '林晓雨')
  const msg = 'WS实时推送-' + Date.now()
  await tPage.evaluate(`document.querySelector('.chat-input input').focus()`)
  await tPage.send('Input.insertText', { text: msg })
  await sleep(250)
  const sendDisabled = await tPage.evaluate(`document.querySelector('.send-btn').className.includes('disabled')`)
  check('教师聊天页输入成功、发送按钮可用', sendDisabled === false)
  const t0 = Date.now()
  await tPage.evaluate(`document.querySelector('.send-btn').click()`)
  await tPage.waitFor(`document.body.textContent.includes(${JSON.stringify(msg)})`, 12000, 100)
  const teacherElapsed = Date.now() - t0
  await sPage.waitFor(`document.body.textContent.includes(${JSON.stringify(msg)})`, 8000, 80)
  const elapsed = Date.now() - t0
  const s1 = await chatMetrics(sPage)
  const occurrences = s1.texts.filter((t) => t === msg).length
  check('教师发送后学生聊天页无刷新实时收到消息（<3 秒）', occurrences === 1 && elapsed < 3000, { elapsedMs: elapsed, teacherElapsedMs: teacherElapsed })
  check('学生新消息只出现一次（无重复）', occurrences === 1 && s1.bubbles === s0.bubbles + 1, { occurrences, before: s0.bubbles, after: s1.bubbles })
  check('收到推送后学生调用一次 REST 标记已读', s1.msgGets === idleAfter + 1, { before: idleAfter, after: s1.msgGets })
  await sleep(1600)
  const s2 = await chatMetrics(sPage)
  check('静置后仍只有一条消息（无轮询重复追加）', s2.texts.filter((t) => t === msg).length === 1 && s2.msgGets === s1.msgGets, { msgGets: s2.msgGets })
  await sPage.screenshot(SHOTS + '\\ws-chat-student-realtime.png')

  // ---------- 通知实时：停留在消息页，报名成功通知无需刷新 ----------
  await sPage.evaluate(`location.hash = '#/pages/message/list'`)
  await sPage.waitFor(`!!document.querySelector('.tab-item')`, 60000)
  await sleep(1800)
  const beforeBadgeText = await sPage.evaluate(`(() => { const e = document.querySelector('.header-badge'); return e ? e.textContent.trim() : '' })()`)
  const beforeBadge = parseBadge(beforeBadgeText)
  console.log('通知前 message 页 header-badge:', JSON.stringify(beforeBadgeText))

  // 通过接口让教师新建活动、学生报名 -> 后端写「报名成功」通知并通过 WebSocket 推送
  const now = Date.now()
  const title = 'WS通知测试-' + now.toString().slice(-6)
  const start = new Date(now + 72 * 3600 * 1000)
  const end = new Date(now + 74 * 3600 * 1000)
  const deadline = new Date(now + 24 * 3600 * 1000)
  const created = await api(teacherToken, 'POST', '/api/activities', {
    title, cover: '/uploads/cover-01.jpg', intro: 'ws 通知测试', content: 'ws 通知测试', category: '志愿服务',
    location: '测试地点', startTime: fmt(start), endTime: fmt(end), signupDeadline: fmt(deadline),
    maxParticipants: 10, points: 5, needSignin: false
  })
  check('创建通知测试活动', created.status === 200, { activityId: created.data && created.data.id })
  const activityId = created.data.id
  const t1 = Date.now()
  const enrolled = await api(studentToken, 'POST', '/api/activities/' + activityId + '/enroll', { remark: 'ws 通知实时测试' })
  check('学生报名成功（触发报名成功通知）', enrolled.status === 200, { status: enrolled.status })
  await sPage.waitFor(`(() => { const e = document.querySelector('.header-badge'); const n = e ? parseInt(e.textContent.trim(), 10) : 0; return n > ${beforeBadge}; })()`, 8000, 100)
  const notifyElapsed = Date.now() - t1
  const afterBadgeText = await sPage.evaluate(`(() => { const e = document.querySelector('.header-badge'); return e ? e.textContent.trim() : '' })()`)
  check('系统通知实时到达：未读徽标无需刷新即增加', parseBadge(afterBadgeText) === beforeBadge + 1, { beforeBadgeText, afterBadgeText, elapsedMs: notifyElapsed })

  // 切到系统通知 Tab（仅本地切换，不发起网络请求）→ 新通知已在 store/列表里
  await sPage.evaluate(`Array.from(document.querySelectorAll('.tab-item')).find(e => e.textContent.includes('系统通知')).click()`)
  await sleep(600)
  const firstNotice = await sPage.evaluate(`(() => { const row = document.querySelector('.notice-row'); return row ? { title: row.querySelector('.notice-title').textContent.trim(), text: row.textContent.replace(/\\s+/g, ' ').trim().slice(0, 160), unread: row.classList.contains('unread') } : null })()`)
  console.log('通知 Tab 第一条:', JSON.stringify(firstNotice))
  check('通知列表无需刷新即出现「报名成功」通知（含活动标题）', !!firstNotice && firstNotice.title === '报名成功' && firstNotice.text.includes(title) && firstNotice.unread === true, firstNotice)
  await sPage.screenshot(SHOTS + '\\ws-notification-realtime.png')

  // 控制台错误检查
  const msgsS = sPage.consoleMessages() || []
  const msgsT = tPage.consoleMessages() || []
  const errsS = msgsS.filter((m) => String(m).startsWith('[error]') || String(m).startsWith('[exception]'))
  const errsT = msgsT.filter((m) => String(m).startsWith('[error]') || String(m).startsWith('[exception]'))
  console.log('console errors:', { student: errsS.length, teacher: errsT.length, sample: errsS.slice(0, 2) })
  check('实时推送页面无控制台错误', errsS.length === 0 && errsT.length === 0, { studentErrors: errsS.slice(0, 2), teacherErrors: errsT.slice(0, 2) })

  const failed = checks.filter((c) => !c.ok).length
  console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
  if (failed) process.exitCode = 1
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(sChrome.proc, sChrome.userDataDir)
  killChrome(tChrome.proc, tChrome.userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
