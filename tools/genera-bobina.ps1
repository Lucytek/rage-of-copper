# Bobina di Tesla come nell'anteprima: piano scuro con rombo di rame, due perni con 9 anelli ciascuno e un disco in cima.
# Genera texture, 10 modelli (anelli accesi 0..9) e il blockstate.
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
$DK = @('4a3d33','2b231c','3a3029'); $CU = @('e8975f','a85a2e','c56f3d')

# piano: lati scuri con il bordo di rame in alto
Tex 'tesla_base_side' { param($x,$y) if($y -le 0){ C 'c56f3d' } elseif($y -eq 1){ C 'a85a2e' } else { C $DK[(Hsh $x $y 1) % 3] } }
# piano, sopra: rombo di rame scuro; le linee (rombo interno e croce) si accendono
function TopPx($x,$y,[bool]$lit){
  $dx=[Math]::Abs($x-7.5); $dy=[Math]::Abs($y-7.5); $d=$dx+$dy
  $line = ([Math]::Abs($d-4) -lt 0.6) -or (($x -eq 7 -or $x -eq 8) -and $d -lt 7.6) -or (($y -eq 7 -or $y -eq 8) -and $d -lt 7.6)
  if($d -lt 7.6){
    if($line){ if($lit){ if((Hsh $x $y 3) % 7 -eq 0){ C 'ffffff' } else { C '7ff6ff' } } else { C '5a2e16' } }
    elseif([Math]::Abs($d-7) -lt 0.6){ C 'a85a2e' } else { C '7a4122' }
  } else { C $DK[(Hsh $x $y 2) % 3] }
}
# sotto: metallo scuro pulito, senza la riga di rame del lato
Tex 'tesla_base_bottom' { param($x,$y) C $DK[(Hsh $x $y 5) % 3] }
Tex 'tesla_base_top' { param($x,$y) TopPx $x $y $false }
Tex 'tesla_base_top_lit' { param($x,$y) TopPx $x $y $true }
# perno di rame
Tex 'tesla_pin' { param($x,$y) $c = if($x % 4 -eq 0){ $CU[1] } elseif($x % 4 -eq 1){ $CU[0] } else { $CU[2] }; C $c }
# anelli: spenti color rame chiaro, accesi azzurri
Tex 'tesla_ring' { param($x,$y) if((Hsh $x $y 4) % 5 -eq 0){ C 'd8955f' } else { C 'f0b07f' } }
Tex 'tesla_ring_lit' { param($x,$y) if((Hsh $x $y 5) % 6 -eq 0){ C 'ffffff' } else { C '7ff6ff' } }
# disco in cima: rame con il foro scuro al centro
# cappello: rame pieno con un riflesso chiaro, senza buco scuro al centro
Tex 'tesla_cap_top' { param($x,$y) if($x -eq 0 -or $y -eq 0 -or $x -eq 15 -or $y -eq 15){ C 'c56f3d' } elseif(($x -lt 7 -and $y -lt 7) -and (($x+$y) % 5 -eq 0)){ C 'ffc08a' } else { C 'e8975f' } }
Tex 'tesla_cap_side' { param($x,$y) if($y -lt 8){ C 'e8975f' } else { C 'b5602e' } }

function Box($from, $to, [hashtable]$t, [int]$light){
  $f = [ordered]@{}
  foreach($side in 'north','south','east','west','up','down'){
    $k = if($side -eq 'up'){ $t.up } elseif($side -eq 'down'){ $t.down } else { $t.side }
    $h = [Math]::Max(1, [Math]::Min(16, $to[1] - $from[1])); $wd = [Math]::Max(1, [Math]::Min(16, $to[0] - $from[0]))
    $uv = if($side -eq 'up' -or $side -eq 'down'){ @(0,0,16,16) } elseif($k -eq '#pin'){ @(0,0,4,16) } else { @(0,0,16,$h) }
    $f[$side] = [ordered]@{ uv = $uv; texture = $k }
  }
  $e = [ordered]@{ from = $from; to = $to; faces = $f }
  if($light -gt 0){ $e['light_emission'] = $light }
  return $e
}

for($n=0;$n -le 9;$n++){
  $els = @()
  $top = if($n -gt 0){ '#top_lit' } else { '#top' }
  $els += Box @(0,0,0) @(16,4,16) @{ side='#side'; up=$top; down='#bottom' } ($(if($n -gt 0){ 6 } else { 0 }))
  foreach($cx in 1.5,14.5){
    $els += Box @(($cx-1),4,7) @(($cx+1),24,9) @{ side='#pin'; up='#pin'; down='#pin' } 0
    for($i=0;$i -lt 9;$i++){
      $y = 6 + 2*$i; $lit = $i -lt $n
      $r = if($lit){ '#ring_lit' } else { '#ring' }
      $els += Box @(($cx-1.5),$y,6.5) @(($cx+1.5),($y+1),9.5) @{ side=$r; up=$r; down=$r } ($(if($lit){ 15 } else { 0 }))
    }
    $cl = if($n -ge 9){ 12 } else { 0 }
    $els += Box @(($cx-2),24,6) @(($cx+2),25.5,10) @{ side='#cap_side'; up='#cap_top'; down='#cap_side' } $cl
  }
  $m = [ordered]@{
    parent = 'minecraft:block/block'
    textures = [ordered]@{
      particle = 'rame_elettrico:block/tesla_base_side'; side = 'rame_elettrico:block/tesla_base_side'; bottom = 'rame_elettrico:block/tesla_base_bottom'
      top = 'rame_elettrico:block/tesla_base_top'; top_lit = 'rame_elettrico:block/tesla_base_top_lit'
      pin = 'rame_elettrico:block/tesla_pin'; ring = 'rame_elettrico:block/tesla_ring'; ring_lit = 'rame_elettrico:block/tesla_ring_lit'
      cap_top = 'rame_elettrico:block/tesla_cap_top'; cap_side = 'rame_elettrico:block/tesla_cap_side'
    }
    elements = $els
  }
  [IO.File]::WriteAllText((Join-Path $mod "tesla_coil_r$n.json"), ($m | ConvertTo-Json -Depth 8), $enc)
}
$v = [ordered]@{}; for($n=0;$n -le 9;$n++){ $v["rings=$n"] = @{ model = "rame_elettrico:block/tesla_coil_r$n" } }
[IO.File]::WriteAllText((Join-Path $Res 'assets\rame_elettrico\blockstates\tesla_coil.json'), (@{ variants = $v } | ConvertTo-Json -Depth 5), $enc)
[IO.File]::WriteAllText((Join-Path $Res 'assets\rame_elettrico\items\tesla_coil.json'), '{ "model": { "type": "minecraft:model", "model": "rame_elettrico:item/tesla_coil" } }', $enc)
Remove-Item (Join-Path $mod 'tesla_coil.json'), (Join-Path $mod 'tesla_coil_lit.json') -ErrorAction SilentlyContinue
'ok'
