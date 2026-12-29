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
Name: "chinesesimplified"; MessagesFile: "Languages\ChineseSimplified.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "创建桌面快捷方式"; GroupDescription: "附加选项："
Name: "openwith"; Description: "将 361Zip 设为所有支持压缩格式的默认打开方式（推荐）"; GroupDescription: "附加选项："

[Files]
Source: "..\build\compose\binaries\main\app\361Zip\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\361Zip"; Filename: "{app}\{#AppExeName}"; IconFilename: "{app}\{#AppExeName}"
Name: "{group}\卸载 361Zip"; Filename: "{uninstallexe}"
Name: "{autodesktop}\361Zip"; Filename: "{app}\{#AppExeName}"; IconFilename: "{app}\{#AppExeName}"; Tasks: desktopicon

[Registry]
; Per-user ProgID and Windows "Default apps" capability registration.
Root: HKA; Subkey: "Software\Classes\361Zip.Archive"; ValueType: string; ValueName: ""; ValueData: "361Zip 压缩包"; Flags: uninsdeletekey
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: "{app}\{#AppExeName},0"
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\shell\open"; ValueType: string; ValueName: ""; ValueData: "使用 361Zip 打开"
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExeName}"" ""%1"""

Root: HKA; Subkey: "Software\RegisteredApplications"; ValueType: string; ValueName: "361Zip"; ValueData: "Software\361Zip\Capabilities"; Flags: uninsdeletevalue; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip"; ValueType: string; ValueName: "AssociationInstalled"; ValueData: "1"; Flags: uninsdeletekey; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip\Capabilities"; ValueType: string; ValueName: "ApplicationName"; ValueData: "361Zip"; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip\Capabilities"; ValueType: string; ValueName: "ApplicationDescription"; ValueData: "开源免费无广告的压缩解压软件"; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip\Capabilities"; ValueType: string; ValueName: "ApplicationIcon"; ValueData: "{app}\{#AppExeName},0"; Tasks: openwith

[Run]
Filename: "{app}\{#AppExeName}"; Description: "立即启动 361Zip"; Flags: nowait postinstall skipifsilent

[Code]
const
  SHCNE_ASSOCCHANGED = $08000000;
  SHCNF_IDLIST = $0000;
  ArchiveExtCount = 37;

var
  ArchiveExts: array[0..ArchiveExtCount - 1] of String;

procedure SHChangeNotify(wEventId: Integer; uFlags: Integer; dwItem1: Integer; dwItem2: Integer);
  external 'SHChangeNotify@shell32.dll stdcall';

procedure InitArchiveExts();
begin
  ArchiveExts[0] := 'zip';
  ArchiveExts[1] := '7z';
  ArchiveExts[2] := 'rar';
  ArchiveExts[3] := 'tar';
  ArchiveExts[4] := 'gz';
  ArchiveExts[5] := 'tgz';
  ArchiveExts[6] := 'bz2';
  ArchiveExts[7] := 'tbz2';
  ArchiveExts[8] := 'xz';
  ArchiveExts[9] := 'txz';
  ArchiveExts[10] := 'zst';
  ArchiveExts[11] := 'lz4';
  ArchiveExts[12] := 'lz';
  ArchiveExts[13] := 'iso';
  ArchiveExts[14] := 'cab';
  ArchiveExts[15] := 'wim';
  ArchiveExts[16] := 'swm';
  ArchiveExts[17] := 'arj';
  ArchiveExts[18] := 'lzh';
  ArchiveExts[19] := 'lha';
  ArchiveExts[20] := 'ace';
  ArchiveExts[21] := 'jar';
  ArchiveExts[22] := 'war';
  ArchiveExts[23] := 'apk';
  ArchiveExts[24] := 'ipa';
  ArchiveExts[25] := 'xar';
  ArchiveExts[26] := 'cpio';
  ArchiveExts[27] := 'rpm';
  ArchiveExts[28] := 'deb';
  ArchiveExts[29] := 'dmg';
  ArchiveExts[30] := 'sqlite';
  ArchiveExts[31] := '001';
  ArchiveExts[32] := 'pea';
  ArchiveExts[33] := 'alz';
  ArchiveExts[34] := 'egg';
  ArchiveExts[35] := 'z';
  ArchiveExts[36] := 'zz';
end;

function InitializeSetup(): Boolean;
begin
  InitArchiveExts();
  Result := True;
end;

procedure ApplyArchiveAssociations();
var
  I: Integer;
  Ext, ExtKey, BackupKey, CapsKey, UserChoiceKey, SavedDefault: String;
begin
  BackupKey := 'Software\361Zip\AssociationBackup';
  CapsKey := 'Software\361Zip\Capabilities\FileAssociations';
  for I := 0 to ArchiveExtCount - 1 do
  begin
    Ext := ArchiveExts[I];
    ExtKey := 'Software\Classes\.' + Ext;
    UserChoiceKey := 'Software\Microsoft\Windows\CurrentVersion\Explorer\FileExts\.' + Ext + '\UserChoice';

    // Keep the user's original default across upgrades so uninstall can restore it.
    if not RegQueryStringValue(HKCU64, BackupKey, Ext, SavedDefault) then
    begin
      if RegQueryStringValue(HKCU64, ExtKey, '', SavedDefault) and (SavedDefault <> '361Zip.Archive') then
        RegWriteStringValue(HKCU64, BackupKey, Ext, '1|' + SavedDefault)
      else
        RegWriteStringValue(HKCU64, BackupKey, Ext, '0|');
    end;

    RegWriteStringValue(HKCU64, ExtKey, '', '361Zip.Archive');
    RegWriteStringValue(HKCU64, ExtKey + '\OpenWithProgids', '361Zip.Archive', '');
    RegWriteStringValue(HKCU64, CapsKey, '.' + Ext, '361Zip.Archive');

    // Best effort: clear an old per-extension UserChoice so the class default applies.
    // Protected keys may reject deletion; the class default still works on fresh profiles.
    if not RegDeleteKeyIncludingSubkeys(HKCU64, UserChoiceKey) then
    begin
      RegDeleteValue(HKCU64, UserChoiceKey, 'ProgId');
      RegDeleteValue(HKCU64, UserChoiceKey, 'Hash');
    end;
  end;
  RegWriteStringValue(HKCU64, BackupKey, 'enabled', '1');
  SHChangeNotify(SHCNE_ASSOCCHANGED, SHCNF_IDLIST, 0, 0);
end;

procedure RestoreArchiveAssociations();
var
  I: Integer;
  Ext, ExtKey, BackupKey, CapsKey, SavedDefault, CurrentDefault, Enabled: String;
begin
  InitArchiveExts();
  BackupKey := 'Software\361Zip\AssociationBackup';
  CapsKey := 'Software\361Zip\Capabilities\FileAssociations';
  if not RegQueryStringValue(HKCU64, BackupKey, 'enabled', Enabled) then Exit;

  for I := 0 to ArchiveExtCount - 1 do
  begin
    Ext := ArchiveExts[I];
    ExtKey := 'Software\Classes\.' + Ext;
    if RegQueryStringValue(HKCU64, BackupKey, Ext, SavedDefault) then
    begin
      // Only restore if the user has not picked another default after installation.
      if RegQueryStringValue(HKCU64, ExtKey, '', CurrentDefault) and (CurrentDefault = '361Zip.Archive') then
      begin
        if Copy(SavedDefault, 1, 2) = '1|' then
          RegWriteStringValue(HKCU64, ExtKey, '', Copy(SavedDefault, 3, Length(SavedDefault) - 2))
        else if not RegDeleteValue(HKCU64, ExtKey, '') then
          RegWriteStringValue(HKCU64, ExtKey, '', '');
      end;
      RegDeleteValue(HKCU64, BackupKey, Ext);
    end;
    RegDeleteValue(HKCU64, ExtKey + '\OpenWithProgids', '361Zip.Archive');
    RegDeleteValue(HKCU64, CapsKey, '.' + Ext);
  end;
  RegDeleteValue(HKCU64, BackupKey, 'enabled');
  RegDeleteKeyIncludingSubkeys(HKCU64, BackupKey);
  SHChangeNotify(SHCNE_ASSOCCHANGED, SHCNF_IDLIST, 0, 0);
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if (CurStep = ssPostInstall) and WizardIsTaskSelected('openwith') then
    ApplyArchiveAssociations();
end;

function InitializeUninstall(): Boolean;
begin
  RestoreArchiveAssociations();
  Result := True;
end;
