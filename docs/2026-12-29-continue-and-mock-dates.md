# App 2.3: continue where you stopped, mock dates that move, simpler Tests tab

Approved by the user on 29 Dec 2026. Built in the phone app first; the Mac app gets a copy once the user likes it.

**Why:** Home should work like "continue watching": first finish the chapter being read, then its questions, then the
next chapter. A missed or an early mock should move the dates of the others.

## Continue (`exam/StudyGuide`, Home)
1. The notes chapter opened last, while under 90% read: go on reading.
2. Chapter read: practise its questions until each was answered once. A topic taught by several chapters (Reasoning, GK)
   is practised after the last of them.
3. Then the next chapter of the subject. When the subject has nothing left, the subject with the highest priority.
4. Two other subjects stay below as small suggestions.

## Mock dates (`exam/MockPlan`)
- A mock is done when all its papers of the chosen exam are submitted.
- The mocks left are spread evenly from the next one to the last mock day (`Plan.mockDate(15)`).
- Missed: due today, the rest close up. Early: the rest get wider gaps; none is due before the mock phase starts.
- Never closer than one a day. What does not fit runs into the revision phase, up to a week before the exam; the rest get no date.
- Nothing new is saved: the dates follow from the exam date, the submitted mocks and today. Past papers do not count.

## Tests tab
One card for the next test, one row for each mock with a cell for each paper, three tabs (mocks, full past papers, by
subject), marking rules folded.

**Other way considered:** saving a date for each mock and shifting it on a miss. Rejected: it changes the saved progress
and needs repair when the exam date changes.
