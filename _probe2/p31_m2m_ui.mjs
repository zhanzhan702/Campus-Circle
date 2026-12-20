// 多对多联动：活动多分类（发布多选/详情/列表展示与筛选）、动态多话题（发布多选/卡片展示/话题页筛选）
import { launchChrome, waitDevtools, newPage, sleep, killChrome } from './lib/cdp.mjs'
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'
const API='http://localhost:3100', BASE='http://localhost:5181'
const OUT='D:\\Code\\vite\\期末项目考核\\_shots_ui\\m2m_after'; mkdirSync(OUT,{recursive:true})
const mysql='D:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysql.exe'
const sql=(q)=>execFileSync(mysql,['-uroot','-pfuzhanpeng602','--default-character-set=utf8mb4','-N','-B','campus_community','-e',q],{encoding:'utf8'}).trim()
const checks=[]; function check(name,ok,extra){checks.push(ok);console.log((ok?'PASS ':'FAIL ')+name+(extra!==undefined?' -> '+JSON.stringify(extra):''))}
setTimeout(()=>{console.log('TIMEOUT');process.exit(3)},420000)
async function apiLogin(account){const r=await fetch(API+'/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({account,password:'123456'})});return r.json()}
async function api(token,method,path,body){const o={method,headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'}};if(body!==undefined)o.body=JSON.stringify(body);const r=await fetch(API+path,o);let d=null;try{d=await r.json()}catch(e){} return {status:r.status,data:d}}
const teacher=await apiLogin('teacher'); const tt=teacher.token
const stamp=Date.now().toString().slice(-5)
const title='UI测试多分类活动-'+stamp, postContent='UI测试多话题动态-'+stamp
const chosenTopics=['学习打卡','美食推荐']
let activityId=0, postId=0
const {proc,userDataDir}=launchChrome(9402)
try{
 await waitDevtools(9402); const page=await newPage(9402,'about:blank')
 await page.send('Emulation.setDeviceMetricsOverride',{width:1440,height:960,deviceScaleFactor:1,mobile:false})
 await page.goto(BASE+'/#/pages/login/login',2500); await page.waitFor(`document.body.textContent.includes('账号登录')`,60000)
 await page.typeInto('input.uni-input-input','teacher'); await page.evaluate(`document.querySelectorAll('input.uni-input-input')[1].focus()`); await page.send('Input.insertText',{text:'123456'}); await page.click('.login-btn')
 await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,90000); await sleep(1400)

 // ---------- 活动：发布表单多选分类 ----------
 await page.evaluate(`location.hash='#/pages/teacher/activity-edit'`)
 await page.waitFor(`document.querySelector('.submit-btn') !== null && document.querySelectorAll('.chips .chip').length >= 8`,30000); await sleep(900)
 const beforeChips=await page.evaluate(`(() => { const field=Array.from(document.querySelectorAll('.field')).find(f=>f.textContent.includes('活动分类（可多选）')); return field ? Array.from(field.querySelectorAll('.chip')).map(e=>({t:e.textContent.trim(),a:e.className.includes('active')})) : [] })()`)
 console.log('category chips before:',JSON.stringify(beforeChips))
 check('发布活动表单的分类来自字典且默认可多选（8 个分类，默认选中志愿服务）', beforeChips.length===8 && beforeChips.some(x=>x.t==='志愿服务'&&x.a), beforeChips)
 // 填写标题/地点 + 再选一个「学术讲座」分类
 const inputsCount=await page.evaluate(`document.querySelectorAll('.field-input input').length`)
 console.log('field-input count:',inputsCount)
 await page.evaluate(`document.querySelectorAll('.field-input input')[0].focus()`); await page.send('Input.insertText',{text:title})
 await page.evaluate(`document.querySelectorAll('.field-input input')[1].focus()`); await page.send('Input.insertText',{text:'UI测试多分类地点'})
 await sleep(250)
 await page.evaluate(`(() => { const field=Array.from(document.querySelectorAll('.field')).find(f=>f.textContent.includes('活动分类（可多选）')); Array.from(field.querySelectorAll('.chip')).find(e=>e.textContent.trim()==='学术讲座').click() })()`); await sleep(350)
 const activeChips=await page.evaluate(`(() => { const field=Array.from(document.querySelectorAll('.field')).find(f=>f.textContent.includes('活动分类（可多选）')); return Array.from(field.querySelectorAll('.chip.active')).map(e=>e.textContent.trim()) })()`)
 check('发布活动表单可同时选中多个分类（志愿服务 + 学术讲座）', activeChips.length===2 && activeChips.includes('志愿服务') && activeChips.includes('学术讲座'), activeChips)
 await page.screenshot(OUT+'\\01-activity-edit-multicategory.png')
 await page.evaluate(`document.querySelector('.submit-btn').click()`)
 await page.waitFor(`location.hash.indexOf('pages/mine/enrollments')>=0`,15000); await sleep(500)
 const hm=await page.evaluate(`location.hash`)
 const mm=hm.match(/manage=(\d+)/); if(!mm)throw new Error('no manage id in '+hm); activityId=Number(mm[1])
 console.log('created activity id',activityId)
 const ad=await api(tt,'GET','/api/activities/'+activityId)
 const acats=(ad.data.categories||[]).map(x=>x.name)
 check('发布接口写入多对多活动分类：返回 categories 两个分类、category 取首个', ad.status===200 && acats.length===2 && acats.includes('志愿服务') && acats.includes('学术讲座') && ad.data.category==='志愿服务', {category:ad.data.category,categories:acats})
 const dbcatCount=Number(sql(`SELECT COUNT(*) FROM activity_category_rel WHERE activity_id=${activityId}`))
 check('数据库 activity_category_rel 关联表有两条记录', dbcatCount===2, dbcatCount)

 // 详情页展示两个分类
 await page.evaluate(`location.hash='#/pages/activity/detail?id=${activityId}'`)
 await page.waitFor(`document.querySelector('.tag-row') !== null`,30000); await sleep(1200)
 const detailCats=await page.evaluate(`Array.from(document.querySelectorAll('.tag-row .tag.tag-primary')).map(e=>e.textContent.trim())`)
 check('活动详情页展示多个活动分类', detailCats.includes('志愿服务') && detailCats.includes('学术讲座'), detailCats)
 await page.screenshot(OUT+'\\02-activity-detail-multicategory.png')

 // 列表：旧数据迁移后多分类显示 + 按第二分类筛选命中新活动
 await page.evaluate(`location.hash='#/pages/activity/list'`)
 await page.waitFor(`document.querySelectorAll('.category-chip').length >= 8 && document.querySelectorAll('.activity-card').length > 0`,30000); await sleep(1400)
 const listCats=await page.evaluate(`Array.from(document.querySelectorAll('.category-scroll .category-chip')).map(e=>e.textContent.trim())`)
 check('活动列表分类筛选来自活动分类字典（8 个分类 + 全部）', listCats.length===9 && listCats.includes('学术讲座') && listCats.includes('志愿服务'), listCats.slice(0,12))
 await page.evaluate(`Array.from(document.querySelectorAll('.category-scroll .category-chip')).find(e=>e.textContent.trim()==='学术讲座').click()`); await sleep(1800)
 const filt=await page.evaluate(`Array.from(document.querySelectorAll('.activity-card')).some(e=>e.textContent.includes(${JSON.stringify(title)}))`)
 check('活动列表按非首个分类「学术讲座」筛选可找到多分类活动', filt, filt)
 const filtChips=await page.evaluate(`(() => { const c=Array.from(document.querySelectorAll('.activity-card')).find(e=>e.textContent.includes(${JSON.stringify(title)})); return c ? Array.from(c.querySelectorAll('.category-chip')).map(e=>e.textContent.trim()) : [] })()`)
 check('筛选后活动卡片同时展示两个分类', filtChips.includes('志愿服务') && filtChips.includes('学术讲座'), filtChips)
 const seedByApi=await api(tt,'GET','/api/activities?category='+encodeURIComponent('社团风采')+'&keyword='+encodeURIComponent('校园歌手大赛')+'&pageSize=50')
 const seedHit=(seedByApi.data.list||[]).find(a=>a.title==='校园歌手大赛')
 check('旧活动迁移后 API 返回多分类（校园歌手大赛：文体活动 + 社团风采）', !!seedHit && (seedHit.categories||[]).map(x=>x.name).includes('文体活动') && (seedHit.categories||[]).map(x=>x.name).includes('社团风采'), seedHit && (seedHit.categories||[]).map(x=>x.name))
 await page.screenshot(OUT+'\\03-activity-list-filter-secondary-category.png')

 // ---------- 动态：发布页多选话题 ----------
 await page.evaluate(`location.hash='#/pages/publish/publish'`)
 await page.waitFor(`document.querySelectorAll('.topic-chip').length >= 2 && document.querySelector('.editor textarea') !== null`,30000); await sleep(1000)
 const topicChips=await page.evaluate(`Array.from(document.querySelectorAll('.topic-chip')).map(e=>e.textContent.trim())`)
 check('发布动态页展示话题字典选项', topicChips.length>=2 && topicChips.some(x=>x.includes('学习打卡')) && topicChips.some(x=>x.includes('美食推荐')), topicChips.slice(0,5))
 await page.evaluate(`Array.from(document.querySelectorAll('.topic-chip')).find(e=>e.textContent.includes('学习打卡')).click()`)
 await page.evaluate(`Array.from(document.querySelectorAll('.topic-chip')).find(e=>e.textContent.includes('美食推荐')).click()`)
 await sleep(350)
 const actTopics=await page.evaluate(`Array.from(document.querySelectorAll('.topic-chip.active')).map(e=>e.textContent.trim())`)
 check('发布动态可多选话题（学习打卡 + 美食推荐）', actTopics.length===2 && actTopics.some(x=>x.includes('学习打卡')) && actTopics.some(x=>x.includes('美食推荐')), actTopics)
 await page.evaluate(`document.querySelector('.editor textarea').focus()`); await page.send('Input.insertText',{text:postContent}); await sleep(350)
 await page.screenshot(OUT+'\\04-publish-multitopic.png')
 await page.evaluate(`document.querySelector('.publish-btn').click()`)
 await sleep(2200)
 const sr=await api(tt,'GET','/api/posts?keyword='+encodeURIComponent(postContent)+'&pageSize=10')
 const createdPost=(sr.data.list||[]).find(p=>p.content===postContent)
 if(!createdPost)throw new Error('created post not found: '+JSON.stringify(sr.data).slice(0,300))
 postId=createdPost.id
 const postTopics=(createdPost.topics||[]).map(t=>t.name)
 check('发布动态接口写入多对多话题：新动态返回 topics 两个话题，topic 为兼容首话题', postTopics.length===2 && postTopics.includes('学习打卡') && postTopics.includes('美食推荐') && createdPost.topic==='学习打卡', {topic:createdPost.topic,topics:postTopics})
 const dbPostCount=Number(sql(`SELECT COUNT(*) FROM post_topics WHERE post_id=${postId}`))
 check('数据库 post_topics 关联表有两条记录', dbPostCount===2, dbPostCount)

 // 首页动态卡片显示两个话题 chip
 await page.waitFor(`location.hash.indexOf('pages/index/index')>=0`,15000); await sleep(1700)
 const homePost=await page.evaluate(`(() => { const c=Array.from(document.querySelectorAll('.post-card')).find(e=>e.textContent.includes(${JSON.stringify(postContent)})); return c ? {chips:Array.from(c.querySelectorAll('.topic-chip')).map(e=>e.textContent.trim()),text:c.textContent.replace(/\\s+/g,' ').trim().slice(0,200)} : null })()`)
 console.log('home post:',JSON.stringify(homePost))
 check('首页动态卡片显示多个话题标签', !!homePost && homePost.chips.length===2 && homePost.chips.some(x=>x.includes('学习打卡')) && homePost.chips.some(x=>x.includes('美食推荐')), homePost && homePost.chips)
 await page.screenshot(OUT+'\\05-home-post-multitopic.png')

 // 话题页：按第二个话题筛选命中该动态
 await page.evaluate(`location.hash='#/pages/topic/topic?topic=' + encodeURIComponent('美食推荐')`)
 await page.waitFor(`document.querySelectorAll('.post-card').length > 0`,30000); await sleep(1400)
 const topicHit=await page.evaluate(`Array.from(document.querySelectorAll('.post-card')).some(e=>e.textContent.includes(${JSON.stringify(postContent)}))`)
 check('话题页按第二个关联话题「美食推荐」筛选可找到该动态', topicHit, topicHit)
 await page.screenshot(OUT+'\\06-topic-filter-second-topic.png')
 const failed=checks.filter(x=>!x).length
 console.log(`=== ${checks.length-failed}/${checks.length} 通过 ===`); if(failed)process.exitCode=1
}catch(e){console.error('ERR:',e.message);process.exitCode=1}finally{
 try{killChrome(proc,userDataDir)}catch(e){}
 if(activityId){ try{ sql(`DELETE FROM activity_category_rel WHERE activity_id=${activityId}`); sql(`DELETE FROM enrollments WHERE activity_id=${activityId}`); sql(`DELETE FROM evaluations WHERE activity_id=${activityId}`); sql(`DELETE FROM notifications WHERE ref_type='activity' AND ref_id=${activityId}`); sql(`DELETE FROM likes WHERE target_type='activity' AND target_id=${activityId}`); sql(`DELETE FROM favorites WHERE target_type='activity' AND target_id=${activityId}`); sql(`DELETE FROM activities WHERE id=${activityId}`); console.log('cleanup activity',activityId) }catch(e){console.error('cleanup activity error',e.message)} }
 if(postId){ try{ sql(`DELETE FROM post_topics WHERE post_id=${postId}`); sql(`DELETE FROM comments WHERE post_id=${postId}`); sql(`DELETE FROM likes WHERE target_type='post' AND target_id=${postId}`); sql(`DELETE FROM favorites WHERE target_type='post' AND target_id=${postId}`); sql(`DELETE FROM notifications WHERE ref_type='post' AND ref_id=${postId}`); sql(`DELETE FROM posts WHERE id=${postId}`); console.log('cleanup post',postId) }catch(e){console.error('cleanup post error',e.message)} }
 await sleep(200); process.exit(process.exitCode||0)
}
