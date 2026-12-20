Unicode true
RequestExecutionLevel user
Name "HOHO"
OutFile "${OUTPUT}"
InstallDir "$LOCALAPPDATA\Programs\HOHO"
SetCompressor /SOLID lzma
VIProductVersion "${VER}.0"
VIAddVersionKey "ProductName" "HOHO"
VIAddVersionKey "FileDescription" "HOHO 离线学习 安装程序"
VIAddVersionKey "FileVersion" "${VER}"
VIAddVersionKey "LegalCopyright" "HOHO"
!define UNKEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\HOHO"
!define MUI_ICON "..\assets\hoho.ico"
!define MUI_UNICON "..\assets\hoho.ico"
!include "MUI2.nsh"
!include "FileFunc.nsh"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "SimpChinese"

Section
  SetOutPath "$INSTDIR"
  File /r "${SOURCE}\*"
  FileOpen $0 "$INSTDIR\installed.flag" w
  FileWrite $0 "${VER}"
  FileClose $0
  WriteUninstaller "$INSTDIR\Uninstall.exe"
  ; Isolated packaging tests use a temporary /D= folder and skip Windows integration.
  ${GetParameters} $0
  ClearErrors
  ${GetOptions} $0 "/NOREGISTER" $1
  IfErrors register done
register:
  CreateShortCut "$SMPROGRAMS\HOHO.lnk" "$INSTDIR\HOHO.exe"
  WriteRegStr HKCU "${UNKEY}" "DisplayName" "HOHO"
  WriteRegStr HKCU "${UNKEY}" "DisplayVersion" "${VER}"
  WriteRegStr HKCU "${UNKEY}" "DisplayIcon" "$INSTDIR\HOHO.exe"
  WriteRegStr HKCU "${UNKEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNKEY}" "Publisher" "HOHO"
  WriteRegStr HKCU "${UNKEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegDWORD HKCU "${UNKEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNKEY}" "NoRepair" 1
done:
SectionEnd

Section "Uninstall"
  IfFileExists "$INSTDIR\installed.flag" 0 done
  ReadRegStr $0 HKCU "${UNKEY}" "InstallLocation"
  StrCmp $0 "$INSTDIR" 0 filesOnly
  Delete "$SMPROGRAMS\HOHO.lnk"
  DeleteRegKey HKCU "${UNKEY}"
filesOnly:
  !include "${MANIFEST}"
  Delete "$INSTDIR\installed.flag"
  Delete "$INSTDIR\Uninstall.exe"
  RMDir "$INSTDIR"
done:
SectionEnd
