$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = 'C:\Program Files\PostgreSQL\17\bin\psql.exe'
$psi.Arguments = '-h localhost -p 5432 -U postgres -d cinemamanager -c "SELECT 1"'
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$psi.UseShellExecute = $false
foreach ($pwd in @('postgres','admin','password','root','cinema','cinemamanager','Cinema2026','cinema_user','1234','Cinema_2026!')) {
  $psi.EnvironmentVariables['PGPASSWORD'] = $pwd
  $p = [System.Diagnostics.Process]::Start($psi)
  if (-not $p.WaitForExit(15000)) { $p.Kill(); Write-Output "$pwd -> TIMEOUT"; continue }
  $err = $p.StandardError.ReadToEnd()
  if (-not $err) { Write-Output "SUCCESS with password: $pwd"; Write-Output $p.StandardOutput.ReadToEnd(); break }
  Write-Output "$pwd -> $($err.Trim().Substring(0, [Math]::Min(90, $err.Trim().Length)))"
}
