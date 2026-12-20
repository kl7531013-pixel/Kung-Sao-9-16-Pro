# Kung Sao 9:16 Pro — new project

This is a clean Android Studio starter project plus a separate Node.js backend. It is not connected to any previous app or repository.

## Android app
- Kotlin + Jetpack Compose
- Android min SDK 26 (Android 8.0+), target SDK 35
- Khmer UI scaffold, video picker, 9:16 preview frame, settings sliders
- The current Translate / Server / SRT controls are UI placeholders until the video-processing pipeline is implemented and connected.

## Backend
1. Install Node.js 20+.
2. `cd backend && npm install`
3. Copy `.env.example` to `.env` and add Gemini keys as `GEMINI_API_KEY_1` through `_5`.
4. `npm start`
5. Check `/api/health` and POST `/api/translate` with `{ "text": "你好", "sourceLanguage": "Chinese" }`.

Keep all Gemini keys on the server. Never place them in the Android app.

## Build APK
Open this folder in Android Studio, allow Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The generated debug APK will be under `app/build/outputs/apk/debug/`.

## Not yet implemented
Automatic OCR and text-region tracking/blur, full video upload/job queue, speech recognition, Khmer TTS, speaker matching, audio mixing, subtitle timing, SRT import, MP4 export and Android Downloads save. These need the server-side video pipeline and must be implemented and tested before this can be called a working dubbing app. This archive is the initial source scaffold, not a finished APK.
