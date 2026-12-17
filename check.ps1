$ErrorActionPreference="Stop"
$pass = $env:CHLORO_DEMO
if (!$pass) { throw "Define CHLORO_DEMO con la clave de las cuentas de prueba." }
function Invoke-Chloro($method,$path,$body=$null,$session=$null,$expected=200) {
    $port = if ($path -match '^(login|me|recover|register|session)$') {8081} else {8080}
    $params = @{ Method=$method; Uri="http://127.0.0.1:$port/api/$path"; SkipHttpErrorCheck=$true }
    if ($session) { $params.Headers=@{Authorization=$session.token} }
    if ($body) { $params.ContentType='application/json; charset=utf-8'; $params.Body=($body|ConvertTo-Json) }
    $response=Invoke-WebRequest @params
    if ([int]$response.StatusCode -ne $expected) {throw "$method $path esperaba $expected, recibió $($response.StatusCode)"}
    Write-Host "$method $path $expected"
    if ($response.Content) { $response.Content | ConvertFrom-Json }
}
function Open-Chloro($role) { Invoke-Chloro POST login @{email="$role@chloro.test";password=$pass} }
$admin=Open-Chloro administrador
$super=Open-Chloro supervisor
$reader=Open-Chloro jefatura
$op=Open-Chloro operario
$form=@{email="$(New-Guid)@chloro.test";name="Prueba";password=[guid]::NewGuid().ToString()}
$user=Invoke-Chloro POST register $form
$null=Invoke-Chloro PUT me @{name="Perfil editado"} $user
$form.code=$user.code
$form.password=[guid]::NewGuid().ToString()
$new=Invoke-Chloro POST recover $form
$null=Invoke-Chloro POST recover $form $null 401
$null=Invoke-Chloro GET me $null $user 401
$null=Invoke-Chloro DELETE session $null $new 204
$point=(Invoke-Chloro GET points)[0]
$data=@{requestId="$(New-Guid)";farm=$point.farm;shed=$point.shed;point=$point.name;chlorine=5.0;measuredAt="2025-10-01 12:00";source="Prueba"}
$null=Invoke-Chloro POST measurements $data $reader 403
$item=Invoke-Chloro POST measurements $data $op 201
$again=Invoke-Chloro POST measurements $data $op 201
if($again.id -ne $item.id){ throw "Duplicado" }
$path="measurements/$($item.id)"
$null=Invoke-Chloro GET $path $null $reader
$data.chlorine=6.0
$null=Invoke-Chloro PUT $path $data $op 403
$changed=Invoke-Chloro PUT $path $data $super
if ($changed.chlorine -ne 6){ throw "PUT falló" }
$note=@{requestId="$(New-Guid)";measurementId=$item.id;description="Control revisado";resolved=$true}
$null=Invoke-Chloro POST actions $note $op 403
$null=Invoke-Chloro POST actions $note $super
$null=Invoke-Chloro DELETE $path $null $super 403
$null=Invoke-Chloro DELETE $path $null $admin 204
$null=Invoke-Chloro GET $path $null $reader 404
