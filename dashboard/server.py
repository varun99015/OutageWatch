"""Local-only OutageWatch dashboard and Docker Compose controller."""

from __future__ import annotations

import json
import subprocess
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit


ROOT = Path(__file__).resolve().parent.parent
DASHBOARD = Path(__file__).resolve().parent
HOST = "127.0.0.1"
PORT = 8765
ALLOWED_HOSTS = {f"127.0.0.1:{PORT}", f"localhost:{PORT}"}
ALLOWED_ORIGINS = {f"http://{host}" for host in ALLOWED_HOSTS}
COMPOSE_LOCK = threading.Lock()

SERVICES = {
    "api-gateway": {
        "name": "API Gateway",
        "group": "application",
        "port": "8080",
        "dependsOn": ["subscriber-service", "report-service", "insights-service"],
    },
    "subscriber-service": {
        "name": "Subscriber Service",
        "group": "application",
        "port": "8081",
        "dependsOn": ["postgres", "rabbitmq"],
    },
    "report-service": {
        "name": "Report Service",
        "group": "application",
        "port": "8082",
        "dependsOn": ["subscriber-service", "postgres", "rabbitmq"],
    },
    "insights-service": {
        "name": "Insights Service",
        "group": "application",
        "port": "8083",
        "dependsOn": ["postgres", "rabbitmq"],
    },
    "rabbitmq": {
        "name": "RabbitMQ",
        "group": "infrastructure",
        "port": "5672 / 15672",
        "dependsOn": [],
    },
    "postgres": {
        "name": "PostgreSQL",
        "group": "infrastructure",
        "port": "5432",
        "dependsOn": [],
    },
}


def build_compose_command(service_id: str, action: str) -> list[str]:
    """Build a Docker command using only fixed, allowlisted Compose services."""
    if service_id not in SERVICES:
        raise ValueError("Unknown service")
    if action == "stop":
        return ["docker", "compose", "stop", service_id]
    if action == "start":
        return ["docker", "compose", "up", "-d", "--no-deps", service_id]
    raise ValueError("Action must be start or stop")


def parse_compose_state(output: str) -> dict[str, dict[str, str]]:
    """Parse Compose's JSON array or newline-delimited JSON output."""
    if not output.strip():
        return {}

    try:
        parsed = json.loads(output)
        records = parsed if isinstance(parsed, list) else [parsed]
    except json.JSONDecodeError:
        try:
            records = [json.loads(line) for line in output.splitlines() if line.strip()]
        except json.JSONDecodeError as error:
            raise ValueError("Docker Compose returned invalid JSON status") from error

    states = {}
    for record in records:
        if not isinstance(record, dict):
            raise ValueError("Docker Compose returned an invalid service record")
        service_id = record.get("Service")
        if service_id in SERVICES:
            states[service_id] = {
                "state": str(record.get("State", "")).lower(),
                "health": str(record.get("Health", "")).lower(),
                "container": str(record.get("Name", "")),
            }
    return states


def service_status(raw_state: dict[str, str] | None) -> str:
    if raw_state is None:
        return "not-created"

    state = raw_state["state"]
    health = raw_state["health"]
    if state == "running":
        if health == "unhealthy":
            return "unhealthy"
        if health == "starting":
            return "starting"
        return "running"
    if state in {"exited", "stopped", "created"}:
        return "stopped"
    if state in {"restarting", "paused"}:
        return state
    return "unknown"


def read_services() -> list[dict[str, object]]:
    command = ["docker", "compose", "ps", "--all", "--format", "json"]
    try:
        with COMPOSE_LOCK:
            result = subprocess.run(
                command,
                cwd=ROOT,
                check=False,
                capture_output=True,
                text=True,
                timeout=15,
            )
    except (OSError, subprocess.TimeoutExpired) as error:
        raise RuntimeError(f"Unable to read Docker Compose status: {error}") from error

    if result.returncode:
        message = result.stderr.strip() or "Docker Compose status command failed"
        raise RuntimeError(message[:500])

    try:
        states = parse_compose_state(result.stdout)
    except ValueError as error:
        raise RuntimeError(str(error)) from error
    services = []
    for service_id, details in SERVICES.items():
        raw_state = states.get(service_id)
        services.append(
            {
                "id": service_id,
                **details,
                "status": service_status(raw_state),
                "container": raw_state["container"] if raw_state else "",
            }
        )
    return services


def run_action(service_id: str, action: str) -> None:
    command = build_compose_command(service_id, action)
    try:
        with COMPOSE_LOCK:
            result = subprocess.run(
                command,
                cwd=ROOT,
                check=False,
                capture_output=True,
                text=True,
                timeout=45,
            )
    except (OSError, subprocess.TimeoutExpired) as error:
        raise RuntimeError(f"Unable to {action} {service_id}: {error}") from error

    if result.returncode:
        message = result.stderr.strip() or result.stdout.strip()
        raise RuntimeError(message[:500] or f"Docker Compose could not {action} {service_id}")


class DashboardHandler(BaseHTTPRequestHandler):
    server_version = "OutageWatchDashboard/1.0"

    def _send(self, status: int, content_type: str, body: bytes) -> None:
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Referrer-Policy", "no-referrer")
        self.send_header(
            "Content-Security-Policy",
            "default-src 'self'; style-src 'self' 'unsafe-inline'; "
            "script-src 'self' 'unsafe-inline'; connect-src 'self'; "
            "img-src 'self' data:; base-uri 'none'; frame-ancestors 'none'",
        )
        self.end_headers()
        try:
            self.wfile.write(body)
        except (BrokenPipeError, ConnectionAbortedError, ConnectionResetError):
            pass

    def _send_json(self, status: int, payload: dict[str, object]) -> None:
        body = json.dumps(payload).encode("utf-8")
        self._send(status, "application/json; charset=utf-8", body)

    def _local_request(self) -> bool:
        return self.headers.get("Host", "") in ALLOWED_HOSTS

    def do_GET(self) -> None:
        if not self._local_request():
            self._send_json(403, {"error": "Local dashboard access only"})
            return

        route = urlsplit(self.path).path
        if route == "/api/services":
            try:
                self._send_json(200, {"services": read_services()})
            except RuntimeError as error:
                self._send_json(503, {"error": str(error)})
            return

        if route in {"/", "/index.html"}:
            try:
                body = (DASHBOARD / "index.html").read_bytes()
            except OSError as error:
                self._send_json(500, {"error": f"Unable to read dashboard: {error}"})
                return
            self._send(200, "text/html; charset=utf-8", body)
            return

        self._send_json(404, {"error": "Not found"})

    def do_POST(self) -> None:
        if not self._local_request():
            self._send_json(403, {"error": "Local dashboard access only"})
            return
        if self.headers.get("Origin") not in ALLOWED_ORIGINS:
            self._send_json(403, {"error": "A same-origin request is required"})
            return

        route_parts = urlsplit(self.path).path.strip("/").split("/")
        if len(route_parts) != 4 or route_parts[:2] != ["api", "services"]:
            self._send_json(404, {"error": "Not found"})
            return

        service_id, action = route_parts[2], route_parts[3]
        try:
            content_length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            self._send_json(400, {"error": "Invalid Content-Length"})
            return
        if content_length < 0:
            self._send_json(400, {"error": "Invalid Content-Length"})
            return
        if content_length > 1024:
            self._send_json(413, {"error": "Request body is too large"})
            return

        try:
            body = self.rfile.read(content_length)
            payload = json.loads(body or b"{}")
            if payload != {"action": action}:
                raise ValueError("Request body must match the requested action")
            run_action(service_id, action)
        except (json.JSONDecodeError, ValueError) as error:
            self._send_json(400, {"error": str(error)})
            return
        except RuntimeError as error:
            self._send_json(502, {"error": str(error)})
            return

        self._send_json(200, {"message": f"{service_id} {action} command completed"})

    def log_message(self, format: str, *args: object) -> None:
        print(f"[dashboard] {self.address_string()} - {format % args}")


if __name__ == "__main__":
    print(f"OutageWatch dashboard: http://{HOST}:{PORT}")
    print("Docker Compose controls are restricted to this machine.")
    ThreadingHTTPServer((HOST, PORT), DashboardHandler).serve_forever()
