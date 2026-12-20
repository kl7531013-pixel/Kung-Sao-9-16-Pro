import express from 'express';
import cors from 'cors';
import 'dotenv/config';

const app = express();
app.use(cors());
app.use(express.json({ limit: '2mb' }));

const keys = [process.env.GEMINI_API_KEY_1, process.env.GEMINI_API_KEY_2, process.env.GEMINI_API_KEY_3, process.env.GEMINI_API_KEY_4, process.env.GEMINI_API_KEY_5].filter(Boolean);
let keyCursor = 0;

app.get('/api/health', (_req, res) => res.json({ ok: true, service: 'kung-sao-pro-backend', geminiKeysConfigured: keys.length }));

app.post('/api/translate', async (req, res) => {
  const { text, sourceLanguage = 'auto' } = req.body ?? {};
  if (!text || typeof text !== 'string') return res.status(400).json({ error: 'text is required' });
  if (!keys.length) return res.status(503).json({ error: 'No Gemini API keys configured on server' });
  const tried = new Set();
  let lastError = 'All configured Gemini keys failed';
  while (tried.size < keys.length) {
    const index = keyCursor % keys.length;
    keyCursor = (keyCursor + 1) % keys.length;
    if (tried.has(index)) continue;
    tried.add(index);
    try {
      const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${keys[index]}`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ contents: [{ parts: [{ text: `Translate the following ${sourceLanguage} text into natural, accurate Khmer. Preserve names and meaning. Return only Khmer translation:\n\n${text}` }] }] })
      });
      const data = await response.json();
      if (!response.ok) { lastError = data?.error?.message || `Gemini returned ${response.status}`; continue; }
      const translated = data?.candidates?.[0]?.content?.parts?.map(p => p.text || '').join('').trim();
      if (!translated) { lastError = 'Gemini returned an empty translation'; continue; }
      return res.json({ translated, keySlot: index + 1 });
    } catch (e) { lastError = e.message; }
  }
  return res.status(502).json({ error: lastError });
});

app.get('/', (_req, res) => res.send('Kung Sao Pro backend is running'));
const port = Number(process.env.PORT || 3000);
app.listen(port, '0.0.0.0', () => console.log(`Kung Sao Pro backend listening on ${port}`));
