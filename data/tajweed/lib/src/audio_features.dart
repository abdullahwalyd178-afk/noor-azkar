import 'dart:math' as math;
import 'dart:typed_data';

import 'model_io.dart';

/// Which spectral feature to feed the model.
///
/// ASSUMPTION: the model file does not say what its 129 input features are.
/// [logMagnitude] (log1p of the STFT magnitude, n_fft = 256 -> 129 bins) is
/// the default because it is the standard recipe for this model family and
/// it fits the bin count exactly. If on-device decoding produces garbage,
/// switch to [magnitude] (raw STFT magnitude) — it is the only other
/// feature with exactly 129 bins for a 256-point FFT — and re-run
/// calibration. Do NOT use mel/MFCC here: 128 mel bins != 129.
enum FeatureKind { logMagnitude, magnitude }

/// Result of decoding a WAV file to mono float samples.
class DecodedAudio {
  const DecodedAudio({
    required this.samples,
    required this.sampleRateHz,
  });

  /// Mono samples in [-1.0, 1.0].
  final List<double> samples;

  /// Sample rate read from the WAV header.
  final int sampleRateHz;

  double get durationSeconds => samples.length / sampleRateHz;
}

/// Minimal PCM WAV decoder (pure Dart, no platform plugins).
///
/// Supports RIFF/WAVE, format PCM (1), 8 or 16 bit, mono or stereo
/// (stereo is mixed down to mono). Throws [FormatException] for anything
/// else — notably it does NOT decode m4a/aac: record to WAV on-device
/// (see README.md) instead of feeding the app's .m4a reference clips.
class WavDecoder {
  WavDecoder._();

  static DecodedAudio decode(Uint8List bytes) {
    if (bytes.length < 44 ||
        _ascii(bytes, 0, 4) != 'RIFF' ||
        _ascii(bytes, 8, 4) != 'WAVE') {
      throw const FormatException('Not a RIFF/WAVE file');
    }
    final data = ByteData.sublistView(bytes);
    int offset = 12;
    int? format;
    int? channels;
    int? sampleRate;
    int? bitsPerSample;
    int? dataStart;
    int? dataLength;
    while (offset + 8 <= bytes.length) {
      final id = _ascii(bytes, offset, 4);
      final size = data.getUint32(offset + 4, Endian.little);
      final chunkStart = offset + 8;
      if (id == 'fmt ') {
        format = data.getUint16(chunkStart, Endian.little);
        channels = data.getUint16(chunkStart + 2, Endian.little);
        sampleRate = data.getUint32(chunkStart + 4, Endian.little);
        bitsPerSample = data.getUint16(chunkStart + 14, Endian.little);
      } else if (id == 'data') {
        dataStart = chunkStart;
        dataLength = size;
        break;
      }
      offset = chunkStart + size + (size % 2);
    }
    if (format != 1) {
      throw FormatException('Only PCM WAV (format 1) is supported, got $format');
    }
    if (channels == null || sampleRate == null || bitsPerSample == null) {
      throw const FormatException('WAV header is missing fmt information');
    }
    if (dataStart == null || dataLength == null) {
      throw const FormatException('WAV header is missing the data chunk');
    }
    if (bitsPerSample != 8 && bitsPerSample != 16) {
      throw FormatException(
          'Only 8/16-bit PCM is supported, got $bitsPerSample bit');
    }
    final bytesPerSample = bitsPerSample ~/ 8;
    final frameCount = dataLength ~/ (bytesPerSample * channels);
    final samples = List<double>.filled(frameCount, 0.0);
    for (var f = 0; f < frameCount; f++) {
      var acc = 0.0;
      for (var c = 0; c < channels; c++) {
        final pos = dataStart + (f * channels + c) * bytesPerSample;
        double v;
        if (bitsPerSample == 16) {
          v = data.getInt16(pos, Endian.little) / 32768.0;
        } else {
          v = (data.getUint8(pos) - 128) / 128.0;
        }
        acc += v;
      }
      samples[f] = acc / channels;
    }
    return DecodedAudio(samples: samples, sampleRateHz: sampleRate);
  }

  static String _ascii(Uint8List bytes, int start, int length) {
    return String.fromCharCodes(bytes.sublist(start, start + length));
  }
}

/// Naive linear-interpolation resampler.
///
/// Good enough for 44.1 kHz -> 16 kHz of short recitation clips. It is a
/// deliberate simplification: for production quality, resample with a
/// proper anti-aliased resampler (or record at 16 kHz in the first place —
/// see README.md).
class Resampler {
  Resampler._();

  static List<double> toSampleRate(
    List<double> samples,
    int inputRateHz,
    int targetRateHz,
  ) {
    if (inputRateHz == targetRateHz) return List<double>.of(samples);
    final ratio = inputRateHz / targetRateHz;
    final outLength = (samples.length / ratio).floor();
    final out = List<double>.filled(outLength, 0.0);
    for (var i = 0; i < outLength; i++) {
      final pos = i * ratio;
      final i0 = pos.floor();
      final i1 = math.min(i0 + 1, samples.length - 1);
      final frac = pos - i0;
      out[i] = samples[i0] * (1.0 - frac) + samples[i1] * frac;
    }
    return out;
  }
}

/// STFT feature extraction: mono 16 kHz samples -> [nFrames] x [nBins]
/// float features, exactly matching the model input shape [1, 999, 129].
class AudioFeatures {
  AudioFeatures._();

  /// Full pipeline for a decoded clip: resample to 16 kHz, then extract
  /// [TajweedModelSpec.nFrames] frames of [FeatureKind] features.
  /// Short audio is zero-padded; the model's masking branch ignores the
  /// padded frames. Audio longer than one window is TRUNCATED to the
  /// first 999 frames — for full clips use [extractAll] + [chunkFrames].
  static List<List<double>> extract(
    DecodedAudio audio, {
    FeatureKind kind = FeatureKind.logMagnitude,
  }) {
    final samples16k = Resampler.toSampleRate(
      audio.samples,
      audio.sampleRateHz,
      TajweedModelSpec.sampleRateHz,
    );
    return framesFor(
      samples16k,
      frameCount: TajweedModelSpec.nFrames,
      kind: kind,
    );
  }

  /// Full pipeline for a decoded clip of ANY length: resample to 16 kHz,
  /// then extract one frame per hop over the whole clip. Pair with
  /// [chunkFrames] to split the result into 999-frame model windows.
  static List<List<double>> extractAll(
    DecodedAudio audio, {
    FeatureKind kind = FeatureKind.logMagnitude,
  }) {
    final samples16k = Resampler.toSampleRate(
      audio.samples,
      audio.sampleRateHz,
      TajweedModelSpec.sampleRateHz,
    );
    final totalFrames = samples16k.isEmpty
        ? 0
        : (samples16k.length - 1) ~/ TajweedModelSpec.hopLength + 1;
    return framesFor(
      samples16k,
      frameCount: totalFrames,
      kind: kind,
    );
  }

  /// Extract exactly [frameCount] frames from raw 16 kHz samples.
  /// Frames past the end of the audio are all zeros (padding).
  static List<List<double>> framesFor(
    List<double> samples16k, {
    required int frameCount,
    FeatureKind kind = FeatureKind.logMagnitude,
  }) {
    final nFft = TajweedModelSpec.nFft;
    final hop = TajweedModelSpec.hopLength;
    final nBins = TajweedModelSpec.nBins;
    final window = _hannWindow(nFft);
    final out = List<List<double>>.generate(
      frameCount,
      (_) => List<double>.filled(nBins, 0.0),
    );
    final re = List<double>.filled(nFft, 0.0);
    final im = List<double>.filled(nFft, 0.0);
    for (var f = 0; f < frameCount; f++) {
      final start = f * hop;
      if (start >= samples16k.length) break; // rest stays zero (padding)
      for (var n = 0; n < nFft; n++) {
        final idx = start + n;
        final s = idx < samples16k.length ? samples16k[idx] : 0.0;
        re[n] = s * window[n];
        im[n] = 0.0;
      }
      _fft(re, im);
      for (var b = 0; b < nBins; b++) {
        final mag = math.sqrt(re[b] * re[b] + im[b] * im[b]);
        out[f][b] =
            kind == FeatureKind.logMagnitude ? math.log(1.0 + mag) : mag;
      }
    }
    return out;
  }

  /// Split a long frame sequence into 999-frame windows for chunked
  /// inference. Each chunk is a separate model run.
  static List<List<List<double>>> chunkFrames(
    List<List<double>> frames, {
    int chunkSize = TajweedModelSpec.nFrames,
  }) {
    final chunks = <List<List<double>>>[];
    for (var start = 0; start < frames.length; start += chunkSize) {
      final end = math.min(start + chunkSize, frames.length);
      final chunk = frames.sublist(start, end);
      // Pad the last chunk with zero frames so every chunk is exactly
      // [nFrames x nBins] — the model's masking ignores the padding.
      while (chunk.length < chunkSize) {
        chunk.add(List<double>.filled(TajweedModelSpec.nBins, 0.0));
      }
      chunks.add(chunk);
    }
    return chunks;
  }

  /// How many 999-frame windows a clip of [durationSeconds] needs.
  static int chunkCountForDuration(double durationSeconds) {
    final totalFrames =
        (durationSeconds * TajweedModelSpec.sampleRateHz /
                TajweedModelSpec.hopLength)
            .ceil();
    return (totalFrames / TajweedModelSpec.nFrames).ceil().clamp(1, 1 << 20);
  }

  static List<double> _hannWindow(int n) {
    return List<double>.generate(
      n,
      (i) => 0.5 - 0.5 * math.cos(2.0 * math.pi * i / (n - 1)),
    );
  }

  /// Iterative radix-2 Cooley-Tukey FFT, in place. [n] must be a power of 2.
  static void _fft(List<double> re, List<double> im) {
    final n = re.length;
    var j = 0;
    for (var i = 1; i < n; i++) {
      var bit = n >> 1;
      while (j & bit != 0) {
        j ^= bit;
        bit >>= 1;
      }
      j ^= bit;
      if (i < j) {
        final tr = re[i];
        re[i] = re[j];
        re[j] = tr;
        final ti = im[i];
        im[i] = im[j];
        im[j] = ti;
      }
    }
    var len = 2;
    while (len <= n) {
      final ang = -2.0 * math.pi / len;
      final wr = math.cos(ang);
      final wi = math.sin(ang);
      for (var i = 0; i < n; i += len) {
        var cwr = 1.0;
        var cwi = 0.0;
        for (var k = 0; k < len ~/ 2; k++) {
          final ur = re[i + k];
          final ui = im[i + k];
          final vr = re[i + k + len ~/ 2] * cwr -
              im[i + k + len ~/ 2] * cwi;
          final vi = re[i + k + len ~/ 2] * cwi +
              im[i + k + len ~/ 2] * cwr;
          re[i + k] = ur + vr;
          im[i + k] = ui + vi;
          re[i + k + len ~/ 2] = ur - vr;
          im[i + k + len ~/ 2] = ui - vi;
          final nextWr = cwr * wr - cwi * wi;
          cwi = cwr * wi + cwi * wr;
          cwr = nextWr;
        }
      }
      len <<= 1;
    }
  }
}
