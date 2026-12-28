#!/usr/bin/env bash
# 1) builds the release jar, 2) adds the self-test entrypoint and runs the real game under Xvfb.
set -o pipefail
mkdir -p ci-out
gradle build --stacktrace > ci-out/build.log 2>&1
status=$?
echo "build=$status" > ci-out/status.txt
[ "$status" = 0 ] || exit $status
cp build/libs/*.jar ci-out/

sudo apt-get update -qq && sudo apt-get install -y -qq xvfb xdotool libgl1-mesa-dri >/dev/null
mkdir -p src/main/java/com/yosip/selftest run /tmp/xdg
cp ci/selftest/SelfTest.java src/main/java/com/yosip/selftest/
sed -i 's|"client": \["com.yosip.client.YosipClient"\]|"client": ["com.yosip.client.YosipClient", "com.yosip.selftest.SelfTest"]|' src/main/resources/fabric.mod.json
printf '%s\n' onboardAccessibility:false skipMultiplayerWarning:true tutorialStep:none pauseOnLostFocus:false \
  renderDistance:6 guiScale:2 soundCategory_master:0.0 > run/options.txt
export CI_OUT="$PWD/ci-out" XDG_RUNTIME_DIR=/tmp/xdg LIBGL_ALWAYS_SOFTWARE=1
timeout 900 xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient --stacktrace > ci-out/game.log 2>&1
echo "game=$?" >> ci-out/status.txt
cp run/screenshots/*.png ci-out/ 2>/dev/null
exit 0
