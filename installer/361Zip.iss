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
ShowLanguageDialog=yes
OutputDir=..\build\installer
OutputBaseFilename=361Zip-{#AppVersion}-windows-x64-setup

[Languages]
Name: "chinesesimplified"; MessagesFile: "Languages\ChineseSimplified.isl"
Name: "chinesetraditional"; MessagesFile: "Languages\ChineseTraditional.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"
Name: "korean"; MessagesFile: "compiler:Languages\Korean.isl"
Name: "japanese"; MessagesFile: "compiler:Languages\Japanese.isl"
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"
Name: "german"; MessagesFile: "compiler:Languages\German.isl"
Name: "french"; MessagesFile: "compiler:Languages\French.isl"
Name: "spanish"; MessagesFile: "compiler:Languages\Spanish.isl"
Name: "arabic"; MessagesFile: "compiler:Languages\Arabic.isl"

[CustomMessages]
chinesesimplified.TaskDesktopIcon=创建桌面快捷方式
chinesesimplified.TaskOpenWith=将 361Zip 设为所有支持压缩格式的默认打开方式（推荐）
chinesesimplified.AdditionalOptions=附加选项：
chinesesimplified.UninstallShortcut=卸载 361Zip
chinesesimplified.LaunchAfterInstall=立即启动 361Zip
chinesesimplified.ArchiveProgDesc=361Zip 压缩包
chinesesimplified.OpenWith361Zip=使用 361Zip 打开
chinesesimplified.AppDescription=开源免费无广告的压缩解压软件
chinesetraditional.TaskDesktopIcon=建立桌面捷徑
chinesetraditional.TaskOpenWith=將 361Zip 設為所有支援壓縮格式的預設開啟方式（推薦）
chinesetraditional.AdditionalOptions=附加選項：
chinesetraditional.UninstallShortcut=解除安裝 361Zip
chinesetraditional.LaunchAfterInstall=立即啟動 361Zip
chinesetraditional.ArchiveProgDesc=361Zip 壓縮檔
chinesetraditional.OpenWith361Zip=使用 361Zip 開啟
chinesetraditional.AppDescription=開源免費無廣告的壓縮解壓軟體
english.TaskDesktopIcon=Create a desktop shortcut
english.TaskOpenWith=Set 361Zip as the default app for all supported archive formats (recommended)
english.AdditionalOptions=Additional options:
english.UninstallShortcut=Uninstall 361Zip
english.LaunchAfterInstall=Launch 361Zip now
english.ArchiveProgDesc=361Zip Archive
english.OpenWith361Zip=Open with 361Zip
english.AppDescription=Free, open-source, ad-free archiver
korean.TaskDesktopIcon=바탕 화면 바로 가기 만들기
korean.TaskOpenWith=지원되는 모든 압축 형식의 기본 앱으로 361Zip 설정(권장)
korean.AdditionalOptions=추가 옵션:
korean.UninstallShortcut=361Zip 제거
korean.LaunchAfterInstall=지금 361Zip 실행
korean.ArchiveProgDesc=361Zip 압축 파일
korean.OpenWith361Zip=361Zip로 열기
korean.AppDescription=무료 오픈 소스 광고 없는 압축 프로그램
japanese.TaskDesktopIcon=デスクトップにショートカットを作成
japanese.TaskOpenWith=対応するすべての圧縮形式の既定のアプリとして 361Zip を設定（推奨）
japanese.AdditionalOptions=追加オプション：
japanese.UninstallShortcut=361Zip のアンインストール
japanese.LaunchAfterInstall=すぐに 361Zip を起動
japanese.ArchiveProgDesc=361Zip 圧縮ファイル
japanese.OpenWith361Zip=361Zip で開く
japanese.AppDescription=無料・オープンソース・広告なしの圧縮解凍ソフト
russian.TaskDesktopIcon=Создать ярлык на рабочем столе
russian.TaskOpenWith=Сделать 361Zip приложением по умолчанию для всех поддерживаемых форматов архивов (рекомендуется)
russian.AdditionalOptions=Дополнительные параметры:
russian.UninstallShortcut=Удалить 361Zip
russian.LaunchAfterInstall=Запустить 361Zip сейчас
russian.ArchiveProgDesc=Архив 361Zip
russian.OpenWith361Zip=Открыть с помощью 361Zip
russian.AppDescription=Бесплатный открытый архиватор без рекламы
german.TaskDesktopIcon=Desktop-Verknüpfung erstellen
german.TaskOpenWith=361Zip als Standard-App für alle unterstützten Archivformate festlegen (empfohlen)
german.AdditionalOptions=Zusätzliche Optionen:
german.UninstallShortcut=361Zip deinstallieren
german.LaunchAfterInstall=361Zip jetzt starten
german.ArchiveProgDesc=361Zip-Archiv
german.OpenWith361Zip=Mit 361Zip öffnen
german.AppDescription=Kostenloses Open-Source-Archivprogramm ohne Werbung
french.TaskDesktopIcon=Créer un raccourci sur le Bureau
french.TaskOpenWith=Définir 361Zip comme application par défaut pour tous les formats d’archive pris en charge (recommandé)
french.AdditionalOptions=Options supplémentaires :
french.UninstallShortcut=Désinstaller 361Zip
french.LaunchAfterInstall=Lancer 361Zip maintenant
french.ArchiveProgDesc=Archive 361Zip
french.OpenWith361Zip=Ouvrir avec 361Zip
french.AppDescription=Archiveur libre, gratuit et sans publicité
spanish.TaskDesktopIcon=Crear un acceso directo en el escritorio
spanish.TaskOpenWith=Establecer 361Zip como aplicación predeterminada para todos los formatos de archivo compatibles (recomendado)
spanish.AdditionalOptions=Opciones adicionales:
spanish.UninstallShortcut=Desinstalar 361Zip
spanish.LaunchAfterInstall=Iniciar 361Zip ahora
spanish.ArchiveProgDesc=Archivo 361Zip
spanish.OpenWith361Zip=Abrir con 361Zip
spanish.AppDescription=Compresor gratuito, de código abierto y sin anuncios
arabic.TaskDesktopIcon=إنشاء اختصار على سطح المكتب
arabic.TaskOpenWith=تعيين 361Zip كتطبيق افتراضي لجميع صيغ الأرشيف المدعومة (مستحسن)
arabic.AdditionalOptions=خيارات إضافية:
arabic.UninstallShortcut=إلغاء تثبيت 361Zip
arabic.LaunchAfterInstall=تشغيل 361Zip الآن
arabic.ArchiveProgDesc=أرشيف 361Zip
arabic.OpenWith361Zip=فتح باستخدام 361Zip
arabic.AppDescription=برنامج أرشفة مجاني مفتوح المصدر وخالٍ من الإعلانات

[Tasks]
Name: "desktopicon"; Description: "{cm:TaskDesktopIcon}"; GroupDescription: "{cm:AdditionalOptions}"
Name: "openwith"; Description: "{cm:TaskOpenWith}"; GroupDescription: "{cm:AdditionalOptions}"

[Files]
Source: "..\build\compose\binaries\main\app\361Zip\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\361Zip"; Filename: "{app}\{#AppExeName}"; IconFilename: "{app}\{#AppExeName}"
Name: "{group}\{cm:UninstallShortcut}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\361Zip"; Filename: "{app}\{#AppExeName}"; IconFilename: "{app}\{#AppExeName}"; Tasks: desktopicon

[Registry]
; Per-user ProgID and Windows "Default apps" capability registration.
Root: HKA; Subkey: "Software\Classes\361Zip.Archive"; ValueType: string; ValueName: ""; ValueData: "{cm:ArchiveProgDesc}"; Flags: uninsdeletekey
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: "{app}\{#AppExeName},0"
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\shell\open"; ValueType: string; ValueName: ""; ValueData: "{cm:OpenWith361Zip}"
Root: HKA; Subkey: "Software\Classes\361Zip.Archive\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExeName}"" ""%1"""

Root: HKA; Subkey: "Software\RegisteredApplications"; ValueType: string; ValueName: "361Zip"; ValueData: "Software\361Zip\Capabilities"; Flags: uninsdeletevalue; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip"; ValueType: string; ValueName: "AssociationInstalled"; ValueData: "1"; Flags: uninsdeletekey; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip\Capabilities"; ValueType: string; ValueName: "ApplicationName"; ValueData: "361Zip"; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip\Capabilities"; ValueType: string; ValueName: "ApplicationDescription"; ValueData: "{cm:AppDescription}"; Tasks: openwith
Root: HKA; Subkey: "Software\361Zip\Capabilities"; ValueType: string; ValueName: "ApplicationIcon"; ValueData: "{app}\{#AppExeName},0"; Tasks: openwith

[Run]
Filename: "{app}\{#AppExeName}"; Description: "{cm:LaunchAfterInstall}"; Flags: nowait postinstall skipifsilent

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

function AppLanguageCode(): String;
begin
  if ActiveLanguage = 'chinesesimplified' then Result := 'zh_CN'
  else if ActiveLanguage = 'chinesetraditional' then Result := 'zh_TW'
  else if ActiveLanguage = 'english' then Result := 'en'
  else if ActiveLanguage = 'korean' then Result := 'ko'
  else if ActiveLanguage = 'japanese' then Result := 'ja'
  else if ActiveLanguage = 'russian' then Result := 'ru'
  else if ActiveLanguage = 'german' then Result := 'de'
  else if ActiveLanguage = 'french' then Result := 'fr'
  else if ActiveLanguage = 'spanish' then Result := 'es'
  else if ActiveLanguage = 'arabic' then Result := 'ar'
  else Result := 'en';
end;

procedure WriteInitialLanguagePreference();
var
  SettingsDir, SettingsFile: String;
begin
  SettingsDir := ExpandConstant('{localappdata}\361Zip');
  SettingsFile := SettingsDir + '\settings.properties';
  // Preserve the user's existing choice on upgrades; only seed the language chosen on first install.
  if FileExists(SettingsFile) then Exit;
  if not ForceDirectories(SettingsDir) then Exit;
  SaveStringToFile(SettingsFile, 'language=' + AppLanguageCode() + #13#10, False);
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssPostInstall then
  begin
    WriteInitialLanguagePreference();
    if WizardIsTaskSelected('openwith') then
      ApplyArchiveAssociations();
  end;
end;

function InitializeUninstall(): Boolean;
begin
  RestoreArchiveAssociations();
  Result := True;
end;

