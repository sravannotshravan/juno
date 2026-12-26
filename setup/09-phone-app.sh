#!/bin/bash
# Builds the phone app, Chitti. Fetches Java, Gradle and Android's build tools into ~/.local/opt, about 1 GB, and makes a signing key of your own if there is none.
. "$(dirname "$0")/lib.sh"; O=$HOME/.local/opt; C=$HOME/.cache/chitti-setup; S=$HOME/.local/share/qwen-mail-link/android-signing; space 5
if [ ! -x $O/jdk-21/bin/java ]; then fetch https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e "$C/jdk.tar.gz"; mkdir -p $O/jdk-21; tar xzf "$C/jdk.tar.gz" -C $O/jdk-21 --strip-components 1; fi
if [ ! -x $O/gradle-9.9.4/bin/gradle ]; then fetch https://services.gradle.org/distributions/gradle-9.9.4-bin.zip b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b "$C/gradle.zip"; unzip -q "$C/gradle.zip" -d $O; fi
export JAVA_HOME=$O/jdk-21 PATH="$O/jdk-21/bin:$PATH"; A=$O/android-sdk; M=$A/cmdline-tools/latest/bin/sdkmanager
if [ ! -x $M ]; then
  curl -fL --progress-bar -o "$C/android.zip" https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip; T=$(mktemp -d); unzip -q "$C/android.zip" -d "$T"; mkdir -p $A/cmdline-tools; mv "$T/cmdline-tools" $A/cmdline-tools/latest; fi
if [ ! -d $A/platforms/android-37.2 ] || [ ! -d $A/build-tools/36.0.0 ]; then say "Google asks you to accept its licences for the Android tools."; $M --install 'platforms;android-37.2' 'build-tools;36.0.0' 'platform-tools'; fi
if [ ! -f "$S/key.p12" ]; then
  mkdir -p "$S"; chmod 700 "$S"; (umask 077; head -c 24 /dev/urandom | base64 > "$S/password")
  keytool -genkeypair -keystore "$S/key.p12" -storetype PKCS12 -storepass:file "$S/password" -alias qwenmail -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Chitti"; chmod 600 "$S"/*
  say "Made a signing key in $S. Keep a private copy: without it, updates won't install over the app."; fi
cd "$F/phone-app"; echo "sdk.dir=$A" > local.properties
nice $O/gradle-9.9.4/bin/gradle --console=plain -q --max-workers=4 :app:assembleRelease; $O/gradle-9.9.4/bin/gradle --stop >/dev/null
V=$(grep -o 'versionName = "[^"]*"' app/build.gradle.kts | cut -d'"' -f2); cp app/build/outputs/apk/release/app-release.apk "$ROOT/Chitti-$V.apk"
say "The app is ready: $ROOT/Chitti-$V.apk"; echo "Send it to your phone, for example: kdeconnect-cli -n YOUR-PHONE --share $ROOT/Chitti-$V.apk"
