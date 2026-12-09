import http from 'node:http';
import { randomUUID } from 'node:crypto';
import { spawn } from 'node:child_process';

const port = Number(process.env.PORT || 8787);
const bind = process.env.BIND || '0.0.0.0';
const accessToken = process.env.WUPP_GATEWAY_TOKEN || '';
const cwd = process.env.CLAUDE_WORKDIR || process.cwd();

function authorized(req) {
  return !accessToken || req.headers.authorization === `Bearer ${accessToken}`;
}
function json(res, status, body) {
  const text = JSON.stringify(body);
  res.writeHead(status, { 'content-type': 'application/json; charset=utf-8', 'content-length': Buffer.byteLength(text) });
  res.end(text);
}
function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', chunk => { data += chunk; if (data.length > 1024 * 1024) req.destroy(); });
    req.on('end', () => resolve(JSON.parse(data || '{}')));
    req.on('error', reject);
  });
}
function askClaude(message) {
  return new Promise((resolve, reject) => {
    // The official Claude Code CLI owns authentication. This gateway never receives or stores it.
    const child = spawn('claude', ['-p', message, '--output-format', 'text'], { cwd, env: process.env });
    let stdout = '', stderr = '';
    child.stdout.on('data', b => { stdout += b; });
    child.stderr.on('data', b => { stderr += b; });
    child.on('error', reject);
    child.on('close', code => code === 0 ? resolve(stdout.trim()) : reject(new Error(stderr.trim() || `claude exited with ${code}`)));
  });
}

http.createServer(async (req, res) => {
  if (req.method === 'GET' && req.url === '/health') return json(res, 200, { ok: true });
  if (req.method !== 'POST' || req.url !== '/v1/chat') return json(res, 404, { error: 'not_found' });
  if (!authorized(req)) return json(res, 401, { error: 'unauthorized' });
  try {
    const body = await readBody(req);
    if (typeof body.message !== 'string' || !body.message.trim()) return json(res, 400, { error: 'message_required' });
    const reply = await askClaude(body.message.trim());
    return json(res, 200, { requestId: randomUUID(), reply });
  } catch (error) {
    return json(res, 502, { error: error instanceof Error ? error.message : String(error) });
  }
}).listen(port, bind, () => console.log(`Wupp Claude gateway listening on http://${bind}:${port}`));
