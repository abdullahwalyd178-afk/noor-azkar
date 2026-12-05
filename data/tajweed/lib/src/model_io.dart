/// Model I/O contract for `tajweedmate.tflite`.
///
/// VERIFIED (2026-11-30) by parsing the TFLite FlatBuffer directly
/// (see MODEL.md for the full inspection report):
///   * Input tensor  "self":     float32, shape [1, 999, 129]
///   * Output tensor "Identity":  float32, shape [1, 248, 46]
///   * No quantization (all tensors float32), no signature defs, no label
///     metadata inside the file.
///   * Architecture (Keras `functional_1`): Conv1D blocks + batch norm +
///     max-pooling, then 2 x GRU (256 units each), then dense layers; the
///     final dense layer has 46 units. The graph contains a masking branch
///     (NotEqual/Any/Cast/Mul) driven by the input, i.e. the model itself
///     ignores all-zero (padded) input frames.
///
/// The output is a CTC-style sequence output: 248 time steps, each a
/// distribution over 46 classes. The final op is a Reshape after the last
/// FullyConnected layer — there is NO softmax in the graph, so the caller
/// must apply log-softmax before CTC decoding (see `ctc.dart`).
class TajweedModelSpec {
  TajweedModelSpec._();

  /// Asset path of the model inside a Flutter app. Copy the file from the
  /// branch (`app/src/main/assets/tajweedmate.tflite`) to your Flutter
  /// `assets/` folder and declare it in pubspec.yaml.
  static const String modelAssetPath = 'assets/tajweedmate.tflite';

  /// Audio sample rate the feature extractor assumes.
  ///
  /// ASSUMPTION: not stored in the model file. 16 kHz is the standard rate
  /// for this model family; 999 frames x 10 ms hop = ~10 s of audio, which
  /// matches the reference clips. If decoding sounds wrong on-device, try
  /// 22050 Hz (hop 220) — see MODEL.md.
  static const int sampleRateHz = 16000;

  /// STFT window size. 256-point FFT -> 129 frequency bins, which is exactly
  /// the model's feature width. VERIFIED as consistent; the window size
  /// itself is inferred from the bin count.
  static const int nFft = 256;

  /// STFT hop size in samples: 160 samples = 10 ms at 16 kHz.
  ///
  /// ASSUMPTION: 999 frames x 10 ms = 9.99 s. The hop is not stored in the
  /// model file.
  static const int hopLength = 160;

  /// Fixed number of input frames. Shorter audio is zero-padded (the
  /// model's masking branch handles the padding); longer audio is split
  /// into 999-frame chunks by [TajweedEvaluator].
  static const int nFrames = 999;

  /// Feature width: 129 frequency bins per frame.
  static const int nBins = 129;

  /// Output time steps: 248 (999 frames down-sampled by the conv/pool
  /// stack: 999 -> 997 -> 498 -> 248).
  static const int nOutputSteps = 248;

  /// Output classes: 46.
  static const int nClasses = 46;

  /// Index of the CTC blank symbol in [labelMap].
  ///
  /// ASSUMPTION: blank-first is the standard Keras/TensorFlow CTC
  /// convention, but it is not stored in the model file. Calibrate on-device
  /// (see `TajweedEvaluator.calibrate`) before trusting scores.
  static const int ctcBlankIndex = 0;

  /// Duration of one input window in seconds.
  static double get windowSeconds => nFrames * hopLength / sampleRateHz;
}

/// Placeholder label map: class index -> character.
///
/// ASSUMPTION — READ THIS BEFORE TRUSTING ANY SCORE: the 46-class label map
/// is NOT stored in the model file and was NOT recoverable from the APK.
/// This list is a reconstruction that fits the observed facts exactly:
///   * the course texts (`data/tajweed/course/*.json`) use 36 distinct
///     Arabic letter forms, 8 common diacritics, the dagger alif, and space;
///   * 1 (CTC blank) + 28 base letters + 7 letter variants + 1 dagger
///     alif + 8 diacritics + 1 space = 46.
/// It is plausible, not proven. The order of the letters/marks inside the
/// map is also a guess.
///
/// HOW TO FIX IT (5 minutes on-device): run
/// `TajweedEvaluator.calibrate()` on a reference clip from
/// `data/tajweed/audio/` whose text you know (see `audio-lesson-map.json`),
/// look at which class indices fire for each known letter, and reorder this
/// list to match. Until that calibration is done, treat every score as
/// provisional.
const List<String> kTajweedLabelMap = <String>[
  '', // 0  - CTC blank (ASSUMPTION: blank-first)
  // 1-28: base Arabic letters
  'ا', 'ب', 'ت', 'ث', 'ج', 'ح', 'خ', 'د', 'ذ', 'ر', 'ز', 'س', 'ش', 'ص',
  'ض', 'ط', 'ظ', 'ع', 'غ', 'ف', 'ق', 'ك', 'ل', 'م', 'ن', 'ه', 'و', 'ي',
  // 29-35: letter variants that appear in the course texts
  'ء', 'أ', 'ؤ', 'إ', 'ئ', 'ة', 'ى',
  // 36: dagger alif
  'ٰ',
  // 37-44: diacritics
  'َ', 'ُ', 'ِ', 'ّ', 'ْ', 'ً', 'ٌ', 'ٍ',
  // 45: space
  ' ',
];
