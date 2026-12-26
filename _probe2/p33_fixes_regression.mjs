// 回归：① 我的动态列表按接口分页对象解析并可打开详情 ② 令牌失效时清空登录态并稳定落到登录页（不反复跳回首页）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
const BASE='http://localhost:5181'
const checks=[]; const check=(name,ok,extra)=>{checks.push(ok);console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):''))}
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},180000)
const {proc,userDataDir}=launchChrome(9412)
try{
 await waitDevtools(9412); const page=await newPage(9412,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 await page.goto(BASE+'/#/pages/login/login',2500); await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
 await page.typeInto('input.uni-input-input','20240101'); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
 await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await sleep(1500)

 // ---- ① 我的动态 ----
 await page.evaluate(`location.hash='#/pages/mine/posts'`); await sleep(1800)
 const mp=await page.evaluate(`({cards:document.querySelectorAll('.post-card').length, text:document.body.innerText.replace(/\\s+/g,' ').slice(0,500), bodyText:document.body.innerText.includes('日常')})`)
 console.log('my posts state:',JSON.stringify(mp).slice(0,480))
 check('我的动态：列表显示真实动态，不出现空白占位卡片', mp.cards>0 && (mp.text.includes('今天在图书馆')||mp.text.includes('答辩演示')) && !mp.text.includes('还没有发布动态'), {cards:mp.cards,text:mp.text.slice(0,120)})
 await page.evaluate(`document.querySelector('.post-card').click()`); await sleep(1800)
 const det=await page.evaluate(`({hash:location.hash, text:document.body.innerText.replace(/\\s+/g,' ').slice(0,220)})`)
 check('我的动态：点击第一条能进入详情且显示动态正文，不报请求参数格式错误', /#\/pages\/post\/detail\?id=\d+/.test(det.hash) && det.text.includes('动态详情') && !det.text.includes('请求参数格式错误') && det.text.length>20, det)

 // ---- ② 失效 token：应清理 pinia/本地缓存并稳定进入登录页 ----
 await page.evaluate(`location.hash='#/pages/mine/mine'`); await sleep(1200)
 const raw=String(await page.evaluate(`localStorage.getItem('campus_auth')`))
 const patched=raw.replace(/"token":"[^"]*"/,'"token":"invalid.token.abc"')
 if(patched===raw) throw new Error('could not patch auth token')
 await page.evaluate(`localStorage.setItem('campus_auth', ${JSON.stringify(patched)}); location.reload()`)
 let landed=false
 for(let i=0;i<40;i++){ await sleep(200); if(await page.evaluate(`document.body.innerText.includes('账号登录')`)){ landed=true; break } }
 const first=await page.evaluate(`({hash:location.hash, text:document.body.innerText.replace(/\\s+/g,' ').slice(0,140), raw:localStorage.getItem('campus_auth')})`)
 console.log('after invalid token:',JSON.stringify(first))
 check('令牌失效：请求提示登录后回到登录页（显示账号登录）', landed, first)
 await sleep(2200)
 const later=await page.evaluate(`({hash:location.hash, text:document.body.innerText.replace(/\\s+/g,' ').slice(0,140), onLogin:document.body.innerText.includes('账号登录'), raw:localStorage.getItem('campus_auth')})`)
 check('令牌失效：登录页保持稳定，不反复跳回首页/当前页', later.onLogin && !later.text.includes('请先登录') && later.raw===null, later)
 if(later.onLogin){
   await page.typeInto('input.uni-input-input','20240101'); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
   await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,60000); await sleep(1200)
   const relogin=await page.evaluate(`({hash:location.hash,text:document.body.innerText.replace(/\\s+/g,' ').slice(0,90),logged:!!localStorage.getItem('campus_auth')})`)
   check('跳回登录页后可以正常重新登录进入首页', relogin.hash.includes('pages/index/index') && relogin.text.includes('校园圈') && relogin.logged, relogin)
 }
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`); if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{try{killChrome(proc,userDataDir)}catch(e){}; await sleep(200);process.exit(process.exitCode||0)}
