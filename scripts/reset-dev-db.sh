#!/usr/bin/env bash
# Пересоздаёт локальную базу temly: делает бэкап, удаляет том, поднимает пустую базу.
# Миграции накатит backend при следующем запуске. Остановите backend перед запуском скрипта.

set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE_FILE="$ROOT/temly-backend/compose.yaml"
CONTAINER=temly-postgres
BACKUP_DIR="$HOME/temly-backups"
BACKUP_FILE="$BACKUP_DIR/temly-$(date +%Y%m%d-%H%M%S).sql"

read -r -p "Удалить локальную базу temly? Перед этим будет бэкап. [y/N] " answer
if [[ "$answer" != "y" && "$answer" != "Y" ]]; then
  echo "Отменено"
  exit 0
fi

mkdir -p "$BACKUP_DIR"
if ! docker exec "$CONTAINER" pg_dump -U temly -d temly > "$BACKUP_FILE"; then
  rm -f "$BACKUP_FILE"
  echo "Бэкап не создан, база не тронута. Проверьте, что контейнер $CONTAINER запущен" >&2
  exit 1
fi
echo "Бэкап: $BACKUP_FILE"

docker compose -f "$COMPOSE_FILE" down -v
docker compose -f "$COMPOSE_FILE" up -d

echo "Жду готовности базы..."
for _ in $(seq 1 30); do
  health="$(docker inspect -f '{{.State.Health.Status}}' "$CONTAINER" 2>/dev/null || true)"
  if [[ "$health" == "healthy" ]]; then
    echo "База готова. Запустите backend, миграции применятся сами"
    exit 0
  fi
  sleep 2
done

echo "База не стала healthy за 60 секунд. Смотрите: docker logs $CONTAINER" >&2
exit 1
