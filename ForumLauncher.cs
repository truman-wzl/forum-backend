using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;

[assembly: AssemblyTitle("JiZhi Forum Launcher")]
[assembly: AssemblyProduct("JiZhi Forum")]
[assembly: AssemblyDescription("Launch the JiZhi Forum desktop app (falls back to browser mode)")]

// Tiny wrapper exe with an embedded icon.
// Prefers the Electron desktop build in desktop\release\win-unpacked (the exe there has
// a CJK file name, so we discover it by wildcard to keep this source pure ASCII).
// If the desktop build is missing, falls back to the legacy start-forum.ps1 browser flow.
class ForumLauncher
{
    static void Main()
    {
        string root = @"D:\Dev\projects\forum-backend";
        string unpacked = root + @"\desktop\release\win-unpacked";
        try
        {
            string desktopExe = null;
            if (Directory.Exists(unpacked))
            {
                string[] found = Directory.GetFiles(unpacked, "*.exe");
                if (found.Length > 0) desktopExe = found[0];
            }

            ProcessStartInfo psi;
            if (desktopExe != null)
            {
                psi = new ProcessStartInfo
                {
                    FileName = desktopExe,
                    WorkingDirectory = unpacked,
                    UseShellExecute = true
                };
            }
            else
            {
                psi = new ProcessStartInfo
                {
                    FileName = "powershell.exe",
                    Arguments = "-NoProfile -ExecutionPolicy Bypass -File \"" + root + "\\start-forum.ps1\"",
                    WorkingDirectory = root,
                    UseShellExecute = true
                };
            }
            Process.Start(psi);
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine(ex.Message);
        }
    }
}
