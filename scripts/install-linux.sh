#!/usr/bin/env bash
set -euo pipefail

REPO="gskumar-lab/sonicfetch"
INSTALL_DIR="${HOME}/.local/share/sonicfetch"
BIN_DIR="${HOME}/.local/bin"
APP_DIR="${HOME}/.local/share/applications"
ICON_DIR="${HOME}/.local/share/icons/hicolor/256x256/apps"

if [ "${1:-}" = "--uninstall" ]; then
    echo "Removing SonicFetch..."
    rm -rf "$INSTALL_DIR"
    rm -f "$BIN_DIR/sonicfetch" "$APP_DIR/sonicfetch.desktop" "$ICON_DIR/sonicfetch.png"
    echo "SonicFetch uninstalled."
    exit 0
fi

echo "==> Detecting Linux distribution..."
DISTRO_ID=""
DISTRO_LIKE=""
if [ -f /etc/os-release ]; then
    # shellcheck disable=SC1091
    . /etc/os-release
    DISTRO_ID="${ID:-}"
    DISTRO_LIKE="${ID_LIKE:-}"
fi

install_deps() {
    local need_ffmpeg=0
    local need_ytdlp=0
    command -v ffmpeg >/dev/null 2>&1 || need_ffmpeg=1
    command -v yt-dlp >/dev/null 2>&1 || need_ytdlp=1

    if [ "$need_ffmpeg" -eq 0 ] && [ "$need_ytdlp" -eq 0 ]; then
        echo "==> ffmpeg and yt-dlp are already installed."
        return
    fi

    echo "==> Installing runtime dependencies (ffmpeg, yt-dlp)..."
    case "$DISTRO_ID $DISTRO_LIKE" in
        *ubuntu*|*debian*|*pop*|*linuxmint*)
            sudo apt-get update -qq
            sudo apt-get install -y ffmpeg curl
            if [ "$need_ytdlp" -eq 1 ]; then
                sudo apt-get install -y yt-dlp || {
                    sudo curl -sL https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp -o /usr/local/bin/yt-dlp
                    sudo chmod a+rx /usr/local/bin/yt-dlp
                }
            fi
            ;;
        *fedora*|*rhel*|*centos*|*rocky*|*alma*)
            sudo dnf install -y ffmpeg yt-dlp curl || {
                sudo dnf install -y ffmpeg curl
                sudo curl -sL https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp -o /usr/local/bin/yt-dlp
                sudo chmod a+rx /usr/local/bin/yt-dlp
            }
            ;;
        *arch*|*manjaro*|*endeavouros*|*cachyos*|*omarchy*)
            sudo pacman -Sy --noconfirm --needed ffmpeg yt-dlp curl
            ;;
        *opensuse*|*suse*)
            sudo zypper install -y ffmpeg yt-dlp curl || {
                sudo zypper install -y ffmpeg curl
                sudo curl -sL https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp -o /usr/local/bin/yt-dlp
                sudo chmod a+rx /usr/local/bin/yt-dlp
            }
            ;;
        *)
            echo "Warning: Unknown distro ($DISTRO_ID). Please ensure 'ffmpeg' and 'yt-dlp' are installed on your PATH."
            ;;
    esac
}

install_deps

echo "==> Downloading latest SonicFetch..."
TMP_TAR="$(mktemp /tmp/sonicfetch-XXXXXX.tar.gz)"
trap 'rm -f "$TMP_TAR"' EXIT

curl -fL "https://github.com/${REPO}/releases/latest/download/SonicFetch-linux-x64-portable.tar.gz" -o "$TMP_TAR"

echo "==> Installing to ${INSTALL_DIR}..."
rm -rf "$INSTALL_DIR"
mkdir -p "$INSTALL_DIR" "$BIN_DIR" "$APP_DIR" "$ICON_DIR"
tar -xzf "$TMP_TAR" -C "$INSTALL_DIR"

if [ ! -f "$INSTALL_DIR/bin/SonicFetch" ] && [ -f "$INSTALL_DIR/SonicFetch/bin/SonicFetch" ]; then
    mv "$INSTALL_DIR/SonicFetch"/* "$INSTALL_DIR/"
    rmdir "$INSTALL_DIR/SonicFetch"
fi

ln -sf "$INSTALL_DIR/bin/SonicFetch" "$BIN_DIR/sonicfetch"

if [ -f "$INSTALL_DIR/lib/SonicFetch.png" ]; then
    cp "$INSTALL_DIR/lib/SonicFetch.png" "$ICON_DIR/sonicfetch.png"
fi

cat > "$APP_DIR/sonicfetch.desktop" <<EOF
[Desktop Entry]
Name=SonicFetch
Comment=Music Downloader for Spotify, YouTube Music, JioSaavn, SoundCloud
Exec=${BIN_DIR}/sonicfetch
Icon=sonicfetch
Terminal=false
Type=Application
Categories=AudioVideo;Audio;Music;
EOF

command -v update-desktop-database >/dev/null 2>&1 && update-desktop-database "$APP_DIR" || true

echo ""
echo "SonicFetch installed successfully!"
echo "Run 'sonicfetch' from your terminal (ensure ${BIN_DIR} is in PATH) or launch SonicFetch from your app menu."
echo "To uninstall later, run: $0 --uninstall"
