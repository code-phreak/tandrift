$env:ANDROID_HOME="$PSScriptRoot\sdk"
$env:ANDROID_USER_HOME="$PSScriptRoot\home"
$env:ANDROID_AVD_HOME="$PSScriptRoot\avd"
$env:ANDROID_ADB_SERVER_PORT="5041"
$env:PATH="$env:ANDROID_HOME\platform-tools;$env:PATH"
$avd="$env:ANDROID_AVD_HOME\Oreo.avd"
New-Item -ItemType Directory -Force $avd,$env:ANDROID_USER_HOME | Out-Null
"path=$avd`ntarget=android-26" | Set-Content "$env:ANDROID_AVD_HOME\Oreo.ini" -Encoding ascii
@'
AvdId=Oreo
avd.ini.displayname=Tandrift Oreo
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=4
hw.lcd.width=720
hw.lcd.height=1280
hw.lcd.density=320
hw.ramSize=2048
hw.keyboard=yes
hw.mainKeys=no
hw.gpu.enabled=yes
hw.gpu.mode=swiftshader
disk.dataPartition.size=4G
image.sysdir.1=system-images\android-26\default\x86_64\
tag.id=default
tag.display=Default
'@ | Set-Content "$avd\config.ini" -Encoding ascii
adb.exe -P 5041 start-server
Start-Process "$env:ANDROID_HOME\emulator\emulator.exe" -WindowStyle Hidden -ArgumentList '-avd Oreo -port 5584 -no-window -no-boot-anim -no-snapshot -no-audio -gpu swiftshader -no-metrics' -RedirectStandardOutput "$PSScriptRoot\oreo.log" -RedirectStandardError "$PSScriptRoot\oreo-err.log"

