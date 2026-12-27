# Quick smoke test (resolver must be running on :8787)
$base='http://127.0.0.1:8787'
Invoke-RestMethod "$base/health"
Invoke-RestMethod "$base/search?q=daft+punk&type=song" | Select-Object -ExpandProperty items | Select-Object -First 3
Invoke-RestMethod "$base/stream/dQw4w9WgXcQ" | Select-Object videoId,url
