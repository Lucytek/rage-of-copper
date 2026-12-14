# Altare ossidato a gradini (design A): tre gradini di rame ossidato, rune sul gradino basso che si accendono
# una alla volta (stato runes=0..5), vasca di energia in cima e quattro parafulmini di rame agli angoli.
param([string]$Res)
Add-Type -AssemblyName System.Drawing
$tex = Join-Path $Res 'assets\rame_elettrico\textures\block'; $mod = Join-Path $Res 'assets\rame_elettrico\models\block'
New-Item -ItemType Directory -Force $tex, $mod | Out-Null
$enc = New-Object Text.UTF8Encoding $false
function C([string]$h){ [System.Drawing.Color]::FromArgb(255,[Convert]::ToInt32($h.Substring(0,2),16),[Convert]::ToInt32($h.Substring(2,2),16),[Convert]::ToInt32($h.Substring(4,2),16)) }
function Hsh($x,$y,$k){ [int]((([long]$x*73856093 -bxor [long]$y*19349663 -bxor [long]$k*83492791) -band 0xFFFFFFFF) % 97) }
function Tex([string]$name, [scriptblock]$px){
  $b = New-Object System.Drawing.Bitmap 16,16
  for($y=0;$y -lt 16;$y++){ for($x=0;$x -lt 16;$x++){ $b.SetPixel($x,$y,(& $px $x $y)) } }
  $b.Save((Join-Path $tex "$name.png"), [System.Drawing.Imaging.ImageFormat]::Png); $b.Dispose()
}
# rune: cinque segni antichi diversi (tridente, occhio, freccia, albero, spirale) su fondo verderame scuro.
# Griglia 5x9, perché la runa sul gradino è stretta e alta.
$glyphs = @(
  @('.....','#.#.#','#.#.#','.###.','..#..','..#..','..#..','.###.','.....'),
  @('.....','..#..','.#.#.','#...#','.#.#.','..#..','.#.#.','#...#','.....'),
  @('.....','..#..','.###.','#.#.#','..#..','..#..','.#.#.','#...#','.....'),
  @('.....','#.#.#','.###.','..#..','..#..','.#.#.','#...#','.#.#.','..#..'),
  @('.....','.###.','#...#','#.#.#','#.#.#','#..#.','.##..','.....','.....')
)
function RunePx($k,$x,$y,[bool]$lit){
  $gx=[int][Math]::Floor($x*5/16); $gy=[int][Math]::Floor($y*9/16)
  $on = $glyphs[$k][$gy][$gx] -eq '#'
  if($on){ if($lit){ if((Hsh $x $y 7) % 6 -eq 0){ C 'ffffff' } else { C '7ff6ff' } } else { C '163a33' } } else { if($lit){ C '2f8f86' } else { C '2f6b5b' } }
}
for($k=0;$k -lt 5;$k++){
  Tex "altar_rune_$k" { param($x,$y) RunePx $k $x $y $false }.GetNewClosure()
  Tex "altar_rune_${k}_lit" { param($x,$y) RunePx $k $x $y $true }.GetNewClosure()
}
# vasca: acqua verderame scura, accesa diventa energia azzurra a spirale
function PoolPx($x,$y,[bool]$lit){
  $dx=$x-7.5; $dy=$y-7.5; $a=[Math]::Atan2($dy,$dx); $r=[Math]::Sqrt($dx*$dx+$dy*$dy)
  $sw=[Math]::Sin($a*3 + $r*0.9)
  if($lit){ if($r -lt 2){ C 'ffffff' } elseif($sw -gt 0.4){ C 'bffbff' } elseif($sw -gt -0.3){ C '5ff2ff' } else { C '2abfd8' } }
  else { if($sw -gt 0.4){ C '2f6b5b' } else { C '1d3f38' } }
}
# sotto: rame ossidato con disegnato un fulmine
$BOLT = @('................','.........###....','........###.....','.......###......','......###.......','.....#######....','.......####.....','......###.......','.....###........','....########....','........###.....','.......###......','......##........','.....##.........','.....#..........','................')
$OX = @('4f9e86','52a28c','5fb09a','478f7a')
function BottomPx($x,$y){
  if($BOLT[$y][$x] -eq '#'){ if(($x+$y) % 4 -eq 0){ return C 'd6fdff' } else { return C '7ff6ff' } }
  $near=$false; foreach($d in @(@(1,0),@(-1,0),@(0,1),@(0,-1))){ $xx=$x+$d[0]; $yy=$y+$d[1]; if($xx -ge 0 -and $xx -lt 16 -and $yy -ge 0 -and $yy -lt 16 -and $BOLT[$yy][$xx] -eq '#'){ $near=$true } }
  if($near){ return C '2f6b5b' }
  return C $OX[(Hsh $x $y 3) % 4]
}
Tex 'altar_bottom' { param($x,$y) BottomPx $x $y }
Tex 'altar_pool' { param($x,$y) PoolPx $x $y $false }
Tex 'altar_pool_lit' { param($x,$y) PoolPx $x $y $true }

function Face([string]$t, $uv){
  if($t -like '#rune*' -or $t -like '#pool*'){ $uv = @(0,0,16,16) }
  else { $uv = @($uv | % { [Math]::Max(0, [Math]::Min(16, $_)) }); if($uv[2] -le $uv[0]){ $uv[2] = $uv[0] + 1 }; if($uv[3] -le $uv[1]){ $uv[3] = $uv[1] + 1 } }
  [ordered]@{ uv = $uv; texture = $t } }
function Box($from, $to, [string]$side, [string]$up, [string]$down, [int]$light){
  $f = [ordered]@{}
  foreach($s in 'north','south','east','west'){
    $w = if($s -eq 'north' -or $s -eq 'south'){ $to[0]-$from[0] } else { $to[2]-$from[2] }
    $x0 = if($s -eq 'north' -or $s -eq 'south'){ $from[0] } else { $from[2] }
    $f[$s] = Face $side @($x0, (16-$to[1]), ($x0+$w), (16-$from[1]))
  }
  $f['up'] = Face $up @($from[0], $from[2], $to[0], $to[2])
  $f['down'] = Face $down @($from[0], $from[2], $to[0], $to[2])
  $e = [ordered]@{ from = $from; to = $to; faces = $f }
  if($light -gt 0){ $e['light_emission'] = $light }
  return $e
}
function Rod($x, $z){
  $o = @()
  $o += Box @($x,5,$z) @(($x+1),20,($z+1)) '#rod' '#rod' '#rod' 0
  $o += Box @(($x-0.5),20,($z-0.5)) @(($x+1.5),22,($z+1.5)) '#rod_tip' '#rod_tip' '#rod_tip' 0
  return $o
}

for($n=0;$n -le 5;$n++){
  $els = @()
  $els += Box @(0,0,0) @(16,5,16) '#cut' '#cut' '#bottom' 0
  $els += Box @(2,5,2) @(14,10,14) '#chiseled' '#cut' '#cut' 0
  $els += Box @(4,10,4) @(12,13,12) '#cut' '#cut' '#cut' 0
  # bordo della vasca
  $els += Box @(4,13,4) @(12,14,5) '#cut' '#cut' '#cut' 0
  $els += Box @(4,13,11) @(12,14,12) '#cut' '#cut' '#cut' 0
  $els += Box @(4,13,5) @(5,14,11) '#cut' '#cut' '#cut' 0
  $els += Box @(11,13,5) @(12,14,11) '#cut' '#cut' '#cut' 0
  $pool = if($n -gt 0){ '#pool_lit' } else { '#pool' }
  $els += Box @(5,13,5) @(11,13.5,11) $pool $pool $pool ($(if($n -gt 0){ 10 } else { 0 }))
  # 5 rune per lato sul gradino basso, sporgenti di un soffio
  for($i=0;$i -lt 5;$i++){
    $lit = $i -lt $n; $t = if($lit){ "#rune${i}_lit" } else { "#rune$i" }; $l = if($lit){ 15 } else { 0 }
    $a = 1.6 + $i*2.75; $b = $a + 1.6
    $els += Box @($a,1,-0.25) @($b,4,0) $t $t $t $l
    $els += Box @((16-$b),1,16) @((16-$a),4,16.25) $t $t $t $l
    $els += Box @(-0.25,1,$a) @(0,4,$b) $t $t $t $l
    $els += Box @(16,1,(16-$b)) @(16.25,4,(16-$a)) $t $t $t $l
  }
  $els += Rod 0.5 0.5; $els += Rod 14.5 0.5; $els += Rod 0.5 14.5; $els += Rod 14.5 14.5
  $m = [ordered]@{
    parent = 'minecraft:block/block'
    textures = [ordered]@{
      particle = 'minecraft:block/oxidized_cut_copper'; cut = 'minecraft:block/oxidized_cut_copper'; chiseled = 'minecraft:block/oxidized_chiseled_copper'
      bottom = 'rame_elettrico:block/altar_bottom'; rod = 'minecraft:block/copper_block'; rod_tip = 'minecraft:block/cut_copper'
      rune0 = 'rame_elettrico:block/altar_rune_0'; rune0_lit = 'rame_elettrico:block/altar_rune_0_lit'
      rune1 = 'rame_elettrico:block/altar_rune_1'; rune1_lit = 'rame_elettrico:block/altar_rune_1_lit'
      rune2 = 'rame_elettrico:block/altar_rune_2'; rune2_lit = 'rame_elettrico:block/altar_rune_2_lit'
      rune3 = 'rame_elettrico:block/altar_rune_3'; rune3_lit = 'rame_elettrico:block/altar_rune_3_lit'
      rune4 = 'rame_elettrico:block/altar_rune_4'; rune4_lit = 'rame_elettrico:block/altar_rune_4_lit'
      pool = 'rame_elettrico:block/altar_pool'; pool_lit = 'rame_elettrico:block/altar_pool_lit'
    }
    elements = $els
  }
  [IO.File]::WriteAllText((Join-Path $mod "oxidized_altar_r$n.json"), ($m | ConvertTo-Json -Depth 8), $enc)
}
$v = [ordered]@{}; for($n=0;$n -le 5;$n++){ $v["runes=$n"] = @{ model = "rame_elettrico:block/oxidized_altar_r$n" } }
[IO.File]::WriteAllText((Join-Path $Res 'assets\rame_elettrico\blockstates\oxidized_altar.json'), (@{ variants = $v } | ConvertTo-Json -Depth 5), $enc)
[IO.File]::WriteAllText((Join-Path $Res 'assets\rame_elettrico\items\oxidized_altar.json'), '{ "model": { "type": "minecraft:model", "model": "rame_elettrico:item/oxidized_altar" } }', $enc)
Remove-Item (Join-Path $mod 'oxidized_altar.json') -ErrorAction SilentlyContinue
'ok'
