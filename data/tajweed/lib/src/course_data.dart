import 'dart:convert';

import 'ctc.dart';

/// Access to the TajweedMate course data already on the branch
/// (`data/tajweed/course/*.json`, `data/tajweed/audio-lesson-map.json`).
///
/// Pure Dart: construct from JSON strings so it works in tests and in the
/// app (load the asset files with `rootBundle` and pass the strings in).
class CourseData {
  CourseData._({
    required this.answers,
    required this.examples,
    required this.audioLessonMap,
  });

  factory CourseData.fromJsonStrings({
    required String answersJson,
    required String examplesJson,
    required String audioLessonMapJson,
  }) {
    return CourseData._(
      answers: _stringMap(jsonDecode(answersJson) as Map<String, dynamic>),
      examples: _stringMap(jsonDecode(examplesJson) as Map<String, dynamic>),
      audioLessonMap:
          (jsonDecode(audioLessonMapJson) as List<dynamic>)
              .cast<Map<String, dynamic>>(),
    );
  }

  /// answers.json: lesson -> { exampleIndex -> expected text }.
  final Map<String, Map<String, String>> answers;

  /// examples.json: lesson -> { exampleIndex -> example text }.
  final Map<String, Map<String, String>> examples;

  /// audio-lesson-map.json entries: {audio_file, lesson, text,
  /// confidence, evidence}. `audio_file` uses the original APK asset
  /// paths (`courseAudios/...`, `memorizeTextAndAudio/...`); the files
  /// themselves live in `data/tajweed/audio/` on the branch.
  final List<Map<String, dynamic>> audioLessonMap;

  static Map<String, Map<String, String>> _stringMap(
    Map<String, dynamic> raw,
  ) {
    final out = <String, Map<String, String>>{};
    for (final entry in raw.entries) {
      final inner = <String, String>{};
      final value = entry.value;
      if (value is Map<String, dynamic>) {
        for (final e in value.entries) {
          inner[e.key] = e.value.toString();
        }
      }
      out[entry.key] = inner;
    }
    return out;
  }

  /// All lesson names present in the answers file (33 lessons).
  List<String> get lessonNames => answers.keys.toList()..sort();

  /// Example indices available for [lesson] in the answers file.
  List<int> exampleIndices(String lesson) {
    final lessonMap = answers[lesson];
    if (lessonMap == null) return const [];
    final indices = lessonMap.keys
        .map(int.tryParse)
        .whereType<int>()
        .toList()
      ..sort();
    return indices;
  }

  /// Expected recitation text for [lesson], example [index].
  /// Falls back to examples.json when the answers file has no entry.
  String? expectedText(String lesson, int index) {
    final key = index.toString();
    return answers[lesson]?[key] ?? examples[lesson]?[key];
  }

  /// Reference audio clip for a lesson/example, matched by text.
  ///
  /// The map has no example index, so the match is by normalized text
  /// equality against the expected text. Returns the `audio_file` value
  /// (original APK asset path) or null when no clip is mapped
  /// (16 lessons have no audio at all in this APK).
  String? referenceAudioFor(String lesson, int index) {
    final expected = expectedText(lesson, index);
    if (expected == null) return null;
    final want = ArabicText.normalize(expected);
    for (final entry in audioLessonMap) {
      if (entry['lesson'] != lesson) continue;
      final text = (entry['text'] as String?) ?? '';
      if (ArabicText.normalize(text) == want) {
        return entry['audio_file'] as String?;
      }
    }
    return null;
  }

  /// Whether the audio<->lesson map marks the reference clip for this
  /// example as inferred rather than certain.
  bool isReferenceInferred(String lesson, int index) {
    final expected = expectedText(lesson, index);
    if (expected == null) return false;
    final want = ArabicText.normalize(expected);
    for (final entry in audioLessonMap) {
      if (entry['lesson'] != lesson) continue;
      final text = (entry['text'] as String?) ?? '';
      if (ArabicText.normalize(text) == want) {
        return entry['confidence'] == 'inferred';
      }
    }
    return false;
  }

  /// Lessons that have at least one mapped audio clip.
  List<String> get lessonsWithAudio {
    final lessons = <String>{
      for (final e in audioLessonMap) e['lesson'] as String,
    };
    return lessons.toList()..sort();
  }
}
