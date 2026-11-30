/// TajweedMate recitation evaluation — recreated clean-room code.
///
/// This is NOT the original TajweedMate source code. The original app is
/// closed-source (Visual Technology Consulting Inc.) and its Dart code was
/// never recovered: the APK contains no Dart source at all. This package was
/// written from scratch against the verified behaviour of the
/// `tajweedmate.tflite` model file and the course data already on the branch
/// (`data/tajweed/`).
///
/// See `README.md` (how to wire it up) and `MODEL.md` (what was verified
/// from the model file vs. what is still an assumption).
library tajweedmate_eval;

export 'src/audio_features.dart';
export 'src/course_data.dart';
export 'src/ctc.dart';
export 'src/evaluator.dart';
export 'src/model_io.dart';
export 'src/scoring.dart';
