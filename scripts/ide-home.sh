# Sourced by build.sh and sandbox.sh from the repository root.
if [[ -z ${IDE_HOME:-} ]]; then
  for app in "Android Studio" "IntelliJ IDEA" "Android Studio 2"; do
    if [[ -d "/Applications/$app.app/Contents/lib" ]]; then
      IDE_HOME="/Applications/$app.app/Contents"
      break
    fi
  done
fi
: "${IDE_HOME:?Set IDE_HOME to the Contents directory of Android Studio or IntelliJ IDEA}"
