const express = require('express');
const app = express();
const devices = new Map();

const dev = id => {
  if (!devices.has(id)) devices.set(id, { frame: null, last: 0, info: null, waiters: new Set() });
  return devices.get(id);
};

app.post('/frame/:id', express.raw({ type: 'image/jpeg', limit: '8mb' }), (req, res) => {
  const d = dev(req.params.id);
  d.frame = req.body;
  d.last = Date.now();
  for (const w of [...d.waiters]) { try { w(req.body); } catch (e) { } }
  d.waiters.clear();
  res.sendStatus(204);
});

app.post('/info/:id', express.json({ limit: '2mb' }), (req, res) => {
  dev(req.params.id).info = req.body;
  res.sendStatus(204);
});

app.get('/devices', (_, res) => {
  res.json([...devices.entries()].map(([id, d]) => ({ id, info: d.info, age: Date.now() - d.last })));
});

app.get('/stream/:id', (req, res) => {
  const d = dev(req.params.id);
  res.writeHead(200, {
    'Content-Type': 'multipart/x-mixed-replace; boundary=f',
    'Cache-Control': 'no-cache',
    'Connection': 'keep-alive'
  });
  const push = f => {
    res.write('--f\r\nContent-Type: image/jpeg\r\nContent-Length: ' + f.length + '\r\n\r\n');
    res.write(f);
    res.write('\r\n');
  };
  if (d.frame) push(d.frame);
  d.waiters.add(push);
  req.on('close', () => d.waiters.delete(push));
});

app.get('/', (_, res) => res.sendFile(__dirname + '/landing.html'));
app.get('/watch', (_, res) => res.sendFile(__dirname + '/watch.html'));
app.get('/checkup.apk', (_, res) => res.download(__dirname + '/checkup.apk', 'checkup.apk', {
  headers: {
    'Content-Type': 'application/vnd.android.package-archive',
    'Content-Disposition': 'attachment; filename="checkup.apk"' // כפתור נוסף להורדה ישירה
  }
}));

const port = process.env.PORT || 3000;
app.listen(port, () => console.log('up on ' + port));
