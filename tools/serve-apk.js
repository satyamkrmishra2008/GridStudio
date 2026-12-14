// Serves the built APK over the local network so a phone on the same Wi-Fi
// can download and install it. Run: node tools/serve-apk.js
const http = require('http');
const fs = require('fs');
const path = require('path');
const os = require('os');
const crypto = require('crypto');

const dist = path.join(__dirname, '..', 'dist');
const apkName = 'GridStudio-1.0.0.apk';
const apkPath = path.join(dist, apkName);
const port = 8788;

function lanAddress() {
  for (const list of Object.values(os.networkInterfaces())) {
    for (const net of list || []) {
      if (net.family === 'IPv4' && !net.internal) return net.address;
    }
  }
  return '127.0.0.1';
}

const sha256 = crypto.createHash('sha256').update(fs.readFileSync(apkPath)).digest('hex');
const size = fs.statSync(apkPath).size;
const host = lanAddress();

const page = `<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Grid Studio APK</title>
<style>
  :root{color-scheme:light dark}
  body{margin:0;min-height:100vh;display:grid;place-items:center;padding:24px;
    font-family:Roboto,"Segoe UI",system-ui,sans-serif;
    background:#0b1210;color:#e3ece9}
  .card{width:100%;max-width:420px;background:#101a18;border:1px solid #2c3d39;
    border-radius:24px;padding:28px;box-shadow:0 24px 60px rgba(0,0,0,.5)}
  .icon{width:64px;height:64px;border-radius:18px;background:#0f766e;
    display:grid;place-items:center;font-size:30px;margin-bottom:18px}
  h1{margin:0;font-size:22px}
  p{margin:6px 0 0;color:#b6c7c3;font-size:14px;line-height:1.5}
  .btn{display:block;margin-top:24px;padding:16px;border-radius:16px;
    background:#5eead4;color:#003731;text-align:center;font-weight:700;
    font-size:16px;text-decoration:none}
  .btn:active{filter:brightness(.92)}
  dl{margin:22px 0 0;font-size:12px;color:#b6c7c3}
  dt{margin-top:10px;text-transform:uppercase;letter-spacing:.08em;font-size:10px;color:#859792}
  dd{margin:2px 0 0;font-family:ui-monospace,Consolas,monospace;word-break:break-all;color:#e3ece9}
  .note{margin-top:22px;padding:12px 14px;border-radius:12px;background:#17231f;
    border:1px solid #2c3d39;font-size:12px;color:#b6c7c3;line-height:1.55}
</style></head>
<body><div class="card">
  <div class="icon">▦</div>
  <h1>Grid Studio 1.0.0</h1>
  <p>Signed release build for Android 7.0 and newer.</p>
  <a class="btn" href="/${apkName}" download>Download APK</a>
  <dl>
    <dt>Size</dt><dd>${(size / 1048576).toFixed(2)} MB</dd>
    <dt>SHA-256</dt><dd>${sha256}</dd>
  </dl>
  <div class="note">If Android asks, allow your browser to install unknown apps.
  After downloading, open the file to install Grid Studio.</div>
</div></body></html>`;

http.createServer((req, res) => {
  const url = decodeURIComponent(req.url.split('?')[0]);
  if (url === '/' || url === '/index.html') {
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
    return res.end(page);
  }
  if (url === '/' + apkName) {
    const stat = fs.statSync(apkPath);
    res.writeHead(200, {
      'Content-Type': 'application/vnd.android.package-archive',
      'Content-Length': stat.size,
      'Content-Disposition': `attachment; filename="${apkName}"`,
      'Cache-Control': 'no-store'
    });
    if (req.method === 'HEAD') return res.end();
    return fs.createReadStream(apkPath).pipe(res);
  }
  res.writeHead(404, { 'Content-Type': 'text/plain' });
  res.end('not found');
}).listen(port, '0.0.0.0', () => {
  console.log(`APK ready: http://${host}:${port}/`);
  console.log(`Direct:    http://${host}:${port}/${apkName}`);
  console.log(`SHA-256:   ${sha256}`);
});
