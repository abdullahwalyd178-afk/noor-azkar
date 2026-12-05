# TajweedMate model inspection report (`tajweedmate.tflite`)

Inspected 2026-11-30 by parsing the TFLite FlatBuffer directly
(`tflite` + `flatbuffers` Python packages). The model file is the one on
this branch at `app/src/main/assets/tajweedmate.tflite`.

## File identity

| | |
|---|---|
| Size | 15,202,932 bytes (14.50 MB) |
| MD5 | `8e31f5c4e130b4c7500f561c96ea1c03` |
| SHA-256 | `02e6fbe7d3e8d29b4273e54be5518b5f11986b5847e41bbb5a7da62a561e3c91` |
| FlatBuffer version | 3, description `MLIR Converted.` |
| Metadata | 1 entry: `min_runtime_version` only |
| Signature defs | none |
| Subgraphs | 5 (main + 2 GRU `while` cond/body pairs) |
| Operator codes | 19 |
| Buffers | 270 |

## VERIFIED: model I/O

| | Input | Output |
|---|---|---|
| Tensor name | `self` | `Identity` |
| Type | float32 (no quantization anywhere) | float32 |
| Shape | `[1, 999, 129]` | `[1, 248, 46]` |

- **999 frames × 129 features in.** 129 bins is exactly a 256-point FFT
  magnitude spectrum (256/2 + 1). 999 frames at a 10 ms hop is ~10 s of
  audio.
- **248 steps × 46 classes out.** A CTC-style sequence output: the 999
  input frames are down-sampled by the conv/pool stack (999 → 997 → 498 →
  248) and each output step is a distribution over 46 classes.
- **No softmax in the graph.** The last ops are FullyConnected → Reshape.
  The caller must apply log-softmax before CTC decoding.
- **Masking is built in.** The graph has a masking branch
  (`masking/NotEqual` → `Any` → `Cast` → `mul`) computed from the input
  itself: all-zero frames are treated as padding. So zero-padding short
  audio is the intended padding scheme.

## VERIFIED: architecture

Keras `functional_1`, in order:

1. `dense` (129 → 256) + Conv1D blocks (kernel 3, 256 filters) with
   batch normalization, ELU/ReLU activations, max-pooling (999 → 498).
2. Two GRU layers (`gru`, `gru_1`), 256 units each, implemented as
   `WHILE` loops with `TensorArrayV2` (248 steps).
3. Dense layers (256 units) with residual adds, final `dense_3` with
   **46** units.

Ops present: ADD, CONCATENATION, CONV_2D, FULLY_CONNECTED, LOGISTIC,
MAX_POOL_2D, MUL, RESHAPE, TANH, GATHER, SUB, SPLIT, CAST, LESS, SLICE,
NOT_EQUAL, REDUCE_ANY, ELU, WHILE.

## NOT in the file (assumptions, not facts)

- **No label map.** The 46 class indices are not named anywhere in the
  file. The recreated code ships a placeholder map (CTC blank + 36 Arabic
  letter forms + dagger alif + 8 diacritics + space = 46) built from the
  character inventory of the course texts. It must be calibrated on-device
  (`TajweedEvaluator.calibrate`).
- **No feature recipe.** Sample rate, hop size, window function, and
  whether the 129 features are log-magnitude, raw magnitude, or something
  else are not stored. The recreation assumes 16 kHz, hop 160 (10 ms),
  Hann window, n_fft 256, log1p magnitude — the standard recipe that fits
  999 × 129 exactly. Alternatives if decoding fails: raw magnitude
  (same 129 bins) or 22 050 Hz input.
- **No normalization constants.** No per-feature mean/std is stored; the
  recreation feeds features un-normalized (besides log1p).

## Corroborating facts from the branch data

- Reference clips are 44.1 kHz MP3/M4A, durations 0.6 s–37.8 s, so
  resampling to 16 kHz and chunking long clips into 999-frame windows is
  required (implemented in `audio_features.dart` / `evaluator.dart`).
- Course texts (`answers.json` + `examples.json`) use 64 distinct
  characters: 36 Arabic letter forms, 8 basic diacritics, Quranic pause
  marks, tatweel, digits and punctuation. A 46-class output cannot
  represent all 64, so the original label set must be a reduced alphabet —
  consistent with the placeholder map's construction.
- The model's own evaluation quality is questioned in the literature: an
  independent review (arXiv:2510.12858, Nov 2025) reports TajweedMate's
  automated evaluation as very low accuracy and likely overfit to its
  reference reciter's voice. Scores from this recreation should be treated
  as practice feedback, not a verdict.

## Search for the original code (2026-11-30)

- TajweedMate (package `com.tajweedmate.androidapp`, v2.1.4) is a
  commercial closed-source app by Visual Technology Consulting Inc.
  (TajweedMate Team). Multiple app-directory listings state "No open
  source code available"; no GitHub repository for the app or its Dart
  code was found (web search + GitHub search, 2026-11-30).
- The APK contains no Dart source (no `lib/`, no `libapp.so` — base
  split only), so the original preprocessing code cannot be recovered
  from the app package.
- Related but DIFFERENT: the `quranlab_tajweedformer` /
  `quran_tarteel` Flutter packages (pub.dev) wrap QuranLab's TajweedFormer
  V4 model — a different model, not TajweedMate's. They are not used here
  and are not a substitute for this model's wiring; they are only noted
  as an alternative if Abdullah ever wants a supported evaluation stack.
