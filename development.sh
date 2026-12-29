#!/usr/bin/env bash

set -euo pipefail

# allow running from any working directory
WD=$(dirname "$0")
cd "${WD}"

# By default, the tip of the main branch of the jore4-docker-compose-bundle
# repository is used as the commit reference, which determines the version of
# the Docker Compose bundle to download. For debugging purposes, this default
# can be overridden by some other commit reference (e.g., commit SHA or its
# initial substring), which you can pass via the `BUNDLE_REF` environment
# variable.
DOCKER_COMPOSE_BUNDLE_REF=${BUNDLE_REF:-main}

# Define a Docker Compose project name to distinguish the Docker environment of
# this project from others.
export COMPOSE_PROJECT_NAME=jore4-gtfs

DOCKER_COMPOSE_CMD="docker compose -f ./docker/docker-compose.yml -f ./docker/docker-compose.custom.yml"

# Download Docker Compose bundle from the "jore4-docker-compose-bundle"
# repository. GitHub CLI is required to be installed.
#
# A commit reference is read from global `DOCKER_COMPOSE_BUNDLE_REF` variable,
# which should be set based on the script execution arguments.
download_docker_compose_bundle() {
  local commit_ref="$DOCKER_COMPOSE_BUNDLE_REF"

  local repo_name="jore4-docker-compose-bundle"
  local repo_owner="HSLdevcom"

  # Check GitHub CLI availability.
  if ! command -v gh &> /dev/null; then
    echo "Please install the GitHub CLI (gh) on your machine."
    exit 1
  fi

  # Make sure the user is authenticated to GitHub.
  gh auth status || gh auth login

  echo "Using the commit reference '${commit_ref}' to fetch a Docker Compose bundle..."

  # First, try to find a commit on GitHub that matches the given reference.
  # This function exits with an error code if no matching commit is found.
  local commit_sha
  commit_sha=$(
    gh api \
      -H "Accept: application/vnd.github+json" \
      -H "X-GitHub-Api-Version: 2022-11-28" \
      "repos/${repo_owner}/${repo_name}/commits/${commit_ref}" \
      --jq '.sha'
  )

  echo "Commit with the following SHA digest was found: ${commit_sha}"

  local zip_file="/tmp/${repo_name}.zip"
  local unzip_target_dir_prefix="/tmp/${repo_owner}-${repo_name}"

  # Remove old temporary directories if any remain.
  rm -fr "$unzip_target_dir_prefix"-*

  echo "Downloading the JORE4 Docker Compose bundle..."

  # Download Docker Compose bundle from the jore4-docker-compose-bundle
  # repository as a ZIP file.
  gh api "repos/${repo_owner}/${repo_name}/zipball/${commit_sha}" > "$zip_file"

  # Extract ZIP file contents to a temporary directory.
  unzip -q "$zip_file" -d /tmp

  # Clean untracked files from `docker` directory even if they are git-ignored.
  git clean -fx ./docker

  echo "Copying JORE4 Docker Compose bundle files to ./docker directory..."

  # Copy files from the `docker-compose` directory of the ZIP file to your
  # local `docker` directory.
  mv "$unzip_target_dir_prefix"-*/docker-compose/* ./docker

  # Remove the temporary files and directories created above.
  rm -fr "$zip_file" "$unzip_target_dir_prefix"-*

  echo "Generating a release version file for the downloaded bundle..."

  # Create a release version file containing the SHA digest of the referenced
  # commit.
  echo "$commit_sha" > ./docker/RELEASE_VERSION.txt
}

# jore4-testdb - Jore 4 database.
# jore4-tiamat - Stop registry. It migrates its own schema to the Jore 4 database before Hasura starts.
# jore4-hasura - Hasura. It runs the rest of the db migrations to the Jore 4 database.
# jore4-idp    - Identity provider. The auth service needs it to start.
# jore4-auth   - Auth service. Its migrations create the tables of the auth database that Hasura tracks.

start_deps() {
  $DOCKER_COMPOSE_CMD up -d --wait --wait-timeout 600 jore4-testdb jore4-tiamat jore4-hasura jore4-idp jore4-auth
  reload_hasura_metadata
}

# Send a request to the metadata API of the local Hasura. The request body is
# given as the first argument and the response is printed to stdout.
#
# The admin secret is read from the secret file of the Docker Compose bundle.
# It is passed to curl through a file descriptor, so that it does not appear
# on the command line or in the output.
hasura_metadata_request() {
  local body="$1"

  local secret_file="./docker/secret-hasura-hasura-admin-secret"

  curl --silent --show-error --fail \
    -H "Content-Type: application/json" \
    -H @<(printf 'x-hasura-admin-secret: %s' "$(< "$secret_file")") \
    -d "$body" \
    "http://localhost:3201/v1/metadata"
}

# Reload the Hasura metadata and check that it is consistent.
#
# Hasura may have started before all the tables and remote schemas it tracks
# were available. In that case its metadata stays inconsistent until it is
# reloaded.
reload_hasura_metadata() {
  local max_attempts=6
  local pause_seconds=10

  local reload_body='{"type":"reload_metadata","args":{"reload_remote_schemas":true,"reload_sources":true}}'
  local check_body='{"type":"get_inconsistent_metadata","args":{}}'

  if ! command -v curl &> /dev/null; then
    echo "Please install curl on your machine." >&2
    exit 1
  fi

  echo "Reloading the Hasura metadata..."

  local attempt
  local response
  for ((attempt = 1; attempt <= max_attempts; attempt++)); do
    if hasura_metadata_request "$reload_body" > /dev/null \
      && response=$(hasura_metadata_request "$check_body") \
      && [[ "$response" =~ \"is_consistent\"[[:space:]]*:[[:space:]]*true ]]; then
      echo "The Hasura metadata is consistent."
      return 0
    fi

    if ((attempt < max_attempts)); then
      echo "The Hasura metadata is not consistent yet (attempt ${attempt}/${max_attempts}). Trying again in ${pause_seconds} seconds..."
      sleep "$pause_seconds"
    fi
  done

  echo "The Hasura metadata did not become consistent after ${max_attempts} reloads." >&2
  exit 1
}

stop_all() {
  docker compose --project-name "$COMPOSE_PROJECT_NAME" stop
}

remove_all() {
  docker compose --project-name "$COMPOSE_PROJECT_NAME" down
}

build() {
  if [[ "${1:-}" == "-Dclean" ]]; then
    mvn clean install
  else
    mvn install
  fi
}

run_service() {
  mvn spring-boot:run
}

run_tests() {
  mvn test
}

print_usage() {
  echo "
  Usage: $(basename "$0") <command>

  build
    Build the GTFS service locally.

  build:clean
    Build the GTFS service locally, cleaning previous builds.

  start:deps
    Start the Docker containers of the Jore 4 database, Tiamat, Hasura, the
    identity provider and the auth service, and wait until they are healthy.
    After that, the Hasura metadata is reloaded.

    You can control which version of the Docker Compose bundle is downloaded by
    passing a commit reference to the jore4-docker-compose-bundle repository via
    the BUNDLE_REF environment variable. By default, the latest version is
    downloaded.

  run
    Run the GTFS service locally with Maven, on port 8080.

  stop
    Stop all Docker containers.

  remove
    Stop and remove all Docker containers.

  test
    Run tests locally.

  help
    Show this usage information.
  "
}

COMMAND=${1:-}

if [[ -z $COMMAND ]]; then
  print_usage
  exit 1
fi

case $COMMAND in
build)
  build
  ;;

build:clean)
  build -Dclean
  ;;

start:deps)
  download_docker_compose_bundle
  start_deps
  ;;

run)
  run_service
  ;;

stop)
  stop_all
  ;;

remove)
  remove_all
  ;;

test)
  run_tests
  ;;

help)
  print_usage
  ;;

*)
  echo ""
  echo "Unknown command: '${COMMAND}'"
  print_usage
  exit 1
  ;;
esac
