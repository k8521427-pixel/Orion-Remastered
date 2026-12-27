using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

namespace OrionLauncherCSharp;

internal sealed class MainForm : Form
{
    private const string GradlePath = @"C:\gradle-9.5.1\bin\gradle.bat";
    private const string JdkPath = @"C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot";
    private static readonly string ProjectDir = Path.GetFullPath(Path.Combine(AppContext.BaseDirectory, "..", "..", "..", ".."));

    private readonly Image _background;
    private readonly Image _frame;
    private readonly Image _buttonStrip;
    private readonly PlayButton _playButton;
    private readonly Label _statusLabel;
    private Process? _gameProcess;

    public MainForm()
    {
        _background = LoadEmbedded("OrionLauncherCSharp.assets.planet_landscape.png");
        _frame = LoadEmbedded("OrionLauncherCSharp.assets.frame.png");
        _buttonStrip = LoadEmbedded("OrionLauncherCSharp.assets.button_play.png");

        Text = "Orion Legacy Edition";
        StartPosition = FormStartPosition.CenterScreen;
        FormBorderStyle = FormBorderStyle.FixedDialog;
        MaximizeBox = false;
        MinimizeBox = false;
        BackColor = Color.FromArgb(48, 32, 22);
        ClientSize = new Size(800, 640);
        DoubleBuffered = true;

        _playButton = new PlayButton(_buttonStrip);
        _playButton.Location = new Point(275, 420);
        _playButton.Click += PlayButton_Click;
        Controls.Add(_playButton);

        _statusLabel = new Label
        {
            ForeColor = Color.FromArgb(230, 220, 200),
            BackColor = Color.Transparent,
            Font = new Font("Segoe UI", 10F),
            TextAlign = ContentAlignment.MiddleCenter,
            Size = new Size(500, 26),
            Location = new Point(150, 520)
        };
        Controls.Add(_statusLabel);

        SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.UserPaint |
                 ControlStyles.OptimizedDoubleBuffer, true);
        UpdateStatus();
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        e.Graphics.InterpolationMode = InterpolationMode.HighQualityBicubic;
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        e.Graphics.DrawImage(_background, new Rectangle(0, 0, Width, Height));
        e.Graphics.DrawImage(_frame, new Rectangle(0, 0, Width, Height));
        e.Graphics.DrawImage(_background, new Rectangle(0, 75, Width, Height - 150));
        base.OnPaint(e);
    }

    protected override void OnFormClosing(FormClosingEventArgs e)
    {
        if (_gameProcess is { HasExited: false })
        {
            var result = MessageBox.Show("Игра ещё запущена. Закрыть её?", "Orion",
                MessageBoxButtons.YesNoCancel, MessageBoxIcon.Question);
            if (result == DialogResult.Cancel)
            {
                e.Cancel = true;
                return;
            }
            if (result == DialogResult.Yes)
            {
                try { _gameProcess.Kill(true); } catch { /* already exited */ }
            }
        }
        base.OnFormClosing(e);
    }

    private void UpdateStatus(string? text = null)
    {
        _statusLabel.Text = text ?? "Java-порт Orion Legacy · JDK 17";
    }

    private void PlayButton_Click(object? sender, EventArgs e)
    {
        if (_gameProcess is { HasExited: false })
        {
            UpdateStatus("Игра уже запущена");
            return;
        }

        if (!File.Exists(GradlePath))
        {
            UpdateStatus("Не найден Gradle: " + GradlePath);
            return;
        }
        if (!Directory.Exists(JdkPath))
        {
            UpdateStatus("Не найден JDK 17: " + JdkPath);
            return;
        }
        if (!File.Exists(Path.Combine(ProjectDir, "build.gradle")))
        {
            UpdateStatus("Не найден build.gradle: " + ProjectDir);
            return;
        }

        var psi = new ProcessStartInfo
        {
            FileName = GradlePath,
            WorkingDirectory = ProjectDir,
            UseShellExecute = false,
            CreateNoWindow = true,
            RedirectStandardOutput = true,
            RedirectStandardError = true
        };
        psi.ArgumentList.Add("-p");
        psi.ArgumentList.Add(ProjectDir);
        psi.ArgumentList.Add("run");
        psi.ArgumentList.Add("--no-daemon");
        psi.Environment["JAVA_HOME"] = JdkPath;

        _gameProcess = new Process { StartInfo = psi, EnableRaisingEvents = true };
        _gameProcess.OutputDataReceived += (_, args) =>
        {
            if (!string.IsNullOrWhiteSpace(args.Data))
                BeginInvoke(new Action(() => UpdateStatus(Truncate(args.Data))));
        };
        _gameProcess.ErrorDataReceived += (_, args) =>
        {
            if (!string.IsNullOrWhiteSpace(args.Data))
                BeginInvoke(new Action(() => UpdateStatus(Truncate(args.Data))));
        };
        _gameProcess.Exited += (_, _) =>
        {
            try { BeginInvoke(new Action(() => UpdateStatus("Игра завершена"))); } catch { /* form closed */ }
        };

        try
        {
            _gameProcess.Start();
            _gameProcess.BeginOutputReadLine();
            _gameProcess.BeginErrorReadLine();
            UpdateStatus("Запуск Orion Legacy...");
        }
        catch (Exception ex)
        {
            UpdateStatus("Ошибка запуска: " + ex.Message);
        }
    }

    private static string Truncate(string s) => s.Length > 90 ? s[^90..] : s;

    private static Image LoadEmbedded(string name)
    {
        var assembly = Assembly.GetExecutingAssembly();
        using var stream = assembly.GetManifestResourceStream(name)
            ?? throw new InvalidOperationException("Missing embedded resource: " + name);
        return Image.FromStream(stream);
    }
}
