"""Tests locaux des huit services. Aucune operation metier valide ne sera envoyee."""
import argparse, json, getpass
from http.client import HTTPConnection

CASES = [
    ("user", "POST", "/users/1/availabilities", "DOCTOR"),
    ("appointment", "POST", "/appointments", "PATIENT"),
    ("medical-record", "POST", "/medical-records/1/consultations", "DOCTOR"),
    ("prescription", "POST", "/prescriptions", "DOCTOR"),
    ("billing", "POST", "/invoices", "DOCTOR"),
    ("notification", "GET", "/notification-templates", "DOCTOR"),
    ("form", "POST", "/forms/doctor", "DOCTOR"),
    ("certificate", "POST", "/certificates/requests", "PATIENT"),
]

def call(port, method, path, token=None, body=None):
    conn = HTTPConnection("127.0.0.1", port, timeout=30)
    headers = {"Content-Type":"application/json", "Accept":"application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    try:
        conn.request(method, "/api"+path, json.dumps(body) if body is not None else None, headers)
        response = conn.getresponse()
        return response.status, response.read()
    finally:
        conn.close()

def verify(port, tokens):
    reads = dict(user="/users", appointment="/appointments", prescription="/prescriptions",
                 billing="/invoices", notification="/notification-templates", form="/forms/doctor",
                 certificate="/certificates/requests")
    reads["medical-record"] = "/medical-records"
    failed = []
    print("Service | sans jeton | mauvais role | bon role (POST sans corps = 400 ou GET = 200)")
    for name, method, path, role in CASES:
        other = "DOCTOR" if role == "PATIENT" else "PATIENT"
        codes = [call(port, method, path, t)[0] for t in [None,tokens[other],tokens[role]]]
        ok = call(port, "GET", reads[name], tokens[role])[0]
        print(name, *codes, "GET", ok, flush=True)
        if ok != 200:
            failed.append(name + " GET")
        if codes != [401,403,400 if method=="POST" else 200]:
            failed.append(name)
    if failed:
        raise SystemExit("A verifier : " + ", ".join(failed))

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--port",type=int,default=5000)
    port = parser.parse_args().port
    tokens = {}
    for role in ("PATIENT","DOCTOR"):
        email = input(role+" email : ")
        password = getpass.getpass("Mot de passe : ")
        code, data = call(port,"POST","/auth/login",body=dict(email=email,password=password))
        if code != 200 or json.loads(data)["user"]["role"] != role:
            raise SystemExit("Connexion ou role incorrect : "+role)
        tokens[role] = json.loads(data)["token"]
    verify(port,tokens)
