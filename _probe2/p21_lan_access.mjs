import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
const PORT = 9375
const LAN = 'http://172.27.221.39:5181'
const LOCAL = 'http://localhost:5181'
const checks = []
function check(name, ok, extra) { checks.push(ok); console.log((ok ? 'PASS ' : 'FAIL ') + name + (extra ? ' -> ' + JSON.stringify(extra) : '')) }
setTimeout(() => { console.log('GLOBAL TIMEOUT'); process.exit(3) }, 300000)

const { proc, userDataDir } = launchChrome(PORT)
try {
  await waitDevtools(PORT)
  const page = await newPage(PORT, 'about:blank')
  async function loginAt(base) {
    await page.goto(base + '/#/pages/login/login', 3000)
    await page.waitFor(`document.body.textContent.includes('账号登录')`, 60000)
    await page.typeInto('input.uni-input-input', '20240101')
    await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
    await page.send('Input.insertText', { text: '123456' })
    await page.click('.login-btn')
    await page.waitFor(`location.hash.indexOf('pages/index/index') >= 0`, 90000)
    await page.waitFor(`document.body.textContent.includes('校园动态')`, 90000)
    await sleep(2500)
  }
  await loginAt(LAN)
  const lan = await page.evaluate(`(() => {
    const res = performance.getEntriesByType('resource').map(e => e.name);
    const api = res.filter(n => n.indexOf(':3100') >= 0);
    const local = res.filter(n => n.indexOf('localhost:3100') >= 0);
    const imgs = Array.from(document.images).map(i => ({ src: i.currentSrc || i.src, loaded: i.naturalWidth > 0 })).filter(i => i.src.includes('/uploads/'));
    return { origin: location.origin, apiCount: api.length, apiSample: api.slice(0, 3), localCount: local.length, imgCount: imgs.length, imgLoaded: imgs.filter(i => i.loaded).length, imgSample: imgs.slice(0, 2) };
  })()`)
  console.log('LAN page:', JSON.stringify(lan))
  check('用局域网 IP 打开页面并登录成功（回到首页）', lan.origin === LAN, lan.origin)
  check('接口请求自动指向局域网 IP:3100', lan.apiCount > 0 && lan.apiSample.every(u => u.includes('172.27.221.39:3100')) && lan.localCount === 0, { apiCount: lan.apiCount, sample: lan.apiSample[0], localCount: lan.localCount })
  check('上传图片从局域网 IP:3100/uploads 加载成功', lan.imgCount > 0 && lan.imgLoaded === lan.imgCount, { imgCount: lan.imgCount, loaded: lan.imgLoaded, sample: lan.imgSample[0] })
  await page.screenshot('D:\\Code\\vite\\期末项目考核\\_shots_ui\\lan-login.png')

  await loginAt(LOCAL)
  const loc = await page.evaluate(`(() => {
    const res = performance.getEntriesByType('resource').map(e => e.name);
    const api = res.filter(n => n.indexOf(':3100') >= 0);
    const lan = res.filter(n => n.indexOf('172.27.221.39:3100') >= 0);
    return { origin: location.origin, apiCount: api.length, apiSample: api.slice(0, 2), lanCount: lan.length };
  })()`)
  console.log('LOCAL page:', JSON.stringify(loc))
  check('本机 localhost 访问仍指向 localhost:3100（无回归）', loc.origin === 'http://localhost:5181' && loc.apiCount > 0 && loc.apiSample.every(u => u.includes('localhost:3100')) && loc.lanCount === 0, { apiCount: loc.apiCount, sample: loc.apiSample[0] })
  const failed = checks.filter(c => !c).length
  console.log(`=== ${checks.length - failed}/${checks.length} 通过 ===`)
  if (failed) process.exitCode = 1
} catch (e) { console.error('FAIL:', e.message); process.exitCode = 1 }
finally { killChrome(proc, userDataDir); await sleep(300); process.exit(process.exitCode || 0) }
