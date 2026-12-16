set -eu
sdk=$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -1 | xargs dirname)
for file in /tmp/old.apk distribution/The-Lott-Results.apk; do
    "$sdk/apksigner" verify --verbose --print-certs "$file" | grep 'certificate SHA-256 digest: f5f2ac0293487d75579b3e66320f6e875f37ea52b665350cd4afe5587e9256ce'
done
"$sdk/aapt" dump badging distribution/The-Lott-Results.apk | head -1
python3 ci/phone-review.py upgrade
