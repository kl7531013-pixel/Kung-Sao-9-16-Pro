
import express from 'express';
import cors from 'cors';
import multer from 'multer';
import 'dotenv/config';
import { GoogleGenAI } from '@google/genai';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { randomUUID } from 'node:crypto';

const app = express();
app.use(cors());
app.use(express.json({ limit: '2mb' }));

const PORT = Number(process.env.PORT || 3000);
const MODEL = process.env.GEMINI_MODEL || 'gemini-2.5-flash';

const keys = [
  process.env.GEMINI_API_KEY_1,
  process.env.GEMINI_API_KEY_2,
  process.env.GEMINI_API_KEY_3,
  process.env.GEMINI_API_KEY_4,
  process.env.GEMINI_API_KEY_5
].filter(Boolean);

let keyCursor = 0;

const jobs = new Map();
const uploadDir = path.join(os.tmpdir(), 'kung-sao-uploads');
fs.mkdirSync(uploadDir, { recursive: true });

const upload = multer({
  dest: uploadDir,
  limits: {
    fileSize: 200 * 1024 * 1024,
    files: 1
  },
  fileFilter: (_req, file, cb) => {
    if (file.mimetype.startsWith('video/')) {
      cb(null, true);
    } else {
      cb(new Error('Please upload a video file'));
    }
  }
});

function getAI() {
  if (!keys.length) throw new Error('Gemini API keys not configured');
  const key = keys[keyCursor % keys.length];
  keyCursor++;
  return new GoogleGenAI({ apiKey: key });
}

async function analyzeVideo(filePath, mimeType) {
  let lastError;

  for (let attempt = 0; attempt < keys.length; attempt++) {
    let uploaded;
    let ai;

    try {
      ai = getAI();

      uploaded = await ai.files.upload({
        file: filePath,
        config: { mimeType }
      });

      const processingStartedAt = Date.now();
      while (uploaded.state?.toString() !== 'ACTIVE') {
        if (uploaded.state?.toString() === 'FAILED') {
          throw new Error('Gemini video processing failed');
        }
        if (Date.now() - processingStartedAt > 10 * 60 * 1000) {
          throw new Error('Gemini video processing timed out after 10 minutes');
        }

        await new Promise(resolve => setTimeout(resolve, 5000));

        uploaded = await ai.files.get({
          name: uploaded.name
        });
      }

      const result = await ai.models.generateContent({
        model: MODEL,
        contents: [
          {
            fileData: {
              fileUri: uploaded.uri,
              mimeType: uploaded.mimeType
            }
          },
          {
            text: `
Analyze this video and prepare Khmer subtitles.

Identify the spoken dialogue and important scenes.
Translate dialogue naturally into Khmer.
Preserve speaker identity and distinguish male and female speakers.

Return ONLY valid JSON:
{
  "title": "Khmer video title",
  "language": "detected source language",
  "segments": [
    {
      "start": 0,
      "end": 3,
      "speaker": "speaker_1",
      "gender": "male",
      "original": "original dialogue",
      "khmer": "Khmer translation"
    }
  ]
}

Use timestamps in seconds.
Do not invent dialogue if speech is unclear.
`
          }
        ]
      });

      const text = result.text || '';
      const clean = text.replace(/```json|```/g, '').trim();
      const parsed = JSON.parse(clean);

      if (!Array.isArray(parsed.segments)) {
        throw new Error('Invalid subtitle segments');
      }

      return parsed;

    } catch (error) {
      lastError = error.message;
    } finally {
      if (uploaded?.name && ai) {
        try {
          await ai.files.delete({ name: uploaded.name });
        } catch (cleanupError) {
          console.warn('Gemini temporary file cleanup failed:', cleanupError.message);
        }
      }
    }
  }

  throw new Error(lastError || 'Video analysis failed');
}

app.get('/', (_req, res) => {
  res.send('Kung Sao 9:16 Pro backend is running');
});

app.get('/api/health', (_req, res) => {
  res.json({
    ok: true,
    service: 'kung-sao-pro-backend',
    geminiKeysConfigured: keys.length,
    videoUpload: true,
    videoAnalysis: true,
    model: MODEL
  });
});

// Existing text translation
app.post('/api/translate', async (req, res) => {
  const { text, sourceLanguage = 'auto' } = req.body ?? {};

  if (!text || typeof text !== 'string') {
    return res.status(400).json({ error: 'text is required' });
  }

  if (!keys.length) {
    return res.status(503).json({
      error: 'No Gemini API keys configured'
    });
  }

  try {
    const ai = getAI();
    const result = await ai.models.generateContent({
      model: MODEL,
      contents: `Translate ${sourceLanguage} into natural Khmer. Return only the translation:\n${text}`
    });

    res.json({ translated: result.text?.trim() || '' });
  } catch (error) {
    res.status(502).json({ error: error.message });
  }
});

// Upload and analyze video
app.post('/api/video/jobs', (req, res, next) => {
  if (!keys.length) {
    return res.status(503).json({ error: 'No Gemini API keys configured on the backend' });
  }
  next();
}, upload.single('video'), async (req, res) => {
  if (!req.file) {
    return res.status(400).json({
      error: 'Video file is required. Use multipart field: video'
    });
  }

  const jobId = randomUUID();

  jobs.set(jobId, {
    id: jobId,
    status: 'processing',
    progress: 5,
    createdAt: Date.now()
  });

  res.status(202).json({
    jobId,
    status: 'processing',
    message: 'Video uploaded successfully'
  });

  const job = jobs.get(jobId);

  try {
    job.progress = 15;

    const result = await analyzeVideo(
      req.file.path,
      req.file.mimetype
    );

    job.result = result;
    job.status = 'completed';
    job.progress = 100;

  } catch (error) {
    job.status = 'failed';
    job.error = error.message;
  } finally {
    try {
      fs.unlinkSync(req.file.path);
    } catch {}
  }
});

// Check processing progress
app.get('/api/video/jobs/:id', (req, res) => {
  const job = jobs.get(req.params.id);

  if (!job) {
    return res.status(404).json({ error: 'Job not found' });
  }

  res.json({
    jobId: job.id,
    status: job.status,
    progress: job.progress,
    error: job.error || null,
    result: job.status === 'completed' ? job.result : null
  });
});

// Remove old jobs from memory
setInterval(() => {
  const cutoff = Date.now() - 12 * 60 * 60 * 1000;

  for (const [id, job] of jobs) {
    if (job.createdAt < cutoff) jobs.delete(id);
  }
}, 60 * 60 * 1000).unref();

app.use((error, _req, res, _next) => {
  res.status(error.status || 500).json({
    error: error.message || 'Server error'
  });
});

app.listen(PORT, '0.0.0.0', () => {
  console.log(`Kung Sao Pro listening on ${PORT}`);
});
