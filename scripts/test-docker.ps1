# ==========================================================================
#  MediCare - Test complet via la Gateway (http://localhost:5000)
#  Lancer : double-clic sur scripts\test-docker.bat  (résultat : test-docker.log)
# ==========================================================================
$ErrorActionPreference = 'Continue'
$G = 'http://localhost:5000'
$log = Join-Path $PSScriptRoot 'test-docker.log'
$out = New-Object System.Collections.Generic.List[string]
$ok = 0; $ko = 0

function Call($method, $path, $body = $null, $expected = 200, $headers = @{}) {
    $uri = "$G$path"
    $params = @{ Uri = $uri; Method = $method; Headers = $headers; UseBasicParsing = $true; ContentType = 'application/json; charset=utf-8' }
    if ($body -ne $null) { $params.Body = [System.Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 6)) }
    $status = 0; $content = $null
    try {
        $r = Invoke-WebRequest @params
        $status = [int]$r.StatusCode
        if ($r.Content -and "$($r.Headers['Content-Type'])" -like '*json*') { $content = [System.Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) | ConvertFrom-Json }
    } catch {
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode } else { $status = -1 }
    }
    $flag = if ($status -eq $expected) { 'OK ' } else { 'KO ' }
    if ($status -eq $expected) { $script:ok++ } else { $script:ko++ }
    $script:out.Add(("{0} {1,-6} {2,-55} -> {3} (attendu {4})" -f $flag, $method, $path, $status, $expected))
    return $content
}

# Envoi de fichiers (multipart) avec curl.exe, inclus dans Windows 10/11
function Upload($method, $path, $fields, $expected) {
    $cargs = @('-s', '-o', 'NUL', '-w', '%{http_code}', '-X', $method)
    foreach ($f in $fields) { $cargs += @('-F', $f) }
    $status = [int](& curl.exe @cargs "$G$path")
    $flag = if ($status -eq $expected) { 'OK ' } else { 'KO ' }
    if ($status -eq $expected) { $script:ok++ } else { $script:ko++ }
    $script:out.Add(("{0} {1,-6} {2,-55} -> {3} (attendu {4})" -f $flag, $method, $path, $status, $expected))
}
$png = Join-Path $env:TEMP 'medicare-test.png'
[IO.File]::WriteAllBytes($png, [Convert]::FromBase64String('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=='))
$txt = Join-Path $env:TEMP 'medicare-test.txt'
Set-Content -Path $txt -Value 'pas une image'

$t = Get-Date -Format 'HHmmss'
$out.Add("===== Test MediCare via la gateway - $(Get-Date) =====")

# --- Eureka
try {
    $apps = (Invoke-RestMethod -Uri 'http://localhost:8761/eureka/apps' -Headers @{Accept = 'application/json'}).applications.application
    foreach ($a in $apps) { $out.Add(("EUREKA {0,-25} {1}" -f $a.name, $a.instance[0].status)) }
} catch { $out.Add("EUREKA injoignable") }

# --- 0. Keycloak (realm medicare importe au demarrage)
try {
    $realm = Invoke-RestMethod -Uri 'http://localhost:8180/realms/medicare'
    $out.Add("OK  KEYCLOAK realm = $($realm.realm)"); $ok++
} catch { $out.Add("KO  KEYCLOAK injoignable sur http://localhost:8180 (attendez 30 s apres le demarrage)"); $ko++ }

# --- 1. user-service : sign up / login / me / logout (compte cree dans Keycloak + MySQL)
$doc = Call POST '/api/auth/signup' @{ firstName='Karim'; lastName='Jlassi'; email="karim.$t@medicare.tn"; password='secret123'; phone='+21671444555'; role='DOCTOR'; speciality='Dermatologie'; consultationFee=70 } 201
$pat = Call POST '/api/auth/signup' @{ firstName='Yasmine'; lastName='Gharbi'; email="yasmine.$t@mail.tn"; password='secret123'; phone='+21622888999'; role='PATIENT'; birthDate='2001-03-15'; gender='FEMALE'; bloodType='B_POS' } 201
$D = $doc.user.id; $P = $pat.user.id
Call POST '/api/auth/signup' @{ firstName='X'; lastName='Y'; email="yasmine.$t@mail.tn"; password='secret123'; role='PATIENT' } 409 | Out-Null
$login = Call POST '/api/auth/login' @{ email="yasmine.$t@mail.tn"; password='secret123' } 200
Call POST '/api/auth/login' @{ email="yasmine.$t@mail.tn"; password='mauvais' } 401 | Out-Null
Call GET '/api/auth/me' $null 200 @{ Authorization = "Bearer $($login.token)" } | Out-Null
$tk = "$($login.token)"; if ($tk.Length -gt 25) { $tk = $tk.Substring(0,25) + "..." }
$out.Add("     keycloakId = $($pat.user.keycloakId)  token JWT = $tk  refreshToken present = $([bool]$login.refreshToken)")
Call GET '/api/users?role=DOCTOR' | Out-Null
Call PUT "/api/users/$P" @{ firstName='Yasmine'; lastName='Gharbi'; phone='+21655333444'; birthDate='2001-03-15'; gender='FEMALE'; bloodType='B_POS' } 200 | Out-Null
# photo de profil (user-service, MySQL)
Upload PUT "/api/users/$P/photo" @("file=@$png;type=image/png") 200
Upload PUT "/api/users/$P/photo" @("file=@$txt;type=text/plain") 400
Call GET "/api/users/$P/photo" | Out-Null
$slot = Call POST "/api/users/$D/availabilities" @{ date='2027-03-10'; startTime='09:00'; endTime='09:30' } 201
Call GET "/api/users/$D/availabilities?onlyFree=true" | Out-Null

# --- 2. appointment-service
$rdv = Call POST '/api/appointments' @{ patientId=$P; doctorId=$D; availabilityId=$slot.id; reason='Consultation peau' } 201
Call POST '/api/appointments' @{ patientId=$P; doctorId=$D; availabilityId=$slot.id; reason='Doublon' } 409 | Out-Null
Call GET "/api/appointments/$($rdv.id)/history" | Out-Null

# --- 3. medical-record-service
$rec = Call POST '/api/medical-records' @{ patientId=$P; bloodPressure='12/8'; antecedents=@('Eczema'); allergies=@('Penicilline') } 201
Call POST "/api/medical-records/$($rec.id)/consultations" @{ appointmentId=$rdv.id; doctorId=$D; date='2027-03-10T09:00:00'; diagnosis='Eczema leger'; notes='Creme 7 jours' } 201 | Out-Null
Call GET "/api/medical-records/$($rec.id)/consultations" | Out-Null

# --- 3b. imagerie (scanner, IRM...) : fichier dans MongoDB GridFS
Upload POST "/api/medical-records/$($rec.id)/images" @("file=@$png;type=image/png", 'type=IRM', 'title=IRM du genou', "doctorId=$D", 'takenAt=2027-03-10') 201
Upload POST "/api/medical-records/$($rec.id)/images" @("file=@$txt;type=text/plain", 'type=IRM', 'title=Mauvais format', "doctorId=$D") 400
$imgs = Call GET "/api/medical-records/$($rec.id)/images"
if ($imgs) {
    Call GET "/api/medical-records/$($rec.id)/images/$($imgs[0].id)/file" | Out-Null
    Call DELETE "/api/medical-records/$($rec.id)/images/$($imgs[0].id)" $null 204 | Out-Null
}

# --- 4. prescription-service
$pr = Call POST '/api/prescriptions' @{ patientId=$P; doctorId=$D; appointmentId=$rdv.id; notes='Eczema'; items=@(@{ medicationName='Creme cortisone'; dosage='2 fois par jour'; duration='7 jours' }) } 201
Call GET "/api/prescriptions/$($pr.id)" | Out-Null

# --- 5. billing-service
$inv = Call POST '/api/invoices' @{ patientId=$P; doctorId=$D; appointmentId=$rdv.id } 201
$out.Add("     montant facture (récupéré du médecin par Feign) = $($inv.amount)")
Call POST "/api/invoices/$($inv.id)/pay" @{ method='CARD' } 200 | Out-Null

# --- 6. notification-service
Call POST '/api/notification-templates' @{ code="RDV_CONFIRME_$t"; type='APPOINTMENT_CONFIRMED'; channel='EMAIL'; subject='RDV confirme'; body='Bonjour {nom}, votre RDV du {date} est confirme.' } 201 | Out-Null
$n = Call POST "/api/notification-templates/RDV_CONFIRME_$t/send" @{ recipientId="$P"; recipientEmail="yasmine.$t@mail.tn"; variables=@{ nom='Yasmine'; date='10/03/2027' } } 201
$out.Add("     message genere par le modele = $($n.message)")
Call GET "/api/notifications?recipientId=$P" | Out-Null

# --- 7. form-service
Call POST '/api/forms/patient' @{ patientId=$P; doctorId=$D; appointmentId=$rdv.id; symptoms='Plaques rouges qui grattent'; symptomDuration='2 semaines'; painLevel=3; currentTreatments='Aucun'; allergies='Penicilline'; comments='Pire la nuit' } 201 | Out-Null
Call POST '/api/forms/doctor' @{ doctorId=$D; patientId=$P; appointmentId=$rdv.id; examination='Plaques seches sur les bras'; diagnosis='Eczema atopique'; treatmentPlan='Creme cortisone 7 jours'; recommendations='Eviter les savons parfumes'; followUpRequired=$true; followUpDate='2027-03-24' } 201 | Out-Null
Call POST '/api/forms/patient' @{ patientId=$D; doctorId=$D; symptoms='test' } 404 | Out-Null
Call GET "/api/forms/patient?patientId=$P" | Out-Null

# --- 8. certificate-service : le patient demande, le medecin delivre / refuse
$cr = Call POST '/api/certificates/requests' @{ patientId=$P; doctorId=$D; appointmentId=$rdv.id; type='ARRET_TRAVAIL'; reason='Justificatif pour mon employeur' } 201
Call GET "/api/certificates/requests?doctorId=$D&status=PENDING" | Out-Null
$cert = Call POST "/api/certificates/requests/$($cr.id)/issue" @{ content='Presente un etat de sante necessitant un arret de travail.'; restDays=3; startDate='2027-03-10' } 201
$out.Add("     certificat = $($cert.number) du $($cert.startDate) au $($cert.endDate)")
Call POST "/api/certificates/requests/$($cr.id)/issue" @{ content='Doublon' } 409 | Out-Null
$cr2 = Call POST '/api/certificates/requests' @{ patientId=$P; doctorId=$D; type='APTITUDE_SPORT'; reason='Inscription salle de sport' } 201
Call PATCH "/api/certificates/requests/$($cr2.id)/reject" @{ comment='Consultation necessaire avant le certificat' } 200 | Out-Null
Call GET "/api/certificates?patientId=$P" | Out-Null
Call POST '/api/certificates/requests' @{ patientId=$D; doctorId=$D; type='MEDICAL'; reason='test' } 404 | Out-Null
Call GET "/api/invoices/doctor/$D" | Out-Null

# --- 9. logout : la session Keycloak est fermee, le token ne marche plus
Call POST '/api/auth/logout' @{ refreshToken=$login.refreshToken } 204 | Out-Null
Call GET '/api/auth/me' $null 401 @{ Authorization = "Bearer $($login.token)" } | Out-Null
Call GET "/api/forms/doctor?doctorId=$D" | Out-Null

$out.Add("===== RESULTAT : $ok OK, $ko KO =====")
$out | Out-File -FilePath $log -Encoding utf8
