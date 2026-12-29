#!/bin/bash
# Juno's own search engine: SearXNG in Docker, reachable from this laptop only. Asks for your password, because Docker needs it.
. "$(dirname "$0")/lib.sh"
D=$HOME/.local/share/searxng; PORT=8888
# exactly this version, of 26 December 2026. For a newer one, put its fingerprint here: it is shown after "sudo docker pull docker.io/searxng/searxng:latest"
IMAGE=docker.io/searxng/searxng@sha256:65fbc80818551d6709ec3e231a4c33fa10fa51102be750fae1cffa0f5d29103b
command -v docker >/dev/null || sudo apt install -y docker.io || exit 1
sudo systemctl enable --now docker || exit 1
mkdir -p "$D"
# its settings: answers as JSON for Juno, and a random key of its own. An existing file is left alone
[ -s "$D/settings.yml" ] || printf 'use_default_settings: true\nserver:\n  secret_key: "%s"\n  limiter: false\nsearch:\n  safe_search: 0\n  formats: [html, json]\n' "$(openssl rand -hex 32)" > "$D/settings.yml"
chmod 644 "$D/settings.yml"
sudo docker pull "$IMAGE" || exit 1
sudo docker rm -f juno-search >/dev/null 2>&1 || true  # an older one of ours, if there is one
# 127.0.0.1: no other computer can reach it. It may do nothing but search: no extra rights, and only its settings from this laptop, which it can't change
sudo docker run -d --name juno-search --restart unless-stopped -p 127.0.0.1:$PORT:8080 --memory 512m --cap-drop ALL --cap-add CHOWN --cap-add SETGID --cap-add SETUID \
  -e FORCE_OWNERSHIP=false -v "$D/settings.yml:/etc/searxng/settings.yml:ro" "$IMAGE" >/dev/null || exit 1
for _ in $(seq 40); do curl -fs -m 3 "http://127.0.0.1:$PORT/healthz" >/dev/null && { echo "The search engine is running."; exit 0; }; sleep 1; done
echo "It did not start. Look at: sudo docker logs juno-search"; exit 1
