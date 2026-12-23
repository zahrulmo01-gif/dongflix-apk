"""Konversi export JSON Firebase RTDB Dongflix menjadi seed.sql untuk Cloudflare D1.
Migrasi: comments, stickers, views_total, views_daily, media_stats (+ reactions).

Pemakaian:
  python generate_seed.py path/ke/firebase-export.json seed.sql
"""
import json
import sys


def sql_str(val):
    if val is None:
        return "NULL"
    s = str(val).replace("'", "''")
    return f"'{s}'"


def sql_int(val, default=0):
    try:
        return str(int(val))
    except Exception:
        return str(default)


def main():
    if len(sys.argv) < 2:
        print("Pemakaian: python generate_seed.py <export.json> [seed.sql]")
        sys.exit(1)
    src = sys.argv[1]
    dst = sys.argv[2] if len(sys.argv) >= 3 else "seed.sql"

    with open(src, "r", encoding="utf-8") as f:
        data = json.load(f)

    lines = []

    # 1. comments
    for slug, items in (data.get("comments") or {}).items():
        if not isinstance(items, dict):
            continue
        for cid, v in items.items():
            if not isinstance(v, dict):
                continue
            email = (v.get("email") or "").strip().lower()
            user_key = email.replace(".", ",")
            parent_id = v.get("parentId")
            lines.append(
                f"INSERT OR REPLACE INTO comments (id,slug,user_key,uid,email,author,username,photo_url,text,sticker_url,parent_id,is_admin,is_pinned,timestamp) "
                f"VALUES ({sql_str(cid)},{sql_str(slug)},{sql_str(user_key)},{sql_str(v.get('uid') or '')},{sql_str(email)},"
                f"{sql_str(v.get('author') or '')},{sql_str(v.get('username') or '')},{sql_str(v.get('photoURL') or '')},"
                f"{sql_str(v.get('text') or '')},{sql_str(v.get('stickerUrl') or '')},{sql_str(parent_id)},"
                f"{1 if v.get('isAdmin') else 0},{1 if v.get('isPinned') else 0},{sql_int(v.get('timestamp') or 0)});"
            )

    # 2. stickers (support format baru object & format lama string URL)
    for sid, v in (data.get("stickers") or {}).items():
        if isinstance(v, str):
            url, name, tag, by, ts = v, sid, "Semua", "", 0
        elif isinstance(v, dict):
            url = v.get("url") or ""
            name = v.get("name") or sid
            tag = v.get("tag") or "Semua"
            by = v.get("createdBy") or ""
            ts = v.get("createdAt") or 0
        else:
            continue
        if not url:
            continue
        lines.append(
            f"INSERT OR REPLACE INTO stickers (id,name,name_lower,tag,tag_lower,url,created_by,created_at) "
            f"VALUES ({sql_str(sid)},{sql_str(name)},{sql_str(name.lower())},{sql_str(tag)},{sql_str(tag.lower())},{sql_str(url)},{sql_str(by)},{sql_int(ts)});"
        )

    # 3. media_stats + views_total + reactions
    stats_map = {}
    for slug, v in (data.get("views_total") or {}).items():
        stats_map.setdefault(slug, {"title": "", "cover": "", "likes": 0, "dislikes": 0, "views_total": 0})
        try:
            stats_map[slug]["views_total"] = int(v)
        except Exception:
            pass

    for slug, v in (data.get("media_stats") or {}).items():
        if not isinstance(v, dict):
            continue
        st = stats_map.setdefault(slug, {"title": "", "cover": "", "likes": 0, "dislikes": 0, "views_total": 0})
        if v.get("title"):
            st["title"] = v["title"]
        if v.get("cover"):
            st["cover"] = v["cover"]
        st["likes"] = max(st["likes"], int(v.get("likes") or 0))
        st["dislikes"] = max(st["dislikes"], int(v.get("dislikes") or 0))
        st["views_total"] = max(st["views_total"], int(v.get("views_total") or v.get("views") or 0))
        for ukey, react in (v.get("reactions") or {}).items():
            if react in ("like", "dislike"):
                lines.append(
                    f"INSERT OR REPLACE INTO media_reactions (slug,user_key,reaction,updated_at) "
                    f"VALUES ({sql_str(slug)},{sql_str(ukey)},{sql_str(react)},0);"
                )

    for slug, st in stats_map.items():
        lines.append(
            f"INSERT OR REPLACE INTO media_stats (slug,title,cover,likes,dislikes,views_total) "
            f"VALUES ({sql_str(slug)},{sql_str(st['title'])},{sql_str(st['cover'])},{st['likes']},{st['dislikes']},{st['views_total']});"
        )

    # 4. views_daily
    for day, slugs in (data.get("views_daily") or {}).items():
        if not isinstance(slugs, dict):
            continue
        for slug, cnt in slugs.items():
            lines.append(
                f"INSERT OR REPLACE INTO views_daily (day,slug,count) "
                f"VALUES ({sql_str(day)},{sql_str(slug)},{sql_int(cnt)});"
            )

    with open(dst, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")

    print(f"Selesai! {len(lines)} query SQL ditulis ke {dst}")


if __name__ == "__main__":
    main()
