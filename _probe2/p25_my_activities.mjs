// 「我的活动」+ 时间规则 + 签到方式 + 负责人签到情况弹窗 的端到端验证
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'

const API = 'http://localhost:3100'
const BASE = 'http://localhost:5181'
const OUT = 'D:\\Code\\vite\\期末项目考核\\_shots_ui\\myact_after'
mkdirSync(OUT, { recursive: true })
const MYSQL = 'D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const checks = []
function check(name, ok, extra) { checks.push(ok); console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra !== undefined ? ' -> ' + JSON.stringify(extra) : '')) }
function sql(q) {
  return execFileSync(MYSQL, ['-uroot', '-pfuzhanpeng602', '--default-character-set=utf8mb4', '-N', '-B', 'campus_community', '-e', q], { encoding: 'utf8' }).trim()
}
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 480000)

async function apiLogin(account, password = '123456') {
  const r = await fetch(API + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ account, password }) })
  return r.json()
}
async function api(token, method, path, body) {
  const o = { method, headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' } }
  if (body !== undefined) o.body = JSON.stringify(body)
  const r = await fetch(API + path, o)
  let d = null; try { d = await r.json() } catch (e) {}
  return { status: r.status, data: d }
}
function fmt(d) {
  const p = (n) => String(n).padStart(2, '0')
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds())
}
const strip = (s) => String(s || '').replace(/\s+/g, ' ').trim()

const studentLogin = await apiLogin('20240101')
const teacherLogin = await apiLogin('teacher')
const studentToken = studentLogin.token
const teacherToken = teacherLogin.token
const tag = 'UI测试我的活动·'
const stamp = Date.now().toString().slice(-5)
const title1 = tag + '待开展签到码-' + stamp
const title2 = tag + '待开展二维码-' + stamp
const title3 = tag + '进行中-' + stamp
const title4 = tag + '已结束-' + stamp
const title5 = tag + '扫码签到-' + stamp
const createdIds = []

async function createActivity(title, signinCode, signinType) {
  const s = new Date(Date.now() + 2 * 86400000); s.setMinutes(0, 0, 0)
  const e = new Date(s.getTime() + 2 * 3600000)
  const d = new Date(Date.now() + 3600000)
  const res = await api(teacherToken, 'POST', '/api/activities', {
    title, cover: '/uploads/cover-01.jpg', intro: 'UI 测试我的活动', content: 'UI 测试我的活动', category: '志愿服务',
    location: 'UI测试地点', startTime: fmt(s), endTime: fmt(e), signupDeadline: fmt(d), maxParticipants: 20, points: 7,
    needSignin: true, signinCode, signinType
  })
  if (res.status !== 200) throw new Error('create activity failed: ' + JSON.stringify(res))
  createdIds.push(res.data.id)
  return res.data.id
}
let id1, id2, id3, id4, id5
try {
  id1 = await createActivity(title1, '1111', 'code')
  id2 = await createActivity(title2, '3333', 'qr')
  id3 = await createActivity(title3, '2222', 'code')
  id4 = await createActivity(title4, '4444', 'code')
  id5 = await createActivity(title5, '5555', 'qr')
  for (const id of createdIds) {
    const r = await api(studentToken, 'POST', '/api/activities/' + id + '/enroll', { remark: 'UI测试报名' })
    if (r.status !== 200) throw new Error('enroll ' + id + ' failed ' + JSON.stringify(r))
  }
  // 调整受控时间：T2 截止未开始；T3 进行中；T4 已结束且已签到
  sql(`UPDATE activities SET signup_deadline = DATE_SUB(NOW(), INTERVAL 1 HOUR) WHERE id IN (${id2}, ${id3}, ${id4}, ${id5})`);
  sql(`UPDATE activities SET start_time = DATE_SUB(NOW(), INTERVAL 10 MINUTE), end_time = DATE_ADD(NOW(), INTERVAL 2 HOUR), signup_deadline = DATE_SUB(NOW(), INTERVAL 1 HOUR) WHERE id = ${id5}`);
  sql(`UPDATE activities SET start_time = DATE_SUB(NOW(), INTERVAL 1 HOUR), end_time = DATE_ADD(NOW(), INTERVAL 3 HOUR), signup_deadline = DATE_SUB(NOW(), INTERVAL 2 HOUR) WHERE id = ${id3}`);
  sql(`UPDATE activities SET start_time = DATE_SUB(NOW(), INTERVAL 3 HOUR), end_time = DATE_SUB(NOW(), INTERVAL 1 HOUR), signup_deadline = DATE_SUB(NOW(), INTERVAL 4 HOUR) WHERE id = ${id4}`);
  sql(`UPDATE enrollments SET status = 'checked_in', signin_time = DATE_SUB(NOW(), INTERVAL 2 HOUR) WHERE activity_id = ${id4} AND user_id = 3`);

  const { proc, userDataDir } = launchChrome(9394)
  try {
    await waitDevtools(9394)
    const page = await newPage(9394, 'about:blank')
    await page.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 960, deviceScaleFactor: 1, mobile: false })

    async function loginUi(account) {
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
    const cardInfo = (title) => page.evaluate(`(() => {
      const card = Array.from(document.querySelectorAll('.my-card')).find(c => c.textContent.includes(${JSON.stringify(title)}));
      if (!card) return null;
      const btn = card.querySelector('.action-btn'); const cover = card.querySelector('.mc-cover img');
      return { text: card.textContent.replace(/\\s+/g, ' ').trim(), btnText: btn ? btn.textContent.trim() : '', btnClass: btn ? btn.className : '', img: cover ? (cover.getAttribute('src') || '') : '' };
    })()`)
    async function goMy() {
      await page.evaluate(`location.hash = '#/pages/mine/enrollments'`)
      await page.waitFor(`document.querySelectorAll('.filter-tab').length === 4 && document.querySelectorAll('.my-card').length > 0`, 60000)
      await sleep(1200)
    }
    async function clickFilter(label) {
      await page.evaluate(`Array.from(document.querySelectorAll('.filter-tab')).find(e => e.textContent.includes(${JSON.stringify(label)})).click()`)
      await sleep(500)
    }
    const visibleTitles = () => page.evaluate(`Array.from(document.querySelectorAll('.my-card .mc-title')).map(e => e.textContent.trim())`)

    // ---------- 学生 ----------
    await loginUi('20240101')
    await goMy()
    const bodyW = await page.evaluate(`Math.round(document.querySelector('uni-page-body').getBoundingClientRect().width)`)
    check('「我的活动」桌面版心 900px', bodyW === 900, bodyW)
    const tabs = await page.evaluate(`Array.from(document.querySelectorAll('.filter-tab')).map(e => e.textContent.replace(/\\s+/g, ' ').trim())`)
    check('四个筛选：全部活动 / 待开展 / 进行中 / 已结束', tabs.length === 4 && tabs[0].includes('全部活动') && tabs[1].includes('待开展') && tabs[2].includes('进行中') && tabs[3].includes('已结束'), tabs)

    const c1 = await cardInfo(title1)
    const c2 = await cardInfo(title2)
    const c3 = await cardInfo(title3)
    const c4 = await cardInfo(title4)
    console.log('T1:', JSON.stringify(c1)); console.log('T2:', JSON.stringify(c2)); console.log('T3:', JSON.stringify(c3)); console.log('T4:', JSON.stringify(c4))
    check('卡片包含封面/发起人/活动时间/地点/积分/角色/状态，且不显示签到时间', !!c1 && c1.img.length > 0 && c1.text.includes('发起人：陈思远') && c1.text.includes('活动时间：') && c1.text.includes('活动地点：UI测试地点') && c1.text.includes('+7 积分') && c1.text.includes('角色：参与者') && c1.text.includes('报名中') && !c1.text.includes('签到时间'), c1 && c1.text.slice(0, 140))
    check('报名截止前：学生按钮=取消报名', c1.btnText === '取消报名' && !c1.btnClass.includes('btn-disabled'), { btnText: c1.btnText, btnClass: c1.btnClass })
    check('报名已截止未开始：去签到为禁用样式', c2.btnText === '去签到' && c2.btnClass.includes('btn-disabled'), { btnText: c2.btnText, btnClass: c2.btnClass })
    check('活动进行中：去签到可点击', c3.btnText === '去签到' && !c3.btnClass.includes('btn-disabled'), { btnText: c3.btnText })
    check('活动已结束且已签到：去评价可点击', c4.btnText === '去评价' && !c4.btnClass.includes('btn-disabled'), { btnText: c4.btnText })
    await page.screenshot(OUT + '\\01-student-all.png')

    // filter 验证
    await clickFilter('待开展')
    let vt = await visibleTitles()
    check('筛选「待开展」只显示待开展活动', vt.includes(title1) && vt.includes(title2) && !vt.includes(title3) && !vt.includes(title4), vt)
    await clickFilter('进行中'); vt = await visibleTitles()
    check('筛选「进行中」只显示进行中活动', vt.includes(title3) && !vt.includes(title1) && !vt.includes(title4), vt)
    await clickFilter('已结束'); vt = await visibleTitles()
    check('筛选「已结束」只显示已结束活动', vt.includes(title4) && !vt.includes(title3) && !vt.includes(title1), vt)
    await clickFilter('全部活动')

    // 取消报名（T1）
    await page.evaluate(`(() => { const card = Array.from(document.querySelectorAll('.my-card')).find(c => c.textContent.includes(${JSON.stringify(title1)})); card.querySelector('.action-btn').click() })()`)
    await sleep(700)
    const modalText = await page.evaluate(`document.querySelector('.uni-modal') ? document.querySelector('.uni-modal').textContent : ''`)
    check('取消报名弹二次确认', modalText.includes('取消报名') && modalText.includes(title1), modalText.slice(0, 70))
    await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
    await sleep(2200)
    vt = await visibleTitles()
    check('截止前取消报名成功，卡片从我的活动移除', !vt.includes(title1), vt.slice(0, 8))
    const afterCancel = await api(studentToken, 'GET', '/api/my/activities')
    check('接口确认已取消活动不在我的活动', !afterCancel.data.some((x) => x.activityId === id1))

    // 去签到（T3）——真实点击进入签到页并提交
    await page.evaluate(`(() => { const card = Array.from(document.querySelectorAll('.my-card')).find(c => c.textContent.includes(${JSON.stringify(title3)})); card.querySelector('.action-btn').click() })()`)
    await page.waitFor(`location.hash.indexOf('pages/activity/signin') >= 0`, 30000)
    await page.waitFor(`document.body.textContent.includes('活动签到')`, 30000)
    await sleep(800)
    await page.evaluate(`document.querySelector('.code-input input').focus()`)
    await page.send('Input.insertText', { text: '2222' })
    await sleep(200)
    await page.evaluate(`document.querySelector('.submit-btn').click()`)
    await page.waitFor(`!!document.querySelector('.success-box')`, 20000)
    check('学生点击去签到→签到页输入签到码→签到成功', true)
    const afterCheckinApi = await api(studentToken, 'GET', '/api/my/activities')
    const t3api = afterCheckinApi.data.find((x) => x.activityId === id3)
    console.log('after checkin api item:', JSON.stringify(t3api && { enrollStatus: t3api.enrollStatus, phase: t3api.phase, evaluated: t3api.evaluated }))
    check('签到成功后接口 enrollStatus=checked_in', t3api && t3api.enrollStatus === 'checked_in', t3api && t3api.enrollStatus)
    await page.evaluate('uni.navigateBack()')
    await sleep(2000)
    await page.waitFor(`document.querySelectorAll('.my-card').length > 0`, 30000)
    await page.waitFor(`document.body.textContent.includes(${JSON.stringify(title3)})`, 30000)
    await sleep(1200)
    const c3b = await cardInfo(title3)
    console.log('after navigateBack card T3:', JSON.stringify({ btnText: c3b && c3b.btnText, btnClass: c3b && c3b.btnClass }))
    check('签到后（活动未结束）：按钮变为「去评价」且禁用样式', c3b.btnText === '去评价' && c3b.btnClass.includes('btn-disabled'), { btnText: c3b.btnText, btnClass: c3b.btnClass })

    // 活动已结束的 T4：先调接口完成评价 → 刷新页面 → 已评价
    const ev = await api(studentToken, 'POST', '/api/activities/' + id4 + '/evaluate', { score: 5, content: 'UI测试评价' })
    check('活动结束后可评价（接口 200）', ev.status === 200, { status: ev.status })
    await page.evaluate('location.reload()')
    await sleep(2600)
    await page.waitFor(`document.querySelectorAll('.filter-tab').length === 4`, 60000)
    await sleep(1500)
    const c4b = await cardInfo(title4)
    check('评价完成后按钮显示「已评价」', c4b && c4b.btnText === '已评价' && c4b.btnClass.includes('btn-disabled'), c4b && { btnText: c4b.btnText, btnClass: c4b.btnClass })
    await page.screenshot(OUT + '\\02-student-states.png')

    // ---------- 二维码链接签到（模拟学生用系统相机扫二维码后打开签到页） ----------
    await page.evaluate(`location.hash = '#/pages/activity/signin?id=${id5}&code=5555'`)
    await sleep(1800)
    await page.waitFor(`document.body.textContent.includes('活动签到')`, 30000)
    await sleep(800)
    await page.waitFor(`document.body.textContent.includes('已识别签到二维码')`, 15000)
    const scanInfo = await page.evaluate(`(() => { const inputs = document.querySelectorAll('input').length; const btn = document.querySelector('.submit-btn'); return { inputs, btn: btn ? btn.textContent.trim() : '', text: document.body.textContent.replace(/\\s+/g, ' ').slice(0, 220) } })()`)
    check('扫码链接打开二维码签到页：无签到码输入框，显示已识别签到二维码与确认签到', scanInfo.inputs === 0 && scanInfo.text.includes('已识别签到二维码') && scanInfo.btn === '确认签到', scanInfo)
    await page.evaluate(`document.querySelector('.submit-btn').click()`)
    await page.waitFor(`!!document.querySelector('.success-box')`, 20000)
    check('扫码带入签到码后点击确认签到成功', true)
    await page.screenshot(OUT + '\\025-student-qr-link-signin.png')

    // ---------- 教师（负责人） ----------
    await page.evaluate(`localStorage.removeItem('campus_auth'); location.hash = '#/pages/login/login'; location.reload()`)
    await sleep(2500)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
    await loginUi('teacher')
    await goMy()
    const t2 = await cardInfo(title2)
    const t3 = await cardInfo(title3)
    check('教师「我的活动」含负责人的活动（角色=负责人，按钮=签到情况）', !!t2 && t2.text.includes('角色：负责人') && t2.btnText === '签到情况', t2 && { btn: t2.btnText, role: t2.text.includes('角色：负责人') })
    // 打开 T2 签到情况（二维码）
    await page.evaluate(`(() => { const card = Array.from(document.querySelectorAll('.my-card')).find(c => c.textContent.includes(${JSON.stringify(title2)})); card.querySelector('.action-btn').click() })()`)
    await page.waitFor(`!!document.querySelector('.att-sheet')`, 30000)
    await sleep(1800)
    await page.waitFor(`!!document.querySelector('.qr-img img') && document.querySelector('.qr-img img').naturalWidth > 0`, 15000)
    const qrInfo = await page.evaluate(`(() => { const img = document.querySelector('.qr-img img'); const sheet = document.querySelector('.att-sheet'); return { hasImg: !!img, src: img ? img.getAttribute('src').slice(0, 30) : '', nw: img ? img.naturalWidth : 0, hasCode: !!document.querySelector('.signin-code-big'), text: sheet.textContent.replace(/\\s+/g, ' ').slice(0, 260), participants: document.querySelectorAll('.participant').length, tabs: Array.from(document.querySelectorAll('.att-tab')).map(e => e.textContent.trim()) } })()`)
    console.log('QR modal:', JSON.stringify(qrInfo))
    check('二维码签到方式：弹窗显示二维码图片（非签到码大字）', qrInfo.hasImg && qrInfo.src.startsWith('data:image') && qrInfo.nw > 50 && !qrInfo.hasCode, { hasImg: qrInfo.hasImg, nw: qrInfo.nw, src: qrInfo.src })
    check('签到情况弹窗保留报名名单/签到统计 Tab（新增补签审核）且名单含学生', qrInfo.tabs.length === 3 && qrInfo.tabs[0].includes('报名名单') && qrInfo.tabs[1].includes('签到统计') && qrInfo.tabs[2].includes('补签审核') && qrInfo.participants >= 1 && qrInfo.text.includes('林晓雨'), { tabs: qrInfo.tabs, participants: qrInfo.participants })
    await page.screenshot(OUT + '\\03-teacher-qr-modal.png')
    await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).find(e => e.textContent.includes('签到统计')).click()`)
    await sleep(500)
    const statText = await page.evaluate(`document.querySelector('.stat-grid') ? document.querySelector('.stat-grid').textContent.replace(/\\s+/g, ' ').trim() : ''`)
    check('签到统计 Tab 正常显示（报名人数/已签到/未签到/签到率）', statText.includes('报名人数') && statText.includes('签到率'), statText)
    await page.evaluate(`document.querySelector('.att-close').click()`)
    await sleep(500)

    // 打开 T3 签到情况（签到码，验证字号）
    await page.evaluate(`(() => { const card = Array.from(document.querySelectorAll('.my-card')).find(c => c.textContent.includes(${JSON.stringify(title3)})); card.querySelector('.action-btn').click() })()`)
    await page.waitFor(`!!document.querySelector('.att-sheet')`, 30000)
    await sleep(1600)
    const codeInfo = await page.evaluate(`(() => { const el = document.querySelector('.signin-code-big'); return { text: el ? el.textContent.trim() : '', fontSize: el ? getComputedStyle(el).fontSize : '', hasQr: !!document.querySelector('.qr-img img'), sheet: document.querySelector('.att-sheet').textContent.replace(/\\s+/g, ' ').slice(0, 200) } })()`)
    console.log('code modal:', JSON.stringify(codeInfo))
    check('签到码签到方式：弹窗显示加大签到码 + 无二维码', codeInfo.text === '2222' && parseFloat(codeInfo.fontSize) >= 40 && !codeInfo.hasQr, { text: codeInfo.text, fontSize: codeInfo.fontSize })
    check('签到情况弹窗顶部同活动卡片（标题/发起人/时间/地点/积分/角色）', codeInfo.sheet.includes(title3) && codeInfo.sheet.includes('发起人：陈思远') && codeInfo.sheet.includes('活动地点：UI测试地点') && codeInfo.sheet.includes('+7 积分') && codeInfo.sheet.includes('角色：负责人'), codeInfo.sheet.slice(0, 160))
    await page.screenshot(OUT + '\\04-teacher-code-modal.png')
    await page.evaluate(`document.querySelector('.att-close').click()`)
    await sleep(400)

    // ---------- 移动端截图 ----------
    await page.send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true })
    await page.evaluate('location.reload()')
    await sleep(2600)
    await page.waitFor(`document.querySelectorAll('.filter-tab').length === 4`, 60000)
    await sleep(1200)
    const mob = await page.evaluate(`({ sw: document.documentElement.scrollWidth, iw: innerWidth, w: Math.round(document.querySelector('uni-page-body').getBoundingClientRect().width) })`)
    check('390 手机端我的活动布局正常、无横向溢出', mob.sw === 390 && mob.iw === 390 && mob.w === 390, mob)
    await page.screenshot(OUT + '\\05-mobile-teacher-list.png')

    const failed = checks.filter((c) => !c).length
    console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
    if (failed) process.exitCode = 1
  } finally {
    killChrome(proc, userDataDir)
    await sleep(300)
  }
} catch (e) {
  console.error('ERR:', e.message)
  process.exitCode = 1
} finally {
  // 清理测试数据（按 id，不依赖中文）
  if (createdIds.length) {
    const ids = createdIds.join(',')
    sql(`DELETE FROM evaluations WHERE activity_id IN (${ids})`);
    sql(`DELETE FROM enrollments WHERE activity_id IN (${ids})`);
    sql(`DELETE FROM notifications WHERE ref_type = 'activity' AND ref_id IN (${ids})`);
    sql(`DELETE FROM likes WHERE target_type = 'activity' AND target_id IN (${ids})`);
    sql(`DELETE FROM favorites WHERE target_type = 'activity' AND target_id IN (${ids})`);
    sql(`DELETE FROM activities WHERE id IN (${ids})`);
    console.log('cleanup done for', ids)
  }
  process.exit(process.exitCode || 0)
}
