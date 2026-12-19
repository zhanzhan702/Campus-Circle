// 首页搜索栏 → 搜索页：用户搜索（姓名/学号/学院）、用户结果跳转主页、无结果、清空恢复话题
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { mkdirSync } from 'node:fs'
const BASE='http://localhost:5181', OUT='D:\\Code\\vite\\期末项目考核\\_shots_ui\\user_search_after'
mkdirSync(OUT,{recursive:true})
const checks=[]; function check(name,ok,extra){checks.push(ok);console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):''))}
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},300000)
const {proc,userDataDir}=launchChrome(9401)
try{
 await waitDevtools(9401); const page=await newPage(9401,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 await page.goto(BASE+'/#/pages/login/login',2500); await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
 await page.typeInto('input.uni-input-input','20240101'); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
 await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await page.waitFor(`document.body.textContent.includes('校园动态')`,90000); await sleep(1600)
 const homePlaceholder=await page.evaluate(`document.querySelector('.search-placeholder') ? document.querySelector('.search-placeholder').textContent.trim() : ''`)
 check('首页搜索栏提示包含「同学」', homePlaceholder.includes('同学'), homePlaceholder)
 await page.evaluate(`document.querySelector('.search-bar').click()`)
 await page.waitFor(`location.hash.indexOf('pages/topic/topic')>=0 && !!document.querySelector('.search-input input')`,30000); await sleep(1300)
 const topicPh=await page.evaluate(`({ attr: document.querySelector('.search-input input').getAttribute('placeholder') || '', prop: document.querySelector('.search-input input').placeholder || '', text: document.body.innerText.replace(/\\s+/g,' ').slice(0,160) })`)
 check('搜索页输入框提示更新为「搜索动态、话题、同学」', (topicPh.attr+topicPh.prop+topicPh.text).includes('搜索动态、话题、同学'), topicPh)

 async function enterKeyword(text, pressEnter=true){
   await page.evaluate(`document.querySelector('.search-input input').focus()`)
   // 清空原内容（如输入框非空）
   await page.evaluate(`document.querySelector('.search-input input').select && document.querySelector('.search-input input').select()`)
   await page.send('Input.insertText',{text})
   await sleep(250)
   if(pressEnter){
     await page.evaluate(`document.querySelector('.search-btn').click()`)
   }
   await sleep(1400)
 }
 async function searchInfo(){
   return page.evaluate(`(() => {
     const rows=Array.from(document.querySelectorAll('.user-row'));
     return { title: document.querySelector('.current-row') ? document.querySelector('.current-row').textContent.replace(/\\s+/g,' ').trim() : '', rows: rows.length, rowTexts: rows.map(r=>r.textContent.replace(/\\s+/g,' ').trim()), userTotal: document.querySelector('.result-count') ? document.querySelector('.result-count').textContent.trim() : '', postTitles: Array.from(document.querySelectorAll('.post-card .post-content, .post-card .content-text, .post-card')).slice(0,2).map(e=>e.textContent.replace(/\\s+/g,' ').trim().slice(0,80)), body: document.body.innerText.replace(/\\s+/g,' ').slice(0,400), userEmpty: !!Array.from(document.querySelectorAll('.user-empty')).length, hasAllTopics: document.body.innerText.includes('全部话题') && !document.querySelector('.user-list') }
   })()`)
 }

 // 姓名精确搜索
 await enterKeyword('林晓雨')
 const r1=await searchInfo(); console.log('search 林晓雨:',JSON.stringify(r1))
 check('搜索用户姓名：出现「相关用户」和至少一条用户结果', r1.title.includes('搜索「林晓雨」') && r1.rows>=1 && r1.body.includes('相关用户'), {rows:r1.rows,userTotal:r1.userTotal})
 check('用户结果包含姓名/学生角色/学号/学院/班级', r1.rowTexts.some(t=>t.includes('林晓雨') && t.includes('学生') && t.includes('20240101') && t.includes('计算机与大数据学院') && t.includes('计算机科学与技术2401')), r1.rowTexts.slice(0,2))
 check('用户结果位于动态结果之前，且有关联动态分区', r1.body.indexOf('相关用户')>=0 && r1.body.indexOf('相关用户')<r1.body.indexOf('相关动态') && r1.body.includes('相关动态'), r1.body.slice(0,150))
 await page.screenshot(OUT+'\\01-search-user-name.png')

 // 点击用户结果 → 个人主页
 await page.evaluate(`document.querySelector('.user-row').click()`)
 await page.waitFor(`location.hash.indexOf('pages/user/home')>=0`,30000); await sleep(1500)
 const profileText=await page.evaluate(`document.body.innerText.replace(/\\s+/g,' ').slice(0,300)`)
 check('点击用户搜索结果可进入对应用户主页', profileText.includes('林晓雨'), profileText.slice(0,160))
 await page.screenshot(OUT+'\\02-user-home-from-search.png')
 await page.evaluate('uni.navigateBack()'); await sleep(1300)
 await page.waitFor(`location.hash.indexOf('pages/topic/topic')>=0 && !!document.querySelector('.search-input input')`,30000)

 // 学号搜索
 await enterKeyword('20240102')
 const r2=await searchInfo(); console.log('search account:',JSON.stringify(r2))
 check('按学号搜索可找到对应用户（20240102 → 张浩然）', r2.rows>=1 && r2.rowTexts.some(t=>t.includes('张浩然')), r2.rowTexts.slice(0,2))

 // 学院搜索
 await enterKeyword('计算机')
 const r3=await searchInfo(); console.log('search college:',JSON.stringify(r3))
 check('按学院搜索可找到多个用户', r3.rows>=2 && r3.rowTexts.some(t=>t.includes('林晓雨')) && r3.rowTexts.some(t=>t.includes('张浩然')), {rows:r3.rows,total:r3.userTotal})
 await page.screenshot(OUT+'\\03-search-college-multiple.png')

 // 无结果
 await enterKeyword('不存在用户XYZ')
 const r4=await searchInfo(); console.log('search none:',JSON.stringify(r4))
 check('无匹配用户时显示「没有找到相关用户」与空动态提示', r4.rows===0 && r4.userEmpty && r4.body.includes('没有找到相关用户') && r4.body.includes('没有找到相关动态'), r4.body.slice(0,200))

 // 清空 → 全部话题
 await page.evaluate(`Array.from(document.querySelectorAll('.clear-btn')).find(e=>e.textContent.includes('清空')).click()`)
 await sleep(600)
 const afterClear=await page.evaluate(`({topics: document.body.innerText.includes('全部话题'), userRows: document.querySelectorAll('.user-row').length, userList: !!document.querySelector('.user-list')})`)
 check('清空搜索恢复全部话题、用户结果消失', afterClear.topics && afterClear.userRows===0 && !afterClear.userList, afterClear)

 // 手机宽度下不横向溢出（搜索用户结果状态）
 await page.send('Emulation.setDeviceMetricsOverride',{width:390,height:844,deviceScaleFactor:2,mobile:true})
 await page.evaluate('location.reload()'); await sleep(2400)
 await page.waitFor(`document.body.textContent.includes('全部话题')`,30000)
 await enterKeyword('林晓雨')
 const mob=await page.evaluate(`({sw:document.documentElement.scrollWidth,iw:innerWidth,rows:document.querySelectorAll('.user-row').length})`)
 check('390 手机端用户搜索结果布局不横向溢出', mob.sw===390 && mob.iw===390 && mob.rows>=1, mob)
 await page.screenshot(OUT+'\\04-search-user-mobile.png')
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`); if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{killChrome(proc,userDataDir);await sleep(200);process.exit(process.exitCode||0)}
