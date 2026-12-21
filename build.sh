#!/usr/bin/env bash
set -eu
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
J="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p classes out
aapt2 compile --dir res -o res.zip
aapt2 link -I "$J" --manifest AndroidManifest.xml --java gen -A assets -o base.apk res.zip
javac -encoding UTF-8 -source 8 -target 8 -classpath "$J" -d classes Main.java Watch.java gen/in/seatwatch/kapali/R.java
d8 --lib "$J" --min-api 26 --output out classes/in/seatwatch/kapali/*.class
zip -qj base.apk out/classes.dex
zipalign -f 4 base.apk aligned.apk
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export SW_PASS=$(openssl rand -hex 24)
keytool -genkeypair -alias sw -keystore "$tmp/build.p12" -keyalg RSA -validity 10000 -dname 'CN=SeatWatch' -storepass:env SW_PASS
apksigner sign --ks "$tmp/build.p12" --ks-pass env:SW_PASS --out SeatWatch.apk aligned.apk
apksigner verify --verbose SeatWatch.apk
