# 生成活动封面图 / 首页轮播图（居中排版，便于列表小图裁切）
import os
import random
from PIL import Image, ImageDraw, ImageFont

OUT = r'D:\Code\vite\期末项目考核\campus-server\uploads'
os.makedirs(OUT, exist_ok=True)

FONT_DIR = r'C:\Windows\Fonts'
REG = FONT_DIR + r'\msyh.ttc'
BOLD = FONT_DIR + r'\msyhbd.ttc'

W, H = 750, 420

PALETTES = [
    ((47, 111, 237), (108, 166, 255)),
    ((124, 58, 237), (186, 130, 255)),
    ((13, 148, 136), (72, 210, 190)),
    ((234, 88, 12), (255, 158, 84)),
    ((22, 163, 74), (110, 220, 150)),
    ((219, 39, 119), (255, 138, 190)),
    ((2, 132, 199), (96, 190, 240)),
    ((180, 83, 9), (240, 170, 90)),
]


def font(size, bold=True):
    return ImageFont.truetype(BOLD if bold else REG, size)


def gradient_bg(palette):
    img = Image.new('RGBA', (W, H), palette[0] + (255,))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / H
        r = int(palette[0][0] + (palette[1][0] - palette[0][0]) * t)
        g = int(palette[0][1] + (palette[1][1] - palette[0][1]) * t)
        b = int(palette[0][2] + (palette[1][2] - palette[0][2]) * t)
        d.line([(0, y), (W, y)], fill=(r, g, b, 255))
    return img


def draw_deco(img, seed):
    rnd = random.Random(seed)
    overlay = Image.new('RGBA', img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    for _ in range(4):
        x = rnd.randint(-80, W)
        y = rnd.randint(-60, H)
        r = rnd.randint(60, 180)
        d.ellipse([x, y, x + r, y + r], fill=(255, 255, 255, 26))
    return Image.alpha_composite(img, overlay)


def wrap_text(d, text, f, max_width):
    lines, cur = [], ''
    for ch in text:
        if d.textlength(cur + ch, font=f) <= max_width:
            cur += ch
        else:
            lines.append(cur)
            cur = ch
    if cur:
        lines.append(cur)
    return lines


def center_text(d, y, text, f, fill):
    w = d.textlength(text, font=f)
    d.text(((W - w) / 2, y), text, font=f, fill=fill)


def make_cover(path, title, category, subtitle, palette_index, seed):
    palette = PALETTES[palette_index % len(PALETTES)]
    img = gradient_bg(palette)
    img = draw_deco(img, seed)
    d = ImageDraw.Draw(img)

    # 顶部居中分类标签
    tag_f = font(24)
    tw = d.textlength(category, font=tag_f)
    tag_w = tw + 40
    d.rounded_rectangle([(W - tag_w) / 2, 48, (W + tag_w) / 2, 94], radius=23, fill=(255, 255, 255, 232))
    d.text(((W - tw) / 2, 57), category, font=tag_f, fill=palette[0])

    # 中间标题（自动换行、居中）
    title_f = font(58)
    lines = wrap_text(d, title, title_f, W - 140)
    total_h = len(lines) * 74
    y = (H - total_h) / 2 + 16
    for line in lines[:2]:
        center_text(d, y, line, title_f, (255, 255, 255))
        y += 74

    # 副标题
    sub_f = font(25, False)
    center_text(d, y + 8, subtitle, sub_f, (232, 240, 255))

    # 底部装饰小圆点
    for i in range(5):
        cx = W / 2 - 52 + i * 26
        d.ellipse([cx, H - 62, cx + 10, H - 52], fill=(255, 255, 255, 150))
    img.convert('RGB').save(path, quality=90)


def make_banner(path, title, subtitle, palette_index):
    W2, H2 = 750, 330
    palette = PALETTES[palette_index % len(PALETTES)]
    img = Image.new('RGBA', (W2, H2), palette[0] + (255,))
    d = ImageDraw.Draw(img)
    for y in range(H2):
        t = y / H2
        r = int(palette[0][0] + (palette[1][0] - palette[0][0]) * t)
        g = int(palette[0][1] + (palette[1][1] - palette[0][1]) * t)
        b = int(palette[0][2] + (palette[1][2] - palette[0][2]) * t)
        d.line([(0, y), (W2, y)], fill=(r, g, b, 255))
    img = draw_deco(img, palette_index * 7 + 3)
    d = ImageDraw.Draw(img)
    d.text((48, 92), title, font=font(52), fill=(255, 255, 255))
    d.text((50, 172), subtitle, font=font(26, False), fill=(235, 242, 255))
    d.rounded_rectangle([48, 234, 188, 286], radius=26, fill=(255, 255, 255))
    d.text((80, 246), '查看详情', font=font(24), fill=palette[0])
    img.convert('RGB').save(path, quality=90)


COVERS = [
    ('cover-01.jpg', '迎新志愿者招募', '志愿服务', '一起做有温度的事'),
    ('cover-02.jpg', '校园歌手大赛', '文体活动', '唱响青春舞台'),
    ('cover-03.jpg', '大模型与智能体前沿讲座', '学术讲座', '前沿技术分享'),
    ('cover-04.jpg', '春季校园植树劳动实践', '劳动教育', '亲手种下春天'),
    ('cover-05.jpg', '情绪管理与压力调节工作坊', '心理健康', '学会与自己相处'),
    ('cover-06.jpg', '程序设计竞赛校赛', '学术讲座', '以赛促学'),
    ('cover-07.jpg', '社团招新嘉年华', '社团风采', '总有一个适合你'),
    ('cover-08.jpg', '乡村支教志愿服务', '志愿服务', '用一节课点亮世界'),
    ('cover-09.jpg', '新生篮球联赛', '文体活动', '赛出青春风采'),
    ('cover-10.jpg', '反诈宣传进校园', '思想引领', '守护校园安全'),
    ('cover-11.jpg', '图书馆整理志愿服务', '志愿服务', '书香校园'),
    ('cover-12.jpg', '职业规划与求职沙龙', '实践实习', '求职不迷茫'),
    ('cover-13.jpg', '校园摄影大赛', '社团风采', '光影校园'),
    ('cover-14.jpg', '大学生心理健康讲座', '心理健康', '关爱心灵'),
    ('cover-15.jpg', '社区助老志愿服务', '志愿服务', '温暖社区'),
    ('cover-16.jpg', '创新创业训练营', '实践实习', '从 0 到 1'),
    ('cover-17.jpg', '校园马拉松健康跑', '文体活动', '健康校园'),
]

for i, (name, title, cat, sub) in enumerate(COVERS):
    make_cover(os.path.join(OUT, name), title, cat, sub, i, i * 13 + 5)
    print('cover:', name)

BANNERS = [
    ('banner-1.jpg', '校园活动汇', '发现精彩校园生活', 0),
    ('banner-2.jpg', '志愿服务季', '一起做有温度的事', 4),
    ('banner-3.jpg', '社团招新', '总有一个社团适合你', 1),
]
for name, title, sub, idx in BANNERS:
    make_banner(os.path.join(OUT, name), title, sub, idx)
    print('banner:', name)

print('done ->', OUT)
