#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Usage: scripts/publish-to-maven-local.sh [--repository PATH] [-- GRADLE_ARGS...]

Build and publish Spring Boot to Maven Local using the Gradle wrapper.
Without --repository, Gradle uses the configured Maven Local repository.
MAVEN_LOCAL_REPO may also be set to select an isolated repository.
Arguments after -- are passed to Gradle, for example -- --max-workers=4.
EOF
}

repository="${MAVEN_LOCAL_REPO:-}"
while (($#)); do
  case "$1" in
    --help|-h) usage; exit 0 ;;
    --repository)
      if (($# < 2)) || [[ -z "$2" ]]; then
        echo "--repository requires a path" >&2
        exit 2
      fi
      repository="$2"
      shift 2
      ;;
    --) shift; break ;;
    *) echo "Unknown option: $1 (pass Gradle options after --)" >&2; exit 2 ;;
  esac
done

if [[ -n "$repository" && "$repository" != /* ]]; then
  repository="$PWD/$repository"
fi

root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd -- "$root"

gradle_args=()
if [[ -n "$repository" ]]; then
  gradle_args+=("-Dmaven.repo.local=$repository")
fi

exec ./gradlew publishToMavenLocal "${gradle_args[@]}" "$@"
