# Crea la clave de firma de FocusLock y la guarda como secretos del repositorio.
# Ejecútalo una sola vez. Las contraseñas las pides tú: no quedan en ningún archivo.
$ErrorActionPreference = "Stop"

$keystore = Join-Path $HOME "focuslock-release.jks"
$repo = "Danix29/FocusApp"
$keytool = Join-Path $env:JAVA_HOME "bin\keytool.exe"

if (Test-Path $keystore) {
    Write-Host "Ya existe $keystore; se reutiliza."
} else {
    Write-Host "Elige una contraseña (mínimo 6 caracteres) y apúntala en tu gestor de contraseñas."
    & $keytool -genkeypair -keystore $keystore -storetype PKCS12 -alias focuslock `
        -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=FocusLock"
    if ($LASTEXITCODE -ne 0) { throw "keytool no pudo crear la clave." }
}

[Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)) |
    gh secret set FOCUSLOCK_KEYSTORE_BASE64 --repo $repo
if ($LASTEXITCODE -ne 0) { throw "No se pudo guardar la clave en GitHub." }

Write-Host "Ahora escribe la MISMA contraseña para guardarla en GitHub:"
gh secret set FOCUSLOCK_KEYSTORE_PASSWORD --repo $repo
if ($LASTEXITCODE -ne 0) { throw "No se pudo guardar la contraseña en GitHub." }

Write-Host "Listo. Haz una copia de $keystore fuera de este equipo: sin ella no podrás publicar actualizaciones."
