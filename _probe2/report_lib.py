# -*- coding: utf-8 -*-
"""报告构建工具：基于模板 docx 写入章节、表格、代码块、图片。"""
from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING, WD_TAB_ALIGNMENT, WD_TAB_LEADER
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

BODY_FONT = '宋体'
HEAD_FONT = '黑体'
CODE_FONT = 'Consolas'

INK = RGBColor(0x1F, 0x24, 0x30)
GRAY = RGBColor(0x5B, 0x65, 0x77)


def set_run_font(run, name=BODY_FONT, size=12, bold=False, color=None):
    run.font.name = name
    run.font.size = Pt(size)
    run.bold = bold
    if color is not None:
        run.font.color.rgb = color
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts')
        rPr.append(rFonts)
    rFonts.set(qn('w:ascii'), name)
    rFonts.set(qn('w:hAnsi'), name)
    rFonts.set(qn('w:eastAsia'), name)


def shade(element, hex_color):
    shd = OxmlElement('w:shd')
    shd.set(qn('w:val'), 'clear')
    shd.set(qn('w:color'), 'auto')
    shd.set(qn('w:fill'), hex_color)
    element.append(shd)


def paragraph_shading(paragraph, hex_color):
    pPr = paragraph._p.get_or_add_pPr()
    for old in pPr.findall(qn('w:shd')):
        pPr.remove(old)
    shd = OxmlElement('w:shd')
    shd.set(qn('w:val'), 'clear')
    shd.set(qn('w:color'), 'auto')
    shd.set(qn('w:fill'), hex_color)
    after = ('w:tabs', 'w:suppressAutoHyphens', 'w:kinsoku', 'w:wordWrap', 'w:overflowPunct',
             'w:topLinePunct', 'w:autoSpaceDE', 'w:autoSpaceDN', 'w:bidi', 'w:adjustRightInd',
             'w:snapToGrid', 'w:spacing', 'w:ind', 'w:contextualSpacing', 'w:jc')
    anchor = None
    for child in pPr:
        if child.tag in [qn(tag) for tag in after]:
            anchor = child
            break
    if anchor is not None:
        anchor.addprevious(shd)
    else:
        pPr.append(shd)


# pPr 中位于 snapToGrid 之后的元素（用于把 snapToGrid 插到正确位置）
_AFTER_SNAP = (
    'w:spacing', 'w:ind', 'w:contextualSpacing', 'w:mirrorIndents', 'w:suppressOverlap',
    'w:jc', 'w:textDirection', 'w:textAlignment', 'w:textboxTightWrap', 'w:outlineLvl',
    'w:divId', 'w:cnfStyle', 'w:rPr', 'w:sectPr', 'w:pPrChange',
)


def no_grid_snap(paragraph):
    """关闭「对齐到文档网格」，避免中文文档网格把行距放大 2～3 倍。"""
    pPr = paragraph._p.get_or_add_pPr()
    for old in pPr.findall(qn('w:snapToGrid')):
        pPr.remove(old)
    el = OxmlElement('w:snapToGrid')
    el.set(qn('w:val'), '0')
    anchor = None
    for child in pPr:
        if child.tag in [qn(tag) for tag in _AFTER_SNAP]:
            anchor = child
            break
    if anchor is not None:
        anchor.addprevious(el)
    else:
        pPr.append(el)


def para(doc, text='', size=12, bold=False, font=BODY_FONT, align='justify',
         first_indent=True, line=1.5, before=0, after=0, color=None):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(before)
    pf.space_after = Pt(after)
    pf.line_spacing = line
    if first_indent:
        pf.first_line_indent = Pt(size * 2)  # 首行缩进两字符
    p.alignment = {
        'justify': WD_ALIGN_PARAGRAPH.JUSTIFY,
        'left': WD_ALIGN_PARAGRAPH.LEFT,
        'center': WD_ALIGN_PARAGRAPH.CENTER,
        'right': WD_ALIGN_PARAGRAPH.RIGHT,
    }[align]
    no_grid_snap(p)
    if text:
        run = p.add_run(text)
        set_run_font(run, font, size, bold, color)
    return p


def h1(doc, text):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(18)
    pf.space_after = Pt(12)
    pf.line_spacing = 1.4
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    no_grid_snap(p)
    run = p.add_run(text)
    set_run_font(run, HEAD_FONT, 16, True, INK)
    # 保留带大纲级别的标题信息，便于 Word 导航窗格使用
    pPr = p._p.get_or_add_pPr()
    outline = OxmlElement('w:outlineLvl')
    outline.set(qn('w:val'), '0')
    pPr.append(outline)
    return p


def h2(doc, text):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(12)
    pf.space_after = Pt(6)
    pf.line_spacing = 1.4
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    no_grid_snap(p)
    run = p.add_run(text)
    set_run_font(run, HEAD_FONT, 14, True, INK)
    pPr = p._p.get_or_add_pPr()
    outline = OxmlElement('w:outlineLvl')
    outline.set(qn('w:val'), '1')
    pPr.append(outline)
    return p


def h3(doc, text):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(8)
    pf.space_after = Pt(4)
    pf.line_spacing = 1.4
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    no_grid_snap(p)
    run = p.add_run(text)
    set_run_font(run, HEAD_FONT, 12, True, INK)
    pPr = p._p.get_or_add_pPr()
    outline = OxmlElement('w:outlineLvl')
    outline.set(qn('w:val'), '2')
    pPr.append(outline)
    return p


def code_block(doc, code, size=8.5, font=CODE_FONT):
    """等宽字体代码块：整块一个段落、行间用软回车、浅灰底、单倍行距。"""
    lines = code.strip('\n').split('\n')
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(4)
    pf.space_after = Pt(6)
    pf.line_spacing = 1.0
    pf.left_indent = Cm(0.5)
    pf.right_indent = Cm(0.2)
    pf.first_line_indent = Pt(0)
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    no_grid_snap(p)
    pf.keep_together = True
    paragraph_shading(p, 'F5F7FA')
    for index, line in enumerate(lines):
        if index > 0:
            br_run = p.add_run()
            br = OxmlElement('w:br')
            br_run._r.append(br)
        run = p.add_run(line if line else ' ')
        set_run_font(run, font, size, False, RGBColor(0x24, 0x2A, 0x36))


def caption(doc, text, before=False, size=10.5):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(6 if before else 2)
    pf.space_after = Pt(2 if before else 8)
    pf.line_spacing = 1.0
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    no_grid_snap(p)
    run = p.add_run(text)
    set_run_font(run, BODY_FONT, size, False, RGBColor(0x33, 0x3A, 0x46))
    if before:
        pf.keep_with_next = True
    return p


def set_cell(cell, text, bold=False, size=10, align='center', font=BODY_FONT):
    cell.text = ''
    p = cell.paragraphs[0]
    p.alignment = {
        'center': WD_ALIGN_PARAGRAPH.CENTER,
        'left': WD_ALIGN_PARAGRAPH.LEFT,
    }[align]
    pf = p.paragraph_format
    pf.space_before = Pt(2)
    pf.space_after = Pt(2)
    pf.line_spacing = 1.0
    no_grid_snap(p)
    run = p.add_run(str(text))
    set_run_font(run, font, size, bold, INK)


def apply_table_borders(tbl, color='AAB3C2', size='6'):
    """给表格加细边框（模板里没有 Table Grid 样式，直接写 tblBorders）。"""
    tblPr = tbl._tbl.tblPr
    borders = OxmlElement('w:tblBorders')
    for edge in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        el = OxmlElement('w:' + edge)
        el.set(qn('w:val'), 'single')
        el.set(qn('w:sz'), size)
        el.set(qn('w:space'), '0')
        el.set(qn('w:color'), color)
        borders.append(el)
    tblPr.append(borders)


def table(doc, headers, rows, widths=None, size=10, title=None, aligns=None):
    """插入细边框表格（表头灰底），标题写在表格上方。"""
    if title:
        caption(doc, title, before=True)
    tbl = doc.add_table(rows=1 + len(rows), cols=len(headers))
    try:
        tbl.style = 'Table Grid'
    except KeyError:
        apply_table_borders(tbl)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    # 表头：跨页重复 + 灰底
    for i, head in enumerate(headers):
        cell = tbl.rows[0].cells[i]
        set_cell(cell, head, bold=True, size=size)
        shade(cell._tc.get_or_add_tcPr(), 'EDF1F7')
    trPr = tbl.rows[0]._tr.get_or_add_trPr()
    tbl_header = OxmlElement('w:tblHeader')
    tbl_header.set(qn('w:val'), 'true')
    trPr.append(tbl_header)
    # 数据行
    for r, row in enumerate(rows):
        for c, value in enumerate(row):
            align = 'center'
            if aligns and c < len(aligns):
                align = aligns[c]
            set_cell(tbl.rows[r + 1].cells[c], value, size=size, align=align)
    # 行内不允许跨页断开，避免一行被切成两页\n    for row in tbl.rows:\n        trPr = row._tr.get_or_add_trPr()\n        cant = OxmlElement('w:cantSplit')\n        cant.set(qn('w:val'), 'true')\n        trPr.append(cant)\n    # 列宽（总宽不超过可用版面 15.8cm）
    if widths:
        total = sum(widths)
        if total > 15.8:
            widths = [w * 15.8 / total for w in widths]
        for r in tbl.rows:
            for i, cell in enumerate(r.cells):
                if i < len(widths):
                    cell.width = Cm(widths[i])
    for row in tbl.rows:
        for i, cell in enumerate(row.cells):
            cell.vertical_alignment = 1  # middle
    # 表后留白
    spacer = doc.add_paragraph()
    spacer.paragraph_format.space_before = Pt(0)
    spacer.paragraph_format.space_after = Pt(4)
    spacer.paragraph_format.line_spacing = 0.6
    return tbl


def figure(doc, path, title, width_cm=6.0):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    run = p.add_run()
    run.add_picture(path, width=Cm(width_cm))
    caption(doc, title)


def toc_entry(doc, text, page, level=1, right_cm=16.0):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(5 if level == 1 else 0)
    pf.space_after = Pt(0)
    pf.line_spacing = 1.0
    pf.left_indent = Cm(0 if level == 1 else 0.85)
    pf.first_line_indent = Pt(0)
    pf.tab_stops.add_tab_stop(Cm(right_cm), WD_TAB_ALIGNMENT.RIGHT, WD_TAB_LEADER.DOTS)
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    no_grid_snap(p)
    run = p.add_run(text)
    set_run_font(run, HEAD_FONT if level == 1 else BODY_FONT, 12, level == 1, INK)
    run2 = p.add_run('\t' + str(page))
    set_run_font(run2, BODY_FONT, 12, False, INK)
    return p


def add_page_break(doc):
    p = doc.add_paragraph()
    run = p.add_run()
    br = OxmlElement('w:br')
    br.set(qn('w:type'), 'page')
    run._r.append(br)
    return p


def move_body_sectpr_to_end(doc):
    body = doc.element.body
    sect = body.find(qn('w:sectPr'))
    if sect is not None:
        body.remove(sect)
        body.append(sect)


def delete_body_children(doc, start_index, end_index=None):
    """删除 body 中 [start, end] 区间的子元素（end 不含），返回删除数量。"""
    body = doc.element.body
    children = list(body)
    end = len(children) if end_index is None else end_index
    count = 0
    for child in children[start_index:end]:
        body.remove(child)
        count += 1
    return count
