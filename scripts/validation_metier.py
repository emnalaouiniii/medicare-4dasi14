"""Démo locale ou CI. Les données métier créées sont conservées."""
import argparse
import json
import secrets
import os
import subprocess
import urllib.request
import time
from datetime import date, timedelta
from validation_securite import call, verify

def check(value, label):
    if not value:
        raise RuntimeError(label)

def wait_for_registry(count):
    for _ in range(120):
        try:
            req = urllib.request.Request("http://127.0.0.1:8761/eureka/apps",
                                         headers={"Accept":"application/json"})
            with urllib.request.urlopen(req, timeout=4) as response:
                apps = json.load(response)["applications"]["application"]
            online = {x["instanceId"] for app in apps for x in app["instance"] if x["status"]=="UP"}
            if len(online)==count and "appointment-service:8083" in online and (
                ("appointment-service:8093" in online)==(count==17)):
                time.sleep(12)  # Deux cycles de rafraîchissement du registre.
                return
        except (OSError, KeyError, ValueError):
            pass
        time.sleep(3)
    raise RuntimeError("Eureka incomplet")

def check_failover(port, patient):
    # Cette opération ne doit jamais viser une installation de travail.
    if os.getenv("GITHUB_ACTIONS") != "true":
        raise RuntimeError("Réservé à la CI isolée")
    try:
        subprocess.run(["docker","compose","stop","appointment-2"],check=True)
        wait_for_registry(16)
        for _ in range(4):
            status,_ = call(port,"GET","/appointments",patient)
            check(status==200,"Lecture indisponible après perte de la deuxième instance")
    finally:
        subprocess.run(["docker","compose","start","appointment-2"],check=True)
    wait_for_registry(17)

def check_user_outage(port, patient, booking):
    check(os.getenv("GITHUB_ACTIONS") == "true", "Réservé à la CI isolée")
    # Ce créneau n'existe pas dans la base éphémère du runner.
    invalid = dict(booking, availabilityId=2147483646)
    def probe():
        return call(port, "POST", "/appointments", patient, invalid)[0]
    check(probe() == 404, "Le créneau de contrôle doit être absent")
    try:
        subprocess.run(["docker", "compose", "stop", "user-service", "user-2"], check=True)
        check(probe() == 503, "Appointment doit signaler la panne de User avec HTTP 503")
    finally:
        subprocess.run(["docker", "compose", "start", "user-service", "user-2"], check=True)
    wait_for_registry(17)
    for _ in range(24):
        if probe() == 404:
            return
        time.sleep(5)
    raise RuntimeError("Pas de reprise des appels Feign vers User")

def run(port, new_accounts, isolated):
    def api(method, path, token=None, data=None, expected=(200,201,204)):
        status, raw = call(port, method, path, token, data)
        print(method, path.split("?")[0], status, flush=True)
        if status not in expected and isolated:
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as report:
                report.write(f"Échec de {method} {path.split('?')[0]} — HTTP {status}, attendu {expected}\n")
        check(status in expected, f"{method} {path} : HTTP {status}")
        return json.loads(raw) if raw else {}

    people = {}
    for role, credentials in new_accounts.items():
        fields = dict(firstName="Demo", lastName=role.title(), role=role, **credentials)
        if role == "DOCTOR":
            fields.update(speciality="Medecine generale", consultationFee=60)
        api("POST","/auth/signup",data=fields)
        login = api("POST","/auth/login",data=credentials)
        check(login["user"]["role"] == role,"Rôle inattendu")
        people[role] = login
    verify(port, {role:x["token"] for role,x in people.items()})
    pat, doc = people["PATIENT"]["token"], people["DOCTOR"]["token"]
    pid, did = people["PATIENT"]["user"]["id"], people["DOCTOR"]["user"]["id"]
    check(api("GET","/auth/me",pat)["id"] == pid,"Profil incorrect")
    if isolated:
        # Exécuté uniquement sur les comptes synthétiques de la CI.
        profile = dict(firstName="Demo",lastName="Patient")
        api("PUT",f"/users/{pid}",doc,profile,(403,))
        api("PUT",f"/users/{pid}",pat,profile)
    slot = api("POST",f"/users/{did}/availabilities",doc,
        dict(date=str(date.today()+timedelta(days=7)),startTime="09:00",endTime="09:30"))
    booking = dict(patientId=pid,doctorId=did,availabilityId=slot["id"],reason="Demo AWD")
    a = api("POST","/appointments",pat,booking)
    aid = a["id"]
    context = dict(patientId=pid,doctorId=did,appointmentId=aid)
    api("GET",f"/appointments/{aid}",pat)
    api("PUT",f"/appointments/{aid}",doc,dict(reason="Validation AWD"))
    api("POST","/appointments",pat,booking,(409,))
    form = dict(**context,symptoms="Simulation AWD")
    q = api("POST","/forms/patient",pat,form)
    record = api("POST","/medical-records",doc,dict(patientId=pid,antecedents=[],allergies=[]))
    rxdata = dict(**context,items=[dict(medicationName="Exemple fictif",dosage="Simulation")])
    rx = api("POST","/prescriptions",doc,rxdata)
    invoice = api("POST","/invoices",doc,dict(**context,amount=60))
    bill = "/invoices/"+str(invoice["id"])
    api("PUT",bill,doc,dict(amount=60))
    api("POST",bill+"/pay",pat,dict(method="CASH"))
    api("DELETE",bill,doc,expected=(409,))
    req = api("POST","/certificates/requests",pat,dict(**context,type="PRESENCE",reason="Demo AWD"))
    cert_path = "/certificates/requests/" + str(req["id"])
    edit = dict(type="PRESENCE", reason="Justificatif AWD")
    if isolated:
        api("PUT",cert_path,doc,edit,(403,))
        check(api("PUT",cert_path,pat,edit)["reason"] == edit["reason"], "Motif non modifié")
    cert = api("POST","/certificates/requests/"+str(req["id"])+"/issue",doc,
               dict(content="TEST AWD sans valeur medicale",restDays=0))
    if isolated:
        api("PUT",cert_path,pat,edit,(409,))
    wanted = {"APPOINTMENT_CONFIRMED","PRESCRIPTION_CREATED","PAYMENT_COMPLETED","CERTIFICATE_ISSUED"}
    for _ in range(30):
        notices = api("GET","/notifications?recipientId="+str(pid),pat)
        if wanted <= {x["type"] for x in notices}:
            break
        time.sleep(2)
    for kind in sorted(wanted):
        check(sum(x["type"]==kind for x in notices)==1,"Notification manquante ou dupliquee : "+kind)
        print(kind,"OK")
    if isolated:
        check_failover(port,pat)
        check_user_outage(port,pat,booking)
        # Écritures supplémentaires uniquement sur des objets créés par ce test.
        for base, item, token, body in [
            ("/forms/patient/",q,pat,form),
            ("/medical-records/",record,doc,dict(antecedents=[],allergies=[])),
            ("/prescriptions/",rx,doc,rxdata)]:
            path = base+str(item["id"])
            api("GET",path,token)
            api("PUT",path,token,body)
            api("DELETE",path,token)
        msg = dict(recipientId=str(pid),type="OTHER",channel="IN_APP",subject="AWD",message="Test")
        note = api("POST","/notifications",doc,msg)
        path = "/notifications/"+note["id"]
        api("GET",path,pat)
        api("PUT",path,doc,msg)
        api("DELETE",path,pat)
        path = "/certificates/"+str(cert["id"])
        api("GET",path,pat)
        api("DELETE",path,doc)
        api("DELETE",f"/appointments/{aid}",doc)
        # Une facture payée est conservée. Tester la suppression sur une facture impayée.
        slot2 = api("POST",f"/users/{did}/availabilities",doc,
            dict(date=str(date.today()+timedelta(days=8)),startTime="09:00",endTime="09:30"))
        a2 = api("POST","/appointments",pat,dict(booking,availabilityId=slot2["id"]))
        second = api("POST","/invoices",doc,dict(context,appointmentId=a2["id"],amount=60))
        api("DELETE","/invoices/"+str(second["id"]),doc)
        api("DELETE",f"/users/{pid}",pat)
        api("DELETE",f"/users/{did}",doc)

if __name__ == "__main__":
    args=argparse.ArgumentParser()
    args.add_argument("--creer-demo",action="store_true",required=True)
    args.add_argument("--ci-isolee",action="store_true")
    options=args.parse_args()
    if options.ci_isolee:
        check(os.getenv("GITHUB_ACTIONS")=="true","Réservé à la CI isolée")
        wait_for_registry(17)
    suffix=secrets.token_hex(5)
    accounts={role:dict(email=f"awd-{role.lower()}-{suffix}@example.test",
                        password=secrets.token_urlsafe(18)) for role in ("PATIENT","DOCTOR")}
    if not options.ci_isolee:
        import getpass
        for role,account in accounts.items():
            print(role,account["email"])
            account["password"]=getpass.getpass("Nouveau mot de passe fictif (12 caracteres minimum) : ")
            check(len(account["password"]) >= 12,"Choisir au moins 12 caracteres")
    run(5000,accounts,options.ci_isolee)
