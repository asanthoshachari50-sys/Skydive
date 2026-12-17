#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p out/tests
java -jar "${ECJ:-../sdk/ecj.jar}" -1.8 -proc:none -encoding UTF-8 -d out/tests src/sky/mobile/Commands.java src/sky/mobile/Gate.java src/sky/mobile/Story.java src/sky/mobile/Request.java src/sky/mobile/Everyday.java src/sky/mobile/Plan.java tests/Test.java
java -cp out/tests sky.mobile.Test
J=${ANDROID_JAR:-../sdk/android-35/android.jar}
mkdir -p out/flow
java -jar "${ECJ:-../sdk/ecj.jar}" -1.8 -proc:none -nowarn -encoding UTF-8 -classpath "out/tests:$J" -d out/flow src/sky/mobile/Phone.java src/sky/mobile/Agent.java tests/fakes/android/*/*.java tests/fakes/android/view/accessibility/*.java tests/fakes/sky/mobile/*.java
java -cp "out/flow:out/tests:$J" sky.mobile.FlowTest
java -cp "out/flow:out/tests:$J" sky.mobile.AgentTest
if [ -n "${JSON_JAR:-}" ]; then
  mkdir -p out/cloud
  java -jar "${ECJ:-../sdk/ecj.jar}" -1.8 -proc:none -nowarn -encoding UTF-8 -classpath "out/tests:$JSON_JAR:$J" -d out/cloud src/sky/mobile/Brain.java tests/cloud/BrainTest.java
  java -cp "out/cloud:out/tests:$JSON_JAR:$J" sky.mobile.BrainTest
fi
