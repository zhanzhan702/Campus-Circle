// 二维码签到页面：无签到码输入 + 扫一扫接口（uni.scanCode 唤起 stub）→ 校验二维码归属 → 自动签到；另测二维码链接直开、普通签到码页回归
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'
const API='http://localhost:3100', BASE='http://localhost:5181'
const OUT='D:\\Code\\vite\\期末项目考核\\_shots_ui\\qr_scan_after'; mkdirSync(OUT,{recursive:true})
const mysql='D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const sql=(q)=>execFileSync(mysql,['-uroot','-pfuzhanpeng602','--default-character-set=utf8mb4','-N','-B','campus_community','-e',q],{encoding:'utf8'}).trim()
const checks=[]; function check(name,ok,extra){checks.push(ok);console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):''))}
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},360000)
async function apiLogin(account){const r=await fetch(API+'/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account,password:'123456'})});return r.json()}
async function api(token,method,path,body){const o={method,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}};if(body!==undefined)o.body=JSON.stringify(body);const r=await fetch(API+path,o);let d=null;try{d=await r.json()}catch(e){} return {status:r.status,data:d}}
function fmt(d){const p=n=>String(n).padStart(2,'0');return d.getFullYear()+'-'+p(d.getMonth()+1)+'-'+p(d.getDate())+' '+p(d.getHours())+':'+p(d.getMinutes())+':'+p(d.getSeconds())}
const sLogin=await apiLogin('20240101'), tLogin=await apiLogin('teacher'); const st=sLogin.token, tt=tLogin.token
const originalPoints=sql('SELECT points FROM users WHERE id=3')
const stamp=Date.now().toString().slice(-5), tag='UI测试扫码签到·'
const titles={qr1:tag+'扫一扫-'+stamp, qr2:tag+'链接直开-'+stamp, code:tag+'签到码-'+stamp}
const ids={}; const created=[]
async function create(title, signinCode, signinType){
 const s=new Date(Date.now()+2*86400000); s.setHours(9,0,0,0); const e=new Date(s.getTime()+2*3600000); const d=new Date(Date.now()+3600000)
 const r=await api(tt,'POST','/api/activities',{title,cover:'/uploads/cover-01.jpg',intro:'UI 测试扫码签到',content:'UI 测试扫码签到',category:'志愿服务',location:'UI测试地点',startTime:fmt(s),endTime:fmt(e),signupDeadline:fmt(d),maxParticipants:20,points:7,needSignin:true,signinCode,signinType})
 if(r.status!==200)throw new Error('create failed '+JSON.stringify(r)); created.push(r.data.id); return r.data.id
}
let proc,userDataDir
try{
 for(const k of Object.keys(titles)){ ids[k]=await create(titles[k], k==='qr1'?'2468':k==='qr2'?'1357':'8642', k==='code'?'code':'qr'); const r=await api(st,'POST','/api/activities/'+ids[k]+'/enroll',{remark:'UI测试扫码签到报名'}); if(r.status!==200)throw new Error('enroll failed '+JSON.stringify(r)) }
 sql(`UPDATE activities SET start_time=DATE_SUB(NOW(),INTERVAL 1 HOUR), end_time=DATE_ADD(NOW(),INTERVAL 3 HOUR), signup_deadline=DATE_SUB(NOW(),INTERVAL 10 MINUTE) WHERE id IN (${created.join(',')})`)
 const chrome=launchChrome(9400); proc=chrome.proc; userDataDir=chrome.userDataDir
 await waitDevtools(9400); const page=await newPage(9400,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 await page.goto(BASE+'/#/pages/login/login',2500); await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
 await page.typeInto('input.uni-input-input','20240101'); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
 await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await sleep(1300)

 // ---- 二维码活动：直接进入签到页（无 query code）----
 await page.evaluate(`location.hash = '#/pages/activity/signin?id=${ids.qr1}'`)
 await page.waitFor(`document.querySelector('.section-title') && document.querySelector('.section-title').textContent.includes('活动签到')`,30000)
 await sleep(1500)
 const before=await page.evaluate(`({ inputCount: document.querySelectorAll('input').length, codeInput: !!document.querySelector('.code-input'), scanBtn: !!document.querySelector('.scan-btn'), scanText: document.querySelector('.scan-btn') ? document.querySelector('.scan-btn').textContent.replace(/\\s+/g,' ').trim() : '', text: document.body.innerText.replace(/\\s+/g,' ').slice(0,260), hasCodeText: document.body.innerText.includes('2468') })`)
 console.log('qr page before:',JSON.stringify(before))
 check('二维码签到类型页面：没有签到码输入框（input 数量为 0、无 .code-input）', before.inputCount===0 && !before.codeInput, {inputCount:before.inputCount,codeInput:before.codeInput})
 check('二维码签到类型页面：提供「扫一扫」唤起按钮', before.scanBtn && before.scanText.includes('扫一扫'), before.scanText)
 check('二维码签到页面不出现签到码数字（2468）', !before.hasCodeText, before.hasCodeText)
 await page.screenshot(OUT+'\\01-qr-signin-no-input.png')

 if(before.scanBtn){
   // stub uni.scanCode：错误活动二维码 → 提示不属于本活动
   await page.evaluate(`window.__scanCalls=0; window.__scanResult='http://localhost:5181/#/pages/activity/signin?id=${ids.qr1+9999}&code=2468'; uni.scanCode = (opts) => { window.__scanCalls++; opts.success && opts.success({ result: window.__scanResult }); return { abort(){} }; }`)
   await page.evaluate(`document.querySelector('.scan-btn').click()`); await sleep(700)
   const wrong=await page.evaluate(`({ calls: window.__scanCalls, success: !!document.querySelector('.success-box'), text: document.body.innerText.replace(/\\s+/g,' ').slice(0,200) })`)
   check('扫到其他活动的二维码：提示不属于本活动、不签到', wrong.calls===1 && !wrong.success && wrong.text.includes('不是本活动'), wrong.text.slice(0,100))
   if(wrong.success) await page.screenshot(OUT+'\\dbg-wrong-scan.png')
   // 正确二维码链接 → 自动带入 code 并提交签到
   await page.evaluate(`window.__scanResult='${BASE}/#/pages/activity/signin?id=${ids.qr1}&code=2468'`)
   await page.evaluate(`document.querySelector('.scan-btn').click()`)
   await page.waitFor(`!!document.querySelector('.success-box')`,20000); await sleep(500)
   const ok=await page.evaluate(`({ calls: window.__scanCalls, text: document.querySelector('.success-box').textContent.replace(/\\s+/g,' ').trim() })`)
   check('点击扫一扫调用 uni.scanCode，扫描本活动二维码后自动签到成功', ok.calls===2 && ok.text.includes('签到成功'), ok)
   let mine=await api(st,'GET','/api/my/activities'); let item=mine.data.find(x=>x.activityId===ids.qr1)
   check('扫一扫签到后接口 enrollStatus=checked_in', item && item.enrollStatus==='checked_in', item && item.enrollStatus)
   await page.screenshot(OUT+'\\02-qr-signin-scan-success.png')
 }

 // ---- 二维码链接直开（外部相机扫二维码打开，?code=）----
 await page.evaluate(`location.hash = '#/pages/activity/signin?id=${ids.qr2}&code=1357'`)
 await page.evaluate('location.reload()'); await sleep(1500)
 await page.waitFor(`document.querySelector('.section-title') && document.querySelector('.section-title').textContent.includes('活动签到')`,30000); await sleep(1500)
 const linkInfo=await page.evaluate(`({ inputCount: document.querySelectorAll('input').length, text: document.body.innerText.replace(/\\s+/g,' ').slice(0,260), codeText: document.body.innerText.includes('1357'), btn: document.querySelector('.submit-btn') ? document.querySelector('.submit-btn').textContent.trim() : '' })`)
 console.log('qr link page:',JSON.stringify(linkInfo))
 check('扫码链接直开的二维码签到页同样没有签到码输入框、不显示签到码', linkInfo.inputCount===0 && !linkInfo.codeText, {inputCount:linkInfo.inputCount, codeText:linkInfo.codeText})
 check('扫码链接直开后页面显示「已识别签到二维码」与「确认签到」按钮（无输入）', linkInfo.text.includes('已识别签到二维码') && linkInfo.btn.includes('确认签到'), linkInfo.btn)
 await page.evaluate(`document.querySelector('.submit-btn').click()`); await page.waitFor(`!!document.querySelector('.success-box')`,20000); await sleep(500)
 const mine2=await api(st,'GET','/api/my/activities'); const item2=mine2.data.find(x=>x.activityId===ids.qr2)
 check('二维码链接直开点击确认签到成功', !!item2 && item2.enrollStatus==='checked_in', item2 && item2.enrollStatus)
 await page.screenshot(OUT+'\\03-qr-signin-link-confirm.png')

 // ---- 普通签到码活动不改：仍有输入框 + 可手动输入 ----
 await page.evaluate(`location.hash = '#/pages/activity/signin?id=${ids.code}'`)
 await page.evaluate('location.reload()'); await sleep(1500)
 await page.waitFor(`document.querySelector('.section-title') && document.querySelector('.section-title').textContent.includes('活动签到')`,30000); await sleep(1500)
 const codeMode=await page.evaluate(`({ inputCount: document.querySelectorAll('input').length, text: document.body.innerText.replace(/\\s+/g,' ').slice(0,180), scanBtn: !!document.querySelector('.scan-btn') })`)
 check('普通签到码类型页面仍保留签到码输入框，不显示扫一扫按钮', codeMode.inputCount>0 && !codeMode.scanBtn, codeMode)
 await page.evaluate(`document.querySelector('.code-input input').focus()`); await page.send('Input.insertText',{text:'8642'}); await sleep(200)
 await page.evaluate(`document.querySelector('.submit-btn').click()`); await page.waitFor(`!!document.querySelector('.success-box')`,20000); await sleep(400)
 check('普通签到码输入 → 确认签到成功（回归）', true)
 await page.screenshot(OUT+'\\04-code-signin-regression.png')
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`); if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{
 try{killChrome(proc,userDataDir)}catch(e){}
 if(created.length){ const inIds=created.join(','); sql(`DELETE FROM evaluations WHERE activity_id IN (${inIds})`); sql(`DELETE FROM enrollments WHERE activity_id IN (${inIds})`); sql(`DELETE FROM notifications WHERE ref_type='activity' AND ref_id IN (${inIds})`); sql(`DELETE FROM likes WHERE target_type='activity' AND target_id IN (${inIds})`); sql(`DELETE FROM favorites WHERE target_type='activity' AND target_id IN (${inIds})`); sql(`DELETE FROM activities WHERE id IN (${inIds})`); sql(`UPDATE users SET points=${Number(originalPoints)} WHERE id=3`); console.log('cleanup for',inIds) }
 await sleep(200); process.exit(process.exitCode||0)
}
