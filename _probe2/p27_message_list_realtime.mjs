// 复现并验证：消息页会话列表的实时刷新（空列表收到第一条私信 / 已有会话更新摘要与未读 / 进入聊天后已读）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'

const API = 'http://localhost:3100'
const BASE = 'http://localhost:5181'
const OUT = 'D:\\Code\\vite\\期末项目考核\\_shots_ui\\msg_list_after'
mkdirSync(OUT, { recursive: true })
const MYSQL = 'D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const checks = []
function check(name, ok, extra) { checks.push(ok); console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra !== undefined ? ' -> ' + JSON.stringify(extra) : '')) }
function sql(q) { return execFileSync(MYSQL, ['-uroot', '-pfuzhanpeng602', '--default-character-set=utf8mb4', '-N', '-B', 'campus_community', '-e', q], { encoding: 'utf8' }).trim() }
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

async function apiLogin(account) {
  const r = await fetch(API + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ account, password: '123456' }) })
  return r.json()
}
async function api(token, method, path, body) {
  const o = { method, headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' } }
  if (body !== undefined) o.body = JSON.stringify(body)
  const r = await fetch(API + path, o)
  let d = null; try { d = await r.json() } catch (e) {}
  return { status: r.status, data: d }
}

const adminLogin = await apiLogin('admin')
const teacherLogin = await apiLogin('teacher')
const adminId = adminLogin.user.id
const adminConvBefore = sql(`SELECT COUNT(*) FROM conversations WHERE user_a=${adminId} OR user_b=${adminId}`)
console.log('admin convs before:', adminConvBefore)
if (Number(adminConvBefore) !== 0) { console.log('SKIP: admin has existing conversations'); process.exit(0) }
let convId = 0
let createdConv = false
const { proc, userDataDir } = launchChrome(9398)
try {
  await waitDevtools(9398)
  const page = await newPage(9398, 'about:blank')
  await page.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 960, deviceScaleFactor: 1, mobile: false })
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', 'admin')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`, 90000)
  await sleep(1400)
  await page.evaluate(`location.hash='#/pages/message/list'`)
  await page.waitFor(`!!document.querySelector('.tab-item')`, 30000)
  await sleep(1800)
  const initial = await page.evaluate(`({ rows: document.querySelectorAll('.chat-row').length, body: document.body.innerText.replace(/\\s+/g, ' ').slice(0, 200) })`)
  check('管理员初始消息页为空（没有会话）', initial.rows === 0 && initial.body.includes('还没有私信'), initial)
  await page.screenshot(OUT + '\\00-empty-list.png')

  // 教师发起会话并发送第一条消息（WS 推送到达空消息页）
  const cr = await api(teacherLogin.token, 'POST', '/api/messages/conversations/with/' + adminId, {})
  convId = cr.data && cr.data.id
  createdConv = !!convId
  check('教师创建会话成功', !!convId, convId)
  const m1 = '消息列表实时刷新测试-' + Date.now().toString().slice(-6)
  const send1 = await api(teacherLogin.token, 'POST', '/api/messages/conversations/' + convId + '/messages', { content: m1, type: 'text' })
  check('教师发送第一条私信成功', send1.status === 200, send1.status)

  async function poll(expr, timeout = 6000) {
    const t = Date.now()
    while (Date.now() - t < timeout) {
      if (await page.evaluate(expr)) return true
      await sleep(120)
    }
    return false
  }
  const appeared = await poll(`!!Array.from(document.querySelectorAll('.chat-row')).find(e => e.textContent.includes(${JSON.stringify(m1)}))`, 6000)
  const after1 = await page.evaluate(`(() => { const row = Array.from(document.querySelectorAll('.chat-row')).find(e => e.textContent.includes(${JSON.stringify(m1)})); return { rows: document.querySelectorAll('.chat-row').length, found: !!row, text: row ? row.textContent.replace(/\\s+/g, ' ').trim() : '', unread: row && row.querySelector('.unread-dot') ? row.querySelector('.unread-dot').textContent.trim() : '' , tab: document.querySelector('.tab-item') ? document.querySelector('.tab-item').textContent.replace(/\\s+/g, ' ').trim() : '' } })()`)
  console.log('after first ws message:', JSON.stringify(after1))
  check('空消息页收到新私信：不刷新/不重新进入也自动出现对应用户的会话', appeared && after1.found && after1.text.includes('陈思远'), after1)
  check('新会话显示最后一条消息摘要与未读数 1', after1.text.includes(m1) && after1.unread === '1', { unread: after1.unread, hasMsg: after1.text.includes(m1) })
  await page.screenshot(OUT + '\\01-after-first-message.png')

  // 第二条消息：已有会话应更新摘要 + 未读 +1
  const m2 = '消息列表实时刷新测试2-' + Date.now().toString().slice(-6)
  await api(teacherLogin.token, 'POST', '/api/messages/conversations/' + convId + '/messages', { content: m2, type: 'text' })
  const updated = await poll(`(() => { const r = document.querySelector('.chat-row'); return !!r && r.textContent.includes(${JSON.stringify(m2)}); })()`, 5000)
  await sleep(400)
  const after2 = await page.evaluate(`(() => { const r = document.querySelector('.chat-row'); return r ? { text: r.textContent.replace(/\\s+/g, ' ').trim(), unread: r.querySelector('.unread-dot') ? r.querySelector('.unread-dot').textContent.trim() : '', rows: document.querySelectorAll('.chat-row').length } : null })()`)
  check('已有会话收到新消息：自动更新最后消息摘要和未读数', updated && after2 && after2.text.includes(m2) && after2.unread === '2' && after2.rows === 1, after2)

  // 点击会话进入聊天页 → 历史消息 + 未读清除
  await page.evaluate(`document.querySelector('.chat-row').click()`)
  await page.waitFor(`location.hash.indexOf('pages/message/chat') >= 0 && document.querySelectorAll('.bubble-text').length >= 2`, 30000)
  await sleep(1000)
  const chatText = await page.evaluate(`document.body.innerText`)
  check('点击会话可看到历史消息', chatText.includes(m1) && chatText.includes(m2))
  await page.evaluate('uni.navigateBack()')
  await sleep(1700)
  await page.waitFor(`document.querySelectorAll('.chat-row').length >= 1`, 30000)
  await sleep(800)
  const afterRead = await page.evaluate(`(() => { const r = document.querySelector('.chat-row'); return r ? { text: r.textContent.replace(/\\s+/g, ' ').trim(), unread: r.querySelector('.unread-dot') ? r.querySelector('.unread-dot').textContent.trim() : '', name: r.querySelector('.chat-name') ? r.querySelector('.chat-name').textContent.trim() : '' } : null })()`)
  check('聊天页返回消息列表：对应会话仍在、消息已读（未读角标消失）', afterRead && afterRead.text.includes(m2) && afterRead.unread === '' && afterRead.name === '陈思远', afterRead)
  await page.screenshot(OUT + '\\02-after-chat-read.png')

  const failed = checks.filter((c) => !c).length
  console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
  if (failed) process.exitCode = 1
} catch (e) {
  console.error('ERR:', e.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  if (convId && createdConv) {
    sql(`DELETE FROM messages WHERE conversation_id=${convId}`)
    sql(`DELETE FROM conversations WHERE id=${convId}`)
    console.log('cleanup conversation', convId)
  }
  await sleep(200)
  process.exit(process.exitCode || 0)
}
