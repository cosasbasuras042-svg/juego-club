#!/usr/bin/env bash
set -euo pipefail
JAVA_DIR="android/app/src/main/java/com/mijuego/app"
MANIFEST="android/app/src/main/AndroidManifest.xml"
test -d "$JAVA_DIR" || { echo "No existe $JAVA_DIR (cap add android fallo?)"; exit 1; }
cp native/MainActivity.java native/SafeBrowserPlugin.java native/SafeBrowserActivity.java "$JAVA_DIR/"
grep -q "SafeBrowserActivity" "$MANIFEST" || \
  sed -i 's#</application>#    <activity android:name=".SafeBrowserActivity" android:exported="false" android:configChanges="orientation|screenSize|keyboardHidden" />\n    </application>#' "$MANIFEST"
grep -q "SafeBrowserActivity" "$MANIFEST" || { echo "No se pudo editar el manifest"; exit 1; }
echo "Parche nativo aplicado."
