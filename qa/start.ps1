$env:ANDROID_HOME="$PSScriptRoot\sdk"
$env:ANDROID_USER_HOME="$PSScriptRoot\home"
$env:ANDROID_AVD_HOME="$PSScriptRoot\avd"
$env:ANDROID_ADB_SERVER_PORT="5041"
$env:PATH="$env:ANDROID_HOME\platform-tools;$env:PATH"
$avd="$env:ANDROID_AVD_HOME\Test.avd"
New-Item -ItemType Directory -Force $avd,$env:ANDROID_USER_HOME | Out-Null
"path=$avd`ntarget=android-36" | Set-Content "$env:ANDROID_AVD_HOME\Test.ini" -Encoding ascii
@'
AvdId=Test
avd.ini.displayname=Tandrift Test
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=4
hw.lcd.width=1080
hw.lcd.height=1920
hw.lcd.density=420
hw.ramSize=3072
hw.keyboard=yes
hw.mainKeys=no
hw.gpu.enabled=yes
hw.gpu.mode=swiftshader
disk.dataPartition.size=4G
image.sysdir.1=system-images\android-36\default\x86_64\
tag.id=default
tag.display=Default
'@ | Set-Content "$avd\config.ini" -Encoding ascii
adb.exe -P 5041 start-server
Start-Process "$env:ANDROID_HOME\emulator\emulator.exe" -WindowStyle Hidden -ArgumentList '-avd Test -port 5582 -no-window -no-boot-anim -no-snapshot -no-audio -gpu swiftshader -no-metrics' -RedirectStandardOutput "$PSScriptRoot\emu.log" -RedirectStandardError "$PSScriptRoot\err.log"
