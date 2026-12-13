# Genera le texture di carica delle armi infuse a partire dalle skin disegnate dall'utente.
# Le skin restano identiche: cambiano solo i pixel della vena (verde acqua) e, con l'aura o a zero, il bordo esterno.
# Uso: powershell -File genera-texture.ps1 -Skins "C:\...\skins Rame" -Out "...\textures\item"
param([string]$Skins, [string]$Out)
Add-Type -AssemblyName System.Drawing
New-Item -ItemType Directory -Force $Out | Out-Null

$map = [ordered]@{
  'infused_iron_sword'     = 'Spada ferro rame.png'
  'infused_golden_sword'   = 'Spada oro rame.png'
  'infused_iron_axe'       = 'Ascia ferro rame.png'
  'infused_golden_axe'     = 'Ascia oro rame.png'
  'infused_iron_pickaxe'   = 'piccone ferro.png'
  'infused_golden_pickaxe' = 'piccone oro.png'
  'infused_iron_spear'     = 'lancia ferro.png'
  'infused_golden_spear'   = 'lancia oro.png'
  'infused_mace'           = 'martello.png'
}
$VEINCOLS = @('38debd','5be9b7')
$STAGES = 6

function C([string]$h){ [System.Drawing.Color]::FromArgb(255,[Convert]::ToInt32($h.Substring(0,2),16),[Convert]::ToInt32($h.Substring(2,2),16),[Convert]::ToInt32($h.Substring(4,2),16)) }
function Mix([string]$a,[string]$b,[double]$k){
  $A=C $a; $B=C $b
  [System.Drawing.Color]::FromArgb(255,[int]($A.R+($B.R-$A.R)*$k),[int]($A.G+($B.G-$A.G)*$k),[int]($A.B+($B.B-$A.B)*$k))
}
function Hsh($x,$y,$k){ [int]((([long]$x*73856093 -bxor [long]$y*19349663 -bxor [long]$k*83492791) -band 0xFFFFFFFF) % 97) }

function Save-Anim($frames,[string]$name,[int]$ft){
  $n=$frames.Count; $bmp=New-Object System.Drawing.Bitmap 16,(16*$n)
  for($f=0;$f -lt $n;$f++){ for($y=0;$y -lt 16;$y++){ for($x=0;$x -lt 16;$x++){ $bmp.SetPixel($x,$y+16*$f,$frames[$f][$y*16+$x]) } } }
  $bmp.Save((Join-Path $Out "$name.png"),[System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
  if($n -gt 1){ [IO.File]::WriteAllText((Join-Path $Out "$name.png.mcmeta"),"{`"animation`":{`"frametime`":$ft,`"interpolate`":false}}",(New-Object Text.UTF8Encoding $false)) }
}

foreach($id in $map.Keys){
  $src=[System.Drawing.Bitmap]::FromFile((Join-Path $Skins $map[$id]))
  $base=New-Object 'System.Drawing.Color[]' 256; $isV=New-Object 'bool[]' 256; $op=New-Object 'bool[]' 256
  $veins=@()
  for($y=0;$y -lt 16;$y++){ for($x=0;$x -lt 16;$x++){
    $c=$src.GetPixel($x,$y); $i=$y*16+$x; $base[$i]=$c; $op[$i]=$c.A -gt 0
    $hex='{0:x2}{1:x2}{2:x2}' -f $c.R,$c.G,$c.B
    if($op[$i] -and $VEINCOLS -contains $hex){ $isV[$i]=$true; $veins+=,@($x,$y) }
  } }
  $src.Dispose()
  # ordine della vena: dall'impugnatura (basso a sinistra) alla punta (alto a destra)
  $veins = $veins | Sort-Object @{e={$_[0]-$_[1]}}, @{e={-$_[1]}}
  $rank=@{}; for($r=0;$r -lt $veins.Count;$r++){ $rank["$($veins[$r][0]),$($veins[$r][1])"]=$r }
  $nV=$veins.Count
  # bordo esterno: pixel trasparenti accanto all'arma
  $ring=@()
  for($y=0;$y -lt 16;$y++){ for($x=0;$x -lt 16;$x++){ $i=$y*16+$x; if($op[$i]){continue}
    $nb=$false; foreach($d in @(@(1,0),@(-1,0),@(0,1),@(0,-1))){ $xx=$x+$d[0]; $yy=$y+$d[1]; if($xx -ge 0 -and $xx -lt 16 -and $yy -ge 0 -and $yy -lt 16 -and $op[$yy*16+$xx]){$nb=$true} }
    if($nb){ $ring+=$i } } }

  # scarica: bordo di rame, vena nera
  $fr=New-Object 'System.Drawing.Color[]' 256; [Array]::Copy($base,$fr,256)
  foreach($i in $ring){ $fr[$i]=C 'b5602e' }
  for($i=0;$i -lt 256;$i++){ if($isV[$i]){ $fr[$i]=C '06070a' } }
  Save-Anim @(,$fr) "${id}_empty" 1

  # stadi intermedi: la vena si spegne dalla punta
  for($s=1;$s -le $STAGES;$s++){
    # immagine fissa: la parte accesa della vena è azzurra (più chiara verso la punta accesa), il resto spento
    $lit=[Math]::Ceiling($nV*$s/$STAGES)
    $fr=New-Object 'System.Drawing.Color[]' 256; [Array]::Copy($base,$fr,256)
    foreach($v in $veins){ $x=$v[0]; $y=$v[1]; $r=$rank["$x,$y"]; $i=$y*16+$x
      if($r -ge $lit){ $fr[$i]=C '141e25' }
      else{ $fr[$i]=Mix '1f9fd0' '86ecff' ([double]$r/[Math]::Max(1,$lit-1)) } }
    Save-Anim @(,$fr) "${id}_charge$s" 1
  }

  # aura (sopra il 75%): bordo azzurro che pulsa, vena bianca e scintille
  # immagine fissa: bordo azzurro acceso, vena bianca e azzurra
  $fr=New-Object 'System.Drawing.Color[]' 256; [Array]::Copy($base,$fr,256)
  $rc=Mix '0b3a48' '2fd8ff' 0.75
  foreach($i in $ring){ $fr[$i]=$rc }
  foreach($v in $veins){ $x=$v[0]; $y=$v[1]; $i=$y*16+$x
    if((Hsh $x $y 1) % 3 -eq 0){ $fr[$i]=C 'ffffff' } else { $fr[$i]=Mix '3fe6ff' 'ffffff' 0.35 } }
  Save-Anim @(,$fr) "${id}_full" 1
  Write-Output "$id : vena di $nV pixel, bordo di $($ring.Count)"
}
