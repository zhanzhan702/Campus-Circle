# -*- coding: utf-8 -*-
"""第四章 运行测试、第五章 项目总结"""
import os

from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Cm

from report_lib import figure, h1, h2, h3, para, table

SHOTS = r'D:\Code\vite\期末项目考核\campus-community-uni\_shots\final'


def figure_pair(doc, left, right, caption, width_cm=7.2):
    """一行放两张手机截图，图注居中合并"""
    from docx.oxml.ns import qn
    from docx.oxml import OxmlElement
    from docx.shared import Pt
    import docx.enum.table as table_enum

    tbl = doc.add_table(rows=2, cols=2)
    tbl.alignment = table_enum.WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = True
    tblPr = tbl._tbl.tblPr
    borders = OxmlElement('w:tblBorders')
    for edge in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        el = OxmlElement('w:' + edge)
        el.set(qn('w:val'), 'none')
        el.set(qn('w:sz'), '0')
        borders.append(el)
    tblPr.append(borders)

    for idx, path in enumerate((left, right)):
        cell = tbl.cell(0, idx)
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.space_after = Pt(2)
        run = p.add_run()
        run.add_picture(path, width=Cm(width_cm))

    cap_cell = tbl.cell(1, 0).merge(tbl.cell(1, 1))
    cap_p = cap_cell.paragraphs[0]
    cap_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap_p.paragraph_format.space_before = Pt(2)
    cap_p.paragraph_format.space_after = Pt(10)
    r = cap_p.add_run(caption)
    r.font.size = Pt(9)
    r.font.name = '宋体'
    r.element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
    return tbl


def build(doc):
    # ======================== 四 运行测试 ========================
    h1(doc, '四 运行测试')

    h2(doc, '4.1 测试环境与方法')
    para(doc,
         '本项目采用「后端接口自动化 + 前端浏览器端到端」的两层测试方法。'
         '后端用 JUnit 5 + MockMvc + H2 编写了 13 个测试（6 个 JWT 单元测试、7 个接口集成测试），'
         '并用验收脚本对运行在 3100 端口的真实服务逐项断言（60 项，全部通过）；'
         '前端使用 Chrome 无头浏览器以移动端视口（390×844、dpr=2）模拟真实操作，'
         '自动完成登录、点赞、评论、报名、签到、评价、发私信、发动态、审核等 18 个交互断言；'
         '针对活动删除功能另写了 14 项专项断言（删除权限、级联清理、取消通知、学生端 404 处理），全部通过；'
         '并对关键页面截图存档作为本章的运行证据。测试环境见表 4-1。')
    table(doc,
          ['项目', '配置'],
          [
              ['操作系统', 'Windows 11（开发机）'],
              ['前端运行', 'Node.js 24.19.0 + uni-app 3.0（H5 开发服务器 5181）'],
              ['后端运行', 'Java 17（Microsoft OpenJDK 17.0.17）+ Spring Boot 4.1.2（端口 3100）'],
              ['数据库', 'MySQL 8.0，库名 campus_community（12 张表）'],
              ['浏览器', 'Chrome 移动设备模拟，视口 390×844、设备像素比 2'],
              ['测试工具', 'JUnit 5 + MockMvc + H2；curl/Invoke-RestMethod 接口验收脚本；Chrome DevTools Protocol 端到端脚本'],
              ['构建验证', 'npm run build:mp-weixin（微信小程序产物）；mvn test / mvn package（后端）'],
          ],
          widths=[3.0, 12.6],
          title='表 4-1 测试环境',
          aligns=['center', 'left'])

    h2(doc, '4.2 功能验收矩阵')
    para(doc,
         '按第一章的 8 个功能域拆分为 19 条验收项，逐条在 H5 端执行并记录结果（表 4-2）。'
         '所有验收项均通过，后端接口层另有 60 项断言覆盖参数校验、越权访问与异常分支。')
    table(doc,
          ['编号', '验收项', '操作路径', '预期结果', '结果'],
          [
              ['T-01', '三角色登录', '登录页 → 演示账号 → 登录', '学生/教师/管理员分别进入首页，我的页菜单不同', '通过'],
              ['T-02', '登录态持久化与过期处理', '登录后刷新页面；清除令牌后访问', '刷新后仍登录；令牌失效自动回登录页', '通过'],
              ['T-03', '注册新用户', '登录页 → 立即注册 → 提交', '注册成功自动登录，资料写入数据库', '通过'],
              ['T-04', '首页信息流', '首页 → 加载动态/轮播/话题/活动', '四块数据均来自后端，支持最新/最热切换', '通过'],
              ['T-05', '动态点赞与收藏', '首页卡片 → 点赞/收藏', '图标与数字即时变化，刷新后状态保持', '通过'],
              ['T-06', '评论与回复', '动态详情 → 底部输入框写评论 → 回复他人', '评论立即出现在列表，回复显示「回复 @某某」', '通过'],
              ['T-07', '发布动态（待审核）', '发布页 → 文字+话题 → 发布', '提示等待审核，首页暂不显示，我的动态显示审核中', '通过'],
              ['T-08', '动态审核闭环', '管理员 → 内容审核 → 通过', '动态进入广场，作者收到系统通知', '通过'],
              ['T-09', '话题与搜索', '首页 → 全部话题 → 选择话题/搜索', '展示话题下动态与搜索结果，可上拉加载', '通过'],
              ['T-10', '活动筛选与详情', '活动 Tab → 分类/状态筛选 → 详情', '列表按条件过滤，详情展示名额、积分、评价', '通过'],
              ['T-11', '活动报名', '活动详情 → 立即报名 → 提交表单', '报名成功；我的报名出现记录；重复报名被拒绝', '通过'],
              ['T-12', '签到与积分', '我的报名 → 去签到 → 输入 4 位码', '签到成功，积分增加，活动详情显示已签到', '通过'],
              ['T-13', '活动评价', '签到后 → 去评价 → 评分+文字', '评价成功并展示在活动详情，重复评价被拒绝', '通过'],
              ['T-14', '教师发布活动', '教师 → 发布活动 → 填写并提交', '活动创建成功，学生端可见并可报名', '通过'],
              ['T-15', '教师名单与统计', '教师 → 活动管理 → 报名名单/签到统计', '名单含签到状态，统计含人数与签到率，创建教师可查看签到码', '通过'],
              ['T-16', '私信与活动卡片分享', '消息 → 私信 → 发送文字/活动', '消息即时显示，未读数变化，点击活动卡片跳转详情', '通过'],
              ['T-17', '系统通知与未读红点', '消息 → 系统通知 → 标记已读/全部已读', 'tabBar 红点随已读同步；通知可跳转详情', '通过'],
              ['T-18', '管理员用户管理', '管理员 → 用户管理 → 禁用/启用', '被禁用账号登录返回 403，启用后恢复', '通过'],
              ['T-19', '删除报名未截止活动', '教师 → 活动管理/详情 → 删除 → 确认', '删除成功；报名/收藏/评价/旧通知清除，报名学生收到「活动已取消」通知；截止或已结束活动不可删', '通过'],
          ],
          widths=[1.4, 4.2, 5.4, 6.0, 1.6],
          title='表 4-2 功能验收矩阵（19/19 通过）',
          aligns=['center', 'left', 'left', 'left', 'center'])

    h2(doc, '4.3 各功能模块运行截图')
    para(doc,
         '以下截图均来自真实运行环境（H5 端 Chrome 移动模拟，390×844），接口数据来自运行中的 Spring Boot 服务与 MySQL 数据库。')
    figure_pair(doc, SHOTS + r'\\01-login.png', SHOTS + r'\\02-home.png',
                '图 4-1 登录页（左）与首页信息流（右）')
    figure_pair(doc, SHOTS + r'\\04-topics.png', SHOTS + r'\\05-post-detail.png',
                '图 4-2 话题与搜索（左）与动态详情（右）')
    figure_pair(doc, SHOTS + r'\\06-comment-sheet.png', SHOTS + r'\\07-publish.png',
                '图 4-3 动态详情评论输入栏（左）与发布动态（右）')
    figure_pair(doc, SHOTS + r'\\08-activity-list.png', SHOTS + r'\\09-activity-detail.png',
                '图 4-4 活动列表（左）与活动详情（右）')
    figure_pair(doc, SHOTS + r'\\10-activity-signup.png', SHOTS + r'\\10b-activity-signin.png',
                '图 4-5 活动报名表单（左）与 4 位签到码签到（右）')
    figure_pair(doc, SHOTS + r'\\10c-activity-evaluate.png', SHOTS + r'\\11-message.png',
                '图 4-6 活动评价（左）与消息中心（右）')
    figure_pair(doc, SHOTS + r'\\13-chat.png', SHOTS + r'\\14-mine.png',
                '图 4-7 私信聊天（左）与我的页面（右）')
    figure_pair(doc, SHOTS + r'\\23-teacher-manage.png', SHOTS + r'\\19-admin-review.png',
                '图 4-8 教师端活动管理（左）与管理员内容审核（右）')
    figure_pair(doc, SHOTS + r'\\20-admin-users.png', SHOTS + r'\\21-admin-notices.png',
                '图 4-9 管理员用户管理（左）与通知管理（右）')

    h2(doc, '4.4 三种角色测试')
    para(doc,
         '角色测试重点验证「同一套页面、不同能力」：三种角色登录后看到相同的 5 个 Tab，'
         '但「我的」页面菜单不同，后台页面有角色校验，接口层也有角色拦截。'
         '学生账号（20240101/123456）测试了发动态、点赞评论收藏、报名签到评价、私信与收通知；'
         '教师账号（teacher/123456）测试了发布活动、查看报名名单与签到统计、删除报名未截止的活动（验证级联清理与通知）、发布公告；'
         '管理员账号（admin/123456）测试了内容审核、发送系统通知、用户启用/禁用。'
         '此外还验证了越权场景：学生访问 /api/admin/** 返回 403，未携带令牌返回 401，'
         '被禁用的账号登录返回 403。')

    h2(doc, '4.5 多端构建测试')
    para(doc,
         '前端执行 npm run build:mp-weixin 成功产出微信小程序工程（dist/build/mp-weixin），'
         '其中 App、5 个 tabBar 页面与 22 个普通页面均生成对应的 wxml/wxss/js/json 文件，'
         '可在微信开发者工具中导入运行；H5 端执行 npm run build:h5 生成 dist/build/h5 静态资源。'
         '后端执行 mvn test 运行 13 个测试全部通过，mvn package 生成可执行 jar，'
         'java -jar 启动后监听 3100 端口，接口验收脚本 60 项全部通过。')

    h2(doc, '4.6 问题记录与解决')
    para(doc,
         '开发过程中遇到并解决了若干有代表性的问题，记录如表 4-3，这些问题也反映了跨端框架、前后端联调时常见的坑。')
    table(doc,
          ['问题', '原因分析', '解决方案'],
          [
              ['uni-app CLI 工程部分内置组件在小程序端报错（weex is not defined、windowWidth 重复声明）', '所用 alpha 版编译器未对 node_modules 中的条件编译代码做预处理', '自研 so-icon/so-popup/so-load-more 等组件替代 uni-icons/uni-popup，源码中不使用条件编译，运行时用 uniPlatform 判断平台'],
              ['前端列表页拿不到数据，聊天页一直显示「还没有聊天记录」', '后端分页接口返回 { list, total }，前端误把整个对象当数组遍历', '在 store 中统一取 res.list，返回数组给页面；分页字段集中在 store 处理'],
              ['登录成功但偶尔停留在登录页', '联调时后端重启导致登录请求失败，前端只提示没有跳转', '请求层把网络异常转为中文提示，登录成功后才 switchTab，并在启动时校验本地令牌'],
              ['下拉刷新后重复请求、快速点击点赞导致重复提交', '请求未做并发保护', 'store 中用 loading 标记防抖，点赞走局部更新不重拉列表'],
              ['活动封面在列表小图中文字被裁切', '封面按 750×420 设计，列表缩略图比例不同', '重新生成居中排版的封面图，标题居中并限制两行，任意裁切都能看到主题'],
              ['Windows 下 Vite 监听文件偶发 EBUSY', '压缩包/文档被 Watch 进程占用', 'vite.config.js 改为轮询监听并忽略 zip/docx 等文件'],
              ['后端 Spring Boot 4 配置项与旧版不同', 'Boot 4 调整了 starter 与测试注解包路径', '使用 spring-boot-starter-webmvc 与 Boot 4 的测试注解，Security 7 用新的配置写法'],
              ['活动详情标签在窄屏被压成两行（学术讲座 / +25 积分 / 签到码 202606）', '标签行未允许换行，标签作为 flex 子项被压缩', '标签加 white-space: nowrap 与 flex-shrink: 0，标签行 flex-wrap: wrap，报名人数独立成行右对齐'],
          ],
          widths=[5.4, 5.4, 5.0],
          title='表 4-3 典型问题与解决方案',
          aligns=['left', 'left', 'left'])

    h2(doc, '4.7 测试结论')
    para(doc,
         '测试结果表明：27 个页面在 H5 端均可正常访问与交互，三条核心闭环（内容互动、活动、通知）全部可完整走通，'
         '三种角色的权限差异符合设计；前端 18 项端到端断言与 14 项活动删除专项断言全部通过，控制台无未处理异常；'
         '后端 13 个单元/集成测试与 60 项接口验收断言全部通过；H5 与微信小程序两端均可成功构建。'
         '系统达到课程要求的「移动 APP/小程序（Web）主要功能」标准，具备可演示、可复现、可扩展的完成度。')

    # ======================== 五 项目总结 ========================
    h1(doc, '五 项目总结')

    h2(doc, '5.1 完成情况与评分点对应')
    para(doc,
         '对照课程评分表，本项目的完成情况如表 5-1。项目把「页面数量与工作量」「UI 元素使用」「动态 UI 元素」'
         '「设计思路与系统架构」「功能完成度」作为重点，并通过真实前后端与数据库实现保证可复现性。')
    table(doc,
          ['评分点', '本项目完成情况'],
          [
              ['项目选题', '校园信息与活动交互平台「校园圈」，含内容互动、活动闭环、通知触达三条闭环，选题贴近校园真实场景'],
              ['页面数量与工作量', '27 个页面、13 个子组件、5 个 Pinia Store；前端约 6900 行、后端约 4800 行；12 张数据库表、52 个接口'],
              ['UI 元素使用', '渐变导航头、卡片、标签、头像、星级、徽标、骨架屏、空状态、底部输入栏、九宫格、tabBar 红点等 10+ 类元素'],
              ['动态 UI 元素', '点赞局部刷新、未读红点联动、骨架屏、评论输入栏固定底部、下拉刷新/上拉加载、图片预览、通知已读联动'],
              ['设计思路与架构', '三层架构（移动端/后端/数据库）、页面-组件-状态-请求分层、按 API 契约前后端解耦、角色权限隔离'],
              ['功能完成度', '19 项验收全部通过；后端 13 个测试与 60 项接口断言通过（含活动删除专项 14 项）；H5 与微信小程序均可构建'],
              ['代码规范与文档', '接口契约 API.md、数据库与种子数据说明、后端 README、前端页面/组件划分清晰、注释完整'],
          ],
          widths=[4.2, 11.4],
          title='表 5-1 评分点对应完成情况',
          aligns=['center', 'left'])

    h2(doc, '5.2 不足与改进方向')
    para(doc,
         '受课程周期限制，系统仍有一些可以继续完善的地方：'
         '（1）实时性：私信目前采用 6 秒轮询，可改为 WebSocket 或小程序订阅消息，降低延迟与流量；'
         '（2）内容安全：动态审核目前由管理员人工完成，可接入敏感词过滤与图片审核，减轻审核压力；'
         '（3）活动能力：可增加活动二维码签到、候补报名、活动提醒、活动相册等；'
         '（4）社区能力：可增加关注关系、@提醒、二级评论楼中楼、举报与封禁流程；'
         '（5）数据运营：可增加教师端的数据看板（报名趋势、活跃度），为活动组织提供依据；'
         '（6）工程化：可补充 ESLint/Prettier 与前端单元测试，接入 CI 自动化构建。')

    h2(doc, '5.3 收获与体会')
    para(doc,
         '通过本次期末项目，我对「一个完整的信息交互系统如何从需求走到可演示成品」有了更具体的认识。'
         '第一，需求与契约先行：先把角色、页面与接口写成文档（API.md），前后端可以并行开发，'
         '前端不会因为接口未完成而停滞，后端也不会因为页面变化而返工。'
         '第二，跨端开发要关注平台差异：uni-app 能复用大部分代码，但导航栏、弹层、图标、文件监听等细节在 H5 与小程序上表现不同，'
         '需要通过自研组件与运行时判断来抹平差异。'
         '第三，交互闭环比页面数量更重要：同样是「活动」功能，把报名、签到、评价、通知串成闭环后，'
         '用户才有反复使用的动力，这也是指导教师强调「信息交互」的原因。'
         '第四，测试与截图是质量的证明：用自动化脚本把 19 项验收与删除专项跑通并留下截图，'
         '既能在报告中说明完成度，也能在修改代码后快速回归，避免「改一处坏一片」。')
