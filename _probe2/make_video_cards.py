# 生成演示视频的片头 / 片尾卡片（与录屏同尺寸 780x1688）
from PIL import Image, ImageDraw, ImageFont

W, H = 780, 1688
FONT_DIR = r'C:\Windows\Fonts'
REG = FONT_DIR + r'\msyh.ttc'
BOLD = FONT_DIR + r'\msyhbd.ttc'


def f(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size)


def center(d, y, text, font, fill):
    box = d.textbbox((0, 0), text, font=font)
    w = box[2] - box[0]
    d.text(((W - w) / 2, y), text, font=font, fill=fill)


def gradient():
    img = Image.new('RGB', (W, H), (59, 110, 246))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / H
        r = int(59 + (138 - 59) * t)
        g = int(110 + (180 - 110) * t)
        b = int(246 + (255 - 246) * t)
        d.line([(0, y), (W, y)], fill=(r, g, b))
    return img, d


def deco(img):
    overlay = Image.new('RGBA', img.size, (255, 255, 255, 0))
    d = ImageDraw.Draw(overlay)
    d.ellipse([W - 260, -120, W + 120, 260], fill=(255, 255, 255, 34))
    d.ellipse([-140, 380, 180, 700], fill=(255, 255, 255, 26))
    d.ellipse([W - 180, H - 520, W + 160, H - 180], fill=(255, 255, 255, 22))
    base = img.convert('RGBA')
    return Image.alpha_composite(base, overlay).convert('RGB')


def title_card(path):
    img, d = gradient()
    img = deco(img)
    d = ImageDraw.Draw(img)

    # 圆圈 logo
    d.rounded_rectangle([300, 520, 480, 700], radius=52, fill=(255, 255, 255, 235))
    box = d.textbbox((0, 0), '圈', font=f(96, True))
    d.text(((W - (box[2] - box[0])) / 2, 560), '圈', font=f(96, True), fill=(59, 110, 246))

    center(d, 780, '校园圈', f(76, True), (255, 255, 255))
    center(d, 890, '校园信息与活动交互平台 · 期末项目演示', f(28), (235, 243, 255))
    center(d, 1030, 'uni-app + Vue 3 + Pinia + Vite 5', f(26), (224, 236, 255))
    center(d, 1080, 'Spring Boot 4.1.2 + MySQL 8 + JWT', f(26), (224, 236, 255))
    center(d, 1240, '《前端全栈开发技术》期末项目', f(30, True), (255, 255, 255))
    center(d, 1310, '傅展鹏  3242508217', f(28), (235, 243, 255))
    center(d, 1520, '2026 年 12 月', f(24), (214, 230, 255))
    img.save(path, quality=92)


def end_card(path):
    img, d = gradient()
    img = deco(img)
    d = ImageDraw.Draw(img)
    center(d, 560, '演示结束', f(66, True), (255, 255, 255))
    center(d, 680, '感谢观看', f(38), (238, 245, 255))
    center(d, 830, '运行方式：', f(28, True), (255, 255, 255))
    center(d, 880, '后端  java -jar campus-server.jar', f(24), (228, 239, 255))
    center(d, 925, '前端  npm run dev:h5', f(24), (228, 239, 255))
    center(d, 970, '访问  http://localhost:5181', f(24), (228, 239, 255))
    center(d, 1130, '27 个页面 · 13 个自研组件 · 5 个 Pinia store', f(26), (255, 255, 255))
    center(d, 1185, '三条闭环：内容互动 / 活动报名 / 通知触达', f(26), (255, 255, 255))
    center(d, 1330, '《前端全栈开发技术》期末项目', f(26), (235, 243, 255))
    center(d, 1520, '2026 年 12 月', f(24), (214, 230, 255))
    img.save(path, quality=92)


if __name__ == '__main__':
    base = r'D:\Code\vite\期末项目考核\_video'
    import os
    os.makedirs(base, exist_ok=True)
    title_card(os.path.join(base, 'title.jpg'))
    end_card(os.path.join(base, 'end.jpg'))
    print('cards saved to', base)
