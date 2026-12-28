# MIDI Drivers

## Old drivers

Sometimes, things can go wrong buying old synthesizers, especially old Roland ones: the unit works perfectly but the driver is not accepted on Windows 11 and Roland does not provide any solution.

![image-20261128230829477](assets/image-20261128230829477.webp)

Well, here my solution (with the help of AI): `DriverManager.ps1`. A small, generic PowerShell installer/uninstaller for legacy drivers on Windows 10/11. The script contains no vendor-specific code: each driver is described by a minimal JSON config file.

![image-20261128231040436](assets/image-20261128231040436.webp)

- The only required thing is to **turn off "Secure Boot"**. It is a security tradeoff for legacy drivers.
- The script uses the capabilities of PowerShell to forge a temporary certificate to install the INF. No need to download gigabytes of SDK to get something like `signtool.exe`.

Included configs:

- Roland FANTOM-X / FANTOM-XR: `configs/FantomXR.json`
- Roland SH-201: `configs/SH201.json`

The method has been tested with the official Roland Windows 8 drivers on Windows 11 23H2.

# How to

Download `DriverManager.ps1` from [here](assets/DriverManager.zip ':ignore').

Download the official drivers

- **FANTOM-X / FANTOM-XR**  
Support: https://www.roland.com/global/support/by_product/fantom-xr/updates_drivers/  
File: Fantom-X Driver Version 1.0.0 for Windows 8  
Direct: https://static.roland.com/assets/media/zip/fanx_win8d_v100.zip
- **SH-201**
Support: https://www.roland.com/global/support/by_product/sh-201/updates_drivers/  
File: SH-201 Driver Version 1.0.0 for Windows 8  
Direct: https://static.roland.com/assets/media/zip/sh201_win8d_v100.zip

## Install

Open PowerShell **as Administrator**:

    Unblock-File .\DriverManager.ps1
    
    # FANTOM-X / FANTOM-XR
    .\DriverManager.ps1 -Action Install -Config .\configs\FantomXR.json -PackagePath "C:\Downloads\fanx_win8d_v100.zip"
    
    # SH-201
    .\DriverManager.ps1 -Action Install -Config .\configs\SH201.json -PackagePath "C:\Downloads\sh201_win8d_v100.zip"

The ZIP is used directly. An extracted folder works too. `-PackagePath` is required for Install.

## Requirements:

- Windows 10/11 x64.
- **Administrator rights**. Run PowerShell as Administrator; the script checks this and stops with a clear message if it is not elevated.
- Secure Boot disabled for the FANTOM (legacy catalog).
- Synth in USB Mode = MIDI; FANTOM-XR on the USB COMPUTER port.
- No Windows SDK, no signtool.exe, no certificate to provide, no testsigning, no nointegritychecks.

## Uninstall

    .\DriverManager.ps1 -Action Uninstall -Config .\configs\FantomXR.json

This removes only the packages, service, files and temporary certificate belonging to the selected config. It prints every package it removes and ends with:

    Uninstalled config '...' only.
    No other driver or device was touched.

If a service is still loaded, reboot to finish removing it.

## Reboot prompt

After Install or Uninstall, the script asks:

    Reboot now to finalize? [y/N]

Answer Y to reboot immediately (shutdown /r /t 0 /f), or N to reboot later.
Use `-NoRebootPrompt` for unattended runs.

## What the script does

1. Finds the INF in the package (prefers the 64-bit folder).
2. Reads the INF and auto-detects:
   - the catalog name (CatalogFile=),
   - the source and target model sections (NTamd64.*),
   - the hardware ID (USB\VID_...&PID_...),
   - the service name (AddService=),
   - the files listed in the INF.
3. Patches a copy of the INF: the model lines are copied from the source section to the Windows 10/11 target section. The original INF and SYS are untouched.
4. Creates a catalog with New-FileCatalog, creates a temporary self-signed certificate, and signs the catalog with Set-AuthenticodeSignature.
5. Installs the original package (it provides the trusted catalog) and the modified package.
6. Verifies the device is actually bound to the expected service.
7. Removes the temporary certificate from the stores.

## Config file

Minimal config: only `InfName` is required. Name is optional.

    {
      "Name": "FANTOM-X / FANTOM-XR",
      "InfName": "RDIF1045.INF",
      "RequireSecureBootOff": true
    }

The driver ZIP/folder is given with `-PackagePath`, never from the config: the config only describes the driver itself.

Everything else is read from the INF. For an unusual INF, these optional fields can override the auto-detection:

    {
      "CatalogName": "RDID1045.CAT",
      "HardwareId": "USB\\VID_0582&PID_006D",
      "ServiceName": "RDID1045",
      "SourceSection": "Roland.NTamd64.6.2",
      "TargetSection": "Roland.NTamd64.6.3",
      "Manufacturer": "Roland",
      "ProgramDirs": ["C:\\Program Files\\..."],
      "RegistryKeys": ["HKLM:\\SOFTWARE\\..."]
    }

To add another driver, create configs\MyDriver.json with Name and InfName, then run:

    .\DriverManager.ps1 -Action Install -Config .\configs\MyDriver.json -PackagePath "C:\Downloads\driver.zip"

## Verify

- Device Manager: the device is present with no warning.
- pnputil /enum-drivers: two packages with the same Original Name:
  - the original vendor-signed package — do not remove it;
  - the modified package (signer DriverTempCert) bound to the device.
- No DriverTempCert certificate remains in the stores.
- The device/MIDI ports appear in your application.

Logs and troubleshooting

- Every run writes a timestamped log in a logs folder next to the script:

    <folder of DriverManager.ps1>\logs\DriverManager-<Action>-<yyyyMMdd-HHmmss>.log

If that folder is not writable, the log goes to %TEMP%. The full path is printed at the start and at the end of every run.

- Device not detected: check USB Mode MIDI, the cable/port, and reboot if a previous uninstall is pending.
- Code 52: the original vendor package is missing; run the install again from the same package.
- “Service is marked for deletion”: reboot, then run the install again.
- Vendor setup launches Uninstall: do not use the vendor setup; use this script.
- For install diagnostics: add `-KeepTemp` to keep the working folder.

# Security

- Secure Boot off is a security tradeoff for legacy drivers.
- The original catalogs may use legacy SHA1 hashes.
- The temporary certificate is removed after installation; no permanent self-signed trust is added.
- No vendor driver file is included. This project is not affiliated with any vendor. Use at your own risk.

# Files

```
DriverManager.ps1
configs\FantomXR.json
configs\SH201.json
README.md
```

# Example

Here the log for the Roland SH-201 driver:

```
**********************
Windows PowerShell transcript start
Start time: 20261128181804
Username: centaurus\admin
RunAs User: centaurus\admin
Configuration Name: 
Machine: CENTAURUS (Microsoft Windows NT 10.0.22631.0)
Host Application: C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe
Process ID: 6100
PSVersion: 5.1.22621.6133
PSEdition: Desktop
PSCompatibleVersions: 1.0, 2.0, 3.0, 4.0, 5.0, 5.1.22621.6133
BuildVersion: 10.0.22621.6133
CLRVersion: 4.0.30319.42000
WSManStackVersion: 3.0
PSRemotingProtocolVersion: 2.3
SerializationVersion: 1.1.0.1
**********************
Log saved to: .\logs\DriverManager-Install-20261128-181804.log

=== Driver Manager - Install - SH-201 ===
Detected catalog  : RDID1065.CAT
Detected hardware : USB\VID_0582&PID_00AD
Detected service  : RDID1065
Detected sections : Roland.NTamd64.6.2 -> Roland.NTamd64.6.3
Original INF: C:\Users\admin\AppData\Local\Temp\DriverManager_1c8a8d0e981f4cf9bccfc65c27e783fc\sh201_win8d_v100\Files\64bit\Files\RDIF1065.INF
Original catalog signer: Roland Corporation

=== Patching the INF ===
Patched INF: C:\Users\admin\AppData\Local\Temp\DriverManager_1c8a8d0e981f4cf9bccfc65c27e783fc\stage\RDIF1065.INF

=== Creating the catalog ===
Catalog: C:\Users\admin\AppData\Local\Temp\DriverManager_1c8a8d0e981f4cf9bccfc65c27e783fc\stage\RDID1065.CAT (3783 bytes)

=== Temporary certificate ===
Thumbprint: C855DF66B08CC63C7E0D3A8262C0458C423D6620

=== Signing the catalog ===
Catalog signed.

=== Original package (trusted catalog) ===
Installing the original package (not bound, only for the catalog)...
Microsoft PnP Utility

Adding driver package:  RDIF1065.INF
Driver package added successfully.
Published Name:         oem70.inf

Total driver packages:  1
Added driver packages:  1
Original package present: oem70.inf (Roland Corporation)

=== Cleaning up old modified packages ===

=== Installing the modified package ===
Microsoft PnP Utility

Adding driver package:  RDIF1065.INF
Driver package added successfully.
Published Name:         oem96.inf
Driver package installed on device: USB\VID_0582&PID_00AD\6&35d52a20&0&1
Driver package installed on device: USB\VID_0582&PID_00AD\5&3a692ce1&0&10

Total driver packages:  1
Added driver packages:  1
Microsoft PnP Utility

Scanning for device hardware changes.
Scan complete.


=== Verification ===
USB\VID_0582&PID_00AD\6&35D52A20&0&1 : OK / CM_PROB_NONE
Device OK before removing the certificate.

=== Removing the temporary certificate ===
Certificate removed from the stores.
Microsoft PnP Utility

Restarting device:         USB\VID_0582&PID_00AD\6&35d52a20&0&1
Device restarted successfully.


=== Result ===
SH-201 : OK / USB\VID_0582&PID_00AD\6&35D52A20&0&1
Service RDID1065: Running
No self-signed certificate remains: the driver loads via the original catalog.

Check the device in Device Manager and in your application.
Log saved to: .\DriverManager-Install-20261128-181804.log

DO NOT remove the original package (oem70.inf, signer Roland Corporation):
it provides the trusted catalog used at load time.

Rebooting now...
**********************
Windows PowerShell transcript end
End time: 20261128181819
**********************
```
