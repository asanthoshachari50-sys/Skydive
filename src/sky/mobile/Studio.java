package sky.mobile;

import android.content.*;
import android.net.Uri;
import android.os.*;
import android.speech.tts.*;
import android.widget.*;
import java.io.*;
import java.util.*;

final class Studio {
  final Panel p;
  final Handler main = new Handler(Looper.getMainLooper());
  Story story = new Story();
  Movie job;
  Uri last;
  boolean waiting;

  Studio(Panel panel) {
    p = panel;
  }

  void delete(Movie m) {
    if (m.wav != null) m.wav.delete();
  }

  void cancel() {
    Movie m = job;
    job = null;
    main.removeCallbacksAndMessages(null);
    if (m != null) {
      m.cancelled = true;
      if (waiting) {
        p.voice.stop();
        delete(m);
      }
    }
    waiting = false;
  }

  void close() {
    cancel();
    story = new Story();
    last = null;
  }

  void describe() {
    StringBuilder s = new StringBuilder("STORYBOARD    /    12 SEC\n");
    for (int i = 0; i < 3; i++)
      s.append("\n0").append(i + 1).append("    ").append(story.lines[i]).append("\n");
    s.append("\n").append(new String[] {"Orange", "Blue", "Purple", "Green", "Pink"}[story.theme]);
    if (story.music) s.append("   •   Music");
    if (story.narrate) s.append("   •   Voice");
    p.board.setText(s);
    p.board.setVisibility(0);
  }

  boolean handle(String raw) {
    String request = Commands.clean(raw).toLowerCase(Locale.ROOT);
    if (request.matches("share (the |my )?(video|export|ad|reel)")) {
      if (last == null || job != null) p.status.setText("Export video first");
      else {
        Intent send =
            new Intent(Intent.ACTION_SEND)
                .setType("video/mp4")
                .putExtra(Intent.EXTRA_STREAM, last)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        p.startActivity(
            Intent.createChooser(send, "Share Sky video").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        p.board.setVisibility(8);
        p.status.setText("Choose where to share");
      }
      return true;
    }
    if (story.lines != null && request.matches("copy (the |my )?(storyboard|script|draft)")) {
      p.getSystemService(ClipboardManager.class)
          .setPrimaryClip(ClipData.newPlainText("Sky storyboard", String.join("\n", story.lines)));
      p.status.setText("Storyboard copied");
      return true;
    }
    if (story.lines != null
        && request.matches(
            "(find|search( youtube)? for) (background )?music for (this|the|my) (ad|video|reel)")) {
      p.board.setVisibility(8);
      Commands search =
          new Commands("search YouTube for instrumental background music for " + story.lines[0]);
      p.status.setText(Home.launch(p, search));
      return true;
    }

    if (last != null
        && Commands.clean(raw).matches("(?i)(play|open|show) (the |my )?(video|export)")) {
      p.startActivity(
          new Intent(Intent.ACTION_VIEW)
              .setDataAndType(last, "video/mp4")
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION));
      p.board.setVisibility(8);
      p.status.setText("Opening video");
      return true;
    }
    String result = story.update(raw);
    if (result == null) {
      if (job != null && new Commands(raw).action.equals("read")) {
        p.status.setText("Cancel export before reading");
        return true;
      }
      p.board.setVisibility(8);
      return false;
    }
    switch (result) {
      case "discard":
        cancel();
        p.board.setVisibility(8);
        p.status.setText("Draft discarded");
        break;
      case "cancel":
        boolean busy = job != null;
        cancel();
        p.status.setText(busy ? "Export cancelled" : "No export running");
        break;
      case "draft":
        last = null;
        cancel();
        describe();
        p.status.setText("Edit a scene or say Export video");
        break;
      case "export":
        if (job != null) {
          p.status.setText("Already exporting");
          break;
        }
        if (Build.VERSION.SDK_INT < 29) {
          p.status.setText("Export needs Android 10 or newer");
          break;
        }
        describe();
        start();
        break;
      default:
        p.status.setText(result);
    }
    return true;
  }

  void error(Movie m, String message) {
    if (job == m) {
      cancel();
      p.status.setText(message);
      Toast.makeText(p, message, 1).show();
    }
  }

  void start() {
    Movie m = new Movie(p, story);
    job = m;
    if (!story.narrate) {
      render(m);
      return;
    }
    String problem = "Try Remove voiceover, then Export video";
    try {
      if (!p.ready || p.voice.setLanguage(Locale.forLanguageTag(UI.lang(p))) < 0) {
        error(m, problem);
        return;
      }
      m.wav = File.createTempFile("sky", ".wav", p.getCacheDir());
      waiting = true;
      String id = m.wav.getName();
      p.voice.setOnUtteranceProgressListener(
          new UtteranceProgressListener() {
            public void onStart(String key) {}

            public void onDone(String key) {
              if (id.equals(key))
                main.post(
                    () -> {
                      if (job == m && waiting) render(m);
                    });
            }

            public void onError(String key) {
              if (id.equals(key)) main.post(() -> error(m, problem));
            }
          });
      p.status.setText("Creating voiceover…");
      main.postDelayed(
          () -> {
            if (job == m && waiting) error(m, problem);
          },
          20000);
      if (p.voice.synthesizeToFile(String.join(". ", m.lines), new Bundle(), m.wav, id) != 0)
        error(m, problem);
    } catch (Exception e) {
      error(m, problem);
    }
  }

  void render(Movie m) {
    waiting = false;
    p.status.setText("Rendering   •   Say Cancel export");
    new Thread(
            () -> {
              try {
                Uri uri = m.render();
                main.post(
                    () -> {
                      if (job == m) {
                        job = null;
                        last = uri;
                        p.status.setText("Saved to Movies/Sky   •   Say Play video");
                        Toast.makeText(p, "Saved to Movies/Sky", 1).show();
                      }
                    });
              } catch (Exception e) {
                main.post(
                    () ->
                        error(
                            m,
                            m.wav != null
                                ? "Export failed. Try shorter lines or remove voiceover"
                                : "Export failed. Check storage and video support"));
              } finally {
                delete(m);
              }
            },
            "SkyExport")
        .start();
  }
}
