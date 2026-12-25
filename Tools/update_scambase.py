import html
import json
import re
import sys
import urllib.request
from pathlib import Path

CHANNEL = "GID_ScamBase"
BASE_URL = f"https://t.me/s/{CHANNEL}"
OUTPUT_PATH = Path("scambase.json")
MAX_PAGES = 5  # ~100 последних постов за один запуск

USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)

# Ищем Telegram user_id (обычно 6–12 цифр, часто после id / ID / tg / :)
ID_PATTERNS = [
    re.compile(r"(?:user[\s_-]*id|tg[\s_-]*id|\bid\b)\s*[:=\-#]?\s*(\d{6,12})", re.IGNORECASE),
    re.compile(r"(?<!\d)(\d{7,12})(?!\d)"),
]

POST_BLOCK_RE = re.compile(
    r'data-post="' + re.escape(CHANNEL) + r'/(\d+)".*?'
    r'<div class="tgme_widget_message_text[^"]*"[^>]*>(.*?)</div>',
    re.DOTALL,
)
TAG_RE = re.compile(r"<[^>]+>")


def fetch_html(url: str) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=20) as resp:
        return resp.read().decode("utf-8", errors="replace")


def clean_text(raw_html: str) -> str:
    text = raw_html.replace("<br/>", "\n").replace("<br>", "\n")
    text = TAG_RE.sub("", text)
    text = html.unescape(text)
    return text.strip()


def extract_reason(text: str, user_id: str) -> str:
    lines = [line.strip() for line in text.splitlines() if line.strip()]
    # Пробуем найти строку с явным описанием причины
    for line in lines:
        low = line.lower()
        if any(k in low for k in ("причина", "reason", "скам", "scam", "мошен", "описание")):
            cleaned = re.sub(r"^[\s\-•*]+", "", line)
            return cleaned[:160]
    # Иначе берём первую информативную строку без одного только ID
    for line in lines:
        if user_id not in line and len(line) > 3:
            return line[:160]
    return "@GID_ScamBase"


def parse_page(page_html: str) -> tuple[dict[str, str], int | None]:
    found: dict[str, str] = {}
    min_post_id: int | None = None

    for post_id_str, raw_msg in POST_BLOCK_RE.findall(page_html):
        post_id = int(post_id_str)
        if min_post_id is None or post_id < min_post_id:
            min_post_id = post_id

        text = clean_text(raw_msg)
        if not text:
            continue

        matched_ids: list[str] = []
        for pattern in ID_PATTERNS:
            hits = pattern.findall(text)
            if hits:
                matched_ids.extend(hits)
                break

        for uid in dict.fromkeys(matched_ids):
            if uid == post_id_str:
                continue
            found[uid] = extract_reason(text, uid)

    return found, min_post_id


def load_existing() -> dict[str, str]:
    if not OUTPUT_PATH.exists():
        return {}
    try:
        data = json.loads(OUTPUT_PATH.read_text(encoding="utf-8"))
        if isinstance(data, dict):
            return {str(k): str(v) for k, v in data.items()}
    except Exception as e:
        print(f"Warning: failed to read existing {OUTPUT_PATH}: {e}", file=sys.stderr)
    return {}


def main() -> None:
    db = load_existing()
    before_count = len(db)

    url = BASE_URL
    for page in range(MAX_PAGES):
        try:
            page_html = fetch_html(url)
        except Exception as e:
            print(f"Warning: failed to fetch {url}: {e}", file=sys.stderr)
            break

        found, min_post_id = parse_page(page_html)
        for uid, reason in found.items():
            if uid not in db or (db[uid] == "@GID_ScamBase" and reason != "@GID_ScamBase"):
                db[uid] = reason

        if not min_post_id or min_post_id <= 1:
            break
        url = f"{BASE_URL}?before={min_post_id}"

    # Сохраняем стабильно отсортированный JSON в UTF-8 без BOM
    sorted_db = dict(sorted(db.items(), key=lambda item: int(item[0]) if item[0].isdigit() else item[0]))
    OUTPUT_PATH.write_text(
        json.dumps(sorted_db, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"Done: total={len(sorted_db)} (added={len(sorted_db) - before_count})")


if __name__ == "__main__":
    main()