package sky.mobile;

import static sky.mobile.UI.*;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.ArrayList;

public class Session extends Service {
  static Session live;
  static final String END = "sky.mobile.END";
  final Handler queue = new Handler(Looper.getMainLooper());
  final Gate gate = new Gate();
  SpeechRecognizer recognizer;
  Panel panel;
  int silence, failures;
  boolean local, segments;
  long lastCommand;
  final Runnable watchdog =
      () -> {
        if (!gate.running) return;
        if (SystemClock.elapsedRealtime() - lastCommand >= 600000) {
          fail("Sky paused after ten minutes of silence");
          return;
        }
        retry(420);
      };

  void monitor() {
    queue.removeCallbacks(watchdog);
    queue.postDelayed(watchdog, 60000);
  }

  boolean receiver;
  final BroadcastReceiver off =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          finish();
        }
      };

  public IBinder onBind(Intent intent) {
    return null;
  }

  public int onStartCommand(Intent request, int flags, int id) {
    if (request == null || END.equals(request.getAction()) || Panel.live == null) {
      finish();
      return START_NOT_STICKY;
    }
    try {
      NotificationManager nm = getSystemService(NotificationManager.class);
      nm.createNotificationChannel(
          new NotificationChannel(
              "voice", "Sky voice session", NotificationManager.IMPORTANCE_LOW));
      PendingIntent end =
          PendingIntent.getService(
              this,
              0,
              new Intent(this, Session.class).setAction(END),
              PendingIntent.FLAG_IMMUTABLE);
      int icon = getResources().getIdentifier("icon", "drawable", getPackageName());
      startForeground(
          42,
          new Notification.Builder(this, "voice")
              .setSmallIcon(icon)
              .setContentTitle("Sky voice session")
              .setContentText("Tap to stop listening")
              .setContentIntent(end)
              .setOngoing(true)
              .build());
      if (!receiver) {
        registerReceiver(off, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        receiver = true;
      }
      live = this;
      panel = Panel.live;
      panel.show();
      silence = 0;
      lastCommand = SystemClock.elapsedRealtime();
      failures = 0;
      local = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
      segments = Build.VERSION.SDK_INT >= 33;
      gate.start();
      queue.removeCallbacksAndMessages(null);
      release();
      listen();
    } catch (RuntimeException e) {
      android.widget.Toast.makeText(
              this, "Unable to start Sky. Check microphone and accessibility access.", 1)
          .show();
      finish();
    }
    return START_NOT_STICKY;
  }

  void release() {
    SpeechRecognizer old = recognizer;
    recognizer = null;
    if (old != null) {
      try {
        old.cancel();
      } finally {
        old.destroy();
      }
    }
  }

  void cleanup() {
    gate.stop();
    queue.removeCallbacksAndMessages(null);
    if (live == this) live = null;
    release();
    if (panel != null) {
      panel.hide();
      panel = null;
    }
    if (receiver) {
      unregisterReceiver(off);
      receiver = false;
    }
  }

  void finish() {
    cleanup();
    stopForeground(true);
    stopSelf();
  }

  public void onDestroy() {
    cleanup();
    super.onDestroy();
  }

  void retry(int delay) {
    queue.removeCallbacks(watchdog);
    int ticket = gate.next();
    release();
    panel.pulse(false, 0);
    queue.postDelayed(
        () -> {
          if (gate.valid(ticket)) listen();
        },
        delay);
  }

  void listen() {
    if (!gate.running
        || panel != Panel.live
        || getSystemService(KeyguardManager.class).isKeyguardLocked()) {
      finish();
      return;
    }
    if (SystemClock.elapsedRealtime() - lastCommand >= 600000) {
      fail("Sky paused after ten minutes of silence");
      return;
    }
    if (panel.voice != null && panel.voice.isSpeaking()) {
      retry(280);
      return;
    }
    int ticket = gate.next();
    try {
      recognizer =
          local && Build.VERSION.SDK_INT >= 31
              ? SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
              : SpeechRecognizer.createSpeechRecognizer(this);
      recognizer.setRecognitionListener(new Turn(ticket));
      Intent i =
          new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
              .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang(this))
              .putExtra(
                  RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
              .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
      if (segments)
        i.putExtra(
                RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 950L);
      if (panel.resultUntil < SystemClock.elapsedRealtime()) panel.status.setText("Connecting…");
      recognizer.startListening(i);
      monitor();
    } catch (RuntimeException e) {
      if (local) {
        local = false;
        retry(450);
      } else fail("Voice service unavailable");
    }
  }

  void fail(String reason) {
    android.widget.Toast.makeText(this, reason, 1).show();
    finish();
  }

  class Turn implements RecognitionListener {
    final int ticket;
    boolean receivedSegment;
    final long started = SystemClock.elapsedRealtime();

    Turn(int t) {
      ticket = t;
    }

    boolean current() {
      return gate.valid(ticket);
    }

    void receive(Bundle b, boolean last, boolean segment) {
      if (!current()) return;
      ArrayList<String> choices =
          b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
      String text = choices == null || choices.isEmpty() ? "" : choices.get(0).trim();
      if (text.isEmpty()) {
        if (last) onError(7);
        return;
      }
      panel.reveal();
      panel.caption.setText(text);
      Commands command = new Commands(text);
      if (command.action.equals("exit")) {
        finish();
        return;
      }
      if (!last) return;
      if (getSystemService(KeyguardManager.class).isKeyguardLocked()) {
        finish();
        return;
      }
      lastCommand = SystemClock.elapsedRealtime();
      boolean keep = segment && !command.action.equals("read");
      if (!keep) {
        gate.next();
        release();
      }
      silence = failures = 0;
      panel.status.setText("Working…");
      try {
        panel.run(text);
      } catch (RuntimeException e) {
        panel.status.setText("Action unavailable");
      }
      if (!gate.running || panel == null) return;
      panel.result();
      if (keep) {
        monitor();
        panel.pulse(true, 0);
        panel.status.setText(panel.status.getText() + "  ·  Listening…");
      } else retry(command.action.equals("read") ? 1100 : 350);
    }

    public void onPartialResults(Bundle b) {
      receive(b, false, false);
    }

    public void onResults(Bundle b) {
      if (!current()) return;
      if (receivedSegment) {
        retry(350);
        return;
      }
      receive(b, true, false);
    }

    public void onSegmentResults(Bundle b) {
      if (!current()) return;
      receivedSegment = true;
      receive(b, true, true);
    }

    public void onEndOfSegmentedSession() {
      if (!current()) return;
      if (!receivedSegment && SystemClock.elapsedRealtime() - started < 1500) segments = false;
      retry(receivedSegment ? 350 : 950);
    }

    public void onError(int e) {
      if (!current()) return;
      if (e == 6 || e == 7) {
        panel.compact();
        silence++;
        if (silence > 2 && SystemClock.elapsedRealtime() - started < 1200) {
          if (segments) segments = false;
          else if (local) local = false;
          else if (silence > 7) {
            fail("Speech service is not listening. Check language settings.");
            return;
          }
        }
        retry(silence < 4 ? 450 : 1000);
        return;
      }
      if (local && e != 9) {
        local = false;
        retry(550);
        return;
      }
      if (segments && e != 9) {
        segments = false;
        retry(650);
        return;
      }
      if ((e == 1 || e == 2 || e == 3 || e == 4 || e == 5 || e == 8 || e == 10 || e == 11)
          && ++failures <= 4) {
        panel.status.setText("Reconnecting microphone…");
        retry(900 * failures);
        return;
      }
      fail(
          e == 6 || e == 7
              ? "Sky stopped after silence"
              : e == 9
                  ? "Allow microphone access"
                  : e == 12 || e == 13
                      ? "Choose an installed speech language"
                      : "Voice service error " + e);
    }

    public void onRmsChanged(float v) {
      if (current()) panel.pulse(true, Math.max(0, Math.min(1, v / 9)));
    }

    public void onBeginningOfSpeech() {
      if (current()) {
        panel.reveal();
        panel.caption.setText("…");
        panel.status.setText("Listening…");
      }
    }

    public void onReadyForSpeech(Bundle b) {
      if (current()) {
        panel.pulse(true, 0);
        if (panel.resultUntil < SystemClock.elapsedRealtime())
          panel.status.setText(panel.studio.job != null ? "Exporting · Listening…" : "Listening…");
        else if (!panel.status.getText().toString().contains("Listening"))
          panel.status.setText(panel.status.getText() + " · Listening…");
      }
    }

    public void onEndOfSpeech() {
      if (current()) panel.status.setText("Processing…   ·   Tap to stop");
    }

    public void onBufferReceived(byte[] b) {}

    public void onEvent(int n, Bundle b) {}
  }
}
