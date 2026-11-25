# Xuất ảnh PNG một (hoặc nhiều) node trong file Figma "Local Face | Perfume store web UI".
# Token đọc từ biến môi trường FIGMA_TOKEN của tài khoản Windows (không ghi token vào file này).
#
# Ví dụ:
#   .\tai-frame.ps1 -Ids "186:243"                 # cả trang Chi tiết sản phẩm, scale 1
#   .\tai-frame.ps1 -Ids "186:243" -Scale 2        # nét hơn
#   .\tai-frame.ps1 -Ids "12:34,12:35" -Ten "nut"  # vài node con (lấy id trong file.json hoặc từ link Figma ?node-id=12-34)
param(
  [Parameter(Mandatory = $true)][string]$Ids,
  [double]$Scale = 1,
  [string]$Ten = "node",
  [string]$ThuMuc = ""
)
if (-not $ThuMuc) { $ThuMuc = Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) "xuat" }
$fileKey = "XxfycvLKULAcHYyfYDXcyR"
$token = $env:FIGMA_TOKEN
if (-not $token) { $token = [Environment]::GetEnvironmentVariable('FIGMA_TOKEN', 'User') }
if (-not $token) { throw "Chưa có FIGMA_TOKEN: chạy setx FIGMA_TOKEN ""..."" rồi mở lại terminal / VS Code." }

New-Item -ItemType Directory -Force $ThuMuc | Out-Null
$idsApi = ($Ids -replace '-', ':')
$r = Invoke-RestMethod -Uri "https://api.figma.com/v1/images/$fileKey`?ids=$idsApi&format=png&scale=$Scale" `
  -Headers @{ 'X-Figma-Token' = $token } -TimeoutSec 120
if ($r.err) { throw "Figma báo lỗi: $($r.err)" }
foreach ($p in $r.images.PSObject.Properties) {
  $tenFile = Join-Path $ThuMuc ("{0}-{1}.png" -f $Ten, ($p.Name -replace ':', '-'))
  if ($p.Value) {
    Invoke-WebRequest -Uri $p.Value -OutFile $tenFile -UseBasicParsing -TimeoutSec 120
    "Đã lưu $tenFile"
  } else { "Không xuất được node $($p.Name)" }
}
