; Sonoro Inno Setup installer. The build script passes the verified release version.
#ifndef ReleaseVersion
  #error ReleaseVersion must be provided by build-installer.bat
#endif

[Setup]
AppName=Sonoro
AppVersion={#ReleaseVersion}
AppPublisher=Connectina
AppPublisherURL=https://www.connectina.co.uk/sonoro
DefaultDirName={autopf}\Sonoro
DefaultGroupName=Sonoro
OutputDir=out\install\dist
OutputBaseFilename=Sonoro-{#ReleaseVersion}-x86_64
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
Compression=lzma2
SolidCompression=yes
SetupIconFile=..\sonoro.ico
LicenseFile=..\license.txt
UninstallDisplayIcon={app}\runtime\bin\sonoro.ico
WizardStyle=modern
SetupLogging=yes
CloseApplications=yes
RestartApplications=no

[Files]
Source: "out\install\build\runtime\*"; DestDir: "{app}\runtime"; Flags: recursesubdirs createallsubdirs ignoreversion
Source: "..\license.txt"; DestDir: "{app}"; DestName: "LICENSE.txt"; Flags: ignoreversion

[InstallDelete]
; Replace the old runtime during upgrades so obsolete dependency/native files cannot survive.
; User preferences and the per-user .sonoro log directory are outside this location.
Type: filesandordirs; Name: "{app}\runtime"

[Icons]
Name: "{group}\Sonoro"; Filename: "{app}\runtime\bin\sonoro.exe"; WorkingDir: "{app}\runtime\bin"; IconFilename: "{app}\runtime\bin\sonoro.ico"
Name: "{commondesktop}\Sonoro"; Filename: "{app}\runtime\bin\sonoro.exe"; WorkingDir: "{app}\runtime\bin"; IconFilename: "{app}\runtime\bin\sonoro.ico"
