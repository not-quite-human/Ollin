#!/usr/bin/env python3
"""Veri dosyası denetimi (Ollin Actions Kit).

Alt komutlar:
  validate  Şema, sürüm ve tarih (verifiedOn) denetimi. Yayından ÖNCE çalışır.
  links     Dosyadaki tüm "sourceUrls" adreslerinin erişilebilirliğini denetler.
  smoke     Yayındaki dosyayı indirir; şemaya uyuyor mu, sürüm beklenen mi bakar.

Çıkış kodu: 0 = sorun yok, 1 = hata.
--report verilirse, yalnızca bir sorun ya da uyarı varsa Markdown rapor yazılır.

Tek bağımlılık: jsonschema (pip install jsonschema).
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any, Iterator

import jsonschema

USER_AGENT = "ollin-actions-kit/1.0 (+https://github.com)"


# ---------- yardımcılar ----------

def load_json(path: str) -> Any:
    return json.loads(Path(path).read_text(encoding="utf-8"))


def walk(node: Any) -> Iterator[Any]:
    yield node
    if isinstance(node, dict):
        for value in node.values():
            yield from walk(value)
    elif isinstance(node, list):
        for item in node:
            yield from walk(item)


def schema_errors(doc: Any, schema: dict) -> list[str]:
    validator_cls = jsonschema.validators.validator_for(schema)
    validator_cls.check_schema(schema)
    validator = validator_cls(schema, format_checker=validator_cls.FORMAT_CHECKER)
    errors = []
    for err in sorted(validator.iter_errors(doc), key=lambda e: list(e.absolute_path)):
        where = "/".join(str(p) for p in err.absolute_path) or "(kök)"
        errors.append(f"`{where}`: {err.message}")
    return errors


def version_of(doc: Any, field: str) -> int | None:
    value = doc.get(field) if isinstance(doc, dict) else None
    return value if isinstance(value, int) and not isinstance(value, bool) else None


def http_get(url: str, timeout: int = 20, method: str = "GET") -> tuple[int, bytes]:
    req = urllib.request.Request(
        url,
        method=method,
        headers={"User-Agent": USER_AGENT, "Cache-Control": "no-cache", "Accept": "*/*"},
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status, resp.read() if method == "GET" else b""
    except urllib.error.HTTPError as e:
        return e.code, b""


def write_report(path: str | None, title: str, errors: list[str], warnings: list[str]) -> None:
    if not path or (not errors and not warnings):
        return
    lines = [f"## {title}", ""]
    if errors:
        lines += ["### Hatalar", ""] + [f"- {e}" for e in errors] + [""]
    if warnings:
        lines += ["### Uyarılar", ""] + [f"- {w}" for w in warnings] + [""]
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_text("\n".join(lines), encoding="utf-8")


def emit(errors: list[str], warnings: list[str]) -> None:
    for w in warnings:
        print(f"::warning::{w}")
    for e in errors:
        print(f"::error::{e}")


# ---------- validate ----------

def cmd_validate(a: argparse.Namespace) -> int:
    errors: list[str] = []
    warnings: list[str] = []

    try:
        doc = load_json(a.file)
    except (OSError, json.JSONDecodeError) as e:
        errors.append(f"`{a.file}` okunamadı veya geçerli JSON değil: {e}")
        emit(errors, warnings)
        write_report(a.report, "Veri doğrulama", errors, warnings)
        return 1

    errors += schema_errors(doc, load_json(a.schema))

    version = version_of(doc, a.version_field)
    if version is None or version < 1:
        errors.append(f"Üst düzeyde pozitif tamsayı bir `{a.version_field}` alanı olmalı.")

    # Yayındaki sürümden büyük mü? (Uygulamalar daha küçük ya da eşit sürümü almaz.)
    if a.live_url and version is not None:
        try:
            status, body = http_get(a.live_url)
            if status == 200:
                live_version = version_of(json.loads(body), a.version_field)
                if live_version is not None and version <= live_version:
                    errors.append(
                        f"`{a.version_field}` artırılmamış: dosyada {version}, yayında {live_version}. "
                        "Uygulamalar yeni dosyayı almaz."
                    )
            else:
                print(f"Yayındaki dosya bulunamadı (HTTP {status}); ilk yayın sayılıyor.")
        except Exception as e:  # ağ hatası yayını engellemesin
            warnings.append(f"Yayındaki sürüm okunamadı ({a.live_url}): {e}")

    # verifiedOn tarihi eski mi?
    today = dt.date.today()
    for node in walk(doc):
        if isinstance(node, dict) and "verifiedOn" in node:
            label = node.get("id") or node.get("name") or node.get("displayName") or "?"
            try:
                verified = dt.date.fromisoformat(str(node["verifiedOn"]))
            except ValueError:
                errors.append(f"`{label}`: verifiedOn geçerli bir tarih değil ({node['verifiedOn']}).")
                continue
            age = (today - verified).days
            if age > a.max_age_days:
                msg = f"`{label}`: {age} gün önce doğrulanmış (sınır {a.max_age_days} gün)."
                (errors if a.stale_is_error else warnings).append(msg)

    emit(errors, warnings)
    write_report(a.report, "Veri doğrulama", errors, warnings)
    print("Doğrulama tamam." if not errors else f"{len(errors)} hata.")
    return 1 if errors else 0


# ---------- links ----------

def cmd_links(a: argparse.Namespace) -> int:
    doc = load_json(a.file)
    urls: list[str] = []
    for node in walk(doc):
        if isinstance(node, dict) and isinstance(node.get(a.field), list):
            urls += [u for u in node[a.field] if isinstance(u, str)]
    urls = sorted(set(urls))

    errors: list[str] = []
    warnings: list[str] = []
    for url in urls:
        result = None
        for attempt in range(a.retries + 1):
            try:
                status, _ = http_get(url, method="HEAD")
                if status in (405, 501) or status >= 400:
                    status, _ = http_get(url)  # bazı siteler HEAD'i reddeder
                result = status
                if status < 400 or status in (403, 429):
                    break
            except Exception as e:
                result = str(e)
            time.sleep(2 * (attempt + 1))
        if isinstance(result, int) and result < 400:
            print(f"OK   {result} {url}")
        elif result in (403, 429):
            warnings.append(f"{url} → HTTP {result} (bot engeli olabilir, elle kontrol et)")
        else:
            errors.append(f"{url} → {result}")

    if not urls:
        print(f"`{a.field}` alanı bulunamadı; denetlenecek link yok.")
    emit(errors, warnings)
    write_report(a.report, "Link denetimi", errors, warnings)
    return 1 if errors else 0


# ---------- smoke ----------

def cmd_smoke(a: argparse.Namespace) -> int:
    schema = load_json(a.schema)
    last_problem = "denenmedi"
    for attempt in range(1, a.attempts + 1):
        try:
            status, body = http_get(a.url)
            if status != 200:
                last_problem = f"HTTP {status}"
            else:
                doc = json.loads(body)
                errs = schema_errors(doc, schema)
                version = version_of(doc, a.version_field)
                if errs:
                    last_problem = "şema hataları: " + "; ".join(errs[:5])
                elif version != a.expected_version:
                    last_problem = f"sürüm {version}, beklenen {a.expected_version} (önbellek gecikmesi olabilir)"
                else:
                    print(f"Canlı test başarılı: {a.url} (sürüm {version}, deneme {attempt}).")
                    return 0
        except Exception as e:
            last_problem = str(e)
        print(f"Deneme {attempt}/{a.attempts} başarısız: {last_problem}")
        if attempt < a.attempts:
            time.sleep(a.delay)

    msg = f"Canlı test başarısız: {a.url} → {last_problem}"
    emit([msg], [])
    write_report(a.report, "Canlı test", [msg], [])
    return 1


# ---------- giriş ----------

def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)

    v = sub.add_parser("validate")
    v.add_argument("--file", required=True)
    v.add_argument("--schema", required=True)
    v.add_argument("--version-field", default="version")
    v.add_argument("--max-age-days", type=int, default=90)
    v.add_argument("--stale-is-error", action="store_true")
    v.add_argument("--live-url", default="")
    v.add_argument("--report")
    v.set_defaults(func=cmd_validate)

    lk = sub.add_parser("links")
    lk.add_argument("--file", required=True)
    lk.add_argument("--field", default="sourceUrls")
    lk.add_argument("--retries", type=int, default=2)
    lk.add_argument("--report")
    lk.set_defaults(func=cmd_links)

    s = sub.add_parser("smoke")
    s.add_argument("--url", required=True)
    s.add_argument("--schema", required=True)
    s.add_argument("--expected-version", type=int, required=True)
    s.add_argument("--version-field", default="version")
    s.add_argument("--attempts", type=int, default=5)
    s.add_argument("--delay", type=int, default=15)
    s.add_argument("--report")
    s.set_defaults(func=cmd_smoke)

    args = p.parse_args()
    return args.func(args)


if __name__ == "__main__":
    sys.exit(main())
