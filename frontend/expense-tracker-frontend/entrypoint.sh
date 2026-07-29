#!/bin/sh
set -e
echo "window.__API_BASE_URL__ = \"${VITE_API_BASE_URL:-/api}\";" > /usr/share/nginx/html/config.js
exec nginx -g "daemon off;"