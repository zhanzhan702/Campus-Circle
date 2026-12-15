// 删除活动功能验证：教师端删除（管理页 + 详情页）、级联清理、通知、学生端 404 处理、不可删除提示
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'

const PORT = 9370
const BASE = 'http://localhost:5181'
const API = 'http://localhost:3100'
const SHOTS = 'D:\\Code\\vite\\期末项目考核\\campus-community-uni\\_shots\\final'
mkdirSync(SHOTS, { recursive: true })
const checks = []
function check(name, ok, extra) {
  checks.push({ name, ok })
  console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : ''))
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 360000)

// ---------- Node 端 API 辅助 ----------
async function apiLogin(account, password) {
  const res = await fetch(API + '/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ account, password })
  })
  return (await res.json()).token
}
async function api(token, method, path, body) {
  const opts = { method, headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' } }
  if (body !== undefined) opts.body = JSON.stringify(body)
  const res = await fetch(API + path, opts)
  let data = null
  try { data = await res.json() } catch (e) { /* ignore */ }
  return { status: res.status, data }
}
function fmt(d) {
  const p = (n) => String(n).padStart(2, '0')
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds())
}
function tomorrow(hours, minutes = 0) {
  const d = new Date(Date.now() + hours * 3600 * 1000)
  d.setSeconds(0, 0)
  return d
}

const teacherToken = await apiLogin('teacher', '123456')
const studentToken = await apiLogin('20240101', '123456')
const now = Date.now()
const title = 'UI测试·待删除活动-' + new Date().toLocaleTimeString('zh-CN', { hour12: false }).replace(/:/g, '')
const createBody = {
  title,
  cover: '/uploads/cover-01.jpg',
  intro: '删除功能测试',
  content: '删除功能测试',
  category: '志愿服务',
  location: '测试地点',
  startTime: fmt(tomorrow(72)),
  endTime: fmt(tomorrow(74)),
  signupDeadline: fmt(tomorrow(48)),
  maxParticipants: 10,
  points: 5,
  needSignin: true,
  signinCode: '6666'
}
const created = await api(teacherToken, 'POST', '/api/activities', createBody)
check('创建待删除测试活动', created.status === 200, { id: created.data && created.data.id })
const testId = created.data.id
const enrolled = await api(studentToken, 'POST', `/api/activities/${testId}/enroll`, { remark: '删除测试报名' })
const fav = await api(studentToken, 'POST', `/api/activities/${testId}/favorite`)
check('学生报名并收藏测试活动', enrolled.status === 200 && fav.data.favorited === true)

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')

  async function login(account, password) {
    await page.goto(BASE + '/#/pages/login/login', 2500)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
    await page.typeInto('input.uni-input-input', account)
    await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
    await page.send('Input.insertText', { text: password })
    await page.click('.login-btn')
    await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
    await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
    await sleep(1500)
  }
  async function logout() {
    await page.evaluate(`document.querySelectorAll('.uni-tabbar__item')[4].click()`)
    await page.waitFor(`document.body.textContent.includes('退出登录')`, 40000)
    await sleep(700)
    await page.tapText('退出登录', 'uni-view')
    await sleep(800)
    await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 30000)
  }

  // ============ 教师：活动管理 ============
  await login('teacher', '123456')
  await page.evaluate(`location.hash = '#/pages/teacher/activity-manage'`)
  await page.waitFor(`document.querySelectorAll('.activity-chip').length > 0`, 60000)
  await sleep(2000)

  // 选中演示活动截图（报告用图：签到码 + 删除活动入口）
  const demoSelected = await page.evaluate(`(() => {
    const chips = Array.from(document.querySelectorAll('.activity-chip'));
    const t = chips.find(c => c.textContent.includes('答辩演示·社团开放日'));
    if (t) { t.click(); return true }
    return false
  })()`)
  await sleep(1800)
  if (demoSelected) {
    await page.screenshot(SHOTS + '\\23-teacher-manage.png')
    console.log('shot 23-teacher-manage（含删除活动入口）')
  }

  // 选中测试活动
  await page.evaluate(`(() => {
    const chips = Array.from(document.querySelectorAll('.activity-chip'));
    const t = chips.find(c => c.textContent.includes(${JSON.stringify(title)}));
    if (t) t.click();
    return !!t
  })()`)
  await sleep(1800)
  const linkVisible = await page.evaluate(`(() => { const el = document.querySelector('.delete-link'); return el ? el.textContent.trim() : '' })()`)
  check('报名未截止活动显示「删除活动」入口', linkVisible === '删除活动', linkVisible)

  // 点击删除 -> 弹窗确认
  await page.evaluate(`document.querySelector('.delete-link').click()`)
  await sleep(900)
  const modalText = await page.evaluate(`(() => { const m = document.querySelector('.uni-modal'); return m ? m.textContent : '' })()`)
  check('删除前弹出二次确认（含取消通知说明）', modalText.includes('删除') && modalText.includes('活动取消通知'), modalText.slice(0, 80))
  await page.screenshot(SHOTS + '\\delete-confirm.png')
  await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
  await sleep(3200)
  // 注意：uni.showModal 的 DOM 在确认后仍残留在页面中，这里只检查活动列表
  const afterDelete = await page.evaluate(`(() => {
    const chips = Array.from(document.querySelectorAll('.activity-chip')).map(c => c.textContent);
    return chips.some(t => t.includes(${JSON.stringify(title)}));
  })()`)
  check('教师端删除后列表移除测试活动', afterDelete === false)

  // Node 端校验级联
  const detailAfter = await api(studentToken, 'GET', `/api/activities/${testId}`)
  check('活动详情已删除（404）', detailAfter.status === 404)
  const myEnroll = await api(studentToken, 'GET', '/api/my/enrollments')
  check('我的报名已清除该活动', !JSON.stringify(myEnroll.data).includes(title))
  const myFav = await api(studentToken, 'GET', '/api/my/favorites')
  check('我的收藏已清除该活动', !JSON.stringify(myFav.data).includes(title))
  const notifs = await api(studentToken, 'GET', '/api/notifications?page=1&pageSize=100')
  const cancelNotif = (notifs.data.list || []).find((n) => n.title === '活动已取消' && (n.content || '').includes(title))
  check('报名学生收到「活动已取消」通知', !!cancelNotif, cancelNotif ? { refType: cancelNotif.refType, refId: cancelNotif.refId } : null)

  // 已结束/已截止活动不显示删除入口，并提示不可删除
  const finishedClicked = await page.evaluate(`(() => {
    const chips = Array.from(document.querySelectorAll('.activity-chip'));
    const t = chips.find(c => c.textContent.includes('大模型与智能体前沿讲座')) || chips[chips.length - 1];
    if (t) t.click();
    return t ? t.textContent.trim() : ''
  })()`)
  await sleep(1600)
  const finishedState = await page.evaluate(`(() => ({
    hasDelete: !!document.querySelector('.delete-link'),
    text: document.body.textContent.includes('不可删除')
  }))()`)
  check('已截止/已结束活动不显示删除入口并提示', !finishedState.hasDelete && finishedState.text, finishedClicked)

  // ============ 教师：详情页删除 ============
  const title2 = title + '-详情页删除'
  const c2 = await api(teacherToken, 'POST', '/api/activities', { ...createBody, title: title2 })
  const testId2 = c2.data.id
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${testId2}`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(1800)
  const detailDelete = await page.evaluate(`(() => { const b = document.querySelector('.delete-btn'); return b ? b.textContent.trim() : '' })()`)
  check('教师活动详情页显示「删除」按钮', detailDelete === '删除', detailDelete)
  await page.screenshot(SHOTS + '\\detail-delete-button.png')

  // ============ 学生：不显示删除按钮 + 被删活动详情 404 处理 ============
  await logout()
  await login('20240101', '123456')
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${testId2}`)
  await page.waitFor(`document.body.textContent.includes('活动介绍')`, 60000)
  await sleep(1500)
  const studentDelete = await page.evaluate(`!!document.querySelector('.delete-btn')`)
  check('学生端不显示删除按钮', studentDelete === false)

  // 教师用 API 删除 testId2，再让学生打开已删除活动（模拟别的学生手里还开着旧链接）
  const del2 = await api(teacherToken, 'DELETE', `/api/activities/${testId2}`)
  check('API 删除第二个测试活动', del2.status === 200)
  await page.evaluate(`history.back()`)
  await sleep(1200)
  await page.evaluate(`location.hash = '#/pages/activity/detail?id=' + ${testId2}`)
  await sleep(2800)
  const after404 = await page.evaluate(`({ hash: location.hash, text: document.body.textContent.slice(0, 80) })`)
  check('学生打开已删除活动自动返回（404 处理）', after404.hash.indexOf('pages/activity/detail') < 0, after404)

  const failed = checks.filter((c) => !c.ok).length
  console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
  if (failed) process.exitCode = 1
} catch (err) {
  console.error('FAIL:', err.message)
  process.exitCode = 1
} finally {
  killChrome(proc, userDataDir)
  await sleep(300)
  process.exit(process.exitCode || 0)
}
