# Kung Sao 9:16 Pro

Android starter app and Node.js API for Khmer video translation.

## Current status

- Android: Kotlin + Jetpack Compose starter UI, video picker and 9:16 preview.
- Backend: text translation endpoint and asynchronous video analysis endpoint.
- Video analysis currently returns a Khmer-translated transcript with timestamps and speaker/gender labels.
- **This is not yet a complete dubbing/export pipeline.** Khmer speech generation, speaker-matched audio, audio/video mixing, subtitle burn-in, OCR text masking and final MP4 export still need implementation.

## Backend setup

The backend files (`server.js`, `package.json`, and `.env.example`) are in the repository root. Do not run `cd backend`.

Requirements: Node.js 20 or newer.

1. Run `npm install`.
2. Copy `.env.example` to `.env`.
3. Add at least one Gemini API key as `GEMINI_API_KEY_1`. Optional additional keys: `GEMINI_API_KEY_2` through `GEMINI_API_KEY_5`.
4. Run `npm start`.
5. Open `/api/health` to check the service.

Optional environment variable: `GEMINI_MODEL` (default: `gemini-2.5-flash`).

Keep API keys on the server. Never put them in the Android app or commit the real `.env` file.

## API

### Health

`GET /api/health`

### Text translation

`POST /api/translate`

JSON body:

```json
{
  "text": "你好",
  "sourceLanguage": "Chinese"
}
```

Returns a `translated` Khmer text field.

### Video analysis

`POST /api/video/jobs`

Send multipart form data with the video in the `video` field. The endpoint returns a `jobId`. Poll `GET /api/video/jobs/:id` until the status is `completed` or `failed`. A completed result contains transcript segments and speaker/gender labels; it does not contain a dubbed MP4.

The current upload limit is 200 MB per video. Processing depends on Gemini API availability, quotas and supported video formats.

## Build the Android APK

Open the repository in Android Studio, allow Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**. The debug APK is normally generated at `app/build/outputs/apk/debug/`.

## Roadmap

1. Connect Android UI to the backend health, translation and video-job endpoints.
2. Add Khmer TTS and speaker-to-voice assignment.
3. Mix generated Khmer speech with video audio and preserve timing.
4. Add subtitle rendering, OCR-based Chinese text masking/replacement and 9:16 MP4 export.
5. Add reliable job persistence, file cleanup and Android Downloads saving.

A successful backend health check or video analysis does not mean the final dubbing features are complete.
