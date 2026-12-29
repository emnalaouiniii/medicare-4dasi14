param([ValidateSet('start','check','stop','verify')][string]$mode='start')
$ErrorActionPreference='Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
$files=@('compose')
$env:COMPOSE_PARALLEL_LIMIT='2'
$state=Join-Path $env:LOCALAPPDATA 'MediCare-AWD'
if($mode -ne 'check'){New-Item -ItemType Directory -Force -Path $state | Out-Null}
function Compose-Awd { & docker @files @args; if($LASTEXITCODE -ne 0){throw "Echec Docker Compose : $args"} }
function Wait-Awd($name,$test){
 Write-Host "Attente de $name..."
 $limit=(Get-Date).AddMinutes(8)
 do {try{if(& $test){Write-Host "$name OK" -ForegroundColor Green;return}}catch{}
 if($name -eq 'Keycloak'){
  $status=& docker inspect --format '{{.State.Status}}' awd-keycloak
  if($status -in 'exited','dead'){
   & docker logs --tail 20 awd-keycloak
   throw 'Keycloak arrete. Voir les logs ci-dessus.'
  }
 }
 Start-Sleep 5}while((Get-Date) -lt $limit)
 Compose-Awd ps -a
 throw "Delai depasse pour $name. Voir Logs dans Docker Desktop."
}
function Web-Awd($url){(Invoke-WebRequest -UseBasicParsing -Uri $url -TimeoutSec 6).StatusCode -eq 200}
$business=@('user-service','appointment-service','medical-record-service','prescription-service','billing-service','notification-service','form-service','certificate-service')
$cfg=(Compose-Awd config --format json | Out-String | ConvertFrom-Json).services
if($cfg.PSObject.Properties.Name.Count -ne 24){throw 'Configuration inattendue'}
foreach($key in $cfg.PSObject.Properties.Name){
 $service=$cfg.$key
 if($service.build -and !$service.build.dockerfile_inline -and !(Test-Path (Join-Path $service.build.context 'Dockerfile'))){throw "Dockerfile absent : $key"}
 foreach($port in $service.ports){if($port.host_ip -ne '127.0.0.1'){throw "Port non local : $key"}}
}
$copies=@($business | ForEach-Object {$_.Replace('-service','-2')})
foreach($n in $business){
 $other=$n.Replace('-service','-2')
 if($cfg.$n.image -ne $cfg.$other.image -or $cfg.$n.environment.JAVA_TOOL_OPTIONS -eq $cfg.$other.environment.JAVA_TOOL_OPTIONS){throw "Paire invalide : $n"}
}
function Test-Instances([int]$count,[bool]$gateway){
 $a=(Invoke-RestMethod http://127.0.0.1:8761/eureka/apps -Headers @{Accept='application/json'} -TimeoutSec 8).applications.application
 foreach($n in $business){
  $instances=@(($a | Where-Object name -eq $n).instance | Where-Object status -eq 'UP')
  $expected=@("$($n):$($cfg.$n.ports[0].published)")
  if($count -eq 2){$copy=$n.Replace('-service','-2');$expected+="$($n):$($cfg.$copy.ports[0].published)"}
  foreach($id in $expected){if(!($instances | Where-Object {$_.instanceId -eq $id -and $_.port.'$' -eq [int]($id.Split(':')[-1])})){return $false}}
  if($count -eq 2 -and $instances.Count -ne 2){return $false}
 }
 if($gateway -and !(($a | Where-Object name -eq 'API-GATEWAY').instance | Where-Object status -eq 'UP')){return $false}
 return $true
}
function Confirm-Stack {
 foreach($path in 'users','appointments','medical-records','prescriptions','invoices','notifications','forms/doctor','certificates'){
  try {
   $null=Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:5000/api/$path" -TimeoutSec 10
  } catch {
   if([int]$_.Exception.Response.StatusCode -eq 401){continue}
   throw
  }
  throw "API /api/$path accessible sans jeton. Reconstruire la Gateway avec docker compose up -d --build"
 }
 Write-Host '8 API protegees - HTTP 401 sans jeton' -ForegroundColor Green
 Wait-Awd 'RabbitMQ - quatre files avec deux consommateurs chacune' {
  $token=[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("demo:$($cfg.rabbitmq.environment.RABBITMQ_DEFAULT_PASS)"))
  $queues=Invoke-RestMethod 'http://127.0.0.1:15672/api/queues' -Headers @{Authorization="Basic $token"} -TimeoutSec 8
  foreach($name in 'notifications.appointment.confirmed.v1','notifications.prescription.created.v1','notifications.payment.completed.v1','notifications.certificate.issued.v1'){
   $queue=$queues | Where-Object {$_.vhost -eq '/' -and $_.name -eq $name}
   if($queue.consumers -ne 2){return $false}
  }
  return $true
 }
 Wait-Awd '24 conteneurs en cours et 17 instances Eureka UP' {
  $running=@(Compose-Awd ps --status running --services)
  if($running.Count -ne 24){return $false}
  foreach($key in $cfg.PSObject.Properties.Name){if($key -notin $running){return $false}}
  if(!(Test-Instances 2 $true)){return $false}
  foreach($n in ($business+$copies)){
   $p=$cfg.$n.ports[0].published
   if((Invoke-RestMethod "http://127.0.0.1:$p/actuator/health" -TimeoutSec 8).status -ne 'UP'){return $false}
  }
  return ((Web-Awd 'http://localhost:4200/') -and (Web-Awd 'http://127.0.0.1:8180/realms/medicare') -and (Web-Awd 'http://127.0.0.1:5000/actuator/health') -and (Web-Awd 'http://localhost:15672/'))
 }
 $a=(Invoke-RestMethod http://127.0.0.1:8761/eureka/apps -Headers @{Accept='application/json'} -TimeoutSec 8).applications.application
 $a | ForEach-Object {"$($_.name) : "+(($_.instance | ForEach-Object {"$($_.instanceId) $($_.status)"}) -join ', ')} | Tee-Object -FilePath (Join-Path $state 'docker-eureka.txt')
 Compose-Awd ps
}
foreach($n in 'appointment-service','notification-service','appointment-2','notification-2','billing-service','billing-2','prescription-service','prescription-2','certificate-service','certificate-2'){
 $envMq=$cfg.$n.environment
 if($envMq.MEDICARE_MESSAGING_ENABLED -ne 'true' -or $envMq.SPRING_RABBITMQ_HOST -ne 'rabbitmq' -or $envMq.SPRING_RABBITMQ_USERNAME -cne $cfg.rabbitmq.environment.RABBITMQ_DEFAULT_USER -or $envMq.SPRING_RABBITMQ_PASSWORD -cne $cfg.rabbitmq.environment.RABBITMQ_DEFAULT_PASS){throw "Configuration RabbitMQ incorrecte pour $n"}
}
if($mode -eq 'check'){Write-Host 'Configuration Compose valide - 24 conteneurs';return}
& docker info --format '{{.ServerVersion}}'
if($LASTEXITCODE -ne 0){throw 'Moteur Docker inaccessible. Verifier Engine running et les droits de la session.'}
if($mode -eq 'stop'){Compose-Awd stop;return}
if($mode -eq 'verify'){Confirm-Stack;return}
Write-Host 'Construction des images MediCare'
Compose-Awd build
Write-Host '1/5 Bases, Keycloak et RabbitMQ'
Compose-Awd up -d --no-build --wait --wait-timeout 300 mysql postgres mongo keycloak rabbitmq
Wait-Awd Keycloak {Web-Awd 'http://127.0.0.1:8180/realms/medicare'}
Write-Host '2/5 Eureka'
Compose-Awd up -d --no-deps --no-build eureka-server
Wait-Awd Eureka {Web-Awd 'http://127.0.0.1:8761/'}
Write-Host '3/5 Huit microservices puis les huit secondes instances'
Compose-Awd up -d --no-deps --no-build @business
Wait-Awd 'Premiere instance de chaque service' {Test-Instances 1 $false}
Compose-Awd up -d --no-deps --no-build --pull never @copies
Wait-Awd 'Deux instances UP pour chacun des huit services' {Test-Instances 2 $false}
Write-Host '4/5 API Gateway'
Compose-Awd up -d --no-deps --no-build api-gateway
Wait-Awd Gateway {Web-Awd 'http://127.0.0.1:5000/actuator/health'}
Write-Host '5/5 Frontend'
Compose-Awd up -d --no-deps --no-build frontend
Wait-Awd Interface {Web-Awd 'http://localhost:4200/'}
Confirm-Stack
Write-Host "RabbitMQ : http://localhost:15672 - demo - voir README.md"
Write-Host 'RabbitMQ : 4 flux vers notification-service'
Start-Process 'http://localhost:8761/'
Start-Process 'http://localhost:5000/swagger-ui.html'
Start-Process 'http://localhost:4200/'
