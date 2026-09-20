using System;
using System.Diagnostics;
using System.Reflection;

[assembly: AssemblyTitle("JiZhi Forum Launcher")]
[assembly: AssemblyProduct("JiZhi Forum")]
[assembly: AssemblyDescription("Launch the JiZhi Forum backend + frontend and open the browser")]

// A tiny wrapper so the app has its own executable + embedded icon.
// Double-clicking it runs start-forum.ps1 (which starts Spring Boot + Vite and opens the browser).
class ForumLauncher
{
    static void Main()
    {
        string root = @"D:\Dev\projects\forum-backend";
        string script = root + @"\start-forum.ps1";
        try
        {
            var psi = new ProcessStartInfo
            {
                FileName = "powershell.exe",
                Arguments = "-NoProfile -ExecutionPolicy Bypass -File \"" + script + "\"",
                WorkingDirectory = root,
                UseShellExecute = true
            };
            Process.Start(psi);
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine(ex.Message);
        }
    }
}
