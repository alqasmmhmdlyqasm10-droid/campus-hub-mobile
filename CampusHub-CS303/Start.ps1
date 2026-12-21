$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if(!(Get-NetIPAddress -IPAddress 192.168.137.1 -ErrorAction SilentlyContinue)){throw 'Enable Windows Mobile Hotspot first (192.168.137.1).'}
if(Get-NetTCPConnection -State Listen -LocalPort 18744 -ErrorAction SilentlyContinue){throw 'Port 18744 already active. Do not start twice.'}
if(!(Test-Path server/node_modules/express/package.json)){throw 'Run npm ci --ignore-scripts --no-audit --no-fund inside server first.'}
$initial=!(Test-Path hub-v2.sqlite) -or (Get-Item hub-v2.sqlite).Length -eq 0
$last=''
$adb="$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
if((Test-Path $adb) -and (Get-Process adb -ErrorAction SilentlyContinue)){
 $devices=@(& $adb devices | Where-Object {$_ -match '\sdevice$'})
 if($devices.Count -eq 1 -and (& $adb shell getprop ro.product.model) -eq 'SM-A256E'){
  $route=& $adb shell ip route get 192.168.137.1
  if($route -match 'dev wlan0 .*src 192\.168\.137\.(\d+)'){$last=$Matches[1]}
 }
}
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
$form=New-Object System.Windows.Forms.Form
$form.Text='Campus Hub 2.0 | تشغيل خادم الجامعة'
$form.StartPosition='CenterScreen'
$form.Font=New-Object System.Drawing.Font('Segoe UI',11)
$form.AutoScaleMode='Dpi'
$form.ClientSize=New-Object System.Drawing.Size(520,490)
$form.FormBorderStyle='FixedDialog'
$form.MaximizeBox=$false
function Add-CampusLabel($y,$text){
 $l=New-Object System.Windows.Forms.Label
 $l.SetBounds(18,$y,480,36);$l.TextAlign='MiddleRight';$l.Text=$text
 $form.Controls.Add($l)
}
function New-CampusField($y,$masked){
 $t=New-Object System.Windows.Forms.TextBox
 $t.SetBounds(24,$y,470,34);$t.UseSystemPasswordChar=$masked
 $form.Controls.Add($t);return $t
}
Add-CampusLabel 12 'وصّل موبايل الدكتور بهوتسبوت اللاب ثم راجع عنوانه'
Add-CampusLabel 50 'عنوان هاتف الدكتور على الشبكة المحلية'
$address=New-CampusField 91 $false
$address.Text="192.168.137.$last"
if($initial){
 Add-CampusLabel 134 'أول تشغيل فقط — اختَر كلمتين مختلفتين من 10 إلى 128 حرفاً'
 Add-CampusLabel 180 'كلمة مرور المسؤول  admin'
 $adm=New-CampusField 216 $true
 Add-CampusLabel 263 'كلمة مرور الدكتور  faculty'
 $fac=New-CampusField 300 $true
 Add-CampusLabel 341 'احتفظ بهما لنفسك. لا تستخدم كلمات مرور شخصية'
}else{Add-CampusLabel 150 'سيعمل الخادم بالحسابات المحفوظة دون إعادة ضبط'}
$btn=New-Object System.Windows.Forms.Button
$btn.SetBounds(24,400,470,56);$btn.Text='تشغيل خادم Campus Hub 2'
$form.Controls.Add($btn)
$form.AcceptButton=$btn
$btn.Add_Click({
 if($address.Text -notmatch '^192\.168\.137\.([1-9]\d{0,2})$' -or [int]$Matches[1] -lt 2 -or [int]$Matches[1] -gt 254){
  [void][System.Windows.Forms.MessageBox]::Show('راجع عنوان هاتف الدكتور');return
 }
 if($initial -and ($adm.Text.Length -lt 10 -or $fac.Text.Length -lt 10 -or $adm.Text.Length -gt 128 -or $fac.Text.Length -gt 128 -or $adm.Text.Trim() -eq $fac.Text.Trim() -or $adm.Text.Trim() -ne $adm.Text -or $fac.Text.Trim() -ne $fac.Text)){
  [void][System.Windows.Forms.MessageBox]::Show('اختر كلمتين مختلفتين من 10 إلى 128 حرفاً دون مسافات في البداية أو النهاية');return
 }
 $form.DialogResult='OK'
})
try{
 if($form.ShowDialog() -ne 'OK'){exit 0}
 $ip=$address.Text
 if($initial){
  $env:CAMPUS_ADMIN=$adm.Text
  $env:CAMPUS_INSTRUCTOR=$fac.Text
  $adm.Clear();$fac.Clear()
 }
 $form.Dispose()
 Write-Host "Campus Hub 2 | Faculty phone $ip | Keep this window open | Ctrl+C to stop 2.0"
 node server/main.mjs $ip
}finally{
 $form.Dispose()
 $env:CAMPUS_ADMIN=$null
 $env:CAMPUS_INSTRUCTOR=$null
}

