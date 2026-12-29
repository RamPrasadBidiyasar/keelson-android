"""Packs the Keelson questions into app/src/main/assets: bank.tsv and papers.tsv.

Reads, from the RPSC-Programmer folder, Questions/<subject>.json (practice), Questions/past/<subject>.json (real past
questions), Questions/mock/<subject>.json (mock questions) and Questions/mock/papers.json (the 45 mock papers).

bank.tsv has one line per question, 14 tab-separated fields in this order:
id, set, paper, q_no, subject_code, topic, format, level, question, options, right, back, explanation, note
  set       practice, past, mock, retired or cards; mock questions appear only in their mock paper, never in practice;
            a retired question is a mock question that was replaced in its paper (see retired_lines)
  paper     id of the subject test or mock paper the question belongs to (see papers.tsv), empty when it is in none
  q_no      number in the official paper, or place in the mock paper; 0 for practice
  options   joined with U+001F; empty for a flashcard
  right     indexes of the right options joined with ","; empty for a flashcard, or when no option is right
  back      a flashcard's answer, or the source line of a past or mock question
Inside text, a tab becomes U+001D and a newline becomes the two characters backslash-n.

papers.tsv has one line per test, 6 fields: id, title, exam (both, programmer or acp), minutes, extra_minutes, questions
  extra_minutes  10 for a whole paper (a mock or a full past paper), in which only circle E may be filled; else 0
  questions      ids joined with U+001F for a full past paper, whose questions also belong to its subject tests;
                 empty when the questions are those whose paper field names the test

Run: python3 tools/pack_bank.py
"""
import json
import pathlib
import re
import sys
import unicodedata

HERE = pathlib.Path(__file__).resolve().parent
SRC = pathlib.Path('/Users/B0296099/Documents/Learning/RPSC-Programmer')
ASSETS = HERE.parent / 'app/src/main/assets'
US = '\u001f'

# file name -> (subject code in the app, prefix of its topic codes, name used in test titles)
SUBJECTS = {'dbms': ('dbms', 'DB', 'DBMS'), 'networks': ('net', 'NW', 'Networks'),
            'sad': ('sad', 'SA', 'System analysis'), 'programming': ('prog', 'PR', 'Programming'),
            'spm': ('spm', 'PM', 'Project management'), 'reasoning': ('reason', 'RS', 'Reasoning'),
            'gk': ('gk', 'GK', 'GK')}
# a subject whose topics have several prefixes; its own prefix then names only its tests
TOPIC_PREFIXES = {'RS': ('RE', 'NA', 'DI', 'DS'), 'GK': ('GKI', 'CAI', 'RJ', 'RJC')}
# topic code -> name shown in the app; a name is saved with the learner's progress, so do not change it later
TOPICS = {
    'DB1': 'DBMS basics and three levels', 'DB2': 'ER model', 'DB3': 'Relational model and keys',
    'DB4': 'Relational algebra and calculus', 'DB5': 'Functional dependencies and normalisation',
    'DB6': 'SQL', 'DB7': 'Views, triggers and embedded SQL', 'DB8': 'Files, indexing and hashing',
    'DB9': 'Query processing and optimisation', 'DB10': 'Transactions and concurrency', 'DB11': 'Recovery',
    'DB12': 'Object, client/server and distributed databases',
    'NW1': 'Layers, topologies and switching', 'NW2': 'Physical layer', 'NW3': 'Data link: errors and ARQ',
    'NW4': 'ALOHA, Ethernet and Wi-Fi', 'NW5': 'Bridges, spanning tree and routing', 'NW6': 'IP addressing and subnetting',
    'NW7': 'TCP, UDP and congestion', 'NW8': 'DNS and application protocols', 'NW9': 'Firewalls and security',
    'NW10': 'Network management and WAN',
    'SA1': 'Systems and the analyst', 'SA2': 'SDLC and process models', 'SA3': 'Feasibility and requirements',
    'SA4': 'DFD, decision tables and tools', 'SA5': 'Input, output, codes and forms', 'SA6': 'Design, cohesion and coupling',
    'SA7': 'Object-oriented design and UML', 'SA8': 'Coding, documentation and conversion', 'SA9': 'Testing and verification',
    'SA10': 'Software maintenance',
    'PR1': 'Java platform and bytecode', 'PR2': 'Object-oriented ideas', 'PR3': 'Types, operators and control flow',
    'PR4': 'Classes, inheritance and interfaces', 'PR5': 'Exceptions and threads', 'PR6': 'Files, streams and console',
    'PR7': 'Arrays, strings and collections', 'PR8': 'JSP and servlets', 'PR9': 'Applets, RMI and JDBC',
    'PR10': '.NET, C# and visual programming',
    'PM1': 'People, teams and W5HH', 'PM2': 'Metrics and function points', 'PM3': 'Planning, estimation and COCOMO',
    'PM4': 'Risk management', 'PM5': 'Scheduling and earned value', 'PM6': 'Quality assurance, ISO and CMM',
    'PM7': 'Configuration management',
    'RE': 'Logical and analytical reasoning', 'NA': 'Numerical ability', 'DI': 'Data interpretation', 'DS': 'Data sufficiency',
    'GKI': 'India: history, polity, economy, science', 'CAI': 'Current affairs: India and world',
    'RJ': 'Rajasthan: history, culture, geography', 'RJC': 'Rajasthan current affairs'}
FORMATS = {'D': 'direct', 'N': 'exception', 'S': 'statements', 'M': 'match', 'A': 'assertion', 'C': 'worked'}
LEVELS = {'E': 1, 'M': 2, 'H': 3}
SECONDS_PER_QUESTION = 72      # 100 questions in 2 hours
MIN_TEST = 10                  # fewer questions of a subject than this in a paper do not make a test
PAPER_MINUTES, EXTRA_MINUTES = 120, 10   # a whole paper, then the time for circle E on blank questions
MOCK_KINDS = ('p1', 'prog_p2', 'acp_p2')  # order of the papers of one mock in the list

NOT_A_CARD = re.compile(r'\b(which|following|statement|correct|option|except|not)\b|```|\d{3}', re.I)
NOT_A_CARD_HINDI = re.compile('निम्नलिखित|कथन|नहीं|मिलान|विकल्प|युग्म')  # \b does not work between Devanagari letters
MAX_FRONT, MAX_BACK = 130, 110


def clean(value):
    text = unicodedata.normalize('NFC', '' if value is None else str(value))
    return text.replace('\t', '\u001d').replace('\r', '').replace('\n', '\\n')


def packed(fields):
    return '\t'.join(US.join(clean(x) for x in f) if isinstance(f, list) else clean(f) for f in fields)


def past_format(text):
    """Past questions have no kind of their own, so it is read from their words."""
    if 'Assertion (A)' in text:
        return 'assertion'
    if re.search(r'Column[ -]I\b|सूची-I\b', text):
        return 'match'
    if re.search(r'^\(?(i|I|a|A)\)|^कथन', text, re.M):
        return 'statements'
    last = text.split('\n')[-1]
    if re.search(r'\b(NOT|not|INCORRECT|incorrect|invalid|cannot|false|FALSE)\b', last) or 'नहीं' in last:
        return 'exception'
    return 'worked' if '```' in text else 'direct'


def is_card(q):
    return (q['kind'] == 'D' and q['level'] < 3 and '\n' not in q['q'] and len(q['q']) <= MAX_FRONT
            and len(q['o'][q['a']]) <= MAX_BACK and not NOT_A_CARD.search(q['q']) and not NOT_A_CARD_HINDI.search(q['q']))


def cards(practice, code):
    """Flashcards, one topic after another in turn, so that a day's cards are mixed."""
    piles = {}
    for q in practice:
        if is_card(q):
            piles.setdefault(q['topic'], []).append(q)
    rows = []
    for k in range(max(map(len, piles.values()))):
        for topic, pile in piles.items():
            if k < len(pile):
                q = pile[k]
                rows.append(['card-' + q['id'], 'cards', '', 0, code, TOPICS[topic], 'short_answer', q['level'], q['q'], [], [],
                             q['o'][q['a']], q['x'], ''])
    return rows


def subject_rows(name):
    """(bank rows, test rows, past question ids of each official paper as (number, id)) of one subject."""
    code, prefix, title = SUBJECTS[name]
    practice = json.loads((SRC / f'Questions/{name}.json').read_text(encoding='utf-8'))
    past = json.loads((SRC / f'Questions/past/{name}.json').read_text(encoding='utf-8'))
    order = [t for t in TOPICS if t.startswith(TOPIC_PREFIXES.get(prefix, (prefix,)))]
    practice.sort(key=lambda q: order.index(q['topic']))
    rows = [[q['id'], 'practice', '', 0, code, TOPICS[q['topic']], FORMATS[q['kind']], q['level'], q['q'], q['o'], [q['a']],
             '', q['x'], ''] for q in practice]
    per_paper = {}
    for q in past:
        if not q['cancelled'] and q['a']:
            per_paper.setdefault(q['id'].rsplit('_', 1)[0], []).append(q)
    tests = []
    for paper, qs in per_paper.items():
        if len(qs) >= MIN_TEST:
            exam = 'programmer' if paper.startswith('prog') else 'acp'
            source = qs[0]['src'].rsplit(',', 1)[0]
            tests.append([f'{paper}.{prefix}', f'{source}: {title}', exam, -(-len(qs) * SECONDS_PER_QUESTION // 60), 0, []])
    in_test = {t[0] for t in tests}
    for q in past:
        paper, number = q['id'].rsplit('_', 1)
        test = f'{paper}.{prefix}'
        member = test in in_test and not q['cancelled'] and q['a']
        rows.append(['past-' + q['id'], 'past', test if member else '', number, code, TOPICS[q['t']], past_format(q['q']),
                     LEVELS[q['l']], q['q'], q['o'], [a - 1 for a in q['a']], q['src'], q['x'], q['note']])
    whole = {paper: [(int(q['id'].rsplit('_', 1)[1]), 'past-' + q['id'], q['src'].rsplit(',', 1)[0]) for q in qs]
             for paper, qs in per_paper.items()}
    return rows + cards(practice, code), tests, whole


def full_papers(whole):
    """Test rows of the official papers taken whole: every question that counts, in the order of the paper."""
    tests = []
    for paper, members in whole.items():
        members.sort()
        exam = 'programmer' if paper.startswith('prog') else 'acp'
        tests.append([paper, f'{members[0][2]} (full paper)', exam, PAPER_MINUTES, EXTRA_MINUTES, [m[1] for m in members]])
    return tests


def mock_rows():
    """(bank rows, test rows) of the mock papers, each paper's questions in its frozen order."""
    pool = {}
    for name, (code, _, _) in SUBJECTS.items():
        path = SRC / f'Questions/mock/{name}.json'
        if path.exists():
            for q in json.loads(path.read_text(encoding='utf-8')):
                pool[q['id']] = (code, q)
    rows, tests = [], []
    for paper in json.loads((SRC / 'Questions/mock/papers.json').read_text(encoding='utf-8')):
        for place, qid in enumerate(paper['questions'], 1):
            code, q = pool[qid]
            rows.append([qid, 'mock', paper['id'], place, code, TOPICS[q['topic']], FORMATS[q['kind']], q['level'], q['q'],
                         q['o'], [q['a']], f"{paper['title']}, Q{place}", q['x'], ''])
        tests.append([paper['id'], paper['title'], paper['exam'], paper['minutes'], EXTRA_MINUTES, []])
    number = lambda t: (int(t[0][-2:]), MOCK_KINDS.index(t[0][5:-3]))
    return rows, sorted(tests, key=number)


def retired_lines(mocks):
    """Lines of mock questions that are no longer in a paper, so that attempts made with them can still be scored.

    They are taken from the bank.tsv being replaced: its retired lines as they are, then its mock lines whose id is
    no longer a mock question, with the set changed to retired. A retired line keeps the paper and the place the
    question held. The order is kept, so the first retired line of a place is the question of the frozen papers
    (app 1.7), which the app uses for attempts saved before app 2.1.
    """
    current = {row[0] for row in mocks}
    old = ASSETS / 'bank.tsv'
    if not old.exists():
        return []
    kept, newly = [], []
    for line in old.read_text(encoding='utf-8').splitlines():
        fields = line.split('\t')
        if len(fields) < 2 or fields[0] in current:
            continue
        if fields[1] == 'retired':
            kept.append(line)
        elif fields[1] == 'mock':
            fields[1] = 'retired'
            newly.append('\t'.join(fields))
    return kept + newly


def problems(rows):
    """What would make the app show or mark a question wrongly."""
    out, seen = [], set()
    for row in rows:
        if row[0] in seen:
            out.append((row[0], 'repeated id'))
        seen.add(row[0])
        if row[1] != 'cards' and (len(row[9]) != 4 or not all(o.strip() for o in row[9])):
            out.append((row[0], 'needs 4 filled options'))
        if row[1] in ('practice', 'mock') and row[10] not in ([0], [1], [2], [3]):
            out.append((row[0], 'needs one right option'))
        if not row[12]:
            out.append((row[0], 'no explanation'))
        if row[8].count('```') % 2:
            out.append((row[0], 'an open code block'))
    return out


def main():
    rows, tests, whole = [], [], {}
    for name in SUBJECTS:
        subject, subject_tests, subject_whole = subject_rows(name)
        rows += subject
        tests += subject_tests
        for paper, members in subject_whole.items():
            whole.setdefault(paper, []).extend(members)
    mocks, mock_tests = mock_rows()
    rows += mocks
    retired = retired_lines(mocks)
    bad = problems(rows)
    for question, why in bad[:20]:
        print(f'{question}: {why}')
    if bad:
        sys.exit(f'{len(bad)} problems; fix them before packing')
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / 'bank.tsv').write_text('\n'.join([packed(r) for r in rows] + retired) + '\n', encoding='utf-8')
    # mocks first, then the full past papers, then the tests by subject; past papers newest year first, Programmer
    # before ACP, Paper I before Paper II; the subjects of one paper stay in the order of study
    newest_first = lambda ts: sorted(ts, key=lambda t: (-int(re.search(r'\d{4}', t[1])[0]), t[1].startswith('ACP'), 'Paper II' in t[1]))
    shown = mock_tests + newest_first(full_papers(whole)) + newest_first(tests)
    (ASSETS / 'papers.tsv').write_text('\n'.join(packed(t) for t in shown) + '\n', encoding='utf-8')
    counts = {s: sum(r[1] == s for r in rows) for s in ('practice', 'past', 'mock', 'cards')}
    counts['retired'] = len(retired)
    print(counts, 'tests:', len(shown))
    for t in shown[len(mock_tests):]:
        print(f'  {t[1]}: {len(t[5]) or sum(r[2] == t[0] for r in rows)} questions, {t[3]} + {t[4]} min')


if __name__ == '__main__':
    main()
