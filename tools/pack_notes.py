#!/usr/bin/env python3
"""Packs the Keelson notes into app/src/main/assets/notes/.

Input: the book folders in <RPSC-Programmer>/Notes-Source, each with its built book HTML (one <section class="chapter">
per chapter), book.json (chapter descriptions) and diagrams. Output:
  index.tsv             subjectCode, key, chapterNo, title, type, topics, description (one row per chapter)
  book.css              the books' stylesheet followed by tools/notes_screen.css (phone-screen overrides)
  dark.css              the colours of the dark look (tools/notes_dark.css)
  <code>/theme.css      the subject's colour theme (:root variables)
  <code>/NN.html        one chapter
  <code>/diagrams/*.svg the chapters' diagrams

Run: python3 tools/pack_notes.py
"""
import json
import pathlib
import re
import shutil
import sys
import unicodedata

from pack_bank import SRC, TOPICS

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE.parent / 'app/src/main/assets/notes'
# subject code -> (book folder, topic codes of each chapter in order)
BOOKS = {'dbms': ('01-DBMS', [[f'DB{n}'] for n in range(1, 13)]),
         'net': ('02-Networks', [[f'NW{n}'] for n in range(1, 11)]),
         'sad': ('03-SAD', [[f'SA{n}'] for n in range(1, 11)]),
         'prog': ('04-Programming', [[f'PR{n}'] for n in range(1, 11)]),
         'spm': ('05-SPM', [[f'PM{n}'] for n in range(1, 8)]),
         'reason': ('06-Reasoning', [['RE'], ['RE'], ['RE'], ['RE'], ['NA'], ['NA'], ['DI'], ['DS']]),
         'gk': ('07-GK', [['GKI'], ['GKI'], ['GKI'], ['GKI'], ['CAI'], ['CAI'], ['RJ'], ['RJ'], ['RJ'], ['RJ'], ['RJC'], ['RJC']])}

SECTION = re.compile(r'<section class="chapter"[^>]*>(.*?)</section>', re.S)
THEME = re.compile(r':root\{--primary:[^}]*\}')
FIGURE_LABEL = re.compile(r'figcaption::before \{ content: "[^"]*"; \} /\* figure label \*/')  # word before a caption, per book language
IMAGE = re.compile(r'<img src="diagrams/([^"/]+\.svg)"')


def text_of(html):
    return unicodedata.normalize('NFC', re.sub(r'\s+', ' ', re.sub(r'<[^>]+>', '', html)).strip())


def pack_book(code):
    """Writes one subject's folder; returns (index rows, stylesheet without the theme)."""
    name, topics = BOOKS[code]
    folder = SRC / 'Notes-Source' / name
    book = json.loads((folder / 'book.json').read_text(encoding='utf-8'))
    html = (folder / (book['output_name'] + '.html')).read_text(encoding='utf-8')
    style = re.search(r'<style[^>]*>(.*?)</style>', html, re.S).group(1)
    sections = SECTION.findall(html)
    if not len(sections) == len(book['chapters']) == len(topics):
        sys.exit(f"{code}: {len(sections)} sections, {len(book['chapters'])} descriptions, {len(topics)} topic lists")
    out = OUT / code
    (out / 'diagrams').mkdir(parents=True)
    themes, labels = THEME.findall(style), FIGURE_LABEL.findall(style)
    (out / 'theme.css').write_text(''.join(x + '\n' for x in themes[-1:] + labels[-1:]) or '\n', encoding='utf-8')
    for image in set(IMAGE.findall(html)):
        shutil.copyfile(folder / 'diagrams' / image, out / 'diagrams' / image)
    rows = []
    for number, (section, description, codes) in enumerate(zip(sections, book['chapters'].values(), topics), 1):
        wide = re.sub(r'<table>', '<div class="tw"><table>', section).replace('</table>', '</table></div>')
        (out / f'{number:02d}.html').write_text(wide.strip() + '\n', encoding='utf-8')
        title = text_of(re.search(r'<h1[^>]*>(.*?)</h1>', section, re.S).group(1))
        rows.append([code, f'{code}/{number:02d}', str(number), title, 'notes', ';'.join(TOPICS[t] for t in codes), description])
    return rows, FIGURE_LABEL.sub('', THEME.sub('', style)).strip()


def main():
    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True)
    rows, css = [], ''
    for code in BOOKS:
        book_rows, css = pack_book(code)
        rows += book_rows
    screen = (HERE / 'notes_screen.css').read_text(encoding='utf-8')
    (OUT / 'book.css').write_text(css + '\n\n' + screen, encoding='utf-8')
    shutil.copyfile(HERE / 'notes_dark.css', OUT / 'dark.css')
    (OUT / 'index.tsv').write_text(''.join('\t'.join(r) + '\n' for r in rows), encoding='utf-8')
    print(len(rows), 'chapters,', len(list(OUT.glob('*/diagrams/*.svg'))), 'diagrams')


if __name__ == '__main__':
    main()
