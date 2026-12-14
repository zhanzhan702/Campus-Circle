# -*- coding: utf-8 -*-
"""从渲染后的 PDF 中提取各级标题所在页码，生成 pages.json（用于目录页码）。"""
import json
import os
import re
import sys

import pymupdf

BASE = r'D:\Code\vite\期末项目考核'
PDF = BASE + r'\项目报告.pdf'

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_report import TOC_ENTRIES  # noqa: E402

CONTENT_START = 1  # 正文第一页在 PDF 中的 0-based 序号（封面=0 目录=1 正文=2）


def norm(text):
    return re.sub(r'\s+', '', text)


def main():
    doc = pymupdf.open(PDF)
    page_texts = [norm(doc[i].get_text()) for i in range(doc.page_count)]
    # 找到正文第一页：包含「一需求分析」且不是目录页
    start = None
    for i in range(2, doc.page_count):
        if norm('一 需求分析') in page_texts[i]:
            start = i
            break
    if start is None:
        raise RuntimeError('未找到正文起始页')
    print('正文起始 PDF 页(0-based):', start, '共', doc.page_count, '页')

    pages = {}
    cursor = start
    for level, text in TOC_ENTRIES:
        needle = norm(text)
        found = None
        for i in range(cursor, doc.page_count):
            if needle in page_texts[i]:
                found = i
                break
        if found is None:
            print('WARN 未找到标题:', text)
            continue
        pages[text] = found - start + 1
        cursor = found
        print('%-32s -> %s' % (text, pages[text]))

    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pages.json')
    with open(out, 'w', encoding='utf-8') as f:
        json.dump(pages, f, ensure_ascii=False, indent=2)
    print('saved', out, len(pages), '项')


if __name__ == '__main__':
    main()
