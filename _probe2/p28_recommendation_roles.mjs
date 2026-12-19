// 活动推荐通知只推送给学生：教师/管理员不收到（接口 + 消息页系统通知 Tab）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'
const API='http://localhost:3100', BASE='http://localhost:5181'
const OUT='D:\\Code\\vite\\期末项目考核\\_shots_ui\\rec_roles_after'
mkdirSync(OUT,{recursive:true})
const checks=[]
function check(name, ok, extra){ checks.push(ok); console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):'')) }
async function apiLogin(account){ const r=await fetch(API+'/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account,password:'123456'})}); return r.json() }
async function api(token,method,path,body){ const o={method,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}}; if(body!==undefined)o.body=JSON.stringify(body); const r=await fetch(API+path,o); let d=null; try{d=await r.json()}catch(e){} return {status:r.status,data:d} }
const teacher=await apiLogin('teacher'), admin=await apiLogin('admin'), student=await apiLogin('20240102')
check('测试账号登录成功 teacher/admin/20240102', !!teacher.token && !!admin.token && !!student.token, {t:!!teacher.token,a:!!admin.token,s:!!student.token})
const listT=await api(teacher.token,'GET','/api/notifications?page=1&pageSize=100')
const listA=await api(admin.token,'GET','/api/notifications?page=1&pageSize=100')
const listS=await api(student.token,'GET','/api/notifications?page=1&pageSize=100')
const recT=(listT.data.list||[]).filter(n=>String(n.title).includes('活动推荐')).length
const recA=(listA.data.list||[]).filter(n=>String(n.title).includes('活动推荐')).length
const recS=(listS.data.list||[]).filter(n=>String(n.title).includes('活动推荐')).length
check('接口：教师通知无「活动推荐」', recT===0, {total:listT.data.total, rec:recT})
check('接口：管理员通知无「活动推荐」', recA===0, {total:listA.data.total, rec:recA})
check('接口：学生通知仍有「活动推荐」', recS>=1, {total:listS.data.total, rec:recS})
const bt=await api(admin.token,'POST','/api/admin/notifications',{title:'活动推荐',content:'教师不应收到活动推荐',target:'role',role:'teacher'})
const ba=await api(admin.token,'POST','/api/admin/notifications',{title:'活动推荐',content:'管理员不应收到活动推荐',target:'role',role:'admin'})
check('广播 API：指定 teacher/admin 的「活动推荐」返回 count=0，不创建不推送', bt.status===200 && ba.status===200 && bt.data.count===0 && ba.data.count===0, {teacher:bt.data,admin:ba.data})
const listT2=await api(teacher.token,'GET','/api/notifications?page=1&pageSize=100')
const listA2=await api(admin.token,'GET','/api/notifications?page=1&pageSize=100')
check('广播后教师/管理员通知仍未新增活动推荐', !(listT2.data.list||[]).some(n=>String(n.title).includes('活动推荐')) && !(listA2.data.list||[]).some(n=>String(n.title).includes('活动推荐')))
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},240000)
const {proc,userDataDir}=launchChrome(9399)
try{
 await waitDevtools(9399); const page=await newPage(9399,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 async function loginUi(account){
   await page.goto(BASE+'/#/pages/login/login',2500)
   await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
   await page.typeInto('input.uni-input-input',account)
   await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`)
   await page.send('Input.insertText',{text:'123456'})
   await page.click('.login-btn')
   await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await sleep(1300)
 }
 async function openNotices(screenshot){
   await page.evaluate(`location.hash='#/pages/message/list'`)
   await page.waitFor(`!!document.querySelector('.tab-item')`,30000); await sleep(1000)
   await page.evaluate(`Array.from(document.querySelectorAll('.tab-item')).find(e => e.textContent.includes('系统通知')).click()`)
   await sleep(1800)
   const info=await page.evaluate(`({ titles: Array.from(document.querySelectorAll('.notice-title')).map(e=>e.textContent.trim()), text: document.body.innerText.replace(/\\s+/g,' ').slice(0,260), noticeCount: document.querySelectorAll('.notice-row').length })`)
   await page.screenshot(OUT+'\\'+screenshot)
   return info
 }
 await loginUi('teacher'); const uiT=await openNotices('01-teacher-notices.png')
 check('教师消息页→系统通知：不出现「活动推荐」', !uiT.titles.some(x=>x.includes('活动推荐')), uiT.titles)
 await page.evaluate(`localStorage.removeItem('campus_auth'); location.hash='#/pages/login/login'; location.reload()`); await sleep(2400)
 await page.waitFor(`document.body.textContent.includes('账号登录')`,60000); await loginUi('admin'); const uiA=await openNotices('02-admin-notices.png')
 check('管理员消息页→系统通知：不出现「活动推荐」', !uiA.titles.some(x=>x.includes('活动推荐')), uiA.titles)
 await page.evaluate(`localStorage.removeItem('campus_auth'); location.hash='#/pages/login/login'; location.reload()`); await sleep(2400)
 await page.waitFor(`document.body.textContent.includes('账号登录')`,60000); await loginUi('20240102'); const uiS=await openNotices('03-student-notices.png')
 check('学生(20240102)消息页→系统通知：仍能收到「活动推荐」', uiS.titles.some(x=>x.includes('活动推荐')), uiS.titles)
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`)
 if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{killChrome(proc,userDataDir);await sleep(200);process.exit(process.exitCode||0)}
