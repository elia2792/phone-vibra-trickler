$ErrorActionPreference = "Stop"

$AppDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ProjRoot = Split-Path -Parent $AppDir
$ToolsRoot = "C:\Users\esnoo\AppData\Local\Android"
$SdkDir = "$ToolsRoot\Sdk"
$Javac = (Get-ChildItem "$ToolsRoot\jdk17" -Filter "javac.exe" -Recurse | Select-Object -First 1).FullName
$JavaHome = Split-Path (Split-Path $Javac -Parent) -Parent
$env:JAVA_HOME = $JavaHome
$env:PATH = "$JavaHome\bin;$env:PATH"

$BuildTools = "$SdkDir\build-tools\34.0.0"
$AndroidJar = "$SdkDir\platforms\android-34\android.jar"
$Aapt2 = "$BuildTools\aapt2.exe"
$D8 = "$BuildTools\d8.bat"
$Zipalign = "$BuildTools\zipalign.exe"
$Apksigner = "$BuildTools\apksigner.bat"

$BuildDir = "$AppDir\build"
if (Test-Path $BuildDir) { Remove-Item $BuildDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path "$AppDir\assets", "$BuildDir\gen", "$BuildDir\classes", "$BuildDir\dex" | Out-Null

# 1. Aggiorna asset HTML dalla versione principale
Copy-Item "$ProjRoot\phone_trickler.html" "$AppDir\assets\phone_trickler.html" -Force

# 2. Compila e linka risorse + manifest + assets
Write-Output "[1/6] aapt2 compile & link..."
& $Aapt2 compile --dir "$AppDir\res" -o "$BuildDir\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

& $Aapt2 link `
    -I $AndroidJar `
    --manifest "$AppDir\AndroidManifest.xml" `
    -A "$AppDir\assets" `
    -R "$BuildDir\res.zip" `
    --java "$BuildDir\gen" `
    -o "$BuildDir\unsigned.apk"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

# 3. Compila Java
Write-Output "[2/6] javac..."
$JavaFiles = @(Get-ChildItem "$AppDir\src", "$BuildDir\gen" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName })
& "$JavaHome\bin\javac.exe" -source 1.8 -target 1.8 -encoding UTF-8 -classpath $AndroidJar -d "$BuildDir\classes" $JavaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

# 4. Converte .class -> classes.dex
Write-Output "[3/6] d8..."
$ClassFiles = @(Get-ChildItem "$BuildDir\classes" -Filter "*.class" -Recurse | ForEach-Object { $_.FullName })
& $D8 --min-api 24 --lib $AndroidJar --output "$BuildDir\dex" $ClassFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

# 5. Inserisce classes.dex nell'APK
Write-Output "[4/6] Packaging classes.dex..."
python -c "import zipfile; z=zipfile.ZipFile(r'$BuildDir\unsigned.apk','a'); z.write(r'$BuildDir\dex\classes.dex','classes.dex'); z.close()"
if ($LASTEXITCODE -ne 0) { throw "zip classes.dex failed" }

# 6. Zipalign + Sign
Write-Output "[5/6] zipalign..."
& $Zipalign -f -p 4 "$BuildDir\unsigned.apk" "$BuildDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

$Keystore = "$AppDir\debug.keystore"
if (-not (Test-Path $Keystore)) {
    Write-Output "Generating debug keystore..."
    & "$JavaHome\bin\keytool.exe" -genkeypair -v `
        -keystore $Keystore -storepass android -keypass android `
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 `
        -dname "CN=VibraTrickler,O=DIY,C=IT"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}

Write-Output "[6/6] apksigner..."
$OutApk = "$ProjRoot\VibraTrickler.apk"
& $Apksigner sign --ks $Keystore --ks-pass pass:android --key-pass pass:android --out $OutApk "$BuildDir\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

& $Apksigner verify $OutApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

Get-Item $OutApk | Select-Object FullName, Length
Write-Output "BUILD_SUCCESS"
