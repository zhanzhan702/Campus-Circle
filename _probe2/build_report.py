# -*- coding: utf-8 -*-
"""基于学校模板生成期末项目报告 docx（校园圈）。

用法：
    python build_report.py            # 生成（目录页码用占位 1）
    python build_report.py pages.json # 用渲染出的页码重新生成
"""
import json
import os
import sys

from docx import Document
from docx.oxml.ns import qn
from docx.shared import Pt

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import content_part1
import content_part2
import content_part3
from report_lib import (
    BODY_FONT, INK, h2, move_body_sectpr_to_end, set_run_font, toc_entry,
)

BASE = r'D:\Code\vite\期末项目考核'
TEMPLATE = BASE + r'\课程大作业总结报告（模板）.docx'
OUT = BASE + r'\项目报告.docx'
PROJECT_TITLE = '校园圈——校园信息与活动交互平台'

TOC_ENTRIES = [
    (1, '一 需求分析'),
    (2, '1.1 项目背景与建设目标'),
    (2, '1.2 用户角色与权限'),
    (2, '1.3 功能需求清单'),
    (2, '1.4 核心业务闭环'),
    (2, '1.5 非功能需求'),
    (2, '1.6 运行环境与验收标准'),
    (1, '二 WEB前端总体设计'),
    (2, '2.1 开发环境与技术选型'),
    (2, '2.2 后端服务与数据库说明'),
    (2, '2.3 系统总体架构'),
    (2, '2.4 页面结构设计'),
    (2, '2.5 全局布局与视觉风格'),
    (1, '三 WEB前端详细设计和实现'),
    (2, '3.1 主要配置文件及说明'),
    (2, '3.2 各个页面组件'),
    (2, '3.3 子组件'),
    (2, '3.4 状态管理设计（Pinia）'),
    (2, '3.5 接口调用与异常处理'),
    (2, '3.6 动态 UI 与交互细节'),
    (1, '四 运行测试'),
    (2, '4.1 测试环境与方法'),
    (2, '4.2 功能验收矩阵'),
    (2, '4.3 各功能模块运行截图'),
    (2, '4.4 三种角色测试'),
    (2, '4.5 多端构建测试'),
    (2, '4.6 问题记录与解决'),
    (2, '4.7 测试结论'),
    (1, '五 项目总结'),
    (2, '5.1 完成情况与评分点对应'),
    (2, '5.2 不足与改进方向'),
    (2, '5.3 收获与体会'),
]


def fill_cover(doc):
    table = doc.tables[0]
    cell = table.rows[0].cells[1]
    cell.text = ''
    p = cell.paragraphs[0]
    p.alignment = 1
    # 题目较长，按语义拆成两行居中：校园圈—— / 校园信息与活动交互平台
    run = p.add_run('\u6821\u56ed\u5708\u2014\u2014')
    set_run_font(run, BODY_FONT, 15, True, INK)
    run.add_break()
    run2 = p.add_run('\u6821\u56ed\u4fe1\u606f\u4e0e\u6d3b\u52a8\u4ea4\u4e92\u5e73\u53f0')
    set_run_font(run2, BODY_FONT, 14, True, INK)


def clear_placeholders(doc):
    body = doc.element.body
    children = list(body)

    toc_index = None
    content_index = None
    sect_break = None
    for i, child in enumerate(children):
        if child.tag != qn('w:p'):
            continue
        text = ''.join(t.text or '' for t in child.findall('.//' + qn('w:t'))).strip()
        if toc_index is None and text == '目录':
            toc_index = i
        if text == '一 需求分析' and content_index is None:
            content_index = i
        pPr = child.find(qn('w:pPr'))
        if pPr is not None and pPr.find(qn('w:sectPr')) is not None:
            sect_break = child

    if toc_index is None or content_index is None or sect_break is None:
        raise RuntimeError('模板结构与预期不符：toc=%s content=%s sect=%s'
                           % (toc_index, content_index, sect_break is not None))

    for child in children[toc_index:content_index]:
        if child is sect_break:
            continue
        body.remove(child)

    for child in list(body):
        if child is sect_break:
            continue
        if child.tag == qn('w:sectPr'):
            continue
        if _is_after(body, child, sect_break):
            body.remove(child)

    return sect_break


def _is_after(body, node, ref):
    seen_ref = False
    for child in body:
        if child is ref:
            seen_ref = True
            continue
        if child is node:
            return seen_ref
    return False


def add_toc(doc, sect_break, pages):
    body = doc.element.body
    created = []

    p = doc.add_paragraph()
    p.alignment = 1
    p.paragraph_format.page_break_before = True
    p.paragraph_format.space_before = Pt(24)
    p.paragraph_format.space_after = Pt(18)
    run = p.add_run('目  录')
    set_run_font(run, '黑体', 18, True, INK)
    created.append(p)

    for level, text in TOC_ENTRIES:
        page = pages.get(text, '')
        created.append(toc_entry(doc, text, page, level=level))

    for p in created:
        body.remove(p._p)
        sect_break.addprevious(p._p)


def drop_doc_grid(doc):
    for section in doc.sections:
        sectPr = section._sectPr
        grid = sectPr.find(qn('w:docGrid'))
        if grid is not None:
            sectPr.remove(grid)


def apply_school_name(doc):
    """Keep the school name edited in the submitted report when regenerating."""
    for p in doc.paragraphs:
        if '闽江学院计算机与大数据学院' in p.text:
            for run in p.runs:
                run.text = run.text.replace('闽江学院计算机与大数据学院', '闽江大学计算机与大数据学院')
            if '闽江学院计算机与大数据学院' in p.text:
                p.text = p.text.replace('闽江学院计算机与大数据学院', '闽江大学计算机与大数据学院')


def build(pages):
    doc = Document(TEMPLATE)
    drop_doc_grid(doc)
    fill_cover(doc)
    apply_school_name(doc)
    sect_break = clear_placeholders(doc)
    add_toc(doc, sect_break, pages)

    content_part1.build(doc)
    content_part2.build(doc)
    content_part3.build(doc)

    move_body_sectpr_to_end(doc)
    doc.save(OUT)
    print('saved:', OUT)


if __name__ == '__main__':
    pages = {}
    if len(sys.argv) > 1 and os.path.exists(sys.argv[1]):
        with open(sys.argv[1], 'r', encoding='utf-8') as f:
            pages = json.load(f)
        print('使用页码文件:', sys.argv[1], len(pages), '项')
    build(pages)
