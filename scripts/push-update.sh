#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."

if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "Esta pasta ainda não é um repositório Git."
  echo "Clone o repositório primeiro e execute este script dentro dele."
  exit 1
fi

git status --short
if [[ -z "$(git status --porcelain)" ]]; then
  echo "Nenhuma alteração para enviar."
  exit 0
fi

MESSAGE="${1:-Atualiza Manus Chat}"
git add -A
git commit -m "$MESSAGE"
git pull --rebase origin "$(git branch --show-current)"
git push origin "$(git branch --show-current)"
echo "Atualização enviada. Abra GitHub > Actions para acompanhar a compilação."
