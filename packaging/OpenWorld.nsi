; OpenWorld! — Windows x64 self-contained installer (NSIS 3, Modern UI 2)
;
; Bundles the compiled Java 17 fat JAR and a private Temurin 17 Windows x64 JRE,
; so players never need Java installed on their Windows machine.
;
; Normally compiled via packaging/build-windows-installer.sh which stages files and passes:
;   -DAPP_VERSION=2.0.0 -DSTAGE_DIR=<abs path> -DOUT_FILE=<abs .exe path> -DUNINST_SIZE_KB=<kb>
;
; Per-user install (no administrator / UAC prompt required):
;   %LOCALAPPDATA%\Programs\OpenWorld!

!define APP_NAME      "OpenWorld!"
!define APP_SHORT     "OpenWorld"
!define APP_PUBLISHER "Agastya Siddhesh Naik"
!define APP_COPYRIGHT "Copyright (c) 2027 Agastya Siddhesh Naik (MIT License)"

!ifndef APP_VERSION
  !define APP_VERSION "2.0.0"
!endif

!ifndef STAGE_DIR
  !define STAGE_DIR "."
!endif

!ifndef OUT_FILE
  !define OUT_FILE "OpenWorld-Setup-${APP_VERSION}.exe"
!endif

!ifndef UNINST_SIZE_KB
  !define UNINST_SIZE_KB 145000
!endif

!ifndef ASSETS_DIR
  !define ASSETS_DIR "..\assets"
!endif

Unicode true
Target amd64-unicode
ManifestDPIAware true
SetCompressor /SOLID lzma
SetCompressorDictSize 16
SetDatablockOptimize on
CRCCheck on
RequestExecutionLevel user

Name "${APP_NAME}"
OutFile "${OUT_FILE}"
BrandingText "${APP_NAME} ${APP_VERSION}   |   ${APP_PUBLISHER}"

; Per-user default install folder (remember custom choice on reinstall)
InstallDir "$LOCALAPPDATA\Programs\OpenWorld!"
InstallDirRegKey HKCU "Software\${APP_SHORT}" "InstallDir"

VIProductVersion "${APP_VERSION}.0"
VIFileVersion "${APP_VERSION}.0"
VIAddVersionKey /LANG=1033 "ProductName" "${APP_NAME}"
VIAddVersionKey /LANG=1033 "FileDescription" "${APP_NAME} Windows Installer"
VIAddVersionKey /LANG=1033 "FileVersion" "${APP_VERSION}.0"
VIAddVersionKey /LANG=1033 "ProductVersion" "${APP_VERSION}.0"
VIAddVersionKey /LANG=1033 "CompanyName" "${APP_PUBLISHER}"
VIAddVersionKey /LANG=1033 "LegalCopyright" "${APP_COPYRIGHT}"
VIAddVersionKey /LANG=1033 "Comments" "Top-down 2D open-world sandbox RPG with bundled Java 17 runtime."

!include "MUI2.nsh"
!include "LogicLib.nsh"

!define MUI_ICON   "${ASSETS_DIR}\openworld.ico"
!define MUI_UNICON "${ASSETS_DIR}\openworld.ico"

!define MUI_ABORTWARNING
!define MUI_HEADERIMAGE
!define MUI_HEADERIMAGE_BITMAP "${ASSETS_DIR}\header.bmp"
!define MUI_WELCOMEFINISHPAGE_BITMAP "${ASSETS_DIR}\wizard.bmp"

!define MUI_WELCOMEPAGE_TITLE "Welcome to ${APP_NAME} ${APP_VERSION}"
!define MUI_WELCOMEPAGE_TEXT "Explore an infinite top-down world of biomes, forests, oceans and ruins.$\r$\n$\r$\nMine resources, craft tools, build shelters, complete quests and survive the night — alone, or at your own pace in four game modes.$\r$\n$\r$\nThis installer includes everything OpenWorld! needs (including Java). Click Next to continue."

!define MUI_FINISHPAGE_RUN "$INSTDIR\runtime\bin\javaw.exe"
!define MUI_FINISHPAGE_RUN_FUNCTION LaunchOpenWorld
!define MUI_FINISHPAGE_RUN_TEXT "Play ${APP_NAME} now"
!define MUI_FINISHPAGE_SHOWREADME "$INSTDIR\README.txt"
!define MUI_FINISHPAGE_SHOWREADME_TEXT "Read the game guide (controls, crafting, quests)"

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_LICENSE "${STAGE_DIR}\Licence.txt"
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_WELCOME
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_UNPAGE_FINISH

!insertmacro MUI_LANGUAGE "English"

Function LaunchOpenWorld
  SetOutPath "$INSTDIR"
  Exec '"$INSTDIR\runtime\bin\javaw.exe" -jar "$INSTDIR\app\OpenWorld.jar"'
FunctionEnd

; Helper macro: check that the bundled JVM is not locked by a running game.
; Uses labels (never relative +N jumps) so it is safe alongside LogicLib macros.
!macro CHECK_RUNTIME_UNLOCKED prefix
  ${prefix}check_lock:
    IfFileExists "$INSTDIR\runtime\bin\server\jvm.dll" 0 ${prefix}lock_ok
    ClearErrors
    Rename "$INSTDIR\runtime\bin\server\jvm.dll" "$INSTDIR\runtime\bin\server\jvm.dll.lockcheck"
    ${If} ${Errors}
      MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION \
        "${APP_NAME} is currently running from this folder.$\r$\n$\r$\nPlease close ${APP_NAME} first, then click Retry.$\r$\nClick Cancel to abort." \
        IDRETRY ${prefix}check_lock
      Abort
    ${Else}
      Rename "$INSTDIR\runtime\bin\server\jvm.dll.lockcheck" "$INSTDIR\runtime\bin\server\jvm.dll"
    ${EndIf}
  ${prefix}lock_ok:
!macroend

Section "!${APP_NAME} (Core Game & Java Runtime)" SecCore
  SectionIn RO

  !insertmacro CHECK_RUNTIME_UNLOCKED "inst_"

  ; Game JAR and icon
  SetOutPath "$INSTDIR\app"
  File "${STAGE_DIR}\app\OpenWorld.jar"

  ; Private JRE (javaw.exe, java.exe, jvm.dll, lib/modules, etc.)
  SetOutPath "$INSTDIR"
  File /r "${STAGE_DIR}\runtime"

  ; Icon, license and offline guide
  File "${STAGE_DIR}\OpenWorld.ico"
  File "${STAGE_DIR}\Licence.txt"
  File "${STAGE_DIR}\README.txt"

  ; Start Menu shortcuts (working directory = $INSTDIR so saves/logs stay tidy)
  SetOutPath "$INSTDIR"
  CreateDirectory "$SMPROGRAMS\${APP_NAME}"
  CreateShortcut "$SMPROGRAMS\${APP_NAME}\${APP_NAME}.lnk" \
    "$INSTDIR\runtime\bin\javaw.exe" '-jar "$INSTDIR\app\OpenWorld.jar"' \
    "$INSTDIR\OpenWorld.ico" 0 SW_SHOWNORMAL "" "Play ${APP_NAME}"
  CreateShortcut "$SMPROGRAMS\${APP_NAME}\Uninstall ${APP_NAME}.lnk" \
    "$INSTDIR\Uninstall.exe" "" "$INSTDIR\Uninstall.exe" 0 SW_SHOWNORMAL

  ; Add / Remove Programs entry (HKCU = current user, matches per-user install)
  WriteRegStr HKCU "Software\${APP_SHORT}" "InstallDir" "$INSTDIR"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "DisplayName" "${APP_NAME}"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "DisplayVersion" "${APP_VERSION}"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "Publisher" "${APP_PUBLISHER}"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "DisplayIcon" "$INSTDIR\OpenWorld.ico"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "QuietUninstallString" '"$INSTDIR\Uninstall.exe" /S'
  WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "NoModify" 1
  WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "NoRepair" 1
  WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}" "EstimatedSize" ${UNINST_SIZE_KB}

  WriteUninstaller "$INSTDIR\Uninstall.exe"
SectionEnd

Section "Desktop Shortcut" SecDesktop
  SetOutPath "$INSTDIR"
  CreateShortcut "$DESKTOP\${APP_NAME}.lnk" \
    "$INSTDIR\runtime\bin\javaw.exe" '-jar "$INSTDIR\app\OpenWorld.jar"' \
    "$INSTDIR\OpenWorld.ico" 0 SW_SHOWNORMAL "" "Play ${APP_NAME}"
SectionEnd

!insertmacro MUI_FUNCTION_DESCRIPTION_BEGIN
  !insertmacro MUI_DESCRIPTION_TEXT ${SecCore} "Installs ${APP_NAME}, your saved worlds' launcher and the private Java 17 runtime (required)."
  !insertmacro MUI_DESCRIPTION_TEXT ${SecDesktop} "Adds an ${APP_NAME} icon to your Windows desktop for one-click launch."
!insertmacro MUI_FUNCTION_DESCRIPTION_END

Section "Uninstall"
  !insertmacro CHECK_RUNTIME_UNLOCKED "uninst_"

  ; Remove only files this installer placed (safe if user chose a non-empty custom folder)
  RMDir /r "$INSTDIR\app"
  RMDir /r "$INSTDIR\runtime"
  Delete "$INSTDIR\OpenWorld.ico"
  Delete "$INSTDIR\Licence.txt"
  Delete "$INSTDIR\README.txt"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"

  ; Shortcuts
  Delete "$DESKTOP\${APP_NAME}.lnk"
  Delete "$SMPROGRAMS\${APP_NAME}\${APP_NAME}.lnk"
  Delete "$SMPROGRAMS\${APP_NAME}\Uninstall ${APP_NAME}.lnk"
  RMDir "$SMPROGRAMS\${APP_NAME}"

  ; Registry
  DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_SHORT}"
  DeleteRegKey HKCU "Software\${APP_SHORT}"

  ; Saved worlds and settings are preserved unless the user explicitly opts in.
  ; Silent uninstall (/S) always keeps them (/SD IDNO).
  MessageBox MB_YESNO|MB_DEFBUTTON2|MB_ICONQUESTION \
    "Uninstall of ${APP_NAME} is complete.$\r$\n$\r$\nDo you ALSO want to permanently delete your saved worlds and settings in:$\r$\n$PROFILE\.openworld$\r$\n$\r$\nChoose No to keep them for a future reinstall." \
    /SD IDNO IDNO keep_worlds
  RMDir /r "$PROFILE\.openworld"
  keep_worlds:
SectionEnd
