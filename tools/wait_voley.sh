#!/bin/sh
cd /home/claude/voley
for i in $(seq 1 37); do sleep 15; git fetch -q origin voley; [ "$(git rev-parse FETCH_HEAD)" != "$(git rev-parse HEAD)" ] && break; done
git log --oneline FETCH_HEAD | head -1
git merge -q --ff-only FETCH_HEAD
ls dist dist/shots 2>/dev/null
grep -E 'error:|BUILD' -A3 dist/build.log | head -40
grep -E 'SHOTS|Exception|ERROR|BUILD|error:|Caused by' dist/test.log 2>/dev/null | head -60
