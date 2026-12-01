#!/bin/bash
# Fails if the repository holds secrets, signing files, cleartext/TLS bypasses,
# hard-coded hex colours outside theme/, or AI assistant / docs files.
set -e
cd "$(dirname "$0")/.."

status=0

files=$(git ls-files --cached --others --exclude-standard | grep -v '^scripts/check-secrets\.sh$' || true)

# 1. AI assistant files and local docs must never be tracked or unignored (Constitution §12)
ai_files=$(echo "$files" | grep -E '^(CLAUDE\.md|AGENTS\.md|GEMINI\.md|\.cursorrules|\.mcp\.json|docs/|.*\.agent\.md$|\.claude/|\.gemini/|\.agents/|\.antigravity/|\.cursor/|\.windsurf/|\.codeium/|\.copilot/|\.impeccable/|\.superpowers/)' || true)
if [ -n "$ai_files" ]; then
  echo "check-secrets: AI assistant or local docs files must never be committed:"
  echo "$ai_files"
  status=1
fi

# 2. Common secret patterns
patterns=(
  '-----BEGIN [A-Z ]*PRIVATE KEY-----'
  'AKIA[0-9A-Z]{16}'
  'gh[pousr]_[A-Za-z0-9]{36,}'
  'glpat-[A-Za-z0-9_-]{20,}'
  'xox[abprs]-[A-Za-z0-9-]{10,}'
  'sk_live_[A-Za-z0-9]{16,}'
  'https?://[^/[:space:]:@"]+:[^/[:space:]@"]+@'
)
for pattern in "${patterns[@]}"; do
  if [ -n "$files" ] && matches=$(echo "$files" | xargs grep -nE -- "$pattern" 2>/dev/null); then
    echo "check-secrets: possible secret matching '$pattern':"
    echo "$matches" | cut -c1-160
    status=1
  fi
done

# 3. Signing files and credentials
signing=$(echo "$files" | grep -E '(\.(jks|keystore|p12|pfx|p8|pem|der|mobileprovision|cer)$|(^|/)signing\.properties$|(^|/)google-services\.json$)' || true)
if [ -n "$signing" ]; then
  echo "check-secrets: signing or credential files belong outside the repository:"
  echo "$signing"
  status=1
fi

# 4. Cleartext traffic in non-debug manifests or XMLs
non_debug_xml=$(echo "$files" | grep -E '\.xml$' | grep -v '^app/src/debug/' || true)
if [ -n "$non_debug_xml" ] && cleartext=$(echo "$non_debug_xml" | xargs grep -nE 'usesCleartextTraffic\s*=\s*"true"|cleartextTrafficPermitted\s*=\s*"true"' 2>/dev/null); then
  echo "check-secrets: cleartext traffic is forbidden outside src/debug:"
  echo "$cleartext"
  status=1
fi

# 5. Certificate / hostname verification bypasses in Kotlin
kt_files=$(echo "$files" | grep -E '\.kt$' || true)
if [ -n "$kt_files" ] && tls_bypass=$(echo "$kt_files" | xargs grep -nE 'X509TrustManager|HostnameVerifier\s*\{[^}]*true' 2>/dev/null); then
  echo "check-secrets: custom TrustManager or permissive HostnameVerifier is forbidden:"
  echo "$tls_bypass"
  status=1
fi

# 6. Hard-coded hex colours outside theme/CrossdriveColors.kt (Constitution §8)
non_theme_kt=$(echo "$kt_files" | grep -v '/theme/CrossdriveColors\.kt$' || true)
if [ -n "$non_theme_kt" ] && hex_colors=$(echo "$non_theme_kt" | xargs grep -nE 'Color\s*\(\s*0x[0-9A-Fa-f]+' 2>/dev/null); then
  echo "check-secrets: hex Color(0x...) is only allowed in theme/CrossdriveColors.kt:"
  echo "$hex_colors"
  status=1
fi

if [ $status -eq 0 ]; then
  echo "check-secrets: nothing found"
fi
exit $status
