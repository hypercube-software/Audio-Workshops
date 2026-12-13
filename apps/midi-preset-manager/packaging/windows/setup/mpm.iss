; MIDI Preset Manager - Windows setup.
;
; Built by packaging/windows/mpm-setup.cmd, which passes these defines on the compiler command line:
;   AppVersion  version of the setup and of the bundle, for example 1.0.7
;   AppImage    application image produced by jpackage (--type app-image)
;   OutputDir   folder of the setup executable
;   SetupIcon   .ico of the setup and of the uninstaller
;
; A stable AppId makes Inno Setup upgrade the installed version in place, including when the version
; is identical: running the setup twice shows the same wizard instead of doing nothing.

#ifndef AppVersion
  #error AppVersion is not defined
#endif
#ifndef AppImage
  #error AppImage is not defined
#endif
#ifndef OutputDir
  #error OutputDir is not defined
#endif
#ifndef SetupIcon
  #error SetupIcon is not defined
#endif

#define AppName "MIDI Preset Manager"
#define AppPublisher "hypercube"
#define AppURL "https://github.com/hypercube-software/Audio-Workshops"
#define AppExeName "MidiPresetManager.exe"
#define AppFolderName "MidiPresetManager"
; Same value as the AppId below, used by the [Code] section to read the installed version
#define AppIdKey "{2C6E1D54-8B0F-4C9A-9E1B-6F2D7A3C5E41}"

[Setup]
AppId={{2C6E1D54-8B0F-4C9A-9E1B-6F2D7A3C5E41}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher={#AppPublisher}
AppPublisherURL={#AppURL}
AppSupportURL={#AppURL}
DefaultDirName={autopf}\{#AppFolderName}
DefaultGroupName={#AppName}
DisableProgramGroupPage=yes
PrivilegesRequired=admin
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir={#OutputDir}
OutputBaseFilename=MidiPresetManager-{#AppVersion}
SetupIconFile={#SetupIcon}
UninstallDisplayIcon={app}\{#AppExeName}
Compression=lzma2/ultra64
SolidCompression=yes
WizardStyle=modern
VersionInfoVersion={#AppVersion}.0
VersionInfoProductName={#AppName}
VersionInfoCompany={#AppPublisher}
VersionInfoDescription={#AppName} setup
CloseApplications=yes
SetupLogging=yes

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: checkedonce

[Files]
Source: "{#AppImage}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\{#AppExeName}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExeName}"; Tasks: desktopicon

[Registry]
Root: HKCR; Subkey: ".mpm"; ValueType: string; ValueName: ""; ValueData: "MidiPresetManager.mpm"; Flags: uninsdeletevalue
Root: HKCR; Subkey: "MidiPresetManager.mpm"; ValueType: string; ValueName: ""; ValueData: "MPM project"; Flags: uninsdeletekey
Root: HKCR; Subkey: "MidiPresetManager.mpm\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: "{app}\{#AppExeName},0"
Root: HKCR; Subkey: "MidiPresetManager.mpm\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExeName}"" ""%1"""

[Run]
Filename: "{app}\{#AppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(AppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent

[Code]
{ Ask before reinstalling the same version: Inno Setup would otherwise upgrade in place without a word. }
function InitializeSetup(): Boolean;
var
  Installed: String;
begin
  Result := True;
  if RegQueryStringValue(HKLM64, 'Software\Microsoft\Windows\CurrentVersion\Uninstall\{#AppIdKey}_is1',
                         'DisplayVersion', Installed) then
  begin
    if Installed = '{#AppVersion}' then
      Result := MsgBox('{#AppName} ' + Installed + ' is already installed.' + #13#10 + #13#10 +
                       'Reinstall this version?', mbConfirmation, MB_YESNO) = IDYES;
  end;
end;
