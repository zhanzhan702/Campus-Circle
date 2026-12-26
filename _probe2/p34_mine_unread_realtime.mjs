// 我的页面「未读消息」应为实时的 私信未读 + 通知未读（从 message store 读取），且通过 WebSocket 自动变化
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'
const API='http://localhost:3100', BASE='http://localhost:5181'
const OUT='D:\\Code\\vite\\期末项目考核\\_shots_ui\\unread_stat_after'; mkdirSync(OUT,{recursive:true})
const mysql='D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const sql=(q)=>execFileSync(mysql,['-uroot','-pfuzhanpeng602','--default-character-set=utf8mb4','-N','-B','campus_community','-e',q],{encoding:'utf8'}).trim()
const checks=[]; const check=(name,ok,extra)=>{checks.push(ok);console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):''))}
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},300000)
async function apiLogin(account){const r=await fetch(API+'/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account,password:'123456'})});return r.json()}
async function api(token,method,path,body){const o={method,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}};if(body!==undefined)o.body=JSON.stringify(body);const r=await fetch(API+path,o);let d=null;try{d=await r.json()}catch(e){} return {status:r.status,data:d}}
const tt=(await apiLogin('teacher')).token, adminToken=(await apiLogin('admin')).token
const stamp=Date.now().toString().slice(-6), BAccount='unread'+stamp, BName='未读统计测试'+stamp, content='未读统计测试动态-'+stamp
let BId=0, Btoken='', convId=0, postId=0
const {proc,userDataDir}=launchChrome(9413)
try{
 const reg=await fetch(API+'/api/auth/register',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account:BAccount,name:BName,password:'123456',role:'student',college:'测试学院',className:'测试2401'})})
 const regData=await reg.json(); if(reg.status!==200)throw new Error('register failed '+JSON.stringify(regData)); BId=regData.user.id; Btoken=regData.token
 // 准备一条 B 的已审核动态；审核产生的通知先全部已读，保证初始未读为 0
 const cp=await api(Btoken,'POST','/api/posts',{content,type:'normal'}); if(cp.status!==200)throw new Error('create B post failed '+JSON.stringify(cp)); postId=cp.data.id
 const rv=await api(adminToken,'POST','/api/admin/posts/'+postId+'/review',{action:'approve'}); if(rv.status!==200)throw new Error('review failed '+JSON.stringify(rv))
 const ra=await api(Btoken,'POST','/api/notifications/read-all'); if(ra.status!==200)throw new Error('read-all pre failed '+JSON.stringify(ra))

 await waitDevtools(9413); const page=await newPage(9413,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 await page.goto(BASE+'/#/pages/login/login',2500); await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
 await page.typeInto('input.uni-input-input',BAccount); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
 await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await sleep(2200) // wait websocket connect

 await page.evaluate(`location.hash='#/pages/mine/mine'`); await sleep(1800)
 const label = "未读消息"
 const readStat=async()=>page.evaluate(`(()=>{const it=Array.from(document.querySelectorAll('.stat-item')).find(e=>e.querySelector('.stat-label')&&e.querySelector('.stat-label').textContent.trim()==${JSON.stringify(label)}); return it?it.querySelector('.stat-value').textContent.trim():null})()`)
 const waitStat=async(v,ms=8000)=>{const t=Date.now(); let last=null; while(Date.now()-t<ms){last=await readStat(); if(last===String(v))return true; await sleep(150)} return false}
 check('新用户「我的」页未读消息初始为 0（显示实时 store 值而非全部通知数）', await waitStat(0), await readStat())
 await page.screenshot(OUT+'\\01-unread-zero.png')

 // 1) 教师发私信 → WS message 事件 → 我的页未读数自动 +1
 const conv=await api(tt,'POST','/api/messages/conversations/with/'+BId); convId=conv.data&&conv.data.id; if(!convId)throw new Error('no conv '+JSON.stringify(conv))
 const sent=await api(tt,'POST','/api/messages/conversations/'+convId+'/messages',{content:'未读统计测试消息-'+stamp,type:'text'}); if(sent.status!==200)throw new Error('send failed '+JSON.stringify(sent))
 check('停留在我的页时，收到新私信（WebSocket）后未读消息自动变为 1', await waitStat(1), await readStat())
 await page.screenshot(OUT+'\\02-unread-one-after-message.png')

 // 2) 教师评论 B 的已审核动态 → 新通知（WS notification）→ 未读自动 +1
 const cm=await api(tt,'POST','/api/posts/'+postId+'/comments',{content:'未读统计测试评论-'+stamp}); if(cm.status!==200)throw new Error('comment failed '+JSON.stringify(cm))
 check('停留我的页时，收到新通知（WebSocket）后未读消息自动变为 2', await waitStat(2), await readStat())
 const ov=await api(Btoken,'GET','/api/my/overview')
 check('接口 /api/my/overview 提供真实未读数：unreadMessages=1、unreadNotifications=1', ov.data.unreadMessages===1 && ov.data.unreadNotifications===1, {unreadMessages:ov.data.unreadMessages,unreadNotifications:ov.data.unreadNotifications,notifications:ov.data.notifications})
 await page.screenshot(OUT+'\\03-unread-two-message-plus-notification.png')

 // 3) 通知全部已读 → WS unread 事件 → 未读数自动 2→1（私信仍未读）
 const ar=await api(Btoken,'POST','/api/notifications/read-all'); if(ar.status!==200)throw new Error('read-all failed '+JSON.stringify(ar))
 check('通知全部已读后未读消息自动降为 1（只剩私信未读）', await waitStat(1), await readStat())
 // 4) 打开会话（取消息）标为已读 → WS unread 事件 → 未读数自动 1→0
 const gm=await api(Btoken,'GET','/api/messages/conversations/'+convId+'/messages'); if(gm.status!==200)throw new Error('get messages failed '+JSON.stringify(gm))
 check('阅读私信后未读消息自动降为 0', await waitStat(0), await readStat())
 // 刷新后仍为 0（overview 里的通知总数>0，但不应再被显示成未读）
 await page.evaluate('location.reload()'); await sleep(1500); await page.waitFor(`document.querySelectorAll('.stat-item').length>=4`,30000); await sleep(1600)
 check('刷新我的页后未读仍为 0（通知总数不会被当作未读数展示）', (await readStat())==='0', await readStat())
 const ov2=await api(Btoken,'GET','/api/my/overview')
 check('刷新后 overview：未读均为 0，但通知总数字段仍保留用于兼容', ov2.data.unreadMessages===0 && ov2.data.unreadNotifications===0 && ov2.data.notifications>=1, {unreadMessages:ov2.data.unreadMessages,unreadNotifications:ov2.data.unreadNotifications,notifications:ov2.data.notifications})
 // 5) 点击未读消息 → 进入同时包含私信+系统通知的消息页
 await page.evaluate(`(()=>{const it=Array.from(document.querySelectorAll('.stat-item')).find(e=>e.querySelector('.stat-label')&&e.querySelector('.stat-label').textContent.trim()==${JSON.stringify(label)}); it&&it.click()})()`); await sleep(1500)
 const nav=await page.evaluate(`({hash:location.hash,text:document.body.innerText.replace(/\\s+/g,' ').slice(0,100)})`)
 check('点击「未读消息」进入消息页（私信+系统通知两个 tab），而不是仅系统通知页', nav.hash.includes('pages/message/list') && nav.text.includes('私信') && nav.text.includes('系统通知'), nav)
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`); if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{
 try{killChrome(proc,userDataDir)}catch(e){}
 if(BId){
   try{
     sql(`DELETE FROM user_blocks WHERE blocked_user_id=${BId} OR user_id=${BId}`)
     if(convId){sql(`DELETE FROM messages WHERE conversation_id=${convId}`); sql(`DELETE FROM conversations WHERE id=${convId}`)}
     if(postId){sql(`DELETE FROM post_topics WHERE post_id=${postId}`); sql(`DELETE FROM comments WHERE post_id=${postId}`); sql(`DELETE FROM likes WHERE target_type='post' AND target_id=${postId}`); sql(`DELETE FROM favorites WHERE target_type='post' AND target_id=${postId}`); sql(`DELETE FROM notifications WHERE ref_type='post' AND ref_id=${postId}`); sql(`DELETE FROM posts WHERE id=${postId}`)}
     sql(`DELETE FROM notifications WHERE user_id=${BId}`); sql(`DELETE FROM likes WHERE user_id=${BId}`); sql(`DELETE FROM favorites WHERE user_id=${BId}`); sql(`DELETE FROM comments WHERE user_id=${BId}`)
     sql(`DELETE FROM conversations WHERE user_a=${BId} OR user_b=${BId}`)
     sql(`DELETE FROM users WHERE id=${BId}`)
     console.log('cleanup temp user',BId,'post',postId,'conv',convId)
   }catch(e){console.error('cleanup error',e.message)}
 }
 await sleep(200); process.exit(process.exitCode||0)
}
