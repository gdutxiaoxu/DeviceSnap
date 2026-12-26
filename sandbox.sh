#!/bin/bash
set -eu
cd "$(dirname "$0")"
source scripts/ide-home.sh
root="$PWD/build/sandbox"
binary=studio
if [[ -x "$IDE_HOME/MacOS/idea" ]]; then
    root="$PWD/build/idea-sandbox"
    binary=idea
fi
plugins=$(mktemp -d "$PWD/build/plugins.XXXXXX")
mkdir -p "$root"/{config/options,system,logs,Sample/.idea}
unzip -q "build/$(cat build/plugin-archive.txt)" -d "$plugins"
cat > "$plugins/studio.properties" <<END
idea.config.path=$root/config
idea.system.path=$root/system
idea.plugins.path=$plugins
idea.log.path=$root/logs
END
export STUDIO_PROPERTIES="$plugins/studio.properties"
export IDEA_PROPERTIES="$STUDIO_PROPERTIES"
exec "$IDE_HOME/MacOS/$binary" "$root/Sample"
