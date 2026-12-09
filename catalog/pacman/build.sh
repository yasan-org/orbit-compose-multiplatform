#!/usr/bin/env bash

# Builds a pacman package (.pkg.tar.zst) of the catalog app for the host architecture.
#
# Usage: catalog/pacman/build.sh <version> <output>
#
# Run :catalog:desktopApp:createReleaseDistributable first. Needs bsdtar and zstd.
#
# The package is assembled directly instead of with makepkg, so that it builds on any Linux distribution.

set -euo pipefail

if [[ $# -ne 2 ]]; then
  sed -n -E '/^# Usage/s/^# //p' "${BASH_SOURCE[0]}" >&2
  exit 1
fi

VERSION="$1"
OUTPUT="$2"

PACKAGE="orbit-compose-multiplatform-catalog"
APP_ID="glass.yasan.orbit.catalog"
APP_DIR_NAME="Orbit Catalog"
DESCRIPTION="Browse Orbit components for Compose Multiplatform"
URL="https://github.com/yasan-org/orbit-compose-multiplatform"
LICENSE="MIT"
DEPENDS=(
  alsa-lib
  fontconfig
  freetype2
  glibc
  hicolor-icon-theme
  libgl
  libx11
  libxext
  libxi
  libxrender
  libxtst
  zlib
)

case "$(uname -m)" in
  x86_64 | aarch64) ARCH="$(uname -m)" ;;
  *)
    echo "Unsupported architecture: $(uname -m)" >&2
    exit 1
    ;;
esac

CATALOG_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DESKTOP_APP_DIR="$CATALOG_DIR/desktopApp"
DISTRIBUTABLE="$DESKTOP_APP_DIR/build/compose/binaries/main-release/app/$APP_DIR_NAME"
WORK_DIR="$DESKTOP_APP_DIR/build/pacman"
PACKAGE_DIR="$WORK_DIR/package"

if [[ ! -d "$DISTRIBUTABLE" ]]; then
  echo "Missing $DISTRIBUTABLE: run :catalog:desktopApp:createReleaseDistributable first" >&2
  exit 1
fi

rm -rf "$PACKAGE_DIR"
mkdir -p "$PACKAGE_DIR/opt" "$PACKAGE_DIR/usr/bin"
cp -a "$DISTRIBUTABLE" "$PACKAGE_DIR/opt/$PACKAGE"
install -Dm644 "$CATALOG_DIR/flatpak/$APP_ID.desktop" "$PACKAGE_DIR/usr/share/applications/$APP_ID.desktop"
install -Dm644 "$CATALOG_DIR/flatpak/$APP_ID.svg" "$PACKAGE_DIR/usr/share/icons/hicolor/scalable/apps/$APP_ID.svg"
install -Dm644 "$CATALOG_DIR/../license.md" "$PACKAGE_DIR/usr/share/licenses/$PACKAGE/LICENSE"

cat >"$PACKAGE_DIR/usr/bin/$PACKAGE" <<LAUNCHER
#!/bin/sh
exec "/opt/$PACKAGE/bin/$APP_DIR_NAME" "\$@"
LAUNCHER
chmod 755 "$PACKAGE_DIR/usr/bin/$PACKAGE"

{
  echo "pkgname = $PACKAGE"
  echo "pkgbase = $PACKAGE"
  echo "xdata = pkgtype=pkg"
  echo "pkgver = $VERSION-1"
  echo "pkgdesc = $DESCRIPTION"
  echo "url = $URL"
  echo "builddate = $(date -u +%s)"
  echo "packager = Yasan Glass"
  echo "size = $(du --summarize --bytes "$PACKAGE_DIR" | cut -f1)"
  echo "arch = $ARCH"
  echo "license = $LICENSE"
  for dependency in "${DEPENDS[@]}"; do
    echo "depend = $dependency"
  done
} >"$WORK_DIR/.PKGINFO"
mv "$WORK_DIR/.PKGINFO" "$PACKAGE_DIR/.PKGINFO"

OUTPUT="$(cd "$(dirname "$OUTPUT")" && pwd)/$(basename "$OUTPUT")"
cd "$PACKAGE_DIR"
OWNER=(--uid 0 --gid 0 --uname root --gname root)
LANG=C bsdtar -czf .MTREE --format=mtree "${OWNER[@]}" \
  --options='!all,use-set,type,uid,gid,mode,time,size,md5,sha256,link' \
  .PKGINFO opt usr
LANG=C bsdtar --no-fflags "${OWNER[@]}" -cf - .MTREE .PKGINFO opt usr | zstd -c -T0 -19 - >"$OUTPUT"
