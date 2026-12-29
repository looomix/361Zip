; 361Zip modern per-user Windows installer (Inno Setup 6)
; Generated and compiled by GitHub Actions. Local builds expect:
;   build/compose/binaries/main/app/361Zip
;   build/icons/icon.ico
;   installer/assets/wizard-*.bmp

#define AppName "361Zip"
#define AppVersion "1.1.3"
#define AppPublisher "looomix"
#define AppURL "https://github.com/looomix/361Zip"
#define AppExeName "361Zip.exe"

[Setup]
AppId={{B7F36121-2026-4A8C-9D2E-7C3612100001}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher={#AppPublisher}
AppPublisherURL={#AppURL}
AppSupportURL={#AppURL}/issues
AppUpdatesURL={#AppURL}/releases
DefaultDirName={localappdata}\Programs\361Zip
DefaultGroupName=361Zip
DisableProgramGroupPage=yes
DisableDirPage=no
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
WizardResizable=no
WizardImageFile=assets\wizard-large.bmp
WizardSmallImageFile=assets\wizard-small.bmp
SetupIconFile=..\build\icons\icon.ico
UninstallDisplayIcon={app}\{#AppExeName}
UninstallDisplayName={#AppName}
AppCopyright=Copyright (C) 2026 looomix
LicenseFile=..\LICENSE
CloseApplications=yes
RestartApplications=no
UsePreviousAppDir=yes
UsePreviousTasks=yes
OutputDir=..\build\installer
OutputBaseFilename=361Zip-{#AppVersion}-windows-x64-setup

[Languages]
Name: "chinesesimplified"; MessagesFile: "compiler:Languages\ChineseSimplified.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "创建桌面快捷方式"; GroupDescription: "附加选项："
Name: "openwith"; Description: "把 361Zip 加入常见压缩格式的“打开方式”列表"; GroupDescription: "附加选项："

[Files]
Source: "..\build\compose\binaries\main\app\361Zip\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\361Zip"; Filename: "{app}\{#AppExeName}"; IconFilename: "{app}\{#AppExeName}"
Name: "{group}\卸载 361Zip"; Filename: "{uninstallexe}"
Name: "{autodesktop}\361Zip"; Filename: "{app}\{#AppExeName}"; IconFilename: "{app}\{#AppExeName}"; Tasks: desktopicon

[Registry]
; Per-user ProgID. Windows still owns default-app choice; this only registers the app.
Root: HKA; Subkey: "Software\Classes\361Zip.Archive"; ValueType: string; ValueName: ""; ValueData: "361Zip Archive"; Flags: uninsdeletekey
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: "{app}\{#AppExeName},0"
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\shell\open"; ValueType: string; ValueName: ""; ValueData: "使用 361Zip 打开"
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExeName}"" ""%1"""

Root: HKA; Subkey: "Software\Classes\.zip\OpenWithList\361Zip.exe"; ValueType: string; ValueName: ""; ValueData: ""; Flags: uninsdeletekey; Tasks: openwith
Root: HKA; Subkey: "Software\Classes\.7z\OpenWithList\361Zip.exe"; ValueType: string; ValueName: ""; ValueData: ""; Flags: uninsdeletekey; Tasks: openwith
Root: HKA; Subkey: "Software\Classes\.rar\OpenWithList\361Zip.exe"; ValueType: string; ValueName: ""; ValueData: ""; Flags: uninsdeletekey; Tasks: openwith
Root: HKA; Subkey: "Software\Classes\.tar\OpenWithList\361Zip.exe"; ValueType: string; ValueName: ""; ValueData: ""; Flags: uninsdeletekey; Tasks: openwith
Root: HKA; Subkey: "Software\Classes\.gz\OpenWithList\361Zip.exe"; ValueType: string; ValueName: ""; ValueData: ""; Flags: uninsdeletekey; Tasks: openwith

[Run]
Filename: "{app}\{#AppExeName}"; Description: "立即启动 361Zip"; Flags: nowait postinstall skipifsilent
