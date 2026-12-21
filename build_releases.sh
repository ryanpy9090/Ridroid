#!/bin/bash
set -e

export ANDROID_HOME="$HOME/dev/env/android-sdk"
TOKEN="ghp_Zw7WjCdjkVW MOnuW5u7QuU2jjX zPGF1Znzp5"
REPO="ridroid-new"
OWNER=$(git remote get-url origin | sed -n 's/.*github.com[:\/]\([^\/]*\)\/.*/\1/p')

cd "$(dirname "$0")"

build_and_release() {
  local commit="$1"
  local tag="$2"
  local version_name="$3"
  local release_name="$4"
  
  echo "=== Building $release_name ==="
  echo "Commit: $commit"
  echo "Tag: $tag"
  echo "Version: $version_name"
  
  # Checkout commit
  git checkout "$commit" --quiet
  
  # Get version code (commit count)
  local version_code=$(git rev-list --count HEAD)
  
  # Build APK with explicit version
  export VERSION_NAME="$version_name"
  export VERSION_CODE="$version_code"
  
  # Clean and build
  rm -rf build/apk
  bash scripts/build-apk.sh
  
  local apk_path="build/apk/Ridroid.apk"
  if [ ! -f "$apk_path" ]; then
    # Try alternate name
    apk_path="build/apk/idroid.apk"
  fi
  
  if [ ! -f "$apk_path" ]; then
    echo "ERROR: APK not found after build"
    ls -la build/apk/
    return 1
  fi
  
  echo "APK built: $apk_path"
  
  # Check if release exists
  local release_id=$(curl -s -H "Authorization: token $TOKEN" \
    "https://api.github.com/repos/$OWNER/$REPO/releases/tags/$tag" | \
    jq -r '.id // empty')
  
  if [ -n "$release_id" ]; then
    echo "Release already exists (ID: $release_id), deleting..."
    curl -s -X DELETE -H "Authorization: token $TOKEN" \
      "https://api.github.com/repos/$OWNER/$REPO/releases/$release_id"
  fi
  
  # Check if tag exists and delete it
  if git rev-parse "$tag" >/dev/null 2>&1; then
    echo "Tag exists, deleting..."
    git tag -d "$tag"
    git push origin ":refs/tags/$tag" 2>/dev/null || true
  fi
  
  # Create release
  echo "Creating release..."
  local response=$(curl -s -X POST -H "Authorization: token $TOKEN" \
    -H "Content-Type: application/json" \
    "https://api.github.com/repos/$OWNER/$REPO/releases" \
    -d "{
      \"tag_name\": \"$tag\",
      \"target_commitish\": \"$commit\",
      \"name\": \"$release_name\",
      \"body\": \"Restored release: $release_name\\n\\nVersion: $version_name\\nCommit: $commit\",
      \"draft\": false,
      \"prerelease\": false,
      \"make_latest\": false
    }")
  
  release_id=$(echo "$response" | jq -r '.id')
  if [ -z "$release_id" ] || [ "$release_id" = "null" ]; then
    echo "ERROR: Failed to create release"
    echo "$response"
    return 1
  fi
  
  echo "Release created (ID: $release_id)"
  
  # Upload APK
  echo "Uploading APK..."
  local upload_url="https://uploads.github.com/repos/$OWNER/$REPO/releases/$release_id/assets?name=$(basename $apk_path)"
  
  local upload_response=$(curl -s -X POST -H "Authorization: token $TOKEN" \
    -H "Content-Type: application/vnd.android.package-archive" \
    --data-binary "@$apk_path" \
    "$upload_url")
  
  local asset_id=$(echo "$upload_response" | jq -r '.id')
  if [ -z "$asset_id" ] || [ "$asset_id" = "null" ]; then
    echo "ERROR: Failed to upload APK"
    echo "$upload_response"
    return 1
  fi
  
  echo "APK uploaded (Asset ID: $asset_id)"
  echo "=== Completed: $release_name ==="
  echo ""
}

# Build all releases
build_and_release "61cd7ef9" "ridroid-v0.11.0-149-gd10d0d8f" "0.11.0-149-gd10d0d8f" "Ridroid v0.11.0-149-gd10d0d8f"
build_and_release "1f93cca3" "ridroid-v0.11.0-149-gd10d0d8f-fix2" "0.11.0-149-gd10d0d8f-fix2" "Ridroid v0.11.0-149-gd10d0d8f Fix 2"
build_and_release "fd9ca1d5" "ridroid-v0.11.0-149-gd10d0d8f-fix3" "0.11.0-149-gd10d0d8f-fix3" "Ridroid v0.11.0-149-gd10d0d8f Fix 3"
build_and_release "c7ccbd13" "ridroid-beta-0.11.0-151-gcfd92e5a" "0.11.0-151-gcfd92e5a" "Ridroid beta 0.11.0-151-gcfd92e5a"
build_and_release "341a649e" "ridroid-beta-0.11.0-151-gcfd92e5a-fix" "0.11.0-151-gcfd92e5a-fix" "Ridroid beta 0.11.0-151-gcfd92e5a Fix"

echo "All releases restored!"
