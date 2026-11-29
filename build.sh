set -e
cd "$(dirname "$0")/app"
export JAVA_HOME=$HOME/and/jdk-17.0.21.1+2; export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/and/sdk; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
rm -rf out cls gen res.zip *.apk; mkdir out cls gen
$BT/aapt2 compile --dir res -o res.zip
$BT/aapt2 link -o base.apk -I $AJ -A assets --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 33 --version-code $1 --version-name $2 --java gen res.zip
javac -encoding UTF-8 -source 8 -target 8 -cp $AJ -d cls src/com/abdullah/unlockpic/*.java gen/com/abdullah/unlockpic/R.java 2>&1 | grep -v "^Note\|warning" || true
test -f cls/com/abdullah/unlockpic/ZekrActivity.class
$BT/d8 --lib $AJ --min-api 26 --output out $(find cls -name '*.class')
cp base.apk unsigned.apk; (cd out && zip -q ../unsigned.apk classes.dex)
$BT/zipalign -f 4 unsigned.apk aligned.apk
rm -f /downloads/NoorAzkar.apk
[ -f k.jks ] || keytool -genkeypair -keystore k.jks -storepass "${KS_PASS:?set KS_PASS}" -alias a -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=NoorAzkar"
$BT/apksigner sign --ks k.jks --ks-pass pass:"${KS_PASS:?set KS_PASS}" --out /downloads/NoorAzkar.apk aligned.apk
$BT/apksigner verify /downloads/NoorAzkar.apk && ls -la /downloads/NoorAzkar.apk
