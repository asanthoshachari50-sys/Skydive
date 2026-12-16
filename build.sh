#!/bin/bash
set -eu
cd "$(dirname "$0")"
B=${BUILD_TOOLS:-../sdk/android-15}
J=${ANDROID_JAR:-../sdk/android-35/android.jar}
rm -rf out
mkdir -p out/classes
"$B/aapt2" compile --dir res -o out/res.zip
"$B/aapt2" link -I "$J" --manifest AndroidManifest.xml -o out/base.apk out/res.zip
java -jar "${ECJ:-../sdk/ecj.jar}" -proc:none -encoding UTF-8 -1.8 -nowarn -classpath "$J" -d out/classes src/sky/mobile/*.java
"$B/d8" --min-api 26 --lib "$J" --output out out/classes/sky/mobile/*.class
(cd out && zip -q base.apk classes.dex)
"$B/zipalign" -f 4 out/base.apk out/aligned.apk
if [ ! -e ../sky-test.jks ]; then keytool -genkeypair -keystore ../sky-test.jks -alias test -keyalg RSA -validity 5000 -dname CN=SkyTest -storepass android -keypass android; fi
"$B/apksigner" sign --ks ../sky-test.jks --ks-pass pass:android --out ../Sky-0.5.apk out/aligned.apk
"$B/apksigner" verify --verbose ../Sky-0.5.apk
