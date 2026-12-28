#!/usr/bin/env bash
mkdir -p ci-out
gradle build --stacktrace > ci-out/build.log 2>&1
status=$?
echo "$status" > ci-out/status.txt
if [ -f ci/javap.txt ]; then
  jar=$(find ~/.gradle .gradle -name 'minecraft-merged*.jar' ! -name '*sources*' 2>/dev/null | grep -i yarn | head -1)
  api=$(find ~/.gradle .gradle -path '*fabric*' -name '*.jar' 2>/dev/null | grep -E 'remapped|yarn' | tr '\n' ':')
  echo "$jar" > ci-out/javap.txt
  javap -p -cp "$jar:$api" $(cat ci/javap.txt) >> ci-out/javap.txt 2>&1
fi
[ "$status" = 0 ] && cp build/libs/*.jar ci-out/
exit $status
