#!/bin/bash
set -e
cd "$HOME/cmp/r"
if [ -z "$GH_TOKEN" ]; then echo "GH_TOKEN not set"; exit 2; fi
git fetch "https://x-access-token:$GH_TOKEN@github.com/abdullahwalyd178-afk/noor-azkar.git" main
git merge --no-edit FETCH_HEAD
git push "https://x-access-token:$GH_TOKEN@github.com/abdullahwalyd178-afk/noor-azkar.git" HEAD:main
git log --oneline -3
