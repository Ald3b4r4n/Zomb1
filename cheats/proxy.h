// A DLL de cheats entra no jogo como version.dll, que o UnityPlayer.dll importa.
// As funções reais são repassadas ao kernelbase, onde o Wine (e o Windows) as implementam.
#pragma once
#pragma comment(linker, "/export:GetFileVersionInfoA=kernelbase.GetFileVersionInfoA")
#pragma comment(linker, "/export:GetFileVersionInfoExA=kernelbase.GetFileVersionInfoExA")
#pragma comment(linker, "/export:GetFileVersionInfoExW=kernelbase.GetFileVersionInfoExW")
#pragma comment(linker, "/export:GetFileVersionInfoSizeA=kernelbase.GetFileVersionInfoSizeA")
#pragma comment(linker, "/export:GetFileVersionInfoSizeExA=kernelbase.GetFileVersionInfoSizeExA")
#pragma comment(linker, "/export:GetFileVersionInfoSizeExW=kernelbase.GetFileVersionInfoSizeExW")
#pragma comment(linker, "/export:GetFileVersionInfoSizeW=kernelbase.GetFileVersionInfoSizeW")
#pragma comment(linker, "/export:GetFileVersionInfoW=kernelbase.GetFileVersionInfoW")
#pragma comment(linker, "/export:VerFindFileA=kernelbase.VerFindFileA")
#pragma comment(linker, "/export:VerFindFileW=kernelbase.VerFindFileW")
#pragma comment(linker, "/export:VerLanguageNameA=kernelbase.VerLanguageNameA")
#pragma comment(linker, "/export:VerLanguageNameW=kernelbase.VerLanguageNameW")
#pragma comment(linker, "/export:VerQueryValueA=kernelbase.VerQueryValueA")
#pragma comment(linker, "/export:VerQueryValueW=kernelbase.VerQueryValueW")
#pragma comment(linker, "/export:VerInstallFileA=zomb1_VerInstallFileA")
#pragma comment(linker, "/export:VerInstallFileW=zomb1_VerInstallFileW")
