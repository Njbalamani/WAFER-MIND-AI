import http.server, urllib.request, urllib.error, os, sys
from urllib.parse import urlsplit

API = 'http://127.0.0.1:18080'
DIST = r'd:\WaferMind-AI\Wafer-Mind-AI\frontend\dist'
PORT = 4173

class H(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *a, **kw):
        super().__init__(*a, directory=DIST, **kw)
    def do_GET(self): self._proxy() if self.path.startswith('/api') else self._spa()
    def do_POST(self): self._proxy()
    def do_PUT(self): self._proxy()
    def do_PATCH(self): self._proxy()
    def do_DELETE(self): self._proxy()
    def _spa(self):
        path = self.translate_path(self.path)
        if not os.path.exists(path) or os.path.isdir(path):
            # SPA fallback
            self.path = '/index.html'
        return super().do_GET()
    def _proxy(self):
        url = API + self.path
        length = int(self.headers.get('Content-Length', 0))
        body = self.rfile.read(length) if length else None
        req = urllib.request.Request(url, data=body, method=self.command)
        for h in ('Content-Type','Authorization','Accept'):
            if self.headers.get(h): req.add_header(h, self.headers[h])
        try:
            resp = urllib.request.urlopen(req, timeout=30)
            data = resp.read()
            self.send_response(resp.status)
            ct = resp.headers.get('Content-Type','application/json')
            self.send_header('Content-Type', ct)
            self.send_header('Content-Length', str(len(data)))
            self.end_headers()
            self.wfile.write(data)
        except urllib.error.HTTPError as e:
            data = e.read()
            self.send_response(e.code)
            self.send_header('Content-Type', e.headers.get('Content-Type','application/json'))
            self.send_header('Content-Length', str(len(data)))
            self.end_headers()
            self.wfile.write(data)
        except Exception as e:
            msg = str(e).encode()
            self.send_response(502); self.send_header('Content-Length',str(len(msg))); self.end_headers(); self.wfile.write(msg)
    def log_message(self, *a): pass

if __name__ == '__main__':
    http.server.ThreadingHTTPServer(('127.0.0.1', PORT), H).serve_forever()
