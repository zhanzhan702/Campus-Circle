# 生成报告示意图：系统架构 / 页面结构 / 三条核心闭环
import math
import os
from PIL import Image, ImageDraw, ImageFont

OUT = r'D:\Code\vite\期末项目考核\campus-community-uni\_shots\final'
os.makedirs(OUT, exist_ok=True)
FONT_DIR = r'C:\Windows\Fonts'
REG = FONT_DIR + r'\msyh.ttc'
BOLD = FONT_DIR + r'\msyhbd.ttc'

PRIMARY = (59, 110, 246)
INK = (31, 36, 48)
GRAY = (91, 101, 119)
LINE = (176, 190, 214)
GREEN = (22, 163, 74)
ORANGE = (214, 128, 32)
PURPLE = (124, 58, 237)
PINK = (219, 39, 119)


def font(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size)


def rounded(d, box, radius=18, fill=None, outline=None, width=2):
    d.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def text_w(d, text, f):
    box = d.textbbox((0, 0), text, font=f)
    return box[2] - box[0], box[3] - box[1]


def center_text(d, box, text, f, fill=INK):
    x0, y0, x1, y1 = box
    w, h = text_w(d, text, f)
    d.text(((x0 + x1 - w) / 2, (y0 + y1 - h) / 2 - 2), text, font=f, fill=fill)


def text_at(d, xy, text, f, fill=INK):
    d.text(xy, text, font=f, fill=fill)


def arrow(d, p1, p2, color=LINE, width=3, both=True):
    d.line([p1, p2], fill=color, width=width)
    angle = math.atan2(p2[1] - p1[1], p2[0] - p1[0])
    size = 13
    tips = [(p2, angle)] + ([(p1, angle + math.pi)] if both else [])
    for tip, a in tips:
        x1 = tip[0] - size * math.cos(a - 0.42)
        y1 = tip[1] - size * math.sin(a - 0.42)
        x2 = tip[0] - size * math.cos(a + 0.42)
        y2 = tip[1] - size * math.sin(a + 0.42)
        d.polygon([tip, (x1, y1), (x2, y2)], fill=color)


def panel(d, box, title, subtitle, color, fill, f_title, f_sub):
    rounded(d, box, 26, fill=fill, outline=color, width=4)
    center_text(d, (box[0], box[1] + 16, box[2], box[1] + 58), title, f_title, color)
    if subtitle:
        center_text(d, (box[0], box[1] + 58, box[2], box[1] + 92), subtitle, f_sub, GRAY)


def draw_architecture(path):
    W, H = 1820, 1020
    img = Image.new('RGB', (W, H), (255, 255, 255))
    d = ImageDraw.Draw(img)
    f_title = font(40, True)
    f_panel = font(26, True)
    f_sub = font(19)
    f_box = font(22, True)
    f_desc = font(18)

    center_text(d, (0, 20, W, 84), '校园圈 — 系统总体架构', f_title, INK)

    # 左：uni-app 前端
    L = (50, 120, 680, 890)
    panel(d, L, '移动端（uni-app + Vue 3）', 'H5 / 微信小程序 · 端口 5181', PRIMARY, (246, 250, 255), f_panel, f_sub)
    layers = [
        ('页面层（27 个页面）', ['5 个 Tab：首页 / 活动 / 发布 / 消息 / 我的', '详情、动态、聊天、教师端、管理端页面']),
        ('组件层（13 个子组件）', ['post-card / activity-card / image-grid /', 'comment-sheet / rating-stars / so-popup …']),
        ('状态层（Pinia 5 个 Store）', ['auth / feed / activity / message / ui', '登录态与业务数据跨页面共享']),
        ('请求层', ['utils/request.js：uni.request 封装', '统一注入 JWT、401 自动登出']),
    ]
    for i, (title, desc) in enumerate(layers):
        y = 236 + i * 158
        box = (82, y, 648, y + 132)
        rounded(d, box, 16, fill=(255, 255, 255), outline=(206, 219, 240), width=2)
        text_at(d, (104, y + 14), title, f_box, INK)
        for j, line in enumerate(desc):
            text_at(d, (104, y + 52 + j * 28), line, f_desc, GRAY)

    # 中：Spring Boot
    M = (830, 120, 1230, 890)
    panel(d, M, '后端 Spring Boot 4.1.2', 'Java 17 · 端口 3100', GREEN, (246, 252, 248), f_panel, f_sub)
    blocks = [
        ('Spring Security + JWT', ['无状态鉴权，请求头 Bearer 令牌', '角色：学生 / 教师 / 管理员']),
        ('Controller（11 个）', ['/api/auth /api/posts /api/activities', '/api/messages /api/notifications', '/api/admin /api/my /api/home']),
        ('Service（12 个）', ['动态、评论、点赞、收藏、活动、报名、', '评价、私信、通知、公告、上传']),
        ('Spring Data JPA', ['12 个 Entity + 12 个 Repository', 'ddl-auto=update 自动建表']),
        ('uploads/ 静态资源', ['活动封面、动态图片、公告图', 'POST /api/upload 上传']),
    ]
    for i, (title, desc) in enumerate(blocks):
        y = 232 + i * 128
        box = (860, y, 1200, y + 116)
        rounded(d, box, 14, fill=(255, 255, 255), outline=(190, 226, 202), width=2)
        text_at(d, (878, y + 10), title, font(20, True), INK)
        for j, line in enumerate(desc):
            text_at(d, (878, y + 42 + j * 24), line, font(17), GRAY)

    # 右：MySQL
    R = (1380, 120, 1780, 890)
    panel(d, R, 'MySQL 8', 'campus_community · 12 张表', ORANGE, (255, 251, 244), font(24, True), f_sub)
    tables = [
        ('users', '用户与角色'),
        ('posts / comments', '动态与评论'),
        ('likes / favorites', '点赞与收藏'),
        ('activities', '活动'),
        ('enrollments', '报名与签到'),
        ('evaluations', '活动评价'),
        ('conversations / messages', '私信会话与消息'),
        ('notifications', '系统通知'),
        ('announcements', '公告与轮播'),
    ]
    for i, (name, desc) in enumerate(tables):
        y = 234 + i * 72
        box = (1410, y, 1752, y + 58)
        rounded(d, box, 10, fill=(255, 255, 255), outline=(245, 214, 160), width=2)
        text_at(d, (1424, y + 5), name, font(18, True), INK)
        text_at(d, (1424, y + 30), desc, font(16), GRAY)

    # 连线
    arrow(d, (680, 360), (830, 360), PRIMARY, 4)
    d.rectangle([688, 322, 816, 392], fill=(255, 255, 255))
    text_at(d, (700, 326), 'HTTPS', font(20, True), PRIMARY)
    text_at(d, (700, 352), 'REST + JWT', font(16), GRAY)

    arrow(d, (1230, 560), (1380, 560), ORANGE, 4)
    d.rectangle([1240, 522, 1368, 592], fill=(255, 255, 255))
    text_at(d, (1252, 526), 'SQL', font(20, True), ORANGE)
    text_at(d, (1252, 552), 'JPA/Hibernate', font(16), GRAY)

    notes = [
        '① 前端只负责交互与展示，业务规则（报名校验、签到、审核、未读数）全部在后端；',
        '② 所有 /api/** 默认要求 Authorization: Bearer <jwt>，登录/注册除外；',
        '③ 图片统一走 /uploads/** 静态资源，前端只保存相对路径，便于换域名部署。',
    ]
    for i, note in enumerate(notes):
        text_at(d, (54, 916 + i * 32), note, font(19), GRAY)

    img.save(path)
    print('saved', path, img.size)


def draw_pages(path):
    W, H = 1640, 1150
    img = Image.new('RGB', (W, H), (255, 255, 255))
    d = ImageDraw.Draw(img)
    f_title = font(38, True)
    f_box = font(22, True)
    f_text = font(19)
    f_small = font(17)

    center_text(d, (0, 22, W, 84), '页面结构图（27 个页面 / 13 个组件 / 5 个 Store）', f_title, INK)

    root = (640, 118, 1000, 192)
    rounded(d, root, 20, fill=PRIMARY, outline=PRIMARY, width=3)
    center_text(d, root, 'campus-community-uni（uni-app 工程）', f_box, (255, 255, 255))
    center_text(d, (640, 192, 1000, 226), 'pages.json 注册 27 个页面 · tabBar 5 个入口', f_small, GRAY)

    branches = [
        {
            'title': 'Tab 页面（5）',
            'color': PRIMARY,
            'items': [
                'index/index      首页信息流',
                'activity/list    活动列表',
                'publish/publish  发布动态',
                'message/list     消息中心',
                'mine/mine        我的',
            ],
            'tag': 'tabBar：首页 / 活动 / 发布 / 消息 / 我的',
        },
        {
            'title': '社区页面（8）',
            'color': PURPLE,
            'items': [
                'post/detail      动态详情（评论弹层）',
                'topic/topic      话题与搜索',
                'user/home        个人主页',
                'user/edit        编辑资料',
                'mine/posts       我的动态',
                'mine/favorites   我的收藏',
                'notice/list      系统通知',
                'message/chat     私信聊天',
            ],
            'tag': '内容互动闭环 + 消息触达',
        },
        {
            'title': '活动页面（5）',
            'color': GREEN,
            'items': [
                'activity/detail    活动详情',
                'activity/signup    报名表单',
                'activity/signin    签到（4 位码）',
                'activity/evaluate  评价（评分+文字）',
            ],
            'tag': '活动闭环：报名 → 签到 → 评价',
        },
        {
            'title': '角色页面（8）',
            'color': ORANGE,
            'items': [
                'teacher/activity-edit   发布活动',
                'teacher/activity-manage 名单/统计',
                'admin/review            内容审核',
                'admin/notices           通知与公告',
                'admin/users             用户管理',
                'mine/enrollments        我的报名',
                'mine/evaluations        我的评价',
                'about/about             关于',
            ],
            'tag': '教师 / 管理员 / 我的子页面',
        },
    ]

    x_cols = [60, 450, 850, 1240]
    for i, branch in enumerate(branches):
        x = x_cols[i]
        top = 292
        head = (x, top, x + 320, top + 58)
        rounded(d, head, 16, fill=branch['color'], outline=branch['color'], width=2)
        center_text(d, head, branch['title'], font(20, True), (255, 255, 255))

        body_h = 30 + len(branch['items']) * 46
        body = (x, top + 58, x + 320, top + 58 + body_h)
        rounded(d, body, 14, fill=(250, 252, 255), outline=(214, 224, 240), width=2)
        for j, item in enumerate(branch['items']):
            text_at(d, (x + 14, top + 74 + j * 46), item, f_small, GRAY)

        tag_box = (x, body[3] + 12, x + 320, body[3] + 52)
        rounded(d, tag_box, 10, fill=(255, 255, 255), outline=(222, 230, 244), width=2)
        center_text(d, tag_box, branch['tag'], font(16), (110, 120, 140))

        d.line([(820, 226), (820, 258)], fill=LINE, width=3)
        d.line([(820, 258), (x + 160, 258)], fill=LINE, width=3)
        d.line([(x + 160, 258), (x + 160, top)], fill=LINE, width=3)
        d.polygon([(x + 160, top), (x + 151, top - 11), (x + 169, top - 11)], fill=LINE)

    bottom = [
        '组件层（13 个）：page-header / post-card / activity-card / image-grid / comment-sheet / rating-stars / avatar-view / stat-item',
        '                     so-icon / so-popup / so-load-more / skeleton-list / empty-state（easycom 自动注册）',
        '状态层（5 个 Store）：auth（登录态）/ feed（动态列表）/ activity（活动与报名）/ message（私信与通知）/ ui（未读徽标、提示）',
        '工具层：utils/request.js（uni.request 封装、JWT、401 自动登出）/ utils/authGuard.js（页面登录守卫）/ common/format.js / common/config.js',
    ]
    for i, line in enumerate(bottom):
        text_at(d, (60, 984 + i * 38), line, f_text, GRAY)

    img.save(path)
    print('saved', path, img.size)


def draw_loops(path):
    W, H = 1800, 820
    img = Image.new('RGB', (W, H), (255, 255, 255))
    d = ImageDraw.Draw(img)
    f_title = font(38, True)
    f_box = font(20, True)
    f_text = font(17)

    center_text(d, (0, 20, W, 82), '三条核心业务闭环', f_title, INK)

    loops = [
        {
            'title': '内容互动',
            'color': PRIMARY,
            'sub': '发动态 → 点赞/评论/收藏 → 私信作者',
            'steps': ['学生发布动态', '管理员审核', '动态进入广场', '点赞 / 评论 / 收藏', '私信作者'],
        },
        {
            'title': '活动闭环',
            'color': GREEN,
            'sub': '教师发布 → 学生报名 → 签到 → 评价',
            'steps': ['教师发布活动', '学生提交报名', '现场 4 位码签到', '获得活动积分', '评分与文字评价'],
        },
        {
            'title': '通知触达',
            'color': PINK,
            'sub': '互动/报名/审核 → 系统通知 → 红点 → 详情',
            'steps': ['触发业务事件', '写入 notifications', 'tabBar 未读红点', '消息中心查看', '跳转详情页'],
        },
    ]

    box_w = 500
    gap = 60
    start_x = (W - (box_w * 3 + gap * 2)) / 2
    for i, loop in enumerate(loops):
        x = start_x + i * (box_w + gap)
        top = 120
        head = (x, top, x + box_w, top + 76)
        rounded(d, head, 20, fill=loop['color'], outline=loop['color'], width=2)
        center_text(d, (x, top + 6, x + box_w, top + 44), loop['title'], font(26, True), (255, 255, 255))
        center_text(d, (x, top + 44, x + box_w, top + 74), loop['sub'], font(17), (245, 248, 255))

        for j, step in enumerate(loop['steps']):
            y = 236 + j * 106
            box = (x + 40, y, x + box_w - 40, y + 70)
            rounded(d, box, 14, fill=(250, 252, 255), outline=(214, 224, 240), width=2)
            center_text(d, box, step, f_box, INK)
            if j < len(loop['steps']) - 1:
                ay1 = y + 70
                ay2 = y + 106
                d.line([(x + box_w / 2, ay1), (x + box_w / 2, ay2)], fill=loop['color'], width=3)
                d.polygon([(x + box_w / 2, ay2), (x + box_w / 2 - 8, ay2 - 12), (x + box_w / 2 + 8, ay2 - 12)], fill=loop['color'])

    notes = [
        '闭环说明：三条闭环共享同一套用户体系与通知表；动态审核、活动签到、报名人数等状态变化都会写入 notifications，',
        '前端通过 tabBar 未读红点与消息中心统一触达，形成「操作—反馈—再操作」的交互循环。',
    ]
    for i, note in enumerate(notes):
        text_at(d, (60, 752 + i * 30), note, f_text, GRAY)

    img.save(path)
    print('saved', path, img.size)


if __name__ == '__main__':
    draw_architecture(os.path.join(OUT, 'dia-architecture.png'))
    draw_pages(os.path.join(OUT, 'dia-pages.png'))
    draw_loops(os.path.join(OUT, 'dia-loops.png'))
