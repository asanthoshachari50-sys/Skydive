package sky.mobile;

import android.content.*;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.*;
import java.io.*;
import java.nio.*;
import java.util.*;

final class Movie {
  static final int W = 432, H = 768, FPS = 15, RATE = 24000;
  static final int[] colors = {0xffff733d, 0xff498cff, 0xffa47cff, 0xff32d8aa, 0xffff6498};
  final String[] lines;
  final int color;
  final boolean music;
  final Context ctx;
  volatile boolean cancelled;
  File wav;

  Movie(Context c, Story s) {
    ctx = c;
    lines = s.lines.clone();
    color = colors[s.theme];
    music = s.music;
  }

  void draw(Canvas canvas, int frame) {
    int scene = frame / (4 * FPS);
    float t = (frame % (4 * FPS)) / (4f * FPS);
    Paint p = new Paint(3);
    int ink = 0xff10111a;
    canvas.drawColor(ink);
    float x = scene == 1 ? 410 - 320 * t : 20 + 385 * t;
    p.setShader(
        new RadialGradient(x, scene == 1 ? 670 : 100, 505, color, ink, Shader.TileMode.CLAMP));
    canvas.drawRect(0, 0, W, H, p);
    p.setShader(null);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.5f);
    p.setColor(0x70ffffff);
    for (int n = 0; n < 13; n++)
      canvas.drawCircle(x, scene == 1 ? 670 : 100, 68 + n * 12 + 35 * t, p);
    p.setStyle(Paint.Style.FILL);
    for (int i = 0; i < 3; i++) {
      p.setColor(i == scene ? Color.WHITE : 0x55ffffff);
      canvas.drawRoundRect(30 + i * 32, 54, 54 + i * 32, 59, 3, 3, p);
    }
    TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    tp.setTypeface(Typeface.create("sans-serif-black", 1));
    tp.setColor(Color.WHITE);
    tp.setShadowLayer(8, 0, 2, 0x66000000);
    String line = lines[scene];
    StaticLayout layout;
    int size = 72;
    do {
      tp.setTextSize(size);
      layout =
          StaticLayout.Builder.obtain(line, 0, line.length(), tp, W - 64)
              .setAlignment(Layout.Alignment.ALIGN_NORMAL)
              .build();
      size -= 3;
    } while (layout.getHeight() > 400 && size > 15);
    canvas.save();
    canvas.translate(32, 390 - layout.getHeight() / 2f + 32 * (float) Math.pow(1 - t, 5));
    layout.draw(canvas);
    canvas.restore();
    p.setColor(color);
    canvas.drawRoundRect(32, 700, 32 + 368 * (scene + t) / 3, 707, 4, 4, p);
  }

  void check() throws IOException {
    if (cancelled || Thread.currentThread().isInterrupted()) throw new IOException();
  }

  // Accept PCM16 mono WAV from Android speech engines. Skip optional RIFF chunks.
  short[] speech() throws IOException {
    try (RandomAccessFile f = new RandomAccessFile(wav, "r")) {
      if (f.readInt() != 0x52494646) throw new IOException();
      f.seek(12);
      int rate = 0;
      while (f.getFilePointer() + 8 <= f.length()) {
        int tag = f.readInt(), len = Integer.reverseBytes(f.readInt());
        if (len < 0) break;
        long next = f.getFilePointer() + len + (len & 1);
        if (tag == 0x666d7420 && len >= 16) {
          if (f.readInt() != 0x01000100) throw new IOException();
          rate = Integer.reverseBytes(f.readInt());
          f.skipBytes(6);
          if (f.readUnsignedShort() != 4096) throw new IOException();
        } else if (tag == 0x64617461 && rate > 0 && len > 2 && len <= 8000000) {
          byte[] data = new byte[len];
          f.readFully(data);
          ShortBuffer raw = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
          int count = (int) Math.min(RATE * 11.65, raw.limit() * (double) RATE / rate);
          if (count < 1 || raw.limit() / (double) count > 1.4 * rate / RATE)
            throw new IOException();
          short[] samples = new short[count];
          for (int i = 0; i < count; i++)
            samples[i] = raw.get((int) ((long) i * raw.limit() / count));
          return samples;
        }
        f.seek(next);
      }
      throw new IOException();
    }
  }

  static final double[] notes = {261.63, 329.63, 392, 493.88, 440, 392, 329.63, 293.66};

  short sample(int i, short[] speech) {
    double t = i / (double) RATE,
        beat = t % .5,
        f = notes[(int) (t * 2) % 8],
        phase = 2 * Math.PI * f * beat;
    double y =
        music
            ? 3100
                * (Math.sin(phase) + .42 * Math.sin(phase / 2))
                * Math.exp(-6 * beat)
                * Math.min(1, beat * 120)
                * Math.min(1, 12 - t)
            : 0;
    int j = i - RATE / 5;
    if (j >= 0 && j < speech.length) y += speech[j] * .85;
    return (short) Math.max(-32768, Math.min(32767, y));
  }

  final Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
  final Canvas canvas = new Canvas(bmp);
  final int[] pixels = new int[W * H];

  void videoInput(Image img, int frame) {
    draw(canvas, frame);
    bmp.getPixels(pixels, 0, W, 0, 0, W, H);
    Image.Plane[] planes = img.getPlanes();
    ByteBuffer y = planes[0].getBuffer(), u = planes[1].getBuffer(), v = planes[2].getBuffer();
    int ys = planes[0].getRowStride(), us = planes[1].getRowStride(), vs = planes[2].getRowStride();
    int up = planes[1].getPixelStride(), vp = planes[2].getPixelStride();
    for (int row = 0; row < H; row++)
      for (int col = 0; col < W; col++) {
        int px = pixels[row * W + col], r = (px >> 16) & 255, g = (px >> 8) & 255, b = px & 255;
        y.put(row * ys + col, (byte) (16 + ((66 * r + 129 * g + 25 * b + 128) >> 8)));
        if (((row | col) & 1) == 0) {
          u.put(
              row / 2 * us + col / 2 * up,
              (byte) (128 + ((-38 * r - 74 * g + 112 * b + 128) >> 8)));
          v.put(
              row / 2 * vs + col / 2 * vp, (byte) (128 + ((112 * r - 94 * g - 18 * b + 128) >> 8)));
        }
      }
  }

  static class Packet {
    byte[] data;
    long time;
    int flags;

    Packet(ByteBuffer b, MediaCodec.BufferInfo info) {
      b.position(info.offset);
      b.limit(info.offset + info.size);
      data = new byte[info.size];
      b.get(data);
      time = info.presentationTimeUs;
      flags = info.flags;
    }
  }

  final ArrayList<Packet> audio = new ArrayList<>();
  int audioTrack = -1;

  void encode(MediaMuxer mux, boolean video, short[] speech) throws Exception {
    String mime = video ? "video/avc" : "audio/mp4a-latm";
    MediaFormat fmt =
        video
            ? MediaFormat.createVideoFormat(mime, W, H)
            : MediaFormat.createAudioFormat(mime, RATE, 1);
    fmt.setInteger(MediaFormat.KEY_BIT_RATE, video ? 2400000 : 96000);
    if (video) {
      fmt.setInteger(
          MediaFormat.KEY_COLOR_FORMAT,
          MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
      fmt.setInteger(MediaFormat.KEY_FRAME_RATE, FPS);
      fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
    } else
      fmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
    MediaCodec codec = MediaCodec.createEncoderByType(mime);
    try {
      codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      codec.start();
      int rate = video ? FPS : RATE, index = 0, track = -1, idle = 0, packet = 0;
      boolean sent = false;
      MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
      while (true) {
        check();
        if (++idle > 500) throw new IOException();
        int in = sent ? -1 : codec.dequeueInputBuffer(10000);
        if (in >= 0) {
          idle = 0;
          int size = 0;
          long pts = index * 1000000L / rate;
          if (index >= 12 * rate) sent = true;
          else if (video) {
            videoInput(codec.getInputImage(in), index++);
            size = W * H * 3 / 2;
          } else {
            ByteBuffer b = codec.getInputBuffer(in).order(ByteOrder.LITTLE_ENDIAN);
            b.clear();
            int n = Math.min(12 * RATE - index, Math.min(1024, b.remaining() / 2));
            size = n * 2;
            for (int k = 0; k < n; k++) b.putShort(sample(index++, speech));
          }
          codec.queueInputBuffer(in, 0, size, pts, sent ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
        }
        int out = codec.dequeueOutputBuffer(info, sent ? 10000 : 0);
        if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          track = mux.addTrack(codec.getOutputFormat());
          if (video) mux.start();
          else audioTrack = track;
        } else if (out >= 0) {
          idle = 0;
          boolean end = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
          if (info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
            ByteBuffer b = codec.getOutputBuffer(out);
            if (video) {
              while (packet < audio.size()
                  && (end || audio.get(packet).time <= info.presentationTimeUs))
                writeAudio(mux, audio.get(packet++));
              mux.writeSampleData(track, b, info);
            } else if (info.presentationTimeUs >= 0) audio.add(new Packet(b, info));
          }
          codec.releaseOutputBuffer(out, false);
          if (end) break;
        }
      }
      if (video) while (packet < audio.size()) writeAudio(mux, audio.get(packet++));
      if (track < 0 || (!video && audio.isEmpty())) throw new IOException();
    } finally {
      codec.release();
    }
  }

  void writeAudio(MediaMuxer mux, Packet p) {
    MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    info.set(0, p.data.length, p.time, p.flags);
    mux.writeSampleData(audioTrack, ByteBuffer.wrap(p.data), info);
  }

  Uri render() throws Exception {
    File temp = File.createTempFile("movie", ".mp4", ctx.getCacheDir());
    try {
      short[] samples = wav == null ? new short[0] : speech();
      MediaMuxer mux = new MediaMuxer(temp.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
      try {
        if (music || wav != null) encode(mux, false, samples);
        encode(mux, true, samples);
        mux.stop();
      } finally {
        mux.release();
      }
      check();
      ContentResolver cr = ctx.getContentResolver();
      ContentValues values = new ContentValues();
      values.put("_display_name", "Sky-" + System.currentTimeMillis() + ".mp4");
      values.put("mime_type", "video/mp4");
      values.put("relative_path", "Movies/Sky");
      values.put("is_pending", 1);
      Uri uri = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
      if (uri == null) throw new IOException();
      try {
        try (InputStream in = new FileInputStream(temp);
            OutputStream out = cr.openOutputStream(uri)) {
          byte[] bytes = new byte[32768];
          int n;
          while ((n = in.read(bytes)) != -1) {
            check();
            out.write(bytes, 0, n);
          }
        }
        check();
        values.clear();
        values.put("is_pending", 0);
        if (cr.update(uri, values, null, null) < 1) throw new IOException();
        return uri;
      } catch (Exception e) {
        cr.delete(uri, null, null);
        throw e;
      }
    } finally {
      temp.delete();
      bmp.recycle();
    }
  }
}
