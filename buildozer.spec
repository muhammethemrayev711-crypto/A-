[app]
title = Aydawer AI
package.name = aydawerai
package.domain = org.aydawer
source.dir = .
source.include_exts = py,html,js,png
version = 1.0
requirements = python3,kivy,pyjnius,android
orientation = portrait
fullscreen = 0
icon.filename = %(source.dir)s/icon.png
presplash.filename = %(source.dir)s/icon.png
android.presplash_color = #050712
android.permissions = INTERNET,CAMERA,RECORD_AUDIO,MODIFY_AUDIO_SETTINGS
android.api = 34
android.minapi = 29
android.archs = arm64-v8a,armeabi-v7a
android.add_src = java
android.accept_sdk_license = True

[buildozer]
log_level = 2
