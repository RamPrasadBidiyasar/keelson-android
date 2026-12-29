# Keelson

Offline Android study app for two Rajasthan exams prepared together: Programmer and Analyst-cum-Programmer (ACP).
Notes, practice, revision cards and timed tests. Plain Android framework Java built with Maven, no extra libraries.

It started as a copy of `../bstc-android` and is separate from it: own package (`com.keelson.app`), signing key and
saved data. Nothing here changes the CET or BSTC apps.

## Build

```
cd app
./build-apk.sh            # tests + signed APK in app/dist/Keelson.apk
./build-apk.sh --install  # also installs on a phone connected with USB debugging
```

Needs JDK 11+, Maven, and Android SDK platform 30 with build-tools 30.0.3.
The signing key is in `~/.config/keelson`. **Keep a copy of that folder**: without it an update cannot be installed over
the old app, and saved progress would be lost.

## Install on a phone

Copy `app/dist/Keelson.apk` to the phone and open it (allow "install unknown apps" for the file manager), or turn on
USB debugging and run `./build-apk.sh --install` in `app/`.

## Content

All content comes from `~/Documents/Learning/RPSC-Programmer`:

```
python3 tools/pack_bank.py    # questions, past papers, revision cards, tests
python3 tools/pack_notes.py   # notes chapters and diagrams
```

- `assets/bank.tsv`: practice questions, real past questions and cards. `assets/papers.tsv`: the timed tests.
- `assets/notes/`: chapter HTML and diagrams; `tools/notes_dark.css` holds the dark colours.
- Question ids and topic names are the keys of saved progress. Do not change them once the app is in use.
- Technical subjects and reasoning are in English, general knowledge in Hindi.

## Marking (as in the 2024 papers)

+1 right, −1/3 wrong, −1/3 when no circle is filled, 0 for circle E. More than 10% without a circle: disqualified.
See `exam/Scoring`.

## Exam date

`Plan` expects 30 June 2028, a placeholder. It can be changed in Settings; countdown, phases and daily goal follow it.

Font: Mukta (SIL Open Font License, `app/licenses/Mukta-OFL.txt`).
