// 断线重连验证：后端重启后 WebSocket 自动重连，并恢复实时消息推送
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'

const PORT = 9383
const BASE = 'http://localhost:5181'
const API = 'http://localhost:3100'
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 180000)

const sChrome = launchChrome(PORT)
let page
try {
  await waitDevtools(PORT)
  page = await newPage(PORT, 'about:blank')
  const wsEvents = []
  const backendIds = new Set()
  page.onEvent((m) => {
    if (m.method && m.method.indexOf('Network.webSocket') === 0) wsEvents.push(m)
    if (m.method === 'Network.webSocketCreated' && m.params.url.indexOf(':3100/ws') >= 0) backendIds.add(m.params.requestId)
  })
  await page.send('Network.enable')
  await page.goto(BASE + '/#/pages/login/login', 2500)
  await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
  await page.typeInto('input.uni-input-input', '20240101')
  await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
  await page.send('Input.insertText', { text: '123456' })
  await page.click('.login-btn')
  await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
  await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
  await sleep(2000)

  // 只看指向后端 :3100/ws 的连接（排除 Vite HMR 的 ws://localhost:5181）；backendIds 动态收录重连产生的新连接
  const connectedIds = () => new Set(wsEvents
    .filter((e) => e.method === 'Network.webSocketFrameReceived' && backendIds.has(e.params.requestId)
      && String(e.params.response.payloadData).indexOf('"type":"connected"') >= 0)
    .map((e) => e.params.requestId))
  const closedIds = () => new Set(wsEvents.filter((e) => e.method === 'Network.webSocketClosed' && backendIds.has(e.params.requestId)).map((e) => e.params.requestId))
  const allFrames = () => wsEvents.filter((e) => e.method === 'Network.webSocketFrameReceived' && backendIds.has(e.params.requestId))

  console.log('READY', JSON.stringify({ connections: backendIds.size, connectedConnections: connectedIds().size }))
  if (connectedIds().size < 1) { console.log('FAIL: 初始 WebSocket 未连接'); process.exitCode = 1; throw new Error('initial not connected') }

  // 等待后端重启后的新连接收到 connected 帧（本脚本外部会停/启 3100 后端）
  const start = Date.now()
  let reconnectedId = null
  while (Date.now() - start < 60000) {
    for (const id of connectedIds()) { if (id !== [...connectedIds()][0] || connectedIds().size >= 2) { reconnectedId = id; break } }
    if (connectedIds().size >= 2) { reconnectedId = [...connectedIds()][connectedIds().size - 1]; break }
    await sleep(400)
  }
  if (!reconnectedId) { console.log('FAIL: 未检测到自动重连（connected 连接数仍为 ' + connectedIds().size + '）'); process.exitCode = 1; throw new Error('reconnect timeout') }
  console.log('RECONNECTED after ' + (Date.now() - start) + 'ms', JSON.stringify({ connections: backendIds.size, connectedConnections: connectedIds().size, closedConnections: closedIds().size }))

  async function fetchRetry(fn, seconds = 30) {
    const end = Date.now() + seconds * 1000
    let lastErr
    while (Date.now() < end) {
      try { return await fn() } catch (e) { lastErr = e; await sleep(500) }
    }
    throw lastErr
  }
  const loginRes = await fetchRetry(() => fetch(API + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ account: 'teacher', password: '123456' }) }).then((r) => { if (!r.ok) throw new Error('login HTTP ' + r.status); return r }))
  const login = await loginRes.json()
  const msg = 'WS重连验证-' + Date.now()
  const sent = await fetch(API + '/api/messages/conversations/5/messages', { method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + login.token }, body: JSON.stringify({ content: msg, type: 'text' }) })
  console.log('send after reconnect HTTP ' + sent.status)
  let got = false
  for (let i = 0; i < 30; i++) {
    if (allFrames().some((e) => e.params.requestId === reconnectedId && String(e.params.response.payloadData).includes(msg))) { got = true; break }
    await sleep(300)
  }
  console.log(got ? 'PASS: 重连后收到实时私信推送' : 'FAIL: 重连后未收到消息推送')
  if (!got) process.exitCode = 1
  console.log(JSON.stringify({ connections: backendIds.size, connectedConnections: connectedIds().size, frames: allFrames().length }))
} catch (e) {
  console.error('ERR:', e.message)
  process.exitCode = 1
} finally {
  if (sChrome) killChrome(sChrome.proc, sChrome.userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
