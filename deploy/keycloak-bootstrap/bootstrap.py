import json
import os
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode, quote
from urllib.request import Request, urlopen


base_url = os.environ["KEYCLOAK_URL"].rstrip("/")
realm = os.environ["KEYCLOAK_REALM"]
admin_username = os.environ["KEYCLOAK_ADMIN_USERNAME"]
admin_password = os.environ["KEYCLOAK_ADMIN_PASSWORD"]
client_id = os.environ["KEYCLOAK_CLIENT_ID"]
client_secret = os.environ["KEYCLOAK_CLIENT_SECRET"]
initial_admin_email = os.environ["INITIAL_ADMIN_EMAIL"]
initial_admin_password = os.environ["INITIAL_ADMIN_PASSWORD"]
smtp_host = os.environ.get("KEYCLOAK_SMTP_HOST", "").strip()
smtp_port = os.environ.get("KEYCLOAK_SMTP_PORT", "587").strip()
smtp_from = os.environ.get("KEYCLOAK_SMTP_FROM", "").strip()
smtp_from_display_name = os.environ.get("KEYCLOAK_SMTP_FROM_DISPLAY_NAME", "Velocity").strip()
smtp_user = os.environ.get("KEYCLOAK_SMTP_USER", "").strip()
smtp_password = os.environ.get("KEYCLOAK_SMTP_PASSWORD", "")
smtp_auth = os.environ.get("KEYCLOAK_SMTP_AUTH", "true").strip().lower()
smtp_starttls = os.environ.get("KEYCLOAK_SMTP_STARTTLS", "true").strip().lower()
smtp_ssl = os.environ.get("KEYCLOAK_SMTP_SSL", "false").strip().lower()


def request(method, url, token=None, body=None, form=None):
    headers = {}
    data = None
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode()
    elif form is not None:
        headers["Content-Type"] = "application/x-www-form-urlencoded"
        data = urlencode(form).encode()

    req = Request(url, data=data, headers=headers, method=method)
    try:
        with urlopen(req, timeout=15) as response:
            response_body = response.read()
            return json.loads(response_body) if response_body else None
    except HTTPError as error:
        details = error.read().decode(errors="replace")
        raise RuntimeError(f"Keycloak {method} {url} failed with HTTP {error.code}: {details}") from error
    except URLError as error:
        raise RuntimeError(f"Keycloak {method} {url} failed: {error.reason}") from error


def get_admin_token():
    response = request(
        "POST",
        f"{base_url}/realms/master/protocol/openid-connect/token",
        form={
            "grant_type": "password",
            "client_id": "admin-cli",
            "username": admin_username,
            "password": admin_password,
        },
    )
    return response["access_token"]


def admin_api(token, method, path, body=None):
    return request(method, f"{base_url}/admin/realms/{quote(realm, safe='')}/{path}", token, body)


def find_client(token, client_name):
    clients = admin_api(token, "GET", f"clients?clientId={quote(client_name, safe='')}")
    return next((client for client in clients if client.get("clientId") == client_name), None)


def ensure_client_configuration(token):
    client = find_client(token, client_id)
    if client is None:
        raise RuntimeError(f"Imported client {client_id!r} was not found in realm {realm!r}.")

    client["secret"] = client_secret
    client["directAccessGrantsEnabled"] = True
    client["standardFlowEnabled"] = False
    admin_api(token, "PUT", f"clients/{quote(client['id'], safe='')}", client)

    scopes = admin_api(token, "GET", "client-scopes")
    admin_scope = next((scope for scope in scopes if scope.get("name") == "kc-admin-api"), None)
    if admin_scope is None:
        raise RuntimeError("The required Keycloak client scope 'kc-admin-api' was not found.")

    default_scopes = admin_api(token, "GET", f"clients/{quote(client['id'], safe='')}/default-client-scopes")
    if not any(scope.get("id") == admin_scope["id"] for scope in default_scopes):
        admin_api(
            token,
            "PUT",
            f"clients/{quote(client['id'], safe='')}/default-client-scopes/{quote(admin_scope['id'], safe='')}",
        )

    if not client.get("serviceAccountsEnabled"):
        raise RuntimeError(f"Client {client_id!r} does not have service accounts enabled.")

    service_account = admin_api(token, "GET", f"clients/{quote(client['id'], safe='')}/service-account-user")
    management_client = find_client(token, "realm-management")
    if management_client is None:
        raise RuntimeError("Keycloak realm-management client was not found.")
    manage_users_role = admin_api(
        token,
        "GET",
        f"clients/{quote(management_client['id'], safe='')}/roles/manage-users",
    )
    mappings_path = (
        f"users/{quote(service_account['id'], safe='')}/role-mappings/clients/"
        f"{quote(management_client['id'], safe='')}"
    )
    assigned_roles = admin_api(token, "GET", mappings_path)
    if not any(role.get("name") == "manage-users" for role in assigned_roles):
        admin_api(token, "POST", mappings_path, [manage_users_role])


def ensure_initial_admin(token):
    matches = admin_api(token, "GET", f"users?username={quote(initial_admin_email, safe='')}&exact=true")
    user = next((item for item in matches if item.get("username") == initial_admin_email), None)
    if user is None:
        admin_api(
            token,
            "POST",
            "users",
            {
                "username": initial_admin_email,
                "email": initial_admin_email,
                "enabled": True,
                "emailVerified": True,
                "firstName": "Administrador",
                "lastName": "Inicial",
                "requiredActions": [],
                "credentials": [{"type": "password", "value": initial_admin_password, "temporary": False}],
            },
        )
        matches = admin_api(token, "GET", f"users?username={quote(initial_admin_email, safe='')}&exact=true")
        user = next((item for item in matches if item.get("username") == initial_admin_email), None)
        if user is None:
            raise RuntimeError(f"Could not find the created administrator {initial_admin_email!r}.")
    else:
        user["email"] = initial_admin_email
        user["enabled"] = True
        user["emailVerified"] = True
        user["firstName"] = "Administrador"
        user["lastName"] = "Inicial"
        user["requiredActions"] = []
        admin_api(token, "PUT", f"users/{quote(user['id'], safe='')}", user)

    roles = admin_api(token, "GET", "roles")
    admin_role = next((role for role in roles if role.get("name") == "ADMIN"), None)
    if admin_role is None:
        raise RuntimeError("The required realm role 'ADMIN' was not found.")
    role_path = f"users/{quote(user['id'], safe='')}/role-mappings/realm"
    assigned_roles = admin_api(token, "GET", role_path)
    if not any(role.get("name") == "ADMIN" for role in assigned_roles):
        admin_api(token, "POST", role_path, [admin_role])


def ensure_smtp_configuration(token):
    if not smtp_host or not smtp_from:
        return
    current = admin_api(token, "GET", "")
    current["smtpServer"] = {
        "host": smtp_host,
        "port": smtp_port,
        "from": smtp_from,
        "fromDisplayName": smtp_from_display_name,
        "auth": "true" if smtp_auth == "true" else "false",
        "starttls": "true" if smtp_starttls == "true" else "false",
        "ssl": "true" if smtp_ssl == "true" else "false",
    }
    if smtp_user:
        current["smtpServer"]["user"] = smtp_user
    if smtp_password:
        current["smtpServer"]["password"] = smtp_password
    admin_api(token, "PUT", "", current)


def main():
    try:
        os.remove("/tmp/bootstrap-complete")
    except FileNotFoundError:
        pass

    ready_url = f"{base_url.replace(':8080', ':9000')}/health/ready"
    deadline = time.monotonic() + 300
    while time.monotonic() < deadline:
        try:
            with urlopen(ready_url, timeout=5) as response:
                if response.status == 200:
                    break
        except (HTTPError, URLError):
            time.sleep(3)
    else:
        raise RuntimeError("Keycloak did not become ready within 5 minutes.")

    token = get_admin_token()
    ensure_client_configuration(token)
    ensure_initial_admin(token)
    ensure_smtp_configuration(token)
    with open("/tmp/bootstrap-complete", "w", encoding="utf-8") as marker:
        marker.write("ok")
    print(f"Keycloak bootstrap complete for realm {realm!r}.")
    while True:
        time.sleep(3600)


if __name__ == "__main__":
    main()
