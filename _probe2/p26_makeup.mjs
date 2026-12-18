// 补签流程端到端验证：待补签（橙色）→ 提交理由+到场图片 → 负责人审核 → 已补签可评价 / 未参与
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync, unlinkSync } from 'node:fs'

const API = 'http://localhost:3100'
const BASE = 'http://localhost:5181'
const OUT = 'D:\\Code\\vite\\期末项目考核\\_shots_ui\\makeup_after'
const UPLOADS = 'D:\\Code\\vite\\期末项目考核\\campus-server\\uploads'
mkdirSync(OUT, { recursive: true })
const MYSQL = 'D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const UPLOAD_FILE = UPLOADS + '\\cover-01.jpg'
const checks = []
function check(name, ok, extra) { checks.push(ok); console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra !== undefined ? ' -> ' + JSON.stringify(extra) : '')) }
function sql(q) { return execFileSync(MYSQL, ['-uroot', '-pfuzhanpeng602', '--default-character-set=utf8mb4', '-N', '-B', 'campus_community', '-e', q], { encoding: 'utf8' }).trim() }
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 540000)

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

const studentLogin = await apiLogin('20240101')
const teacherLogin = await apiLogin('teacher')
const studentToken = studentLogin.token
const teacherToken = teacherLogin.token
const originalPoints = sql('SELECT points FROM users WHERE id = 3')
const tag = 'UI测试补签·'
const stamp = Date.now().toString().slice(-5)
const titleR = tag + '驳回-' + stamp
const titleA = tag + '通过-' + stamp
const createdIds = []
const uploadedUrls = []

async function createActivity(title, signinCode) {
  const s = new Date(Date.now() + 2 * 86400000); s.setMinutes(0, 0, 0)
  const e = new Date(s.getTime() + 2 * 3600000)
  const d = new Date(Date.now() + 3600000)
  const res = await api(teacherToken, 'POST', '/api/activities', {
    title, cover: '/uploads/cover-01.jpg', intro: 'UI 测试补签', content: 'UI 测试补签', category: '志愿服务',
    location: 'UI测试地点', startTime: fmt(s), endTime: fmt(e), signupDeadline: fmt(d), maxParticipants: 20, points: 9,
    needSignin: true, signinCode, signinType: 'code'
  })
  if (res.status !== 200) throw new Error('create activity failed: ' + JSON.stringify(res))
  createdIds.push(res.data.id)
  return res.data.id
}

let idR, idA
try {
  idR = await createActivity(titleR, '6111')
  idA = await createActivity(titleA, '6222')
  for (const id of createdIds) {
    const r = await api(studentToken, 'POST', '/api/activities/' + id + '/enroll', { remark: 'UI测试补签报名' })
    if (r.status !== 200) throw new Error('enroll ' + id + ' failed: ' + JSON.stringify(r))
  }
  // 活动已结束，学生已报名未签到、报名截止已过
  sql(`UPDATE activities SET start_time = DATE_SUB(NOW(), INTERVAL 3 HOUR), end_time = DATE_SUB(NOW(), INTERVAL 1 HOUR), signup_deadline = DATE_SUB(NOW(), INTERVAL 4 HOUR) WHERE id IN (${idR}, ${idA})`)

  const { proc, userDataDir } = launchChrome(9397)
  try {
    await waitDevtools(9397)
    const page = await newPage(9397, 'about:blank')
    await page.send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 960, deviceScaleFactor: 1, mobile: false })
    let chooser = null
    page.onEvent((msg) => { if (msg.method === 'Page.fileChooserOpened') chooser = msg.params })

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
    async function goMy() {
      await page.evaluate(`location.hash = '#/pages/mine/enrollments'`)
      await page.waitFor(`document.querySelectorAll('.filter-tab').length === 4 && document.querySelectorAll('.my-card').length > 0`, 60000)
      await sleep(1300)
    }
    const cardInfo = (title) => page.evaluate(`(() => {
      const card = Array.from(document.querySelectorAll('.my-card')).find(c => c.textContent.includes(${JSON.stringify(title)}));
      if (!card) return null;
      const btn = card.querySelector('.action-btn'); const mk = card.querySelector('.mc-makeup');
      return { text: card.textContent.replace(/\\s+/g, ' ').trim(), btnText: btn ? btn.textContent.trim() : '', btnClass: btn ? btn.className : '', makeup: mk ? mk.textContent.trim() : '' };
    })()`)

    async function switchAccount(account) {
      await page.evaluate(`localStorage.removeItem('campus_auth'); location.hash = '#/pages/login/login'; location.reload()`)
      await sleep(2600)
      await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
      await loginUi(account)
    }

    async function fillMakeupForm(reasonText) {
      await page.waitFor(`document.querySelector('.textarea textarea') !== null`, 30000)
      await page.evaluate(`document.querySelector('.textarea textarea').focus()`)
      await page.send('Input.insertText', { text: reasonText })
      await sleep(300)
      // 先不传图片点提交 → 应提示“请上传到场图片”
      await page.evaluate(`document.querySelector('.submit-btn').click()`)
      await sleep(500)
      let body = await page.evaluate(`document.body.innerText`)
      check('未上传到场图片时前端校验提示', body.includes('请上传到场图片'), body.includes('请上传到场图片'))
      // 文件选择器：CDP 拦截 file chooser → 设置真实图片
      chooser = null
      await page.send('Page.setInterceptFileChooserDialog', { enabled: true })
      await page.evaluate(`document.querySelector('.upload-btn').click()`)
      for (let i = 0; i < 60 && !chooser; i++) await sleep(100)
      if (!chooser) throw new Error('file chooser not opened')
      await page.send('DOM.setFileInputFiles', { files: [UPLOAD_FILE], backendNodeId: chooser.backendNodeId })
      await page.waitFor(`!!document.querySelector('.preview img') && document.querySelector('.preview img').naturalWidth > 0`, 30000)
      await sleep(400)
      const src = await page.evaluate(`document.querySelector('.preview img').getAttribute('src')`)
      if (src) uploadedUrls.push(src)
      console.log('uploaded preview src:', src)
      await page.screenshot(OUT + '\\01-student-makeup-filled.png')
      check('到场图片上传成功并显示预览', !!src && src.indexOf('/uploads/') >= 0)
    }

    // ==================== 学生：提交「驳回」申请 ====================
    await loginUi('20240101')
    await goMy()
    const rCard = await cardInfo(titleR)
    console.log('R card before:', JSON.stringify(rCard))
    check('活动已结束未签到：按钮显示「待补签」并标橙色（btn-warning，可点击）', rCard.btnText === '待补签' && rCard.btnClass.includes('btn-warning') && !rCard.btnClass.includes('btn-disabled'), { btnText: rCard.btnText, btnClass: rCard.btnClass })
    check('待补签时不显示「已补签」标记；右上角仍为已结束', rCard.makeup === '' && rCard.text.includes('已结束'), rCard.makeup)
    await page.screenshot(OUT + '\\00-student-pending-list.png')

    // 详情页同状态
    await page.evaluate(`location.hash = '#/pages/activity/detail?id=${idR}'`)
    await page.waitFor(`document.querySelector('.bottom-bar .manage-btn') !== null`, 30000)
    await sleep(1200)
    const detailR = await page.evaluate(`(() => { const b=document.querySelector('.bottom-bar .manage-btn'); return { text:b.textContent.trim(), cls:b.className } })()`)
    check('活动详情页同步显示橙色「待补签」', detailR.text === '待补签' && detailR.cls.includes('btn-warning') && !detailR.cls.includes('btn-disabled'), detailR)
    await page.evaluate(`location.hash = '#/pages/mine/enrollments'`)
    await page.waitFor(`document.querySelectorAll('.filter-tab').length === 4`, 30000)
    await sleep(1300)

    // 点击待补签 → 补签申请页
    await page.evaluate(`(() => { const c=Array.from(document.querySelectorAll('.my-card')).find(x=>x.textContent.includes(${JSON.stringify(titleR)})); c.querySelector('.action-btn').click() })()`)
    await page.waitFor(`location.hash.indexOf('pages/activity/makeup') >= 0`, 30000)
    await page.waitFor(`document.querySelector('.submit-btn') !== null && document.querySelector('.textarea textarea') !== null`, 30000)
    await sleep(700)
    const mkPage = await page.evaluate(`({ text: document.body.innerText, hasSubmit: !!document.querySelector('.submit-btn'), hasUpload: !!document.querySelector('.upload-btn') })`)
    check('点击待补签打开补签申请页（含理由输入、到场图片上传、提交按钮）', mkPage.text.includes('补签申请') && mkPage.text.includes(titleR) && mkPage.hasSubmit && mkPage.hasUpload, mkPage.text.slice(0, 120))
    await page.screenshot(OUT + '\\02-student-makeup-page-empty.png')

    // 空理由提交 → 前端校验
    await page.evaluate(`document.querySelector('.submit-btn').click()`)
    await sleep(500)
    let bodyText = await page.evaluate(`document.body.innerText`)
    check('空理由提交：提示「请填写补签理由」', bodyText.includes('请填写补签理由'))

    const reasonR = '现场人太多，手机没网，没来得及签到（UI测试）'
    await fillMakeupForm(reasonR)

    // 提交
    await page.evaluate(`document.querySelector('.submit-btn').click()`)
    await sleep(400)
    let toastText = await page.evaluate(`document.body.innerText`)
    check('提交后提示等待负责人审核', toastText.includes('补签申请已提交'))
    await page.waitFor(`location.hash.indexOf('pages/mine/enrollments') >= 0`, 20000)
    await page.waitFor(`document.querySelectorAll('.my-card').length > 0`, 30000)
    await sleep(1600)
    const rPendingCard = await cardInfo(titleR)
    check('提交后列表按钮变为「补签审核中」且不可再次点击', rPendingCard.btnText === '补签审核中' && rPendingCard.btnClass.includes('btn-disabled'), { btnText: rPendingCard.btnText })
    let apiAfterSubmit = await api(studentToken, 'GET', '/api/my/activities')
    let apiItem = apiAfterSubmit.data.find((x) => x.activityId === idR)
    check('提交后接口 makeupStatus=pending、enrollStatus=enrolled', apiItem && apiItem.makeupStatus === 'pending' && apiItem.enrollStatus === 'enrolled', apiItem && apiItem.makeupStatus)
    await page.screenshot(OUT + '\\03-student-after-submit.png')

    // ==================== 教师：审核「驳回」 ====================
    await switchAccount('teacher')
    await goMy()
    await page.evaluate(`(() => { const c=Array.from(document.querySelectorAll('.my-card')).find(x=>x.textContent.includes(${JSON.stringify(titleR)})); c.querySelector('.action-btn').click() })()`)
    await page.waitFor(`!!document.querySelector('.att-sheet')`, 30000)
    await sleep(1400)
    const tabs = await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).map(e => e.textContent.replace(/\\s+/g, ' ').trim())`)
    check('签到情况弹窗新增第三个「补签审核」Tab 并带待审核数量角标', tabs.length === 3 && tabs[2].includes('补签审核') && tabs[2].includes('1'), tabs)
    await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).find(e => e.textContent.includes('补签审核')).click()`)
    await page.waitFor(`!!document.querySelector('.makeup-item')`, 30000)
    await sleep(1200)
    const mkInfo = await page.evaluate(`(() => { const it=document.querySelector('.makeup-item'); const img=it.querySelector('.makeup-photo img'); return { text: it.textContent.replace(/\\s+/g, ' ').trim(), imgLoaded: !!img && img.naturalWidth > 0, hasReason: it.textContent.includes(${JSON.stringify(reasonR)}), btns: Array.from(it.querySelectorAll('.makeup-btn')).map(e => e.textContent.trim()) } })()`)
    console.log('teacher review item:', JSON.stringify(mkInfo))
    check('负责人可见学生、提交时间、补签理由与到场图片（图片已加载）', mkInfo.text.includes('林晓雨') && mkInfo.hasReason && mkInfo.imgLoaded, { imgLoaded: mkInfo.imgLoaded, hasReason: mkInfo.hasReason })
    check('待审核申请提供「拒绝」「通过」按钮', mkInfo.btns.includes('拒绝') && mkInfo.btns.includes('通过'), mkInfo.btns)
    await page.screenshot(OUT + '\\04-teacher-review-pending.png')

    // 拒绝
    await page.evaluate(`Array.from(document.querySelectorAll('.makeup-item .makeup-btn')).find(e => e.textContent.includes('拒绝')).click()`)
    await sleep(700)
    const confirmText = await page.evaluate(`document.querySelector('.uni-modal') ? document.querySelector('.uni-modal').textContent.replace(/\\s+/g, ' ') : ''`)
    check('拒绝操作弹出二次确认（说明未参与且不能再次申请）', confirmText.includes('未参与') && confirmText.includes('不能再次申请'), confirmText.slice(0, 120))
    await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
    await page.waitFor(`document.querySelector('.makeup-state') && document.querySelector('.makeup-state').textContent.trim() === '已拒绝'`, 30000)
    await sleep(500)
    check('拒绝后状态显示「已拒绝」，操作按钮消失', await page.evaluate(`document.querySelectorAll('.makeup-item .makeup-btn').length === 0`))
    // 报名名单显示未参与
    await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).find(e => e.textContent.includes('报名名单')).click()`)
    await sleep(600)
    const partR = await page.evaluate(`(() => { const p=Array.from(document.querySelectorAll('.participant')).find(e=>e.textContent.includes('林晓雨')); return p ? p.textContent.replace(/\\s+/g, ' ').trim() : '' })()`)
    check('报名名单中该学生显示「未参与」', partR.includes('未参与'), partR.slice(-30))
    await page.evaluate(`document.querySelector('.att-close').click()`)
    await sleep(500)

    // ==================== 学生：驳回后的状态 ====================
    await switchAccount('20240101')
    await goMy()
    const rRejected = await cardInfo(titleR)
    check('补签未通过后学生按钮显示「未参与」且禁用', rRejected.btnText === '未参与' && rRejected.btnClass.includes('btn-disabled'), { btnText: rRejected.btnText })
    check('未通过后不显示已补签标记', rRejected.makeup === '')
    await page.screenshot(OUT + '\\05-student-rejected.png')
    // 直接进入补签页应显示不能再次申请
    await page.evaluate(`location.hash = '#/pages/activity/makeup?id=${idR}'`)
    await page.waitFor(`document.querySelector('.blocked-card') !== null`, 30000)
    await sleep(500)
    const blockedText = await page.evaluate(`document.querySelector('.blocked-card').textContent.replace(/\\s+/g, ' ')`)
    check('未通过后再次进入补签页显示「不能再次申请」并阻止提交', blockedText.includes('不能再次申请') && (await page.evaluate(`!document.querySelector('.submit-btn')`)), blockedText.slice(0, 120))

    // ==================== 学生：提交「通过」申请 ====================
    await goMy()
    const aCard = await cardInfo(titleA)
    check('第二个活动初始也是橙色「待补签」', aCard.btnText === '待补签' && aCard.btnClass.includes('btn-warning'), aCard.btnText)
    await page.evaluate(`(() => { const c=Array.from(document.querySelectorAll('.my-card')).find(x=>x.textContent.includes(${JSON.stringify(titleA)})); c.querySelector('.action-btn').click() })()`)
    await page.waitFor(`document.querySelector('.textarea textarea') !== null && location.hash.indexOf('pages/activity/makeup') >= 0`, 30000)
    await sleep(700)
    await page.evaluate(`document.querySelector('.textarea textarea').focus()`)
    await page.send('Input.insertText', { text: '现场网络不好，未签上到，有活动合影为证（UI测试）' })
    await sleep(300)
    chooser = null
    await page.evaluate(`document.querySelector('.upload-btn').click()`)
    for (let i = 0; i < 60 && !chooser; i++) await sleep(100)
    if (!chooser) throw new Error('file chooser not opened (approve flow)')
    await page.send('DOM.setFileInputFiles', { files: [UPLOAD_FILE], backendNodeId: chooser.backendNodeId })
    await page.waitFor(`!!document.querySelector('.preview img') && document.querySelector('.preview img').naturalWidth > 0`, 30000)
    await sleep(400)
    const src2 = await page.evaluate(`document.querySelector('.preview img').getAttribute('src')`)
    if (src2) uploadedUrls.push(src2)
    await page.evaluate(`document.querySelector('.submit-btn').click()`)
    await sleep(400)
    await page.waitFor(`location.hash.indexOf('pages/mine/enrollments') >= 0`, 20000)
    await page.waitFor(`document.querySelectorAll('.my-card').length > 0`, 30000)
    await sleep(1600)
    const aPending = await cardInfo(titleA)
    check('通过流程提交后显示「补签审核中」', aPending.btnText === '补签审核中' && aPending.btnClass.includes('btn-disabled'), aPending.btnText)

    // ==================== 教师：审核「通过」 ====================
    await switchAccount('teacher')
    await goMy()
    await page.evaluate(`(() => { const c=Array.from(document.querySelectorAll('.my-card')).find(x=>x.textContent.includes(${JSON.stringify(titleA)})); c.querySelector('.action-btn').click() })()`)
    await page.waitFor(`!!document.querySelector('.att-sheet')`, 30000)
    await sleep(1200)
    await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).find(e => e.textContent.includes('补签审核')).click()`)
    await page.waitFor(`!!document.querySelector('.makeup-item')`, 30000)
    await sleep(1000)
    await page.evaluate(`Array.from(document.querySelectorAll('.makeup-item .makeup-btn')).find(e => e.textContent.includes('通过')).click()`)
    await sleep(700)
    const confirmApprove = await page.evaluate(`document.querySelector('.uni-modal') ? document.querySelector('.uni-modal').textContent.replace(/\\s+/g, ' ') : ''`)
    check('通过操作弹出二次确认（说明按已签到处理、可评价、计入统计）', confirmApprove.includes('已签到') && confirmApprove.includes('评价') && confirmApprove.includes('签到统计'), confirmApprove.slice(0, 120))
    await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
    await page.waitFor(`document.querySelector('.makeup-state') && document.querySelector('.makeup-state').textContent.trim() === '已通过'`, 30000)
    await sleep(600)
    await page.screenshot(OUT + '\\06-teacher-approved-review.png')
    // 报名名单显示已补签
    await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).find(e => e.textContent.includes('报名名单')).click()`)
    await sleep(600)
    const partA = await page.evaluate(`(() => { const p=Array.from(document.querySelectorAll('.participant')).find(e=>e.textContent.includes('林晓雨')); return p ? p.textContent.replace(/\\s+/g, ' ').trim() : '' })()`)
    check('通过后报名名单状态显示「已补签」', partA.includes('已补签'), partA.slice(-30))
    await page.evaluate(`Array.from(document.querySelectorAll('.att-tab')).find(e => e.textContent.includes('签到统计')).click()`)
    await sleep(600)
    const statA = await page.evaluate(`document.querySelector('.stat-grid') ? document.querySelector('.stat-grid').textContent.replace(/\\s+/g, ' ').trim() : ''`)
    check('通过后签到统计计入已签到（1/1，签到率 100%）', statA.includes('1报名人数') && statA.includes('1已签到') && statA.includes('100%'), statA)
    await page.screenshot(OUT + '\\07-teacher-approved-stats.png')
    await page.evaluate(`document.querySelector('.att-close').click()`)
    await sleep(500)

    // ==================== 学生：已补签 → 可评价 → 已评价 ====================
    await switchAccount('20240101')
    await goMy()
    const aApproved = await cardInfo(titleA)
    console.log('approved card:', JSON.stringify(aApproved))
    check('审核通过后用户按钮为「去评价」（可点击）', aApproved.btnText === '去评价' && !aApproved.btnClass.includes('btn-disabled'), { btnText: aApproved.btnText, btnClass: aApproved.btnClass })
    check('审核通过后显示「已补签」标记', aApproved.makeup === '已补签', aApproved.makeup)
    await page.screenshot(OUT + '\\08-student-approved-list.png')

    // 详情页：已补签 + 去评价
    await page.evaluate(`location.hash = '#/pages/activity/detail?id=${idA}'`)
    await page.waitFor(`document.querySelector('.bottom-bar .manage-btn') !== null`, 30000)
    await sleep(1200)
    const detailA = await page.evaluate(`(() => { const b=document.querySelector('.bottom-bar .manage-btn'); return { text:b.textContent.trim(), cls:b.className, body:document.body.innerText } })()`)
    check('活动详情页显示「已补签」标记和可点击的「去评价」', detailA.body.includes('已补签') && detailA.text === '去评价' && !detailA.cls.includes('btn-disabled'), { btn: detailA.text })
    await page.screenshot(OUT + '\\09-student-approved-detail.png')

    // 接口评价（已补签按 checked_in 处理，活动已结束）
    const ev = await api(studentToken, 'POST', '/api/activities/' + idA + '/evaluate', { score: 5, content: 'UI测试：补签通过后可以评价' })
    check('已补签学生活动结束后可评价（接口 200）', ev.status === 200, ev.status)
    await page.evaluate(`location.hash = '#/pages/mine/enrollments'`)
    await page.waitFor(`document.querySelectorAll('.my-card').length > 0`, 30000)
    await sleep(1500)
    const aEvaluated = await cardInfo(titleA)
    check('评价完成后「已补签」标记保留，按钮显示「已评价」', aEvaluated.makeup === '已补签' && aEvaluated.btnText === '已评价' && aEvaluated.btnClass.includes('btn-disabled'), { makeup: aEvaluated.makeup, btn: aEvaluated.btnText })
    await page.screenshot(OUT + '\\10-student-approved-evaluated.png')

    // 手机端：补签申请页适配（此时活动已通过 → blocked 页面），另开一个尚未申请的活动不方便；用当前 makeup 页检查无横向溢出即可
    await page.evaluate(`location.hash = '#/pages/activity/makeup?id=${idR}'`)
    await sleep(700)
    await page.send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 2, mobile: true })
    await page.evaluate('location.reload()')
    await sleep(2300)
    await page.waitFor(`document.body.innerText.includes('暂不能提交补签')`, 30000)
    const mob = await page.evaluate(`({ sw: document.documentElement.scrollWidth, iw: innerWidth, w: Math.round(document.querySelector('uni-page-body').getBoundingClientRect().width) })`)
    check('390 手机端补签页面无横向溢出', mob.sw === 390 && mob.iw === 390 && mob.w === 390, mob)
    await page.screenshot(OUT + '\\11-mobile-makeup-blocked.png')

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
  if (createdIds.length) {
    const ids = createdIds.join(',')
    sql(`DELETE FROM evaluations WHERE activity_id IN (${ids})`);
    sql(`DELETE FROM enrollments WHERE activity_id IN (${ids})`);
    sql(`DELETE FROM notifications WHERE ref_type = 'activity' AND ref_id IN (${ids})`);
    sql(`DELETE FROM likes WHERE target_type = 'activity' AND target_id IN (${ids})`);
    sql(`DELETE FROM favorites WHERE target_type = 'activity' AND target_id IN (${ids})`);
    sql(`DELETE FROM activities WHERE id IN (${ids})`);
    sql(`UPDATE users SET points = ${Number(originalPoints)} WHERE id = 3`);
    console.log('cleanup db done for', ids, 'points restored', originalPoints)
  }
  const seen = new Set()
  for (const url of uploadedUrls) {
    const name = String(url).split('/uploads/').pop().split('?')[0]
    if (!name || name.includes('..') || seen.has(name)) continue
    seen.add(name)
    try { unlinkSync(UPLOADS + '\\' + name); console.log('removed test upload', name) } catch (e) {}
  }
  process.exit(process.exitCode || 0)
}
