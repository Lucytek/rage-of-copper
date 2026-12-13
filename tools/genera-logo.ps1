# Logo "Rage of Copper" in stile titolo di Minecraft: lettere a blocchi in rilievo fatte con le texture vere del rame.
# In COPPER le lettere passano dal rame nuovo a quello ossidato, come i quattro stadi del gioco.
# Uso: powershell -File genera-logo.ps1 -Tex <cartella con le texture block di Minecraft> -Out logo.png
param([string]$Tex, [string]$Out)
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System; using System.Drawing; using System.Collections.Generic;
public static class Logo {
  static Dictionary<char,string[]> G = new Dictionary<char,string[]> {
    {'R', new[]{"#####.","##..##","##..##","#####.","##.##.","##..##","##..##"}},
    {'A', new[]{".####.","##..##","##..##","######","##..##","##..##","##..##"}},
    {'G', new[]{".#####","##....","##....","##.###","##..##","##..##",".#####"}},
    {'E', new[]{"######","##....","##....","#####.","##....","##....","######"}},
    {'O', new[]{".####.","##..##","##..##","##..##","##..##","##..##",".####."}},
    {'F', new[]{"######","##....","##....","#####.","##....","##....","##...."}},
    {'C', new[]{".#####","##....","##....","##....","##....","##....",".#####"}},
    {'P', new[]{"#####.","##..##","##..##","#####.","##....","##....","##...."}},
    {' ', new[]{"..","..","..","..","..","..",".."}}
  };
  // texture: per ogni lettera; cell = pixel di lettera; ts = lato in px di una texture 16x16
  public static void Word(Color[,] face, bool[,] mask, int[,] depthCol, string word, Bitmap[] tex, int x0, int y0, int cell, int ts) {
    int x = x0;
    for (int li = 0; li < word.Length; li++) {
      var g = G[word[li]]; Bitmap t = tex[Math.Min(li, tex.Length - 1)];
      for (int r = 0; r < 7; r++) for (int c = 0; c < g[r].Length; c++) {
        if (g[r][c] != '#') continue;
        for (int yy = 0; yy < cell; yy++) for (int xx = 0; xx < cell; xx++) {
          int px = x + c * cell + xx, py = y0 + r * cell + yy;
          int tx = ((px - x) * 16 / ts) % 16, ty = ((py - y0) * 16 / ts) % 16;
          face[px, py] = t.GetPixel(tx, ty); mask[px, py] = true;
        }
      }
      x += (g[0].Length + 1) * cell;
    }
  }
  public static int Width(string word, int cell) { int w = 0; foreach (char ch in word) w += (G[ch][0].Length + 1) * cell; return w - cell; }
  public static Bitmap Compose(Color[,] face, bool[,] mask, int W, int H, int depth, int outline) {
    // lato in rilievo: la faccia scurita, ripetuta verso il basso
    var side = new Color[W, H]; var smask = new bool[W, H];
    for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) if (mask[x, y])
      for (int d = 1; d <= depth; d++) { int yy = y + d; if (yy >= H || mask[x, yy]) continue;
        Color c = face[x, y]; double k = 0.42 - 0.12 * d / depth;
        side[x, yy] = Color.FromArgb(255, (int)(c.R * k), (int)(c.G * k), (int)(c.B * k)); smask[x, yy] = true; }
    var all = new bool[W, H];
    for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) all[x, y] = mask[x, y] || smask[x, y];
    var bmp = new Bitmap(W, H, System.Drawing.Imaging.PixelFormat.Format32bppArgb);
    for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) {
      if (mask[x, y]) {
        Color c = face[x, y];
        // bordo chiaro in alto e a sinistra della faccia, come la luce del gioco
        bool edgeTop = y > 0 && !mask[x, y - 1], edgeL = x > 0 && !mask[x - 1, y];
        if (edgeTop || edgeL) c = Color.FromArgb(255, Math.Min(255, c.R + 45), Math.Min(255, c.G + 45), Math.Min(255, c.B + 45));
        bmp.SetPixel(x, y, c);
      } else if (smask[x, y]) bmp.SetPixel(x, y, side[x, y]);
      else {
        bool near = false;
        for (int dx = -outline; dx <= outline && !near; dx++) for (int dy = -outline; dy <= outline && !near; dy++) {
          int xx = x + dx, yy = y + dy; if (xx >= 0 && yy >= 0 && xx < W && yy < H && all[xx, yy]) near = true; }
        bmp.SetPixel(x, y, near ? Color.FromArgb(255, 18, 12, 8) : Color.FromArgb(0, 0, 0, 0));
      }
    }
    return bmp;
  }
}
'@
function T($n){ [System.Drawing.Bitmap]::FromFile((Join-Path $Tex "$n.png")) }
$cu=T 'cut_copper'; $ex=T 'exposed_cut_copper'; $we=T 'weathered_cut_copper'; $ox=T 'oxidized_cut_copper'
$top='RAGE OF'; $bot='COPPER'; $c1=10; $c2=18
$w1=[Logo]::Width($top,$c1); $w2=[Logo]::Width($bot,$c2); $pad=24; $W=[Math]::Max($w1,$w2)+2*$pad; $H=7*$c1 + 7*$c2 + 30 + 2*$pad + 20
$face=New-Object 'System.Drawing.Color[,]' $W,$H; $mask=New-Object 'bool[,]' $W,$H
[Logo]::Word($face,$mask,$null,$top,@($cu),[int](($W-$w1)/2),$pad,$c1,40)
[Logo]::Word($face,$mask,$null,$bot,@($cu,$cu,$ex,$we,$ox,$ox),[int](($W-$w2)/2),$pad+7*$c1+22,$c2,72)
$bmp=[Logo]::Compose($face,$mask,$W,$H,12,4)
$bmp.Save($Out,[System.Drawing.Imaging.ImageFormat]::Png); "$Out ${W}x${H}"
