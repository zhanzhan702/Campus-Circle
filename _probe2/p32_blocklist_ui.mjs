// 黑名单端到端：用户主页拉黑 → 自己看不到对方动态（首页/搜索/详情）→ 对方无法私信 → 黑名单管理页移除 → 恢复
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'
const API='http://localhost:3100', BASE='http://localhost:5181'
const OUT='D:\\Code\\vite\\期末项目考核\\_shots_ui\\block_after'; mkdirSync(OUT,{recursive:true})
const mysql='D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const sql=(q)=>execFileSync(mysql,['-uroot','-pfuzhanpeng602','--default-character-set=utf8mb4','-N','-B','campus_community','-e',q],{encoding:'utf8'}).trim()
const checks=[]; function check(name,ok,extra){checks.push(ok);console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):''))}
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},420000)
async function apiLogin(account){const r=await fetch(API+'/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account,password:'123456'})});return r.json()}
async function api(token,method,path,body){const o={method,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}};if(body!==undefined)o.body=JSON.stringify(body);const r=await fetch(API+path,o);let d=null;try{d=await r.json()}catch(e){} return {status:r.status,data:d}}
const ALogin=await apiLogin('20240101'), adminLogin=await apiLogin('admin')
const Atoken=ALogin.token, adminToken=adminLogin.token; const AId=ALogin.user.id
const stamp=Date.now().toString().slice(-6)
const BAccount='blk'+stamp
let BId=0, postId=0, convId=0
const BName='黑名单测试同学'+stamp
const content='UI黑名单测试动态-'+stamp
const {proc,userDataDir}=launchChrome(9403)
try{
 // 注册一个独立测试用户 B + 发布一条审核通过的动态
 const reg=await fetch(API+'/api/auth/register',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account:BAccount,name:BName,password:'123456',role:'student',college:'测试学院',className:'测试2401'})})
 const regData=await reg.json(); if(reg.status!==200)throw new Error('register failed '+JSON.stringify(regData)); BId=regData.user.id
 const BLogin=await apiLogin(BAccount); const Btoken=BLogin.token
 const createdPost=await api(Btoken,'POST','/api/posts',{content,type:'normal'})
 if(createdPost.status!==200)throw new Error('create post failed '+JSON.stringify(createdPost))
 postId=createdPost.data.id
 const review=await api(adminToken,'POST','/api/admin/posts/'+postId+'/review',{action:'approve'})
 check('准备：测试用户 B 的动态经管理员审核通过', review.status===200, review.status)
 const beforeSearch=await api(Atoken,'GET','/api/posts?keyword='+encodeURIComponent(content)+'&pageSize=20')
 check('拉黑前：学生 A 搜索能看到 B 的动态', (beforeSearch.data.list||[]).some(p=>p.content===content), beforeSearch.data.total)
 // 预先建立 A/B 的会话（用于验证拉黑后不能继续发送）
 const conv=await api(Btoken,'POST','/api/messages/conversations/with/'+AId)
 convId=conv.data&&conv.data.id
 check('准备：B 与 A 建立会话', !!convId, convId)

 await waitDevtools(9403); const page=await newPage(9403,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 async function loginUi(account){
   await page.goto(BASE+'/#/pages/login/login',2500); await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
   await page.typeInto('input.uni-input-input',account); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
   await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await sleep(1500)
 }
 async function switchAccount(account){
   await page.evaluate(`localStorage.removeItem('campus_auth'); location.hash='#/pages/login/login'; location.reload()`); await sleep(2300)
   await page.waitFor(`document.body.textContent.includes('账号登录')`,60000); await loginUi(account)
 }
 // -------- A 登录，进入 B 主页，拉黑 --------
 await loginUi('20240101')
 await page.evaluate(`location.hash='#/pages/user/home?id=${BId}'`)
 await page.waitFor(`document.querySelector('.name') && document.querySelector('.name').textContent.includes(${JSON.stringify(BName)})`,30000); await sleep(1400)
 const beforeUi=await page.evaluate(`({text:document.body.innerText.replace(/\\s+/g,' ').slice(0,260), hasPost:document.body.innerText.includes(${JSON.stringify(content)}), btns:Array.from(document.querySelectorAll('.head-actions .btn')).map(e=>e.textContent.trim())})`)
 check('拉黑前：B 主页显示 A 可见的动态 +「私信 TA」「加入黑名单」按钮', beforeUi.hasPost && beforeUi.btns.includes('私信 TA') && beforeUi.btns.includes('加入黑名单'), beforeUi.btns)
 await page.evaluate(`document.querySelector('.block-action-btn').click()`); await sleep(700)
 const confirmText=await page.evaluate(`document.querySelector('.uni-modal') ? document.querySelector('.uni-modal').textContent.replace(/\\s+/g,' ') : ''`)
 check('加入黑名单前弹出二次确认（说明私信与动态影响）', confirmText.includes('加入黑名单') && confirmText.includes('无法') && confirmText.includes('动态'), confirmText.slice(0,160))
 await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`)
 await sleep(2200)
 const afterBlockUi=await page.evaluate(`({btns:Array.from(document.querySelectorAll('.head-actions .btn')).map(e=>e.textContent.trim()), text:document.body.innerText.replace(/\\s+/g,' ').slice(0,260), hasPost:document.querySelectorAll('.post-card').length, empty:document.body.innerText.includes('还没有发布动态')})`)
 check('拉黑后按钮变为「移出黑名单」并显示已拉黑提示、不再显示私信按钮', afterBlockUi.btns.includes('移出黑名单') && !afterBlockUi.btns.includes('私信 TA') && afterBlockUi.text.includes('已拉黑'), afterBlockUi.btns)
 check('拉黑后 A 在 B 的主页看不到 TA 的动态（列表重拉为空）', afterBlockUi.hasPost===0 && afterBlockUi.empty, {posts:afterBlockUi.hasPost,empty:afterBlockUi.empty})
 await page.screenshot(OUT+'\\01-blocked-user-home.png')
 // API 验证：黑名单列表、屏蔽动态与资料标记
 const blocksA=await api(Atoken,'GET','/api/blocks')
 check('接口：A 的黑名单列表包含 B', (blocksA.data||[]).some(u=>u.id===BId && u.name===BName), (blocksA.data||[]).map(u=>u.name))
 const afterSearch=await api(Atoken,'GET','/api/posts?keyword='+encodeURIComponent(content)+'&pageSize=20')
 check('接口：拉黑后 A 的动态搜索不再返回 B 的动态', !(afterSearch.data.list||[]).some(p=>p.content===content) && afterSearch.data.total===0, afterSearch.data.total)
 const detailA=await api(Atoken,'GET','/api/posts/'+postId)
 check('接口：A 直接访问 B 的动态详情返回 404', detailA.status===404, detailA.status)
 const profA=await api(Atoken,'GET','/api/users/'+BId)
 check('接口：A 看 B 的资料 blocked=true', profA.data.blocked===true && profA.data.blockedBy===false, {blocked:profA.data.blocked,blockedBy:profA.data.blockedBy})

 // 回到首页：动态流应自动刷新、看不到 B 的动态
 await page.evaluate(`location.hash='#/pages/index/index'`); await sleep(2200)
 await page.waitFor(`document.body.textContent.includes('校园动态')`,30000); await sleep(1200)
 const homeHas=await page.evaluate(`document.body.innerText.includes(${JSON.stringify(content)})`)
 check('拉黑后回到首页：动态流不再出现 B 的动态', homeHas===false, homeHas)

 // -------- B 视角：被封禁用户不能私信 A --------
 await switchAccount(BAccount)
 await page.evaluate(`location.hash='#/pages/user/home?id=${AId}'`); await sleep(1500)
 await page.waitFor(`document.querySelector('.name') && document.querySelector('.name').textContent.includes('林晓雨')`,30000); await sleep(800)
 const blockedByUi=await page.evaluate(`({text:document.body.innerText.replace(/\\s+/g,' ').slice(0,260), btns:Array.from(document.querySelectorAll('.head-actions .btn')).map(e=>e.textContent.trim())})`)
 check('被拉黑方 B 查看 A 主页显示「对方已将你加入黑名单」且没有可点击的私信入口', blockedByUi.text.includes('对方已将你加入黑名单') && blockedByUi.btns.includes('无法私信') && !blockedByUi.btns.includes('私信 TA'), blockedByUi.btns)
 await page.screenshot(OUT+'\\02-blocked-by-user-home.png')
 const bs=await api(Btoken,'GET','/api/users/'+AId)
 check('接口：B 看 A 资料 blockedBy=true', bs.data.blockedBy===true && bs.data.blocked===false, {blocked:bs.data.blocked,blockedBy:bs.data.blockedBy})
 const bOpen=await api(Btoken,'POST','/api/messages/conversations/with/'+AId)
 check('接口：B 尝试向 A 发起私信被拒（403 黑名单提示）', bOpen.status===403 && String(bOpen.data&&bOpen.data.message).includes('黑名单'), {status:bOpen.status,message:bOpen.data&&bOpen.data.message})
 const bSend=await api(Btoken,'POST','/api/messages/conversations/'+convId+'/messages',{content:'拉黑期间不应发送成功',type:'text'})
 check('接口：B 在既有会话发送消息也被拒（403 黑名单提示）', bSend.status===403 && String(bSend.data&&bSend.data.message).includes('黑名单'), {status:bSend.status,message:bSend.data&&bSend.data.message})

 // -------- A 回到「我的 → 黑名单」管理页，移出 B --------
 await switchAccount('20240101')
 await page.evaluate(`location.hash='#/pages/mine/mine'`); await sleep(1500)
 const mineHas=await page.evaluate(`document.body.innerText.includes('黑名单')`)
 check('「我的」页面新增黑名单入口', mineHas)
 await page.evaluate(`Array.from(document.querySelectorAll('.menu-item')).find(e=>e.textContent.includes('黑名单')).click()`)
 await page.waitFor(`location.hash.indexOf('pages/user/blocks')>=0`,30000); await sleep(1500)
 const listInfo=await page.evaluate(`({text:document.body.innerText.replace(/\\s+/g,' ').slice(0,320), rows:document.querySelectorAll('.block-row').length, btn:document.querySelector('.unblock-btn')?document.querySelector('.unblock-btn').textContent.trim():''})`)
 check('黑名单管理页显示已拉黑的 B 与「移出黑名单」按钮', listInfo.rows===1 && listInfo.text.includes(BName) && listInfo.btn.includes('移出黑名单'), {rows:listInfo.rows,btn:listInfo.btn})
 await page.screenshot(OUT+'\\03-blocklist-page.png')
 await page.evaluate(`document.querySelector('.unblock-btn').click()`); await sleep(700)
 const unblockConfirm=await page.evaluate(`document.querySelector('.uni-modal') ? document.querySelector('.uni-modal').textContent.replace(/\\s+/g,' ') : ''`)
 check('移出黑名单前弹出确认框', unblockConfirm.includes('移出黑名单') && unblockConfirm.includes(BName), unblockConfirm.slice(0,120))
 await page.evaluate(`document.querySelector('.uni-modal__btn_primary').click()`); await sleep(1600)
 const afterUnblock=await page.evaluate(`({rows:document.querySelectorAll('.block-row').length, empty:document.body.innerText.includes('黑名单为空')})`)
 check('移出黑名单后列表清空并显示空状态', afterUnblock.rows===0 && afterUnblock.empty, afterUnblock)
 const blocksAfter=await api(Atoken,'GET','/api/blocks')
 check('接口：移除后 A 的黑名单为空', (blocksAfter.data||[]).length===0, (blocksAfter.data||[]).length)
 const detailAfter=await api(Atoken,'GET','/api/posts/'+postId)
 check('移除后 A 重新可以看到 B 的动态详情', detailAfter.status===200, detailAfter.status)
 const bSendAfter=await api(Btoken,'POST','/api/messages/conversations/'+convId+'/messages',{content:'黑名单解除后测试消息-'+stamp,type:'text'})
 check('移除黑名单后 B 可以重新向 A 发送私信', bSendAfter.status===200, bSendAfter.status)
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`); if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{
 try{killChrome(proc,userDataDir)}catch(e){}
 if(BId){
   try{
     sql(`DELETE FROM user_blocks WHERE blocked_user_id=${BId} OR user_id=${BId}`)
     if(convId){ sql(`DELETE FROM messages WHERE conversation_id=${convId}`); sql(`DELETE FROM conversations WHERE id=${convId}`) }
     if(postId){ sql(`DELETE FROM post_topics WHERE post_id=${postId}`); sql(`DELETE FROM comments WHERE post_id=${postId}`); sql(`DELETE FROM likes WHERE target_type='post' AND target_id=${postId}`); sql(`DELETE FROM favorites WHERE target_type='post' AND target_id=${postId}`); sql(`DELETE FROM notifications WHERE ref_type='post' AND ref_id=${postId}`); sql(`DELETE FROM posts WHERE id=${postId}`) }
     sql(`DELETE FROM notifications WHERE user_id=${BId}`)
     sql(`DELETE FROM likes WHERE user_id=${BId}`); sql(`DELETE FROM favorites WHERE user_id=${BId}`); sql(`DELETE FROM comments WHERE user_id=${BId}`)
     sql(`DELETE FROM conversations WHERE user_a=${BId} OR user_b=${BId}`)
     sql(`DELETE FROM users WHERE id=${BId}`)
     console.log('cleanup temp user',BId,'post',postId,'conv',convId)
   }catch(e){console.error('cleanup error',e.message)}
 }
 await sleep(200); process.exit(process.exitCode||0)
}
