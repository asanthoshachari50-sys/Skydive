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
  int silence;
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
    if (panel.voice != null && panel.voice.isSpeaking()) {
      retry(280);
      return;
    }
    int ticket = gate.next();
    try {
      recognizer = SpeechRecognizer.createSpeechRecognizer(this);
      recognizer.setRecognitionListener(new Turn(ticket));
      Intent i =
          new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
              .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang(this))
              .putExtra(
                  RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
              .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
      if (panel.studio.job != null) panel.status.setText("Exporting  ·  Listening…");
      else if (panel.status.getText().toString().startsWith("Starting")
          || panel.status.getText().toString().startsWith("Trying"))
        panel.status.setText("Listening…   ·   Tap to stop");
      else panel.status.setText(panel.status.getText() + "  ·  Listening…");
      panel.pulse(true, 0);
      recognizer.startListening(i);
      queue.postDelayed(
          () -> {
            if (gate.valid(ticket)) finish();
          },
          45000);
    } catch (RuntimeException e) {
      fail("Voice service unavailable");
    }
  }

  void fail(String reason) {
    android.widget.Toast.makeText(this, reason, 1).show();
    finish();
  }

  class Turn implements RecognitionListener {
    final int ticket;

    Turn(int t) {
      ticket = t;
    }

    boolean current() {
      return gate.valid(ticket);
    }

    void receive(Bundle b, boolean last) {
      if (!current()) return;
      ArrayList<String> choices =
          b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
      String text = choices == null || choices.isEmpty() ? "" : choices.get(0).trim();
      if (text.isEmpty()) {
        if (last) onError(7);
        return;
      }
      panel.caption.setText(text);
      Commands command = new Commands(text);
      if (command.action.equals("exit")) {
        finish();
        return;
      }
      if (!last) return;
      gate.next();
      release();
      silence = 0;
      try {
        panel.run(text);
      } catch (RuntimeException e) {
        panel.status.setText("Action unavailable");
      }
      if (!gate.running || panel == null) return;
      retry(command.action.equals("read") ? 1100 : 650);
    }

    public void onPartialResults(Bundle b) {
      receive(b, false);
    }

    public void onResults(Bundle b) {
      receive(b, true);
    }

    public void onError(int e) {
      if (!current()) return;
      if ((e == 6 || e == 7) && panel.studio.job != null && ++silence < 15) {
        retry(650);
        return;
      }
      if ((e == 6 || e == 7 || e == 8) && ++silence <= 5) {
        panel.status.setText("Trying again…   ·   Tap to stop");
        retry(e == 8 ? 1200 : 550);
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
      if (current()) panel.caption.setText("…");
    }

    public void onReadyForSpeech(Bundle b) {}

    public void onEndOfSpeech() {
      if (current()) panel.status.setText("Processing…   ·   Tap to stop");
    }

    public void onBufferReceived(byte[] b) {}

    public void onEvent(int n, Bundle b) {}
  }
}
