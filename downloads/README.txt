OpenWorld! downloads
====================

Current release: OpenWorld-Windows-v1.4.0-alpha.zip

Extract the entire ZIP to a folder and double-click "Play OpenWorld.bat".
No Java install, no installer, and no unsigned launcher .exe required.
Includes the branded title banner, emblem icon and OpenWorld.ico.

Verify your download with:
  certutil -hashfile OpenWorld-Windows-v1.4.0-alpha.zip SHA256
Compare with SHA256SUMS.txt in this folder.

See SECURITY.md in the project root for the security policy and reporting.

v1.4.0-alpha is finished and the repository is organized.
Release: downloads/OpenWorld-Windows-v1.4.0-alpha.zip (42 MB)
One ZIP only — duplicate versions and the unsigned .exe launcher are gone.
Contains Play OpenWorld.bat (pins OpenWorld.jar SHA-256 via certutil before launch), OpenWorld.jar (with assets/banner.png, assets/icon-256.png, assets/openworld.ico), OpenWorld.ico, bundled signed Temurin 17 JRE, README.txt, and SHA256SUMS.txt.
ZIP SHA-256: 05ae429172dbf1cebd6c4072438c3b0cbaa9dfd929d0b18a133288110b334f73 (matches downloads/SHA256SUMS.txt).
Artwork now used: assets/banner.png is shown on the Main Menu, assets/icon-256.png is the window/taskbar icon, and assets/openworld.ico ships for Windows shortcuts — all embedded in the JAR via src/openworld/ui/Assets.java and copied by build.sh (assets/README.md documents each file).
Docs & cleanup: CHANGELOG.md now has both [v1.4.0-alpha] and the missing [v1.3-alpha] section; README.md reflects the final filename, assets, and structure; added .gitignore for generated build/download artifacts; build-cache/ holds the cached JRE and JAR for reproducible packaging with ./package-downloads.sh.
Verification: ./test.sh → 144 + 57 tests passed, 0 failed; JDK 17 Xvfb GUI smoke confirmed banner/icon loading and Main Menu rendering; ZIP checksums and .bat pinned hash verified against the packaged JAR.
