import 'ctc.dart';

/// Word-level alignment status for one expected word.
enum WordStatus { correct, substituted, missing, inserted }

/// One expected word and what the model heard for it.
class WordFeedback {
  const WordFeedback({
    required this.expected,
    required this.heard,
    required this.status,
  });

  final String expected;
  final String? heard;
  final WordStatus status;
}

/// Result of evaluating one recording against one expected text.
class RecitationResult {
  const RecitationResult({
    required this.lesson,
    required this.exampleIndex,
    required this.expectedText,
    required this.heardText,
    required this.score,
    required this.letterScore,
    required List<WordFeedback> wordFeedback,
    required this.durationSeconds,
    required this.framesUsed,
    required this.chunkCount,
    required this.referenceWasInferred,
  }) : _wordFeedback = wordFeedback;

  /// Lesson key, e.g. `Fathah`.
  final String lesson;

  /// Example index inside the lesson.
  final int exampleIndex;

  /// Expected text from the course data.
  final String expectedText;

  /// Text the model decoded from the recording (raw, un-normalized).
  final String heardText;

  /// Overall score 0..100: similarity on normalized text WITH diacritics.
  final double score;

  /// Letters-only score 0..100: diacritics stripped before comparing.
  /// Use this when the diacritic score looks noisy — it says whether the
  /// letters themselves were right.
  final double letterScore;

  /// Per-word alignment of expected vs heard words.
  List<WordFeedback> get wordFeedback => _wordFeedback;
  final List<WordFeedback> _wordFeedback;

  /// Recording length in seconds.
  final double durationSeconds;

  /// Input frames fed to the model (999 per chunk).
  final int framesUsed;

  /// Number of 999-frame chunks the recording was split into.
  final int chunkCount;

  /// True when the reference clip for this example is mapped with
  /// confidence "inferred" (see audio-lesson-map.json) — a hint that a
  /// low score might be a mapping issue, not a recitation issue.
  final bool referenceWasInferred;

  /// Words the model got wrong (substituted or missing).
  List<WordFeedback> get mistakes => _wordFeedback
      .where((w) => w.status != WordStatus.correct)
      .toList();

  /// One-line human summary.
  String get summary =>
      'Lesson $lesson #$exampleIndex: ${score.toStringAsFixed(1)}% '
      '(letters ${letterScore.toStringAsFixed(1)}%) — '
      'heard "$heardText"';
}

/// Ordered results for a whole lesson: every example evaluated and ranked.
class LessonReport {
  const LessonReport({
    required this.lesson,
    required this.results,
  });

  final String lesson;

  /// All results, best score first.
  final List<RecitationResult> results;

  /// Same results, worst score first — the practice order: work on the
  /// weakest examples first.
  List<RecitationResult> get practiceOrder =>
      results.reversed.toList();

  double get averageScore {
    if (results.isEmpty) return 0.0;
    final sum = results.fold<double>(0.0, (s, r) => s + r.score);
    return sum / results.length;
  }

  RecitationResult? get best => results.isEmpty ? null : results.first;
  RecitationResult? get worst => results.isEmpty ? null : results.last;

  String get summary =>
      'Lesson $lesson: ${results.length} examples, '
      'average ${averageScore.toStringAsFixed(1)}%, '
      'best ${best?.score.toStringAsFixed(1) ?? '-'}%, '
      'worst ${worst?.score.toStringAsFixed(1) ?? '-'}%';
}

/// Word-level diff between expected and heard text, via LCS on word lists.
List<WordFeedback> alignWords(String expected, String heard) {
  final expectedWords = expected
      .split(' ')
      .where((w) => w.isNotEmpty)
      .toList();
  final heardWords = heard.split(' ').where((w) => w.isNotEmpty).toList();
  final n = expectedWords.length;
  final m = heardWords.length;
  // LCS table.
  final dp = List<List<int>>.generate(
    n + 1,
    (_) => List<int>.filled(m + 1, 0),
  );
  for (var i = n - 1; i >= 0; i--) {
    for (var j = m - 1; j >= 0; j--) {
      dp[i][j] = expectedWords[i] == heardWords[j]
          ? dp[i + 1][j + 1] + 1
          : (dp[i + 1][j] > dp[i][j + 1] ? dp[i + 1][j] : dp[i][j + 1]);
    }
  }
  final feedback = <WordFeedback>[];
  var i = 0;
  var j = 0;
  while (i < n && j < m) {
    if (expectedWords[i] == heardWords[j]) {
      feedback.add(WordFeedback(
        expected: expectedWords[i],
        heard: heardWords[j],
        status: WordStatus.correct,
      ));
      i++;
      j++;
    } else if (dp[i + 1][j] >= dp[i][j + 1]) {
      feedback.add(WordFeedback(
        expected: expectedWords[i],
        heard: null,
        status: WordStatus.missing,
      ));
      i++;
    } else {
      feedback.add(WordFeedback(
        expected: '',
        heard: heardWords[j],
        status: WordStatus.inserted,
      ));
      j++;
    }
  }
  while (i < n) {
    feedback.add(WordFeedback(
      expected: expectedWords[i],
      heard: null,
      status: WordStatus.missing,
    ));
    i++;
  }
  while (j < m) {
    feedback.add(WordFeedback(
      expected: '',
      heard: heardWords[j],
      status: WordStatus.inserted,
    ));
    j++;
  }
  // Mark pairs of adjacent missing+inserted at the same position as a
  // substitution for readability.
  for (var k = 0; k + 1 < feedback.length; k++) {
    if (feedback[k].status == WordStatus.missing &&
        feedback[k + 1].status == WordStatus.inserted) {
      feedback[k] = WordFeedback(
        expected: feedback[k].expected,
        heard: feedback[k + 1].heard,
        status: WordStatus.substituted,
      );
      feedback.removeAt(k + 1);
    }
  }
  return feedback;
}
