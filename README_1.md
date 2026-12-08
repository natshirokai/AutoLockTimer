# Auto Lock Timer - Android 14

## What this does exactly as you asked:
1. ON/OFF button in app - when ON, foreground service keeps running even if app closed/asleep
2. When you OPEN phone (SCREEN_ON / USER_PRESENT), countdown starts from your set minutes
3. If you CLOSE phone within time, timer resets
4. If you DON'T close on time, app locks phone (lockNow) and resets timer

## Important Android 14 Setup:
1. Build APK in Android Studio
2. Install, then tap "Enable Lock Permission" - you MUST activate Device Admin
3. Turn ON. Allow notification permission.
4. Go to Settings > Apps > Auto Lock Timer > Battery > Unrestricted (very important for Android 14 to keep running)
5. Remove from battery optimization.

## Files:
- MainActivity.kt = UI with ON/OFF and minutes slider (1-60 min)
- ScreenMonitorService.kt = Foreground service that survives app closure (START_STICKY)
- ScreenReceiver.kt = Listens to screen on/off
- AdminReceiver.kt = Needed to lock device

This uses DevicePolicyManager.lockNow() which is the official way without root.

Limitation: On Android 14 you cannot hide the foreground notification - it's required to keep alive.
