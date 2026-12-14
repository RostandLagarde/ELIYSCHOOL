# ELIYSCHOOL

ELIYSCHOOL is an offline Android study app for the Cameroon Anglophone curriculum, from Class 1 to Upper Sixth (FSLC, GCE O-Level and GCE A-Level).

Features:
- Lessons for every subject and class, each with objectives, explanation, a worked example, key exam takeaways, a "Must Memorise" box and a quick-check question
- A "Must-Memorise Drill" flashcard deck on every subject page
- Practice quizzes, timed mock exams and an FSLC/GCE-style question bank with step-by-step solutions and examiner tips
- XP, streaks, badges and progress tracking
- Study Hub: encrypted peer-to-peer study groups over Wi-Fi/hotspot (no Internet needed)
- Everything works offline; no account or server required

## Getting the APK
Every push to `main` builds the app on GitHub Actions. Download the newest `ELIYSCHOOL-*.apk` from the repository's **Releases** page and install it on an Android phone (Android 7.0 or newer; allow "install unknown apps").

## Editing the curriculum
Lesson content lives in plain-text files in `content/` (one file per class). The format is:

```
@SUBJECT id | LEVEL | Name | icon | description | exam focus
@LESSON Title | minutes
OBJ: objective
CONCEPT:
explanation (several lines allowed)
EXAMPLE:
worked example (several lines allowed)
KEY: key exam takeaway
MEM: fact to memorise
PQ: quick-check question
PO: option A | option B | option C | option D
PA: index of correct option (0 = first)
PE: explanation
@Q BOARD | year label | difficulty
T: question
O: option A | option B | option C | option D
A: index of correct option
S: solution step
TIP: examiner tip
```

Run `python3 tools/build_content.py content app/src/main/assets/curriculum.json` to rebuild the app's data (the CI does this automatically). When you change the content, increase `CURRENT_SEED_VERSION` in `CurriculumSeeder.kt` so installed apps refresh their lessons.

## Building locally
Open the folder in Android Studio and run the `app` configuration.

ELIYSCHOOL is an independent study aid aligned with the Cameroon Anglophone syllabus. It is not affiliated with the Cameroon GCE Board or any government agency.
