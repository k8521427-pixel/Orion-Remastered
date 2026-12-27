using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows.Forms;

namespace OrionLauncherCSharp;

internal sealed class PlayButton : Control
{
    private enum ButtonState { Normal, Hover, Pressed }

    private readonly Image _strip;
    private ButtonState _state = ButtonState.Normal;

    public PlayButton(Image strip)
    {
        _strip = strip;
        SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.UserPaint |
                 ControlStyles.OptimizedDoubleBuffer | ControlStyles.Selectable, true);
        Size = new Size(250, 75);
        Cursor = Cursors.Hand;
    }

    protected override void OnMouseEnter(EventArgs e)
    {
        _state = ButtonState.Hover;
        Invalidate();
        base.OnMouseEnter(e);
    }

    protected override void OnMouseLeave(EventArgs e)
    {
        _state = ButtonState.Normal;
        Invalidate();
        base.OnMouseLeave(e);
    }

    protected override void OnMouseDown(MouseEventArgs e)
    {
        _state = ButtonState.Pressed;
        Invalidate();
        base.OnMouseDown(e);
    }

    protected override void OnMouseUp(MouseEventArgs e)
    {
        _state = ButtonState.Hover;
        Invalidate();
        base.OnMouseUp(e);
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        int row = _state switch
        {
            ButtonState.Hover => 1,
            ButtonState.Pressed => 2,
            _ => 0
        };
        int rowHeight = _strip.Height / 3;
        var src = new Rectangle(0, row * rowHeight, _strip.Width, rowHeight);
        e.Graphics.InterpolationMode = InterpolationMode.HighQualityBicubic;
        e.Graphics.DrawImage(_strip, ClientRectangle, src, GraphicsUnit.Pixel);

        using var font = new Font("Segoe UI", 26F, FontStyle.Bold, GraphicsUnit.Point);
        var textSize = e.Graphics.MeasureString("ИГРАТЬ", font);
        var pos = new PointF((Width - textSize.Width) / 2, (Height - textSize.Height) / 2 - 2);
        using var shadow = new SolidBrush(Color.FromArgb(120, 0, 0, 0));
        e.Graphics.DrawString("ИГРАТЬ", font, shadow, pos.X + 2, pos.Y + 2);
        using var brush = new SolidBrush(Color.WhiteSmoke);
        e.Graphics.DrawString("ИГРАТЬ", font, brush, pos);
    }
}
