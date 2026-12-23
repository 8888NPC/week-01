param([switch]$Verify)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$dir = Join-Path $env:LOCALAPPDATA 'week03mysql'
if (Test-Path "$dir\password.dpapi") {
    $secret = ConvertTo-SecureString (Get-Content "$dir\password.dpapi")
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
    $env:DB_HOST = '127.0.0.1'
    $env:DB_PORT = '33306'
    $env:DB_USER = 'week03'
    if (!(Get-NetTCPConnection -State Listen -LocalPort 33306 -ErrorAction SilentlyContinue)) {
        $mysqlArgs = @('--no-defaults', "--basedir=`"$dir\server`"", "--datadir=`"$dir\data`"",
            '--port=33306', '--bind-address=127.0.0.1', '--mysqlx=OFF')
        $server = Start-Process "$dir\server\bin\mysqld.exe" -WindowStyle Hidden -ArgumentList $mysqlArgs -PassThru
        for ($i = 0; $i -lt 30; $i++) {
            if ($server.HasExited) { throw 'MySQL startup failed. Check the data directory log.' }
            if (Get-NetTCPConnection -State Listen -LocalPort 33306 -ErrorAction SilentlyContinue) { break }
            Start-Sleep -Seconds 1
        }
    }
    $env:TEST_DB_URL = 'jdbc:mysql://127.0.0.1:33306/week03_test'
    $env:TEST_DB_USER = 'week03'
    $env:TEST_DB_PASSWORD = $env:DB_PASSWORD
}
if ($Verify) {
    if (!$env:TEST_DB_URL) { throw 'Set TEST_DB_URL, TEST_DB_USER and TEST_DB_PASSWORD for a dedicated test database.' }
    mvn verify
} else {
    mvn spring-boot:run '-Dspring-boot.run.arguments=--server.address=127.0.0.1'
}
exit $LASTEXITCODE
