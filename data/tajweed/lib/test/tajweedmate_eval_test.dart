// Pure-Dart tests for the recreated TajweedMate evaluation code.
// Run with: dart test  (from the package root; needs package:test)
// These tests cover only the Flutter-free files (ctc, audio_features,
// course_data, scoring). The tflite interpreter itself cannot be tested
// without a device/emulator — see README.md.
//
// NOTE: these tests were written on a machine without a Dart SDK and have
// NOT been executed yet. Run them before trusting the code on-device.
import 'dart:typed_data';

import 'package:test/test.dart';

import '../tajweedmate_eval.dart';

void main() {
  group('Ctc', () {
    test('greedy decode collapses repeats and drops blanks', () {
      // 46 classes; blank = 0. Frames: a, a, blank, b, b, blank, a.
      List<List<double>> logitsFor(List<int> winners) {
        return winners.map((w) {
          final row = List<double>.filled(46, -10.0);
          row[w] = 10.0;
          return row;
        }).toList();
      }

      final logProbs = Ctc.logSoftmax(logitsFor([1, 1, 0, 2, 2, 0, 1]));
      // With the placeholder map, class 1 = 'ا', class 2 = 'ب'.
      expect(Ctc.greedyDecode(logProbs), 'ابا');
    });

    test('levenshtein distance', () {
      expect(Ctc.levenshtein('abc', 'abc'), 0);
      expect(Ctc.levenshtein('abc', 'adc'), 1);
      expect(Ctc.levenshtein('', 'abc'), 3);
      expect(Ctc.similarity('وَمَنْ', 'وَمَنْ'), 1.0);
    });

    test('arabic normalization strips marks but keeps letters', () {
      expect(ArabicText.normalize('وَمَنْ يَعْمَلْ'), 'ومن يعمل');
      expect(
        ArabicText.normalize('وَمَنْ يَعْمَلْ', keepMarks: true),
        'وَمَنْ يَعْمَلْ',
      );
      expect(ArabicText.normalize('أَشْهَدُ'), 'اشهد');
    });
  });

  group('AudioFeatures', () {
    test('STFT output shape is 999 x 129', () {
      final samples = List<double>.generate(16000, (i) => 0.1);
      final frames = AudioFeatures.framesFor(
        samples,
        frameCount: 999,
      );
      expect(frames.length, 999);
      expect(frames[0].length, 129);
    });

    test('silence produces zero frames after the audio ends', () {
      final samples = List<double>.filled(160, 0.5);
      final frames = AudioFeatures.framesFor(
        samples,
        frameCount: 999,
      );
      // First frame has energy, last frame is padding (all zeros).
      expect(frames[0].any((v) => v != 0.0), isTrue);
      expect(frames[998].every((v) => v == 0.0), isTrue);
    });

    test('WAV decode round-trips a synthetic PCM16 file', () {
      final wav = _makeWavPcm16(
        sampleRate: 16000,
        samples: [0, 16384, -16384, 32767],
      );
      final decoded = WavDecoder.decode(wav);
      expect(decoded.sampleRateHz, 16000);
      expect(decoded.samples.length, 4);
      expect(decoded.samples[1], closeTo(0.5, 1e-4));
    });

    test('resample 44.1k -> 16k shortens the signal', () {
      final samples = List<double>.generate(44100, (_) => 0.0);
      final out = Resampler.toSampleRate(samples, 44100, 16000);
      expect(out.length, 16000);
    });
  });

  group('CourseData', () {
    test('expected text lookup with answers fallback', () {
      final data = CourseData.fromJsonStrings(
        answersJson: '{"Fathah": {"0": "بَ", "1": "تَ"}}',
        examplesJson: '{"Fathah": {"2": "ثَ"}}',
        audioLessonMapJson: '[]',
      );
      expect(data.expectedText('Fathah', 0), 'بَ');
      expect(data.expectedText('Fathah', 2), 'ثَ');
      expect(data.expectedText('Fathah', 99), isNull);
      expect(data.exampleIndices('Fathah'), [0, 1]);
    });
  });

  group('scoring', () {
    test('alignWords marks substitutions', () {
      final feedback = alignWords('ومن يعمل', 'ومن يعلم');
      expect(
        feedback.map((w) => w.status),
        [WordStatus.correct, WordStatus.substituted],
      );
    });
  });
}

/// Builds a minimal mono PCM16 WAV in memory for tests.
Uint8List _makeWavPcm16({
  required int sampleRate,
  required List<int> samples,
}) {
  final dataSize = samples.length * 2;
  final bytes = BytesBuilder();
  void ascii(String s) => bytes.add(s.codeUnits);
  void u32(int v) {
    final b = ByteData(4)..setUint32(0, v, Endian.little);
    bytes.add(b.buffer.asUint8List());
  }

  void u16(int v) {
    final b = ByteData(2)..setUint16(0, v, Endian.little);
    bytes.add(b.buffer.asUint8List());
  }

  ascii('RIFF');
  u32(36 + dataSize);
  ascii('WAVE');
  ascii('fmt ');
  u32(16);
  u16(1); // PCM
  u16(1); // mono
  u32(sampleRate);
  u32(sampleRate * 2);
  u16(2); // block align
  u16(16); // bits
  ascii('data');
  u32(dataSize);
  for (final s in samples) {
    u16(s & 0xFFFF);
  }
  return bytes.toBytes();
}
