#!/usr/bin/env python3
"""Collect local Chat/vLLM connection hints without changing services."""

import argparse
import datetime
import json
import os
from pathlib import Path
import re
import shutil
import socket
import subprocess
import sys
import time


SENSITIVE_WORDS = r"key|secret|token|password|passwd|credential|auth|cookie|passphrase"
SECRET_NAME = re.compile(SENSITIVE_WORDS, re.I)
SECRET_FIELD = r"[\w.-]*(?:" + SENSITIVE_WORDS + r")[\w.-]*"
RELATED = re.compile(
    r"vllm|(?:^|[/\s_.-])chat(?:[/\s_.-]|$)|llm|openai|inference|"
    r"text.generation|litellm|fastchat|gradio|streamlit", re.I
)
SERVER = re.compile(r"python|uvicorn|gunicorn|node|java|nginx|caddy|traefik", re.I)
ENV_NAME = re.compile(
    r"vllm|llm|openai|model|endpoint|base_?url|api_?(?:url|base|host|port)|"
    r"chat|upstream|proxy|^(?:host|port|bind|listen|http_port|server_port)$", re.I
)
HINT = re.compile(
    r"vllm|llm|openai|model|endpoint|base[_-]?url|api[_-]?(?:url|base|host|port)|"
    r"https?://|proxy_pass|upstream|listen|server_name|ports\s*:|"
    r"(?:^|[\s\"'])port[\s\"':=]|--(?:host|port)|bind\s*[=:]", re.I
)
SKIP_DIRS = {
    ".git", ".cache", "node_modules", "venv", ".venv", "__pycache__",
    "site-packages", "models", "checkpoints", "logs", "uploads", "data",
    "huggingface", "tokenizers", "target", "dist", "build", ".local",
}
MAX_FILE_BYTES = 512 * 1024


def redact(text):
    # Mask URL credentials, credential assignments, headers, CLI flags and token forms.
    text = re.sub(r"(?i)(https?://)[^\s/@]+@", r"\1[REDACTED]@", str(text))
    text = re.sub(r"(?i)\b(Bearer|Basic)\s+[^\s\"',;]+", r"\1 [REDACTED]", text)
    text = re.sub(
        r"(?i)([\"']?" + SECRET_FIELD + r"[\"']?\s*[:=]\s*)"
        r"(?:\"[^\"\n]*\"|'[^'\n]*'|[^\s,;&}\n]+)",
        lambda m: m.group(1) + "[REDACTED]", text,
    )
    text = re.sub(
        r"(?i)((?:--[\w.-]*(?:" + SENSITIVE_WORDS + r")"
        r"[\w.-]*)\s+)(.*?)(?=\s+--[\w-]|\n|$)",
        lambda m: m.group(1) + "[REDACTED]", text,
    )
    text = re.sub(r"\b(?:sk-[A-Za-z0-9_-]{8,}|hf_[A-Za-z0-9]{8,})\b", "[REDACTED]", text)
    text = re.sub(r"\beyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\b", "[REDACTED]", text)
    return text


def safe_argv(args):
    result = []
    hiding = False
    for arg in args:
        if arg.startswith("-"):
            hiding = False
        if hiding:
            result.append("[REDACTED]")
            continue
        if arg.startswith("-") and SECRET_NAME.search(arg) and "=" not in arg:
            hiding = True
        result.append(redact(arg))
    return " ".join(result)


def useful_env(items):
    result = []
    for item in items:
        key, sep, value = item.partition("=")
        if sep and ENV_NAME.search(key):
            result.append(key + "=" + ("[REDACTED]" if SECRET_NAME.search(key) else redact(value)))
    return sorted(result)


def run(args, timeout=10):
    if not shutil.which(args[0]):
        return 127, "Unavailable: " + args[0]
    try:
        proc = subprocess.run(
            args, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
            timeout=timeout, text=True, encoding="utf-8", errors="replace",
            env=dict(os.environ, LC_ALL="C", SYSTEMD_PAGER="cat"),
        )
        return proc.returncode, (proc.stdout + proc.stderr)[:150000]
    except (OSError, subprocess.TimeoutExpired) as exc:
        return 1, str(exc)


def read_text(path):
    try:
        with open(str(path), "rb") as stream:
            return stream.read(MAX_FILE_BYTES).decode("utf-8", "replace")
    except OSError:
        return ""


def config_candidate(name):
    lower = name.lower()
    return (
        lower == ".env" or lower.startswith(".env.") or lower.endswith(".env")
        or lower in {"dockerfile", "caddyfile", "config", "settings", "environment"}
        or lower.endswith((".yaml", ".yml", ".toml", ".ini", ".conf", ".properties", ".service", ".sh"))
        or (lower.endswith((".py", ".js", ".ts", ".json")) and re.search(
            r"config|setting|server|chat|vllm|main|app|package", lower
        ))
    )


def config_hints(path):
    try:
        if not path.is_file() or path.stat().st_size > MAX_FILE_BYTES:
            return []
    except OSError:
        return []
    hints = []
    lines = read_text(path).splitlines()
    in_private_key = False
    for number, line in enumerate(lines, 1):
        if "-----BEGIN " in line:
            in_private_key = True
        if in_private_key:
            if "-----END " in line:
                in_private_key = False
            continue
        if HINT.search(line):
            if SECRET_NAME.search(line):
                hints.append("%d: [credential-related line omitted]" % number)
            else:
                hints.append("%d: %s" % (number, redact(line.strip())[:1200]))
        if len(hints) >= 50:
            hints.append("[per-file limit reached]")
            break
    return hints


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", action="append", default=[], help="Additional application/config directory (repeatable)")
    parser.add_argument("--pid", action="append", type=int, default=[], help="Include a specific Chat/vLLM PID")
    parser.add_argument("--service", action="append", default=[], help="Include a systemd service name")
    parser.add_argument("--container", action="append", default=[], help="Include a Docker container name")
    parser.add_argument("--output", help="New report path; existing files are never overwritten")
    args = parser.parse_args()
    if not sys.platform.startswith("linux"):
        parser.error("Run this script on the Ubuntu/Linux server.")

    report = [
        "Chat / vLLM local connection discovery",
        "Time: " + datetime.datetime.now().astimezone().isoformat(timespec="seconds"),
        "Host: " + socket.gethostname(),
        "Root privileges: " + str(os.geteuid() == 0),
        "No services changed. No internet/API requests. No logs or chat/database contents collected.",
        "Heuristic discovery: findings are candidates, not a verified live connection.",
        "Known credential fields masked; review the report before sharing.",
    ]

    def section(name, body):
        report.extend(["", "=== " + name + " ==="])
        report.extend(body if isinstance(body, list) else [body])

    print("Collecting listeners and processes...", flush=True)
    code, listeners = run(["ss", "-lntp"])
    section("TCP listeners (all ports; process details may require sudo)", listeners)
    listening_pids = set(int(n) for n in re.findall(r"pid=(\d+)", listeners))
    roots = [(Path(root).expanduser(), 4) for root in args.root]
    roots += [(Path(root), 3) for root in (
        "/opt", "/srv", "/home/devllm", "/etc/nginx/conf.d", "/etc/nginx/sites-enabled",
        "/etc/supervisor/conf.d",
    )]
    explicit_files = set()
    selected = []
    for entry in sorted(Path("/proc").iterdir(), key=lambda p: int(p.name) if p.name.isdigit() else -1):
        if not entry.name.isdigit():
            continue
        pid = int(entry.name)
        argv = read_text(entry / "cmdline").strip("\x00").split("\x00")
        command = " ".join(argv)
        if not command or pid == os.getpid() or "collect_chat_vllm_info.py" in command:
            continue
        if not (pid in args.pid or RELATED.search(command) or (pid in listening_pids and SERVER.search(command))):
            continue
        selected.append(pid)
        if len(selected) > 50:
            section("Process limit", "Only the first 50 candidates were collected; use --pid for a targeted run.")
            break
        try:
            cwd = (entry / "cwd").resolve(strict=True)
        except OSError:
            cwd = None
        body = ["Command: " + safe_argv(argv), "Working directory: " + str(cwd)]
        body += useful_env(read_text(entry / "environ").split("\x00"))
        body += ["Cgroup: " + read_text(entry / "cgroup").strip()]
        section("Candidate process PID " + str(pid), body)
        if cwd and str(cwd) not in {"/", "/root", "/home", "/usr", "/usr/bin", "/bin"}:
            roots.append((cwd, 2))
        for arg in argv:
            path = Path(arg)
            if path.is_absolute() and config_candidate(path.name):
                explicit_files.add(path)
    if not selected:
        section("Processes", "No candidate found. Try sudo, --pid PID or --root /actual/app/path.")

    print("Collecting systemd and Docker metadata...", flush=True)
    code, listing = run(["systemctl", "list-units", "--type=service", "--all", "--no-legend", "--no-pager", "--plain"])
    services = set(args.service)
    if code == 0:
        services.update(line.split()[0] for line in listing.splitlines() if line.split() and RELATED.search(line))
    else:
        section("systemd availability", listing)
    for service in sorted(services)[:30]:
        _, details = run([
            "systemctl", "show", "--no-pager", "--", service,
        ])
        kept = []
        properties = {"Id", "ActiveState", "SubState", "MainPID", "User", "WorkingDirectory", "ExecStart", "FragmentPath", "DropInPaths", "EnvironmentFiles"}
        for line in details.splitlines():
            key, _, value = line.partition("=")
            if key in properties:
                kept.append(line)
            if key == "Environment":
                # Process environments above are parsed as NUL-separated data instead.
                continue
            if key in {"FragmentPath", "DropInPaths", "EnvironmentFiles"}:
                for name in re.findall(r"/[^\s;()]+", value):
                    explicit_files.add(Path(name))
            if key == "WorkingDirectory" and value.startswith("/") and value != "/":
                roots.append((Path(value), 2))
        section("systemd " + service, kept or details[:1000])

    code, listing = run(["docker", "ps", "-a", "--format", "{{.Names}}\t{{.Image}}\t{{.Ports}}"])
    section("Docker inventory", listing)
    container_names = set(args.container)
    if code == 0:
        container_names.update(line.split("\t")[0] for line in listing.splitlines())
    for name in sorted(container_names)[:40]:
        code, data = run(["docker", "inspect", name])
        if code:
            if name in args.container:
                section("Docker " + name, data)
            continue
        try:
            obj = json.loads(data)[0]
        except (ValueError, IndexError, KeyError):
            section("Docker " + name, "Could not parse inspection output.")
            continue
        config = obj.get("Config") or {}
        envs = useful_env(config.get("Env") or [])
        argv = [obj.get("Path") or ""] + (obj.get("Args") or [])
        if not (name in args.container or RELATED.search(name + " " + config.get("Image", "") + " " + " ".join(argv)) or envs):
            continue
        mounts = obj.get("Mounts") or []
        section("Candidate Docker container " + name, [
            "Image: " + config.get("Image", ""),
            "Command: " + safe_argv(argv),
            "State: " + str((obj.get("State") or {}).get("Status")),
            "Working directory: " + str(config.get("WorkingDir")),
            "Network mode: " + str((obj.get("HostConfig") or {}).get("NetworkMode")),
            "Port bindings: " + json.dumps((obj.get("HostConfig") or {}).get("PortBindings")),
            "Networks: " + json.dumps((obj.get("NetworkSettings") or {}).get("Networks")),
            "Mounts: " + json.dumps(mounts),
        ] + envs)
        for mount in mounts:
            if mount.get("Type") == "bind":
                path = Path(mount.get("Source", "/"))
                if path.is_file():
                    explicit_files.add(path)
                elif path.is_dir() and str(path) not in {"/", "/home", "/etc", "/var", "/root"} and path.name.lower() not in SKIP_DIRS:
                    roots.append((path, 2))

    print("Scanning bounded configuration directories...", flush=True)
    candidates = set(explicit_files)
    scanned = set()
    walked = 0
    deadline = time.monotonic() + 30
    for root, max_depth in roots:
        if not root.is_dir():
            continue
        for directory, dirs, files in os.walk(str(root), followlinks=False):
            walked += 1
            if walked > 4000 or time.monotonic() > deadline:
                break
            current = Path(directory)
            depth = len(current.relative_to(root).parts)
            dirs[:] = sorted(d for d in dirs if d.lower() not in SKIP_DIRS and not d.startswith(".")) if depth < max_depth else []
            if current in scanned:
                continue
            scanned.add(current)
            for filename in sorted(files):
                if config_candidate(filename):
                    candidates.add(current / filename)
        if walked > 4000 or time.monotonic() > deadline:
            section("Scan limit", "Directory/time budget reached. Add a targeted --root for missing settings.")
            break
    count = 0
    for path in sorted(candidates, key=str)[:500]:
        hints = config_hints(path)
        if hints:
            section("Config hints " + str(path), hints)
            count += 1
    section("Collection notes", [
        "Config files with hints: " + str(count),
        "Only matching lines shown; file-backed/runtime database settings may not appear.",
        "Missing data can mean insufficient permissions, another user/session/container, or an unscanned path.",
        "An unset variable, localhost URL, or model alias must be interpreted in its process/container context.",
        "No connectivity was tested. Binding and routing remain to be verified from this evidence.",
        "Report includes internal IPs, paths and model names; inspect before sharing.",
    ])
    output = Path(args.output or ("chat-vllm-info-" + datetime.datetime.now().strftime("%Y%m%d-%H%M%S") + ".txt"))
    content = redact("\n".join(report)) + "\n"
    try:
        fd = os.open(str(output), os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
        with os.fdopen(fd, "w", encoding="utf-8") as stream:
            if os.geteuid() == 0 and os.environ.get("SUDO_UID", "").isdigit() and os.environ.get("SUDO_GID", "").isdigit():
                os.fchown(stream.fileno(), int(os.environ["SUDO_UID"]), int(os.environ["SUDO_GID"]))
            stream.write(content)
    except OSError as exc:
        print("Could not write new report: " + str(exc), file=sys.stderr)
        return 1
    print("Report saved: " + str(output.resolve()))
    return 0


if __name__ == "__main__":
    sys.exit(main())
