require('dotenv').config();
const express = require('express');
const axios = require('axios');
const helmet = require('helmet');
const cors = require('cors');
const rateLimit = require('express-rate-limit');
const morgan = require('morgan');

const app = express();
// allow importing app in tests; export server instance later
const PORT = process.env.PORT || 3000;
const DOUBAO_BASE = process.env.DOUBAO_API_BASE || process.env.DOUBAO_BASE || '';
const DOUBAO_KEY = process.env.DOUBAO_API_KEY || process.env.DOUBAO_KEY || '';

app.use(helmet());
app.use(cors());
app.use(express.json({ limit: '32kb' }));
app.use(morgan('combined'));

// Simple rate limiter
const limiter = rateLimit({
  windowMs: 60 * 1000, // 1 minute
  max: 60 // limit each IP to 60 requests per windowMs
});
app.use(limiter);

app.get('/health', (req, res) => res.json({ status: 'ok' }));

/**
 * POST /v1/generate_study_plan
 * Body: { areas: ["听力","阅读"], dailyMinutes: 60, daysPerWeek: 5 }
 * Forwards to Doubao API when DOUBAO_BASE and DOUBAO_KEY are configured.
 * If not configured, returns a simulated plan for development use.
 */
app.post('/v1/generate_study_plan', async (req, res) => {
  try {
    const { areas, dailyMinutes, daysPerWeek } = req.body || {};
    if (!Array.isArray(areas) || areas.length === 0) {
      return res.status(400).json({ error: 'areas must be a non-empty array' });
    }

    // If Doubao credentials are not configured, return a simulated response for local development
    if (!DOUBAO_BASE || !DOUBAO_KEY) {
      console.warn('Doubao proxy: DOUBAO_BASE or DOUBAO_KEY not configured, returning simulated plans.');
      const per = Math.max(10, Math.floor((dailyMinutes || 30) / Math.max(1, areas.length)));
      const plans = areas.map(a => ({
        title: `${a} 强化`,
        description: `每日安排 ${per} 分钟练习 ${a}：题目练习 + 讲解`,
        durationMinutes: per
      }));
      return res.json(plans);
    }

    // Forward to Doubao
    const url = `${DOUBAO_BASE.replace(/\/$/, '')}/v1/generate_study_plan`;

    const forwardBody = {
      areas,
      dailyMinutes: dailyMinutes || 30,
      daysPerWeek: daysPerWeek || 5
    };

    const resp = await axios.post(url, forwardBody, {
      headers: {
        'Authorization': `Bearer ${DOUBAO_KEY}`,
        'Content-Type': 'application/json'
      },
      timeout: 20000
    });

    // Expecting Doubao returns a JSON array of simple plan objects
    const data = resp.data;
    if (!Array.isArray(data)) {
      return res.status(502).json({ error: 'Invalid response from Doubao (expected array)' });
    }

    // Normalize the response to the simple format we use
    const normalized = data.map(item => ({
      title: item.title || item.name || '计划',
      description: item.description || item.detail || '',
      durationMinutes: item.durationMinutes || item.duration || 30
    }));

    return res.json(normalized);
  } catch (err) {
    console.error('Proxy error:', err && err.message ? err.message : err);
    if (err.response && err.response.data) {
      return res.status(err.response.status || 502).json({ error: err.response.data });
    }
    return res.status(500).json({ error: err.message || 'internal_error' });
  }
});

const server = app.listen(PORT, () => {
  console.log(`Doubao proxy listening on port ${PORT}`);
  if (!DOUBAO_BASE || !DOUBAO_KEY) {
    console.log('Warning: DOUBAO_BASE or DOUBAO_KEY not set - proxy will return simulated plans only.');
  }
});

// for tests we export the server so supertest can use it
module.exports = server;
