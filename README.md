# Sky 1.0 for Android

Independent Android voice controller. Tap **Start Sky** to start a microphone session with a glowing cloud at the top of the screen. Local phone commands work without an AI key.

## Natural requests and sequences

- Try “Turn it down then open YouTube”, “Wake me up at seven thirty AM”, “Pull up Instagram”, “Set a five minute timer” or “Connect me to Amma”.
- Say “Search Chrome for guitar lessons”, then “Search the same on YouTube”. Search terms are held in memory for follow-ups for two minutes or until the session ends.
- Connect up to four supported actions with “then”. Put message drafts, calls, timers and alarms last. Searches and message text can include the word “then”, so keep them last too. A new command interrupts pending steps. Actions already requested cannot be undone. Sky waits briefly between steps and cannot verify that another app has finished loading.

## Optional Ask Sky

Tap **AI · Optional** on the Sky home screen. Save your personal Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey). Never publish the key or paste it in chat. Start a session and say “Ask Sky” followed by a request. Recognition also accepts “స్కైని అడుగు”, “स्काई से पूछो” and “ஸ்கை கேள்”. Choose a matching recognition language.

Try “Ask Sky, I want to study. Set the volume to twenty percent and find beginner Python lessons on YouTube.” Review the proposed steps and say “Run plan” within 30 seconds or “Cancel”. Sky only accepts supported actions. Calls and sending drafts still require separate confirmations. A search opens results. The assistant cannot directly operate arbitrary app interfaces or verify completion. For general questions, answers use the selected Android voice if available. Listening pauses during speech. Tap the cloud to interrupt.

This optional mode sends the text of explicitly requested AI turns to Google Gemini 3.1 Flash-Lite. It does not automatically include the app inventory, screen, contacts, raw audio or earlier turns. Spoken names, numbers and message contents in a request are included. Avoid sensitive content. Google usage limits and charges may apply. The API key is encrypted using Android Keystore on this device. Remove it in the same settings dialog. This personal configuration is unsuitable for distributing a shared service key.

## Voice follow-ups

After Sky asks for a message or search query, the next reply is treated as content. For example, “WhatsApp Ravi” followed by “Call me when you arrive” drafts those words. Say “Cancel” to leave the prompt before making a different request. “Stop listening” ends the session. A completed “Stop” ends listening, while “Stop music” pauses playback. “Play jazz on YouTube” opens search results and does not guarantee autoplay.

## First session

1. Choose a speech language in the upper left. Select Set up Sky and review the accessibility disclosure. Enable Sky in Android Accessibility only if you trust the app.
2. Return to Sky, tap Start Sky and allow microphone access. Look for the listening indicator.
3. Say one command at a time. The glowing cloud reacts to your voice. Sky hides both partial and final speech transcripts.
4. Say **Stop**, **Stop listen** or **Stop listening**. Tap the cloud at any time to close the session, including during read-aloud or if Android misses a command. The notification also stops Sky when shown.

Brief prompts can appear for choices, confirmations, errors and requested results. The session ends on screen off, after roughly ten minutes without a command, when starting a direct call, or when speech recovery fails. Android 12+ tries on-device recognition where available. Android 13+ requests segmented speech so compatible engines can deliver multiple commands without restarting. Other engines may restart between turns and play a system chime. Sky does not mute the phone. If local recognition fails, the default Android provider may process speech online. A new session requires another tap on Start Sky. Stopping does not undo a completed action. Turn off Sky in Accessibility to revoke screen access.

## Opening apps and searching

- Say the app label alone, like “Instagram”, or “Open Instagram”. Try “List my apps”, “Next page”, then “Option two”. Sky uses launchable apps visible to Android in the current profile. Built-in commands can take priority over an app name. Say “Open” before a conflicting name.
- Say “Open Chrome and search for trains to Chennai”. Or say “Open Chrome”, then “Search for trains to Chennai” within 30 seconds. “Open Chrome and search” prompts for a query. These searches use Google in Chrome. Chrome must be installed and enabled.
- Try “Search Maps for coffee” or “Search Play Store for podcasts”. Maps uses the Android map handler.
- Say “Call”, wait for the prompt, then give a contact name. Check the number and say “Confirm call”. “Open dial pad” and “Show recent calls” depend on the phone app.
- Say “Set an alarm for 6:30 AM”, “Show alarms”, “Battery level”, “What is the date today”, “Set volume to 40 percent”, “Mute music”, “Unmute music”, “Open video camera”, or “Open location settings”. The clock may require confirmation. Opening the video camera does not start recording.
- “Lock my phone” requests screen lock on Android 9 or later and ends listening when the screen turns off. Unlock and start a new session to resume.

## Navigation and follow-up commands

- Say “Open YouTube”, wait for the listening indicator and say “Come back to the home screen”. Sky requests Android Home and tries the launcher intent if Android rejects the request. “Come back” alone goes back one screen.
- Say “Show buttons” for a page of accessible labels. Say “Next page” or “Option two”, check the selected label, and say “Confirm tap”. Repeated labels and changed targets can prevent selection.
- Try “Volume down”, “Open notifications”, “Open quick settings”, “Open Bluetooth settings” or “Take a screenshot”. Screen capture requires Android 9 or newer and an eligible screen.
- After checking a draft in WhatsApp or the default SMS app, say “Send it”. Check the recipient in the app and say “Confirm send” or “Cancel”. Sky checks for the same visible button and unchanged editable text. It cannot independently verify the recipient. A click request does not confirm delivery.

## Calling, messaging and dictation

Under **Contacts & calls**, grant Contacts to match saved names locally. Reopen the menu and grant Calls if you want direct cellular calls. Without Calls, Sky opens the dialer after confirmation. Use English for the examples below.

- “Call Amma” then “Confirm call” after checking the number. A direct call ends the microphone session. Selected Telugu, Tamil and Hindi call phrases also work. Names must match the saved script.
- “Open WhatsApp and type a message to Ravi saying I am here” opens a draft. Or say “WhatsApp Ravi” and dictate after the prompt. “Text Ravi saying I am here” uses SMS. Review the recipient and message in the app before sending. WhatsApp needs an international number. Sky can infer +91 for Indian mobile numbers with an Indian SIM or Indian locale when no SIM region is available.
- Multiple numbers appear as choices. Say “Option two” or “Cancel”. Prompts expire after 30 seconds. Use a full international number to skip contacts.
- “Tap Search” then “Confirm tap” requests a click on one matching visible control. Verify the screen before confirming. “Type hello” appends to a focused editable field outside passwords. Avoid sensitive screens. App support varies.

Names and numbers can appear during confirmation. Sky checks a draft in memory without echoing its text in the send prompt. Android speech providers may process spoken data online. No contact database is copied to disk. Receiving apps get the selected number and draft. A spoken confirmation is not speaker authentication.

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

English has the most commands. Telugu, Tamil, Hindi, Kannada, Malayalam, Marathi and Bengali have selected phrases. Choose one recognition language at a time. Voice packs and app names vary by device. Try “వినడం ఆపు”, “கேட்பதை நிறுத்து” or “सुनना बंद करो” to stop. See Commands.java for exact phrases. Local parsing and optional AI planning use Android app handoffs. It cannot autonomously operate arbitrary apps.

## Voice storyboard and video (Android 10+)

Choose English and try these in order, waiting for Listening each time.

1. “Make an ad for Sunrise Coffee” opens a three-scene text draft. Tap the cloud to end the session and discard the draft.
2. “Change scene two to Fresh every morning” updates a single line. Say “Make it blue” or choose green, orange, purple or pink. Say “Remove music” or “Remove voiceover” for different audio options.
3. “Copy storyboard” puts the text on the Android clipboard. “Find music for this ad” opens a YouTube search using the first scene. It does not import audio. “Show storyboard” brings the draft back.
4. “Export video” writes a 12-second vertical kinetic text MP4 to Movies/Sky. Keep the phone unlocked. Say “Cancel export” while listening or edit the draft to interrupt rendering. Completed files remain in Movies.
5. “Play video” opens the result. “Share video” opens the system chooser. Choose the recipient yourself.

This uses a fixed template, a synthesized melody and optional Android speech synthesis across the whole video. Keep narration short. If the voice engine cannot produce a compatible WAV, remove voiceover and export again. Encoding depends on device AVC and AAC support. Drafts and the latest video shortcut last for the current session. An exported video and copied text can remain after stopping. The command tests do not cover hardware codecs or speech engines.

## Privacy

The overlay does not display a running transcript. Searches, message drafts and dictated text are visible inside their destination apps. Sky indexes launcher labels locally for the session. Sky does not save audio, transcripts or screen text and uses its internet permission for optional Ask Sky requests. Android speech and text-to-speech providers may process data online. External apps receive queries you request. Accessibility can see screen content. Read and find skip password and editable nodes. Avoid sensitive screens.

## Build and test

Use Linux, Java 21 with keytool, zip, Android SDK platform 35, build tools 35.0.0 and [ECJ 3.39.0](https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.39.0/ecj-3.39.0.jar).

    export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
    export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
    export ECJ="$HOME/ecj-3.39.0.jar"
    # Optional AI JSON tests use org.json:json:20240303 from Maven Central.
    # export JSON_JAR=/path/to/json-20240303.jar
    bash test.sh
    bash build.sh

The build creates ../Sky-1.0.apk and a local debug signing key. Keep the key private. A build signed with a different key cannot update an existing installation in place. The tests check parsing and stale session callbacks. They do not test actual microphone recognition or device behavior.

For device testing, try a search followed by Stop listening. Wait through a full recognition interval and confirm the cloud and microphone indicator disappear. Start again and tap the cloud during speech. Repeat after a screen lock and in your selected language.


## How to verify the controls

Run `bash test.sh` with the SDK and compiler described above. It runs the parser, session, storyboard and phone checks, then compiles the production Phone handler against small test doubles in tests/fakes. The simulated flows exercise command routing, expiry, cancellation, application selection, voice confirmation, stale controls, edited drafts and password fields. The fakes stay outside the APK. No calls or messages are sent by the test suite.

On a phone, check microphone recognition, the installed language, app visibility and permissions. Open YouTube, return home by voice and run a Chrome search. Try a message to yourself and cancel before sending. Try a call and cancel before dialing. Say “Stop listening” and check that the cloud and microphone indicator disappear. Actual interaction with Android services depends on the phone and app versions.
