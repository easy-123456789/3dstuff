#!/usr/bin/env bash
set -euo pipefail

release_tag="v3.10.0-stable-sdk1-rc3"
base_url="https://github.com/jMonkeyEngine/sdk/releases/download/${release_tag}"

architecture="$(dpkg --print-architecture)"
case "$architecture" in
  amd64)
    package="jmonkeyengine-sdk_3.10.0.stable.sdk1.rc3-1_amd64.deb"
    checksum="7a6df021f5b1cdccce25bf8e1136baea259b16245853c42b5dfa1e2ea277c377"
    ;;
  arm64)
    package="jmonkeyengine-sdk_3.10.0.stable.sdk1.rc3-1_arm64.deb"
    checksum="8caa4ac92406884b360e2788c7ff5932a8eea89603c792b0b76473db745e1a2f"
    ;;
  *)
    printf 'Unsupported Debian architecture: %s\n' "$architecture" >&2
    exit 1
    ;;
esac

if ! command -v apt-get >/dev/null 2>&1; then
  printf 'This installer requires Debian or Ubuntu with apt-get.\n' >&2
  exit 1
fi

if ! command -v curl >/dev/null 2>&1 || ! command -v sha256sum >/dev/null 2>&1; then
  printf 'Please install curl and coreutils first.\n' >&2
  exit 1
fi

temporary_directory="$(mktemp -d)"
trap 'rm -rf "$temporary_directory"' EXIT
package_path="${temporary_directory}/${package}"

curl --fail --location --show-error "${base_url}/${package}" --output "$package_path"
printf '%s  %s\n' "$checksum" "$package_path" | sha256sum --check

if [[ "$EUID" -eq 0 ]]; then
  apt-get install -y "$package_path"
elif command -v sudo >/dev/null 2>&1; then
  sudo apt-get install -y "$package_path"
else
  printf 'Run this installer as root or install sudo to allow package installation.\n' >&2
  exit 1
fi
