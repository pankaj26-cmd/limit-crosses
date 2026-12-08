---
description: Project workflow rule to automatically test, build APKs, and push changes to GitHub after completing any enhancement or bug fix.
---

# Limit Crosses — GitHub Push Rule

Whenever any enhancement, feature, or bug fix is completed in this repository:
1. Run and verify unit tests (`testDebugUnitTest` and `testReleaseUnitTest`) and assemble `assembleDebug` / `assembleRelease`.
2. Verify `*.apk`, `*.jks`, and `keystore.properties` remain ignored by `.gitignore` (never commit secrets or binaries).
3. Stage, commit, and push the verified changes cleanly to the GitHub repository (`git push origin main`).
4. If the user version (`versionName` / `versionCode` in `app/build.gradle.kts` and `app-update.json`) was bumped for a release, also push the matching `v<versionName>` git tag (`git push origin v<versionName>`).
