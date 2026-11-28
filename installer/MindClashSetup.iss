; Inno Setup Script for MindClash
[Setup]
AppId={{D37F8E92-7A12-4C10-9E7B-A5E81423B81A}
AppName=MindClash
AppVersion=1.0
AppPublisher=Somya
DefaultDirName={autopf}\MindClash
DefaultGroupName=MindClash
UninstallDisplayIcon={app}\icon.ico
OutputDir=.
OutputBaseFilename=MindClash_Setup
SetupIconFile=..\assets\icon.ico
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "..\dist\MindClash.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\dist\MindClash.jar"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\assets\icon.ico"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\assets\icon.png"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\assets\logo.png"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\MindClash"; Filename: "{app}\MindClash.exe"; IconFilename: "{app}\icon.ico"
Name: "{group}\{cm:UninstallProgram,MindClash}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\MindClash"; Filename: "{app}\MindClash.exe"; IconFilename: "{app}\icon.ico"; Tasks: desktopicon

[Run]
Filename: "{app}\MindClash.exe"; Description: "{cm:LaunchProgram,MindClash}"; Flags: nowait postinstall skipifsilent
