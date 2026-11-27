import getpass
import json
import sys
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


BASE_URL = "https://bodriopopcorn.com"


def request(base_url, path, token=None, body=None, method=None):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")
    req = Request(base_url + path, data=data, headers=headers, method=method)
    with urlopen(req, timeout=20) as response:
        payload = response.read()
        return json.loads(payload) if payload else None


def sync(base_url, token):
    page = 0
    processed = 0
    failed = []
    while True:
        results = request(base_url, f"/api/titles?page={page}&size=100&sort=id,asc", token)
        for title in results["content"]:
            media_type, tmdb_id = title["tmdbMediaType"], title["tmdbId"]
            if not media_type or not tmdb_id:
                continue
            try:
                request(base_url, f"/api/tmdb/{media_type}/{tmdb_id}/metadata", token, method="POST")
                processed += 1
            except HTTPError as error:
                failed.append((media_type, tmdb_id, error.code))
            except (URLError, TimeoutError):
                failed.append((media_type, tmdb_id, "error de conexión"))
        page += 1
        if page >= results["totalPages"]:
            return processed, failed


def main():
    print(f"Se completarán datos vacíos de títulos vinculados en {BASE_URL}.")
    if input("Escribe SI para continuar: ").strip() != "SI":
        print("Operación cancelada.")
        return 0
    email = input("Correo de administrador: ").strip()
    password = getpass.getpass("Contraseña: ")
    try:
        auth = request(BASE_URL, "/api/auth/login", body={"email": email, "password": password})
        processed, failed = sync(BASE_URL, auth["accessToken"])
    except HTTPError as error:
        print(f"No se pudo completar la operación (HTTP {error.code}).", file=sys.stderr)
        return 1
    except (URLError, TimeoutError):
        print("No se pudo conectar con el servidor.", file=sys.stderr)
        return 1

    print(f"Títulos vinculados procesados: {processed}. Errores: {len(failed)}.")
    for media_type, tmdb_id, error in failed:
        print(f"  {media_type}/{tmdb_id}: {error}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
