"""
Avvia un server HTTPS locale per testare phone_trickler.html direttamente su Chrome del Redmi Note 7
via Wi-Fi (necessario perche' Chrome Android abilita fotocamera e vibrazione solo su HTTPS o localhost).
"""

import http.server
import os
import socket
import ssl
import subprocess

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
CERT_FILE = os.path.join(BASE_DIR, "local_cert.pem")
KEY_FILE = os.path.join(BASE_DIR, "local_key.pem")
PORT = 8443


def get_lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except Exception:
        return "127.0.0.1"
    finally:
        s.close()


def ensure_cert(lan_ip):
    if os.path.exists(CERT_FILE) and os.path.exists(KEY_FILE):
        return
    openssl = r"C:\Program Files\Git\usr\bin\openssl.exe"
    if not os.path.exists(openssl):
        openssl = "openssl"
    cmd = [
        openssl, "req", "-x509", "-newkey", "rsa:2048", "-nodes",
        "-keyout", KEY_FILE, "-out", CERT_FILE, "-days", "365",
        "-subj", f"/CN={lan_ip}",
        "-addext", f"subjectAltName=IP:{lan_ip},IP:127.0.0.1,DNS:localhost",
    ]
    subprocess.run(cmd, check=True)


def main():
    os.chdir(BASE_DIR)
    lan_ip = get_lan_ip()
    ensure_cert(lan_ip)

    handler = http.server.SimpleHTTPRequestHandler
    httpd = http.server.ThreadingHTTPServer(("0.0.0.0", PORT), handler)
    ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    ctx.load_cert_chain(certfile=CERT_FILE, keyfile=KEY_FILE)
    httpd.socket = ctx.wrap_socket(httpd.socket, server_side=True)

    print(f"Server HTTPS attivo su:")
    print(f"  -> https://{lan_ip}:{PORT}/phone_trickler.html")
    print(f"  -> https://localhost:{PORT}/phone_trickler.html")
    httpd.serve_forever()


if __name__ == "__main__":
    main()
