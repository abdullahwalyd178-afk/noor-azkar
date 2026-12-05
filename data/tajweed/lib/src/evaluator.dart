import 'dart:io';
import 'dart:typed_data';

import 'package:tflite_flutter/tflite_flutter.dart';

import 'audio_features.dart';
import 'course_data.dart';
import 'ctc.dart';
import 'model_io.dart';
import 'scoring.dart';

/// One frame's top-k predictions, for label-map calibration.
class FrameTopK {
  const FrameTopK({required this.frameIndex, required this.top});

  final int frameIndex;
  final List<FramePrediction> top;
}

/// Runs `tajweedmate.tflite` on a recording and scores it against the
/// course data. This is the piece the original app's `lib/` folder used to
/// do; it is recreated here from the verified model behaviour (see
/// MODEL.md) — it has NOT been run on a device yet.
class TajweedEvaluator {
  TajweedEvaluator._(this._interpreter, this.courseData);

  /// Loads the model from a Flutter asset and prepares the interpreter.
  ///
  /// [modelAssetPath] defaults to [TajweedModelSpec.modelAssetPath]
  /// (`assets/tajweedmate.tflite` — copy the file from the branch,
  /// `app/src/main/assets/tajweedmate.tflite`, into your Flutter
  /// `assets/` folder and declare it in pubspec.yaml).
  static Future<TajweedEvaluator> load({
    required CourseData courseData,
    String modelAssetPath = TajweedModelSpec.modelAssetPath,
    FeatureKind featureKind = FeatureKind.logMagnitude,
  }) async {
    final interpreter = await Interpreter.fromAsset(modelAssetPath);
    final evaluator = TajweedEvaluator._(interpreter, courseData);
    evaluator._featureKind = featureKind;
    // Fail fast with a clear message if the bundled model is not the one
    // this code was written against.
    final input = interpreter.getInputTensor(0);
    final output = interpreter.getOutputTensor(0);
    if (input.shape.length != 3 ||
        input.shape[1] != TajweedModelSpec.nFrames ||
        input.shape[2] != TajweedModelSpec.nBins ||
        output.shape.length != 3 ||
        output.shape[1] != TajweedModelSpec.nOutputSteps ||
        output.shape[2] != TajweedModelSpec.nClasses) {
      throw StateError(
        'Unexpected model I/O shapes: input ${input.shape}, '
        'output ${output.shape}. Expected input [1, 999, 129] and '
        'output [1, 248, 46] — is this really tajweedmate.tflite?',
      );
    }
    return evaluator;
  }

  final Interpreter _interpreter;
  final CourseData courseData;
  FeatureKind _featureKind = FeatureKind.logMagnitude;

  /// Evaluate one WAV recording against one expected example.
  ///
  /// [wavPath] must be a local PCM WAV file (mono or stereo, any sample
  /// rate — it is resampled to 16 kHz). Record with the `record` package
  /// using `encoder: AudioEncoder.wav`, `sampleRate: 16000`,
  /// `numChannels: 1` so no resampling is needed.
  /// [lesson] is a key from `answers.json` (e.g. `Fathah`);
  /// [exampleIndex] is the example number inside that lesson.
  Future<RecitationResult> evaluateRecording({
    required String wavPath,
    required String lesson,
    required int exampleIndex,
  }) async {
    final expected = courseData.expectedText(lesson, exampleIndex);
    if (expected == null) {
      throw ArgumentError(
        'No expected text for lesson "$lesson" example $exampleIndex. '
        'Check the lesson key and index in data/tajweed/course/answers.json.',
      );
    }
    final bytes = await File(wavPath).readAsBytes();
    final decoded = WavDecoder.decode(bytes);
    final transcript = await _transcribeDecoded(decoded);
    final heard = transcript.text;
    final score = Ctc.similarity(
      ArabicText.normalize(expected, keepMarks: true),
      ArabicText.normalize(heard, keepMarks: true),
    );
    final letterScore = Ctc.similarity(
      ArabicText.normalize(expected),
      ArabicText.normalize(heard),
    );
    return RecitationResult(
      lesson: lesson,
      exampleIndex: exampleIndex,
      expectedText: expected,
      heardText: heard,
      score: score * 100.0,
      letterScore: letterScore * 100.0,
      wordFeedback: alignWords(
        ArabicText.normalize(expected),
        ArabicText.normalize(heard),
      ),
      durationSeconds: decoded.durationSeconds,
      framesUsed: transcript.totalFrames,
      chunkCount: transcript.chunkCount,
      referenceWasInferred:
          courseData.isReferenceInferred(lesson, exampleIndex),
    );
  }

  /// Transcribe raw WAV bytes to text (no scoring). Shared by
  /// [evaluateRecording] and [calibrate].
  Future<String> transcribeBytes(Uint8List wavBytes) async {
    final decoded = WavDecoder.decode(wavBytes);
    return (await _transcribeDecoded(decoded)).text;
  }

  /// Decode + featurize + run all chunks. Returns the joined transcript
  /// plus frame/chunk counts for the result object.
  Future<({String text, int totalFrames, int chunkCount})>
      _transcribeDecoded(DecodedAudio decoded) async {
    final frames = AudioFeatures.extractAll(decoded, kind: _featureKind);
    final chunks = AudioFeatures.chunkFrames(frames);
    final parts = <String>[];
    for (final chunk in chunks) {
      final logits = _runChunk(chunk);
      final logProbs = Ctc.logSoftmax(logits);
      parts.add(Ctc.greedyDecode(logProbs));
    }
    // Chunks are joined without a separator: a word split across a chunk
    // boundary must not gain a fake space. Scoring normalizes whitespace.
    return (
      text: parts.join(),
      totalFrames: frames.length,
      chunkCount: chunks.length,
    );
  }

  /// Evaluate every example of a lesson that has a recording, and rank
  /// the results. [recordingsByExample] maps example index -> local WAV
  /// path (recordings the user just made).
  ///
  /// The returned [LessonReport.results] are ordered best score first;
  /// [LessonReport.practiceOrder] is worst first.
  Future<LessonReport> evaluateLesson({
    required String lesson,
    required Map<int, String> recordingsByExample,
  }) async {
    final results = <RecitationResult>[];
    final indices = recordingsByExample.keys.toList()..sort();
    for (final index in indices) {
      results.add(await evaluateRecording(
        wavPath: recordingsByExample[index]!,
        lesson: lesson,
        exampleIndex: index,
      ));
    }
    results.sort((a, b) => b.score.compareTo(a.score));
    return LessonReport(lesson: lesson, results: results);
  }

  /// Calibration helper: run a REFERENCE clip (a known-good recitation
  /// from `data/tajweed/audio/`) through the model and dump the top-3
  /// predicted classes per output frame.
  ///
  /// Use this to fix the placeholder label map ([kTajweedLabelMap]):
  /// play a clip whose text you know, find which class indices fire while
  /// each letter is spoken, and reorder the map to match. Until the map
  /// is calibrated, scores are provisional.
  ///
  /// Note: reference clips are .mp3/.m4a — decode them to WAV first
  /// (e.g. with ffmpeg: `ffmpeg -i clip.mp3 -ar 16000 -ac 1 clip.wav`).
  Future<List<FrameTopK>> calibrate({
    required Uint8List wavBytes,
    int topK = 3,
  }) async {
    final decoded = WavDecoder.decode(wavBytes);
    final frames = AudioFeatures.extractAll(decoded, kind: _featureKind);
    final chunks = AudioFeatures.chunkFrames(frames);
    final out = <FrameTopK>[];
    var frameOffset = 0;
    for (final chunk in chunks) {
      final logits = _runChunk(chunk);
      final logProbs = Ctc.logSoftmax(logits);
      final top = Ctc.topKPerFrame(logProbs, k: topK);
      for (var i = 0; i < top.length; i++) {
        out.add(FrameTopK(frameIndex: frameOffset + i, top: top[i]));
      }
      frameOffset += top.length;
    }
    return out;
  }

  /// Run one 999-frame chunk through the model. Returns raw logits
  /// [248][46] (no softmax — see `Ctc.logSoftmax`).
  List<List<double>> _runChunk(List<List<double>> chunk) {
    final input = <List<List<double>>>[chunk];
    final output = List.generate(
      1,
      (_) => List.generate(
        TajweedModelSpec.nOutputSteps,
        (_) => List<double>.filled(TajweedModelSpec.nClasses, 0.0),
      ),
    );
    _interpreter.run(input, output);
    return output[0];
  }

  void dispose() => _interpreter.close();
}
