import 'dart:math' as math;

import 'model_io.dart';

/// One class prediction for one output frame (used by calibration).
class FramePrediction {
  const FramePrediction({required this.classIndex, required this.logProb});

  final int classIndex;
  final double logProb;

  String get label => kTajweedLabelMap[classIndex];
}

/// CTC decoding + text scoring helpers (pure Dart, no Flutter).
class Ctc {
  Ctc._();

  /// Log-softmax over the class axis. The model outputs raw logits
  /// (no softmax in the graph), so this must run before decoding.
  static List<List<double>> logSoftmax(List<List<double>> logits) {
    return logits.map((frame) {
      final maxLogit = frame.reduce(math.max);
      var sum = 0.0;
      for (final v in frame) {
        sum += math.exp(v - maxLogit);
      }
      final logSum = maxLogit + math.log(sum);
      return frame.map((v) => v - logSum).toList();
    }).toList();
  }

  /// Greedy CTC decode: argmax per frame, collapse repeats, drop blanks.
  ///
  /// Returns the decoded string using [labels] (default [kTajweedLabelMap]).
  /// Note the label map itself is an ASSUMPTION — see `model_io.dart`.
  static String greedyDecode(
    List<List<double>> logProbs, {
    List<String> labels = kTajweedLabelMap,
    int blankIndex = TajweedModelSpec.ctcBlankIndex,
  }) {
    return greedyDecodeWithTrace(logProbs, labels: labels, blankIndex: blankIndex)
        .text;
  }

  /// Greedy decode that also returns the per-frame winning class indices,
  /// so callers can inspect what the model actually emitted.
  static ({String text, List<int> frameLabels}) greedyDecodeWithTrace(
    List<List<double>> logProbs, {
    List<String> labels = kTajweedLabelMap,
    int blankIndex = TajweedModelSpec.ctcBlankIndex,
  }) {
    final buffer = StringBuffer();
    final frameLabels = <int>[];
    var prev = -1;
    for (final frame in logProbs) {
      var best = 0;
      var bestVal = frame[0];
      for (var i = 1; i < frame.length; i++) {
        if (frame[i] > bestVal) {
          bestVal = frame[i];
          best = i;
        }
      }
      frameLabels.add(best);
      if (best != blankIndex && best != prev) {
        buffer.write(labels[best]);
      }
      prev = best;
    }
    return (text: buffer.toString(), frameLabels: frameLabels);
  }

  /// Top-[k] classes per frame, for label-map calibration
  /// (see `TajweedEvaluator.calibrate`).
  static List<List<FramePrediction>> topKPerFrame(
    List<List<double>> logProbs, {
    int k = 3,
  }) {
    return logProbs.map((frame) {
      final order = List<int>.generate(frame.length, (i) => i)
        ..sort((a, b) => frame[b].compareTo(frame[a]));
      return order
          .take(k)
          .map((i) => FramePrediction(classIndex: i, logProb: frame[i]))
          .toList();
    }).toList();
  }

  /// Levenshtein edit distance on Unicode runes.
  static int levenshtein(String a, String b) {
    final ar = a.runes.toList();
    final br = b.runes.toList();
    if (ar.isEmpty) return br.length;
    if (br.isEmpty) return ar.length;
    var prev = List<int>.generate(br.length + 1, (i) => i);
    var cur = List<int>.filled(br.length + 1, 0);
    for (var i = 1; i <= ar.length; i++) {
      cur[0] = i;
      for (var j = 1; j <= br.length; j++) {
        final cost = ar[i - 1] == br[j - 1] ? 0 : 1;
        cur[j] = math.min(
          math.min(cur[j - 1] + 1, prev[j] + 1),
          prev[j - 1] + cost,
        );
      }
      final tmp = prev;
      prev = cur;
      cur = tmp;
    }
    return prev[br.length];
  }

  /// Similarity 0..1 from edit distance (1.0 = identical).
  static double similarity(String expected, String heard) {
    final e = expected.runes.length;
    final h = heard.runes.length;
    if (e == 0 && h == 0) return 1.0;
    final longest = math.max(e, h);
    if (longest == 0) return 1.0;
    return (1.0 - levenshtein(expected, heard) / longest).clamp(0.0, 1.0);
  }
}

/// Arabic text normalization for scoring.
///
/// The course texts contain full Quranic orthography (tatweel, dagger alif,
/// pause marks, variant alefs). The model cannot be expected to reproduce
/// every annotation mark, so scoring compares normalized forms:
///
/// * always: tatweel (ـ) and Quranic pause/annotation marks
///   (ۖ ۗ ۜ ۤ ۪ ٓ etc.) are removed; alef variants (أ إ آ) -> ا;
///   (ى -> ي, ة -> ه) are applied; whitespace is collapsed.
/// * [keepMarks] = true additionally keeps the 8 basic diacritics
///   (َ ُ ِ ّ ْ ً ٌ ٍ) so a second, stricter score can be computed.
///
/// These choices are scoring conveniences, not claims about the model.
class ArabicText {
  ArabicText._();

  static const _marksToDrop = <String>{
    'ۖ', 'ۗ', 'ۜ', 'ۤ', '۪', 'ٓ', '۟', '۠', 'ۡ', 'ۢ', 'ۣ', 'ۥ', 'ۦ',
    'ۧ', 'ۨ', '۩', '۫', '۬', 'ۭ', 'ۮ', 'ۯ', 'ـ',
  };

  static const _basicDiacritics = <String>{
    'َ', 'ُ', 'ِ', 'ّ', 'ْ', 'ً', 'ٌ', 'ٍ',
  };

  static const _alefVariants = <String, String>{
    'أ': 'ا',
    'إ': 'ا',
    'آ': 'ا',
    'ٱ': 'ا',
  };

  static String normalize(String text, {bool keepMarks = false}) {
    final out = StringBuffer();
    for (final rune in text.runes) {
      final ch = String.fromCharCode(rune);
      if (_marksToDrop.contains(ch)) continue;
      if (!keepMarks && _basicDiacritics.contains(ch)) continue;
      if (ch == 'ى') {
        out.write('ي');
        continue;
      }
      if (ch == 'ة') {
        out.write('ه');
        continue;
      }
      if (ch == 'ٰ') {
        // Dagger alif: a letter in its own right in the label map, but
        // for scoring it behaves as a plain alef.
        out.write('ا');
        continue;
      }
      out.write(_alefVariants[ch] ?? ch);
    }
    return out.toString().replaceAll(RegExp(r'\s+'), ' ').trim();
  }
}
