# TajweedMate recitation evaluation — recreated Dart code

> **This is NOT the original TajweedMate source code.** The original app is
> closed-source (Visual Technology Consulting Inc.) and its `lib/` folder
> was never recovered — the APK contains no Dart source at all (no `lib/`,
> no `libapp.so`). This folder is a clean-room recreation written from the
> verified behaviour of the `tajweedmate.tflite` model file and the course
> data already on this branch. It has **not** been run on a device yet.

## What is here

| File | What it does |
|---|---|
| `tajweedmate_eval.dart` | Barrel export — import this one file. |
| `src/model_io.dart` | Model I/O contract + placeholder label map (46 classes). |
| `src/audio_features.dart` | WAV decode, resample to 16 kHz, STFT features [999 × 129]. |
| `src/ctc.dart` | Log-softmax, greedy CTC decode, edit-distance scoring, Arabic normalization. |
| `src/course_data.dart` | Loads `answers.json` / `examples.json` / `audio-lesson-map.json`. |
| `src/scoring.dart` | `RecitationResult`, word-level feedback, `LessonReport` (ranked results). |
| `src/evaluator.dart` | `TajweedEvaluator` — loads the model, evaluates recordings. |
| `test/tajweedmate_eval_test.dart` | Pure-Dart unit tests (not run yet — no Dart SDK on the build machine). |
| `MODEL.md` | Full model inspection report: verified facts vs. assumptions. |
| `pubspec-snippet.yaml` | Dependencies + asset declarations to paste into your app. |

## Verified vs. assumed

| Fact | Status |
|---|---|
| Input float32 `[1, 999, 129]`; output float32 `[1, 248, 46]`; no quantization | ✅ Verified from the model file |
| Conv1D + batch norm + max-pool → 2× GRU (256 units) → dense → 46 outputs | ✅ Verified from the model file |
| Model masks zero-padded frames itself | ✅ Verified from the model file |
| Output is raw logits (no softmax in graph) → CTC decode after log-softmax | ✅ Verified from the model file |
| 16 kHz, 10 ms hop (160 samples), STFT n_fft=256, log1p magnitude | ⚠️ Assumption (fits 999 frames × 129 bins; see MODEL.md) |
| 46-class label map (blank + 36 letter forms + marks + space) | ⚠️ Assumption — **must calibrate on-device** |
| Sample-rate / feature normalization details | ⚠️ Assumption |

## How to wire it up (Abdullah's part)

1. **Copy the model + data into your Flutter app:**
   - `app/src/main/assets/tajweedmate.tflite` → `assets/tajweedmate.tflite`
   - `data/tajweed/course/*.json` and `data/tajweed/audio-lesson-map.json`
     → `assets/tajweed/course/` (declare them in pubspec.yaml, see
     `pubspec-snippet.yaml`).
2. **Add the dependencies** from `pubspec-snippet.yaml`
   (`tflite_flutter`, `record`).
3. **Copy this `lib/` folder's files** into your Flutter project's `lib/`
   (e.g. as `lib/tajweedmate_eval/`), keeping the relative layout.
4. **Load and evaluate:**
   ```dart
   import 'package:your_app/tajweedmate_eval/tajweedmate_eval.dart';

   final course = CourseData.fromJsonStrings(
     answersJson: await rootBundle.loadString('assets/tajweed/course/answers.json'),
     examplesJson: await rootBundle.loadString('assets/tajweed/course/examples.json'),
     audioLessonMapJson: await rootBundle.loadString('assets/tajweed/audio-lesson-map.json'),
   );
   final evaluator = await TajweedEvaluator.load(courseData: course);

   // Record with the `record` package: AudioEncoder.wav, 16000 Hz, mono.
   final result = await evaluator.evaluateRecording(
     wavPath: recordedWavPath,
     lesson: 'Fathah',
     exampleIndex: 0,
   );
   print(result.summary); // e.g. "Lesson Fathah #0: 82.0% ..."
   print(result.mistakes); // words the model heard wrong
   ```
5. **Calibrate the label map FIRST** (5 minutes, do this before trusting
   any score): pick a reference clip from `data/tajweed/audio/` whose text
   you know (see `audio-lesson-map.json`), convert it to WAV
   (`ffmpeg -i clip.mp3 -ar 16000 -ac 1 clip.wav`), and run
   `evaluator.calibrate(wavBytes: ...)`. Look at which class indices fire
   while each letter is spoken, then reorder `kTajweedLabelMap` in
   `src/model_io.dart` to match. Until then every score is provisional.
6. **Evaluate a whole lesson, ranked:**
   ```dart
   final report = await evaluator.evaluateLesson(
     lesson: 'Fathah',
     recordingsByExample: {0: path0, 1: path1, 2: path2},
   );
   report.results;       // best score first
   report.practiceOrder; // worst first — practice the weakest first
   ```

## What is still untested

- No on-device run has been done (no Flutter/Dart SDK on this machine, and
  the unit tests have not been executed yet — run `dart test` first).
- The label map, sample rate, hop size, and feature type (log-magnitude
  vs. raw magnitude) are assumptions until calibration.
- Long recordings (> ~10 s) are split into 999-frame chunks and the decoded
  texts are concatenated; a word split across a chunk boundary may decode
  imperfectly.
- `.m4a` reference clips cannot be decoded by this pure-Dart code — convert
  them to WAV first (see `calibrate` docs).

## Honest caveat

An independent literature review of Quran-recitation apps (arXiv
2510.12858, Nov 2025) reports that TajweedMate's own automated evaluation
has very low accuracy in practice and appears overfit to its reference
reciter's voice — so even a perfectly wired-up recreation may score real
users harshly. Treat scores as practice feedback, not a verdict, and
prefer a qualified teacher for real Tajweed correction.
