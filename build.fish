#!/usr/bin/env fish

set -l PROJ_DIR "/home/expert5/Projects/Blockingo!"
set -l SDK_DIR /home/expert5/android-sdk
cd "$PROJ_DIR"

set -l ANDROID_JAR (find "$SDK_DIR/platforms" -name "android.jar" 2>/dev/null | sort -V | tail -n 1)
set -l AAPT_BIN (find "$SDK_DIR/build-tools" -name "aapt" 2>/dev/null | sort -V | tail -n 1)
set -l BUILD_TOOLS (dirname "$AAPT_BIN")

if test -z "$ANDROID_JAR" -o -z "$BUILD_TOOLS"
    echo "❌ Не найден android.jar или build-tools внутри $SDK_DIR"
    exit 1
end

echo "✅ SDK: $ANDROID_JAR"
echo "✅ Build-Tools: $BUILD_TOOLS"

rm -rf build
mkdir -p build/classes build/dex build/gen

set -l JAVA_SOURCES (find src -name "*.java" 2>/dev/null)

if test -d res
    "$BUILD_TOOLS/aapt" package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$ANDROID_JAR"
    or exit 1
    set -l GEN_SOURCES (find build/gen -name "*.java" 2>/dev/null)
    javac -source 1.8 -target 1.8 -bootclasspath "$ANDROID_JAR" -d build/classes $GEN_SOURCES $JAVA_SOURCES
    or exit 1
else
    javac -source 1.8 -target 1.8 -bootclasspath "$ANDROID_JAR" -d build/classes $JAVA_SOURCES
    or exit 1
end

if test -x "$BUILD_TOOLS/dx"
    "$BUILD_TOOLS/dx" --dex --output=build/dex/classes.dex build/classes
else
    "$BUILD_TOOLS/d8" --min-api 3 --output build/dex (find build/classes -name "*.class")
end
or exit 1

if test -d res
    "$BUILD_TOOLS/aapt" package -f -M AndroidManifest.xml -S res -I "$ANDROID_JAR" -F build/Blockingo.unaligned.apk
else
    "$BUILD_TOOLS/aapt" package -f -M AndroidManifest.xml -I "$ANDROID_JAR" -F build/Blockingo.unaligned.apk
end
or exit 1

cd build/dex
"$BUILD_TOOLS/aapt" add ../Blockingo.unaligned.apk classes.dex
cd "$PROJ_DIR"

"$BUILD_TOOLS/zipalign" -f 4 build/Blockingo.unaligned.apk build/Blockingo.aligned.apk

if not test -f debug.keystore
    keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
end

"$BUILD_TOOLS/apksigner" sign --ks debug.keystore --ks-pass pass:android --v1-signing-enabled true --v2-signing-enabled false --out build/Blockingo.apk build/Blockingo.aligned.apk
or exit 1

echo "🎉 Готово! Вес APK: "(du -h build/Blockingo.apk | cut -f1)
