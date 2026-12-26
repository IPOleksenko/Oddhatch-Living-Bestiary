#!/usr/bin/env python3
"""
Discovers supported Minecraft 26.1+ versions (including future releases) and
matches each with available Fabric Loader, Fabric API, and Forge builds.

Emits a GitHub Actions matrix JSON object: {"include": [...]}.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Dict, List, Optional, Tuple

MOJANG_MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
FABRIC_LOADER_META = "https://meta.fabricmc.net/v2/versions/loader/{mc}"
FABRIC_API_METADATA = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml"
FORGE_METADATA = "https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml"

RELEASE_RE = re.compile(r"^(\d+)\.(\d+)(?:\.(\d+))?$")
PRERELEASE_HINT_RE = re.compile(r"(?i)(alpha|beta|rc|snapshot|pre)")


def parse_mc_tuple(ver: str) -> Optional[Tuple[int, int, int]]:
    m = RELEASE_RE.match(ver.strip())
    if not m:
        return None
    return (int(m.group(1)), int(m.group(2)), int(m.group(3) or 0))


def version_sort_key(ver: str) -> Tuple[List[int], str]:
    nums = [int(n) for n in re.findall(r"\d+", ver)]
    return (nums, ver)


def fetch_text(url: str, timeout: int = 15) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": "Oddhatch-CI-Discovery"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read().decode("utf-8")


def fetch_maven_versions(url: str) -> List[str]:
    xml_text = fetch_text(url)
    root = ET.fromstring(xml_text)
    return [el.text.strip() for el in root.findall(".//version") if el.text and el.text.strip()]


def pick_latest(versions: List[str], pattern: re.Pattern[str]) -> Optional[str]:
    matches = [v for v in versions if pattern.match(v)]
    stable = [v for v in matches if not PRERELEASE_HINT_RE.search(v)]
    pool = stable if stable else matches
    if not pool:
        return None
    return max(pool, key=version_sort_key)


def compat_tier(mc: str) -> str:
    t = parse_mc_tuple(mc)
    if t is None:
        return "mc264"
    maj, minor, _ = t
    if maj > 26 or (maj == 26 and minor >= 4):
        return "mc264"
    if maj == 26 and minor == 3:
        return "mc263"
    if maj == 26 and minor == 2:
        return "mc262"
    return "mc261"


def read_pinned_versions(gradle_file: Path) -> Tuple[str, Dict[str, str], Dict[str, str]]:
    text = gradle_file.read_text(encoding="utf-8")
    loader_m = re.search(r"fabricLoader\s*:\s*'([^']+)'", text)
    loader = loader_m.group(1) if loader_m else "0.20.1"

    def parse_map(block_name: str) -> Dict[str, str]:
        m = re.search(rf"{block_name}\s*:\s*\[(.*?)\]", text, re.S)
        if not m:
            return {}
        return dict(re.findall(r"'([^']+)'\s*:\s*'([^']+)'", m.group(1)))

    return loader, parse_map("fabricApi"), parse_map("forge")


def discover_mc_versions(
    min_tuple: Tuple[int, int, int],
    override_versions: Optional[List[str]],
    pinned_keys: List[str],
    include_prerelease: bool,
    fallback_only: bool,
) -> List[str]:
    if override_versions:
        return override_versions

    found = set(pinned_keys)
    if not fallback_only:
        try:
            manifest = json.loads(fetch_text(MOJANG_MANIFEST))
            for item in manifest.get("versions", []):
                vid = str(item.get("id", "")).strip()
                vtype = item.get("type", "")
                if vtype != "release" and not include_prerelease:
                    continue
                t = parse_mc_tuple(vid)
                if t is not None and t >= min_tuple:
                    found.add(vid)
        except Exception as exc:
            print(f"[discover] Mojang manifest lookup failed, using pinned fallback: {exc}", file=sys.stderr)

    return sorted(found, key=lambda v: parse_mc_tuple(v) or (999, 999, 999))


def resolve_fabric_loader(mc: str, fallback_loader: str, fallback_only: bool) -> Optional[str]:
    if fallback_only:
        return fallback_loader
    try:
        data = json.loads(fetch_text(FABRIC_LOADER_META.format(mc=mc)))
        if not data:
            return None
        stable = next((x for x in data if isinstance(x, dict) and x.get("loader", {}).get("stable")), data[0])
        ver = stable.get("loader", {}).get("version")
        return str(ver) if ver else fallback_loader
    except Exception as exc:
        print(f"[discover] Fabric loader lookup failed for {mc}: {exc}", file=sys.stderr)
        return None


def main() -> int:
    parser = argparse.ArgumentParser(description="Discover Oddhatch CI build matrix for MC 26.1+.")
    parser.add_argument("--min-version", default="26.1")
    parser.add_argument("--mc-versions", default="")
    parser.add_argument("--loaders", default="fabric,forge")
    parser.add_argument("--include-prerelease", action="store_true")
    parser.add_argument("--fail-on-future", action="store_true")
    parser.add_argument("--fallback-only", action="store_true")
    parser.add_argument("--gradle-resolver", default=str(Path(__file__).resolve().parent.parent / "gradle" / "dynamic-versions.gradle"))
    parser.add_argument("--summary-file", default="")
    args = parser.parse_args()

    min_tuple = parse_mc_tuple(args.min_version) or (26, 1, 0)
    loaders = [s.strip().lower() for s in args.loaders.split(",") if s.strip()]
    override = [s.strip() for s in args.mc_versions.split(",") if s.strip()] or None

    pinned_loader, pinned_fapi, pinned_forge = read_pinned_versions(Path(args.gradle_resolver))
    pinned_keys = sorted(set(pinned_fapi.keys()) | set(pinned_forge.keys()), key=lambda v: parse_mc_tuple(v) or (999, 999, 999))
    mc_versions = discover_mc_versions(min_tuple, override, pinned_keys, args.include_prerelease, args.fallback_only)

    fapi_all: List[str] = []
    forge_all: List[str] = []
    if not args.fallback_only:
        if "fabric" in loaders:
            try:
                fapi_all = fetch_maven_versions(FABRIC_API_METADATA)
            except Exception as exc:
                print(f"[discover] Fabric API metadata lookup failed: {exc}", file=sys.stderr)
        if "forge" in loaders:
            try:
                forge_all = fetch_maven_versions(FORGE_METADATA)
            except Exception as exc:
                print(f"[discover] Forge metadata lookup failed: {exc}", file=sys.stderr)

    entries: List[Dict[str, object]] = []
    summary_rows: List[str] = []

    for mc in mc_versions:
        tier = compat_tier(mc)
        if "fabric" in loaders:
            is_known = mc in pinned_fapi
            fapi = pick_latest(fapi_all, re.compile(rf"^.*\+{re.escape(mc)}$")) if fapi_all else None
            if fapi is None:
                fapi = pinned_fapi.get(mc)
            if fapi is not None:
                fl = resolve_fabric_loader(mc, pinned_loader, args.fallback_only) or (pinned_loader if is_known else None)
                if fl is not None:
                    allow_fail = (not is_known) and (not args.fail_on_future)
                    entries.append({
                        "loader": "fabric",
                        "mc": mc,
                        "tier": tier,
                        "fabric_loader": fl,
                        "fabric_api": fapi,
                        "forge": "",
                        "is_known": is_known,
                        "allow_fail": allow_fail,
                    })
                    summary_rows.append(f"| fabric | `{mc}` | `{tier}` | `{fapi}` | {'pinned' if is_known else 'discovered'} |")
            else:
                summary_rows.append(f"| fabric | `{mc}` | `{tier}` | _not published yet_ | skipped |")

        if "forge" in loaders:
            is_known = mc in pinned_forge
            fg = pick_latest(forge_all, re.compile(rf"^{re.escape(mc)}-.*$")) if forge_all else None
            if fg is None:
                fg = pinned_forge.get(mc)
            if fg is not None:
                allow_fail = (not is_known) and (not args.fail_on_future)
                entries.append({
                    "loader": "forge",
                    "mc": mc,
                    "tier": tier,
                    "fabric_loader": "",
                    "fabric_api": "",
                    "forge": fg,
                    "is_known": is_known,
                    "allow_fail": allow_fail,
                })
                summary_rows.append(f"| forge | `{mc}` | `{tier}` | `{fg}` | {'pinned' if is_known else 'discovered'} |")
            else:
                summary_rows.append(f"| forge | `{mc}` | `{tier}` | _not published yet_ | skipped |")

    if args.summary_file:
        lines = [
            "## Discovered Oddhatch build matrix",
            "",
            "| Loader | MC | Tier | Dependency | Source |",
            "|---|---|---|---|---|",
            *summary_rows,
            "",
        ]
        Path(args.summary_file).write_text("\n".join(lines), encoding="utf-8")

    print(json.dumps({"include": entries}, separators=(",", ":")))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
