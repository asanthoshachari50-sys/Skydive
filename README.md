# Sky 0.4 for Android

Independent Android voice controller. Tap **Start Sky** to start a microphone session with a glowing cloud at the top of the screen. No keyboard, account or API key is required.

## First session

1. Choose a speech language in the upper left. Select Set up Sky and review the accessibility disclosure. Enable Sky in Android Accessibility only if you trust the app.
2. Return to Sky, tap Start Sky and allow microphone access. Look for the listening indicator.
3. Say one command at a time. The caption shows partial words when your recognizer provides them and the final result otherwise. Wait for Listening before the next request.
4. Say **Stop**, **Stop listen** or **Stop listening**. Tap the cloud or caption at any time to close the session, including during read-aloud or if Android misses a command. The notification also stops Sky when shown.

The session ends on screen off, repeated silence or a recognition failure. Speaking is turn-based, with short gaps while actions run. A new session requires another tap on Start Sky. Stopping does not undo a completed action. Turn off Sky in Accessibility to revoke screen access.

## Try these commands

| Say | Expected action |
| --- | --- |
| Open Settings | Launch Android settings |
| Find Bluetooth | Outline a matching visible label for three seconds |
| Scroll down / Go back / Go home | Request navigation |
| Search YouTube for Telugu songs | Show search results |
| Directions to Chennai | Open a directions link |
| Set a timer for 5 minutes | Hand off to the clock app |
| Pause music / Next track | Send a media key to the active player |
| Read screen | Speak accessible labels, then resume listening |
| Dial 12345 / Draft I will arrive soon | Prepare a number or SMS for manual confirmation |

English has the most commands. Telugu, Tamil, Hindi, Kannada, Malayalam, Marathi and Bengali have selected phrases. Choose one recognition language at a time. Voice packs and app names vary by device. Try “వినడం ఆపు”, “கேட்பதை நிறுத்து” or “सुनना बंद करो” to stop. See Commands.java for exact phrases. This is a local command parser with Android app handoffs. It cannot autonomously operate arbitrary apps.

## Privacy

The transcript is visible over other apps. Sky does not save audio, transcripts or screen text and requests no direct internet access. Android speech and text-to-speech providers may process data online. External apps receive queries you request. Accessibility can see screen content. Read and find skip password and editable nodes. Avoid sensitive screens.

## Build and test

Use Linux, Java 21 with keytool, zip, Android SDK platform 35, build tools 35.0.0 and [ECJ 3.39.0](https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.39.0/ecj-3.39.0.jar).

    export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
    export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
    export ECJ="$HOME/ecj-3.39.0.jar"
    bash test.sh
    bash build.sh

The build creates ../Sky-0.4.apk and a local debug signing key. Keep the key private. A build signed with a different key cannot update an existing installation in place. The tests check parsing and stale session callbacks. They do not test actual microphone recognition or device behavior.

For device testing, try a search followed by Stop listening. Wait through a full recognition interval and confirm the cloud and microphone indicator disappear. Start again and tap the cloud during speech. Repeat after a screen lock and in your selected language.
