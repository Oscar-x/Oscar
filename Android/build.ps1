Set-Location (Split-Path $PSScriptRoot -Parent)
$web = if (Test-Path -LiteralPath .\拾页.html) { ".\拾页.html" } else { ".\index.html" }
Copy-Item -LiteralPath $web -Destination .build/assets/index.html -Force
$ErrorActionPreference='Stop'
$env:JAVA_HOME=(Resolve-Path .build/jdk17.0.21_1).Path
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$b='.build/android-15'
$api='.build/android-35/android.jar'
[IO.File]::WriteAllText((Join-Path $pwd '.build/Reader.java'),(Get-Content Android/Reader.java -Raw -Encoding UTF8))
& "$b/aapt2.exe" compile --dir Android/res -o .build/resources.zip
if($LASTEXITCODE){throw 'resources'}
& "$b/aapt2.exe" link -o .build/base.apk --manifest Android/AndroidManifest.xml -I $api -A .build/assets .build/resources.zip
if($LASTEXITCODE){throw 'link'}
javac.exe -encoding UTF-8 -source 8 -target 8 -classpath $api -d .build/classes .build/Reader.java
if($LASTEXITCODE){throw 'java'}
jar.exe "-J-Djava.io.tmpdir=.build" cf .build/src.jar -C .build/classes .
java.exe -cp "$b/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $api --output .build/dex .build/src.jar
if($LASTEXITCODE){throw 'dex'}
jar.exe "-J-Djava.io.tmpdir=.build" uf .build/base.apk -C .build/dex classes.dex
& "$b/zipalign.exe" -f 4 .build/base.apk .build/aligned.apk
if($LASTEXITCODE){throw 'align'}
if(!(Test-Path .build/reader.p12)){
[guid]::NewGuid().ToString('N') | Set-Content .build/signpass -Encoding ascii
keytool.exe -genkeypair -keystore .build/reader.p12 -alias shiye -keyalg RSA -keysize 3072 -validity 10000 -storepass:file .build/signpass -dname "CN=Shiye Local"
}
java.exe -jar "$b/lib/apksigner.jar" sign --ks .build/reader.p12 --ks-pass file:.build/signpass --out Shiye.apk .build/aligned.apk
if($LASTEXITCODE){throw 'sign'}
java.exe -jar "$b/lib/apksigner.jar" verify --verbose Shiye.apk
& "$b/aapt2.exe" dump badging Shiye.apk | Select-Object -First 9
