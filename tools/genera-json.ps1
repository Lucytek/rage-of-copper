# Genera i JSON dei modelli delle armi infuse: la texture cambia con la carica (custom_model_data[0] = frazione).
# Uso: powershell -File genera-json.ps1 -Res "...\src\main\resources"
param([string]$Res)
Add-Type -AssemblyName System.Drawing
$enc = New-Object Text.UTF8Encoding $false
function W([string]$path, [string]$text){ New-Item -ItemType Directory -Force (Split-Path $path) | Out-Null; [IO.File]::WriteAllText($path, $text, $enc) }

$A = Join-Path $Res 'assets\rame_elettrico'
$tex = Join-Path $A 'textures\item'
$ids = 'infused_iron_sword','infused_golden_sword','infused_iron_axe','infused_golden_axe','infused_iron_pickaxe','infused_golden_pickaxe','infused_iron_spear','infused_golden_spear','infused_mace'
$stages = 'empty','charge1','charge2','charge3','charge4','charge5','charge6','full'
$thresholds = @{ charge1='0.0001'; charge2='0.125'; charge3='0.25'; charge4='0.375'; charge5='0.5'; charge6='0.625'; full='0.75' }

# Lancia in mano: come la lancia vanilla, disegno 32x32 lungo e sottile. La punta e i pixel della skin restano identici
# (specchiati, 1:1); l'asta viene allungata ripetendo la sua stessa sezione diagonale, così lunghezza e grandezza
# dei pixel coincidono con la lancia normale.
function MirrorTex([string]$src, [string]$dst){
  $b = [System.Drawing.Bitmap]::FromFile($src); $frames = [int]($b.Height / 16)
  $o = New-Object System.Drawing.Bitmap 32, (32 * $frames)
  $K0 = 22   # sezione dell'asta da ripetere (x+y nella skin specchiata)
  for($f=0;$f -lt $frames;$f++){
    for($oy=0;$oy -lt 32;$oy++){ for($ox=0;$ox -lt 32;$ox++){
      $s = $ox + $oy
      if($s -lt $K0){ $sx=$ox; $sy=$oy }
      elseif($s -ge $K0 + 32){ $sx=$ox-16; $sy=$oy-16 }
      else { $sp = $K0 + (($s - $K0) % 2); $d = [int](($s - $sp) / 2); $sx=$ox-$d; $sy=$oy-$d }
      if($sx -ge 0 -and $sx -lt 16 -and $sy -ge 0 -and $sy -lt 16){ $o.SetPixel($ox, $f*32+$oy, $b.GetPixel(15-$sx, $f*16+$sy)) }
    } }
  }
  $b.Dispose(); $o.Save($dst, [System.Drawing.Imaging.ImageFormat]::Png); $o.Dispose()
  if(Test-Path "$src.mcmeta"){ Copy-Item "$src.mcmeta" "$dst.mcmeta" -Force }
}

foreach($id in $ids){
  $spear = $id -like '*spear*'
  $parent = if($id -eq 'infused_mace'){'minecraft:item/handheld_mace'}elseif($spear){'minecraft:item/generated'}else{'minecraft:item/handheld'}
  foreach($s in $stages){
    W (Join-Path $A "models\item\${id}_$s.json") "{`n  `"parent`": `"$parent`",`n  `"textures`": { `"layer0`": `"rame_elettrico:item/${id}_$s`" }`n}`n"
    if($spear){
      MirrorTex (Join-Path $tex "${id}_$s.png") (Join-Path $tex "${id}_${s}_in_hand.png")
      W (Join-Path $A "models\item\${id}_${s}_in_hand.json") "{`n  `"parent`": `"minecraft:item/spear_in_hand`",`n  `"textures`": { `"layer0`": `"rame_elettrico:item/${id}_${s}_in_hand`" }`n}`n"
    }
  }
  function M([string]$s){
    if($spear){
      return "{ `"type`": `"minecraft:select`", `"property`": `"minecraft:display_context`", `"cases`": [ { `"when`": [`"gui`", `"ground`", `"fixed`", `"on_shelf`"], `"model`": { `"type`": `"minecraft:model`", `"model`": `"rame_elettrico:item/${id}_$s`" } } ], `"fallback`": { `"type`": `"minecraft:model`", `"model`": `"rame_elettrico:item/${id}_${s}_in_hand`" } }"
    }
    return "{ `"type`": `"minecraft:model`", `"model`": `"rame_elettrico:item/${id}_$s`" }"
  }
  $entries = ($stages | ? { $_ -ne 'empty' } | % { "      { `"threshold`": $($thresholds[$_]), `"model`": $(M $_) }" }) -join ",`n"
  $extra = if($spear){ ",`n  `"swap_animation_scale`": 1.95" } else { '' }
  W (Join-Path $A "items\$id.json") "{`n  `"model`": {`n    `"type`": `"minecraft:range_dispatch`",`n    `"property`": `"minecraft:custom_model_data`",`n    `"index`": 0,`n    `"entries`": [`n$entries`n    ],`n    `"fallback`": $(M 'empty')`n  }$extra`n}`n"
}
Write-Output "ok"
