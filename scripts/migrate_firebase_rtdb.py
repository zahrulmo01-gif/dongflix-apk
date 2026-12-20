#!/usr/bin/env python3
"""Flatten an exported Firebase RTDB JSON backup for Dongflix.

Usage:
    python scripts/migrate_firebase_rtdb.py export.json output.json
    python scripts/migrate_firebase_rtdb.py --self-test

Original nodes (/users, /comments, etc.) are preserved so older APKs keep
working during rollout. New flattened nodes are added alongside them:
  - users_public/{userKey}
  - user_history/{userKey}
  - user_favorites/{userKey}
  - user_comments/{userKey}/{commentId}
  - pending_donations/{userKey}__{donId}
"""

import json
import sys

PUBLIC_FIELDS = (
    "name",
    "username",
    "photoURL",
    "bannerUrl",
    "bannerURL",
    "avatarFrame",
    "exp",
    "status",
    "isDonatur",
    "nameColor",
)


def email_to_key(email: str) -> str:
    return email.strip().lower().replace(".", ",")


def flatten_rtdb(data: dict) -> tuple[dict, list[str]]:
    out = dict(data)
    users = data.get("users") or {}
    comments = data.get("comments") or {}

    users_public = {}
    user_history = {}
    user_favorites = {}
    pending_donations = {}
    user_comments = {}
    base64_warnings = []

    email_key_map = {}

    if isinstance(users, dict):
        for user_key, u in users.items():
            if not isinstance(u, dict):
                continue

            pub = {}
            for field in PUBLIC_FIELDS:
                if field in u and u[field] is not None:
                    val = u[field]
                    if field in ("photoURL", "bannerUrl", "bannerURL") and isinstance(val, str):
                        if val.strip().startswith("data:image"):
                            base64_warnings.append(f"users/{user_key}/{field} ({len(val)} chars)")
                    pub[field] = val
            users_public[user_key] = pub

            em = u.get("email")
            if isinstance(em, str) and em.strip():
                email_key_map[email_to_key(em)] = user_key

            if isinstance(u.get("history"), dict) and u["history"]:
                user_history[user_key] = u["history"]

            if isinstance(u.get("favorites"), dict) and u["favorites"]:
                user_favorites[user_key] = u["favorites"]

            donations = u.get("donations")
            if isinstance(donations, dict):
                for don_id, d in donations.items():
                    if not isinstance(d, dict):
                        continue
                    status = str(d.get("status", "pending")).strip().lower()
                    if status == "pending":
                        pending_donations[f"{user_key}__{don_id}"] = {
                            "userKey": user_key,
                            "donId": don_id,
                            "name": u.get("name") or user_key.replace(",", "."),
                            "email": u.get("email") or user_key.replace(",", "."),
                            "nominal": d.get("nominal", 0),
                            "timestamp": d.get("timestamp", 0),
                            "proofUrl": d.get("proofUrl", ""),
                            "status": status,
                        }

    if isinstance(comments, dict):
        for slug, items in comments.items():
            if not isinstance(items, dict):
                continue
            for comment_id, c in items.items():
                if not isinstance(c, dict):
                    continue
                c_email = str(c.get("email", "")).strip()
                if not c_email:
                    continue
                em_key = email_to_key(c_email)
                target_key = email_key_map.get(em_key, em_key)
                user_comments.setdefault(target_key, {})[comment_id] = {
                    "slug": slug,
                    "text": c.get("text", ""),
                    "stickerUrl": c.get("stickerUrl", ""),
                    "timestamp": c.get("timestamp", 0),
                }

    out["users_public"] = users_public
    out["user_history"] = user_history
    out["user_favorites"] = user_favorites
    out["pending_donations"] = pending_donations
    out["user_comments"] = user_comments
    return out, base64_warnings


def self_test() -> None:
    sample = {
        "users": {
            "a@b,com": {
                "name": "Adi",
                "username": "adi",
                "email": "a@b.com",
                "photoURL": "data:image/jpeg;base64,AAAA",
                "exp": 120,
                "history": {"ep-1": {"updatedAt": 1000}},
                "favorites": {"ep-1": True},
                "donations": {
                    "d1": {"status": "pending", "nominal": 10000, "timestamp": 500, "proofUrl": "https://x"},
                    "d2": {"status": "approved", "nominal": 20000, "timestamp": 400},
                },
            }
        },
        "comments": {
            "slug-1": {
                "c1": {"email": "a@b.com", "text": "keren", "stickerUrl": "", "timestamp": 900}
            }
        },
    }
    res, warns = flatten_rtdb(sample)
    assert "users" in res, "original users must be preserved"
    assert res["users_public"]["a@b,com"]["name"] == "Adi"
    assert "history" not in res["users_public"]["a@b,com"]
    assert "email" not in res["users_public"]["a@b,com"]
    assert res["user_history"]["a@b,com"] == {"ep-1": {"updatedAt": 1000}}
    assert res["user_favorites"]["a@b,com"] == {"ep-1": True}
    assert list(res["pending_donations"].keys()) == ["a@b,com__d1"]
    assert res["user_comments"]["a@b,com"]["c1"]["slug"] == "slug-1"
    assert len(warns) == 1 and "photoURL" in warns[0]
    print("self-test OK")


def main() -> int:
    if len(sys.argv) == 2 and sys.argv[1] == "--self-test":
        self_test()
        return 0
    if len(sys.argv) != 3:
        print("Usage: python scripts/migrate_firebase_rtdb.py <export.json> <output.json>")
        return 1

    src, dst = sys.argv[1], sys.argv[2]
    with open(src, "r", encoding="utf-8") as f:
        data = json.load(f)

    out, warnings = flatten_rtdb(data)
    with open(dst, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False)

    print(
        f"Done: {len(out['users_public'])} users_public, "
        f"{len(out['user_history'])} user_history, "
        f"{len(out['user_favorites'])} user_favorites, "
        f"{len(out['user_comments'])} user_comments, "
        f"{len(out['pending_donations'])} pending_donations."
    )
    if warnings:
        print(f"Found {len(warnings)} base64 image field(s) in users:")
        for w in warnings[:20]:
            print(f"  - {w}")
        if len(warnings) > 20:
            print(f"  ... and {len(warnings) - 20} more")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
