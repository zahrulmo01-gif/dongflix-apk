// Dongflix Cloudflare D1 API Worker (zero dependencies)
// Melayani: comments (+ user-comments), stickers, media_stats, views_total, views_daily, media_reactions.

const JWK_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
let cachedJwks = null;
let cachedJwksExp = 0;

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET,POST,PUT,DELETE,OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type,Authorization",
};

function json(data, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", ...CORS, ...extraHeaders },
  });
}

function emailToUserKey(email) {
  return String(email || "").trim().toLowerCase().replace(/\./g, ",");
}

function isAdmin(user, env) {
  if (!user || !user.email) return false;
  const admins = String(env.ADMIN_EMAILS || "")
    .split(",")
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);
  return admins.includes(user.email.toLowerCase());
}

function b64urlToBytes(str) {
  const pad = "=".repeat((4 - (str.length % 4)) % 4);
  const b64 = (str + pad).replace(/-/g, "+").replace(/_/g, "/");
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

async function getGoogleJwks() {
  const now = Date.now();
  if (cachedJwks && now < cachedJwksExp) return cachedJwks;
  const res = await fetch(JWK_URL);
  if (!res.ok) throw new Error("Gagal memuat JWK Google");
  const data = await res.json();
  cachedJwks = data.keys || [];
  const cc = res.headers.get("Cache-Control") || "";
  const m = cc.match(/max-age=(\d+)/);
  cachedJwksExp = now + (m ? Number(m[1]) * 1000 : 3600_000);
  return cachedJwks;
}

async function verifyFirebaseToken(request, env) {
  const auth = request.headers.get("Authorization") || "";
  if (!auth.startsWith("Bearer ")) return null;
  const token = auth.slice(7).trim();
  const parts = token.split(".");
  if (parts.length !== 3) return null;

  const header = JSON.parse(new TextDecoder().decode(b64urlToBytes(parts[0])));
  const payload = JSON.parse(new TextDecoder().decode(b64urlToBytes(parts[1])));
  const projectId = env.FIREBASE_PROJECT_ID;
  const nowSec = Math.floor(Date.now() / 1000);

  if (payload.aud !== projectId) return null;
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) return null;
  if (!payload.exp || payload.exp < nowSec) return null;
  if (!payload.sub) return null;

  const keys = await getGoogleJwks();
  const jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) return null;

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );
  const sigOk = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    b64urlToBytes(parts[2]),
    new TextEncoder().encode(`${parts[0]}.${parts[1]}`)
  );
  if (!sigOk) return null;

  return {
    uid: payload.user_id || payload.sub,
    email: String(payload.email || "").toLowerCase(),
    userKey: emailToUserKey(payload.email || ""),
  };
}

async function requireAuth(request, env) {
  try {
    const user = await verifyFirebaseToken(request, env);
    if (!user || !user.email) return null;
    return user;
  } catch {
    return null;
  }
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });

    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const method = request.method;
    const db = env.DB;

    try {
      if (path === "/" || path === "/health") {
        return json({ ok: true, service: "dongflix-d1-api" });
      }

      // ===== STICKERS =====
      if (path === "/stickers" && method === "GET") {
        const q = (url.searchParams.get("q") || "").trim().toLowerCase();
        const tag = (url.searchParams.get("tag") || "").trim().toLowerCase();
        const limit = Math.min(300, Math.max(1, Number(url.searchParams.get("limit") || 200)));
        let stmt;
        if (q && tag && tag !== "semua") {
          stmt = db.prepare(
            "SELECT id, name, tag, url, created_by AS createdBy, created_at AS createdAt FROM stickers WHERE tag_lower = ? AND name_lower LIKE ? ORDER BY created_at DESC LIMIT ?"
          ).bind(tag, `%${q}%`, limit);
        } else if (q) {
          stmt = db.prepare(
            "SELECT id, name, tag, url, created_by AS createdBy, created_at AS createdAt FROM stickers WHERE name_lower LIKE ? OR tag_lower LIKE ? ORDER BY created_at DESC LIMIT ?"
          ).bind(`%${q}%`, `%${q}%`, limit);
        } else if (tag && tag !== "semua") {
          stmt = db.prepare(
            "SELECT id, name, tag, url, created_by AS createdBy, created_at AS createdAt FROM stickers WHERE tag_lower = ? ORDER BY created_at DESC LIMIT ?"
          ).bind(tag, limit);
        } else {
          stmt = db.prepare(
            "SELECT id, name, tag, url, created_by AS createdBy, created_at AS createdAt FROM stickers ORDER BY created_at DESC LIMIT ?"
          ).bind(limit);
        }
        const { results } = await stmt.all();
        return json({ items: results || [] }, 200, { "Cache-Control": "public, max-age=60" });
      }

      if (path === "/stickers" && method === "POST") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const body = await request.json();
        const id = String(body.id || `${Date.now()}_${Math.random().toString(36).slice(2, 8)}`);
        const name = String(body.name || "").trim();
        const tag = String(body.tag || "Meme").trim();
        const stickerUrl = String(body.url || "").trim();
        if (!stickerUrl) return json({ error: "url wajib diisi" }, 400);
        const now = Date.now();
        await db.prepare(
          "INSERT INTO stickers (id, name, name_lower, tag, tag_lower, url, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        ).bind(id, name, name.toLowerCase(), tag, tag.toLowerCase(), stickerUrl, user.email, now).run();
        return json({ ok: true, id, createdAt: now }, 201);
      }

      const stickerMatch = path.match(/^\/stickers\/([^/]+)$/);
      if (stickerMatch && method === "DELETE") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const id = decodeURIComponent(stickerMatch[1]);
        const row = await db.prepare("SELECT created_by FROM stickers WHERE id = ?").bind(id).first();
        if (!row) return json({ error: "Not found" }, 404);
        if (row.created_by.toLowerCase() !== user.email && !isAdmin(user, env)) {
          return json({ error: "Forbidden" }, 403);
        }
        await db.prepare("DELETE FROM stickers WHERE id = ?").bind(id).run();
        return json({ ok: true });
      }

      // ===== STATS (media_stats, views_total, views_daily, likes) =====
      if (path === "/views-daily" && method === "GET") {
        const day = (url.searchParams.get("day") || new Date().toISOString().slice(0, 10)).trim();
        const { results } = await db
          .prepare("SELECT slug, count FROM views_daily WHERE day = ? ORDER BY count DESC LIMIT 200")
          .bind(day)
          .all();
        return json({ day, items: results || [] }, 200, { "Cache-Control": "public, max-age=60" });
      }

      if (path === "/stats/top" && method === "GET") {
        const by = url.searchParams.get("by") === "likes" ? "likes" : "views_total";
        const limit = Math.min(100, Math.max(1, Number(url.searchParams.get("limit") || 20)));
        const { results } = await db
          .prepare(`SELECT slug, title, cover, likes, dislikes, views_total AS viewsTotal FROM media_stats ORDER BY ${by} DESC LIMIT ?`)
          .bind(limit)
          .all();
        return json({ items: results || [] }, 200, { "Cache-Control": "public, max-age=120" });
      }

      const statsMatch = path.match(/^\/stats\/([^/]+)$/);
      if (statsMatch && method === "GET") {
        const slug = decodeURIComponent(statsMatch[1]);
        const row = await db
          .prepare("SELECT slug, title, cover, likes, dislikes, views_total AS viewsTotal FROM media_stats WHERE slug = ?")
          .bind(slug)
          .first();
        let myReaction = null;
        const user = await requireAuth(request, env);
        if (user) {
          const r = await db
            .prepare("SELECT reaction FROM media_reactions WHERE slug = ? AND user_key = ?")
            .bind(slug, user.userKey)
            .first();
          myReaction = r ? r.reaction : null;
        }
        return json({
          slug,
          title: row ? row.title : "",
          cover: row ? row.cover : "",
          likes: row ? row.likes : 0,
          dislikes: row ? row.dislikes : 0,
          viewsTotal: row ? row.viewsTotal : 0,
          myReaction,
        });
      }

      const viewMatch = path.match(/^\/stats\/([^/]+)\/view$/);
      if (viewMatch && method === "POST") {
        const slug = decodeURIComponent(viewMatch[1]);
        const body = await request.json().catch(() => ({}));
        const title = String(body.title || "");
        const cover = String(body.cover || "");
        const day = new Date().toISOString().slice(0, 10);
        await db.batch([
          db.prepare(
            "INSERT INTO media_stats (slug, title, cover, views_total) VALUES (?, ?, ?, 1) " +
            "ON CONFLICT(slug) DO UPDATE SET views_total = views_total + 1, " +
            "title = CASE WHEN excluded.title != '' THEN excluded.title ELSE media_stats.title END, " +
            "cover = CASE WHEN excluded.cover != '' THEN excluded.cover ELSE media_stats.cover END"
          ).bind(slug, title, cover),
          db.prepare(
            "INSERT INTO views_daily (day, slug, count) VALUES (?, ?, 1) " +
            "ON CONFLICT(day, slug) DO UPDATE SET count = count + 1"
          ).bind(day, slug),
        ]);
        const row = await db.prepare("SELECT views_total AS viewsTotal FROM media_stats WHERE slug = ?").bind(slug).first();
        return json({ ok: true, viewsTotal: row ? row.viewsTotal : 1 });
      }

      const reactMatch = path.match(/^\/stats\/([^/]+)\/react$/);
      if (reactMatch && method === "POST") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const slug = decodeURIComponent(reactMatch[1]);
        const body = await request.json();
        const next = body.reaction === "like" || body.reaction === "dislike" ? body.reaction : null;
        const title = String(body.title || "");
        const cover = String(body.cover || "");
        const prevRow = await db
          .prepare("SELECT reaction FROM media_reactions WHERE slug = ? AND user_key = ?")
          .bind(slug, user.userKey)
          .first();
        const prev = prevRow ? prevRow.reaction : null;
        let dLike = 0;
        let dDislike = 0;
        if (prev === "like") dLike--;
        if (prev === "dislike") dDislike--;
        if (next === "like") dLike++;
        if (next === "dislike") dDislike++;

        const stmts = [
          db.prepare(
            "INSERT INTO media_stats (slug, title, cover, likes, dislikes) VALUES (?, ?, ?, MAX(0, ?), MAX(0, ?)) " +
            "ON CONFLICT(slug) DO UPDATE SET likes = MAX(0, likes + ?), dislikes = MAX(0, dislikes + ?), " +
            "title = CASE WHEN excluded.title != '' THEN excluded.title ELSE media_stats.title END, " +
            "cover = CASE WHEN excluded.cover != '' THEN excluded.cover ELSE media_stats.cover END"
          ).bind(slug, title, cover, dLike, dDislike, dLike, dDislike),
        ];
        if (next) {
          stmts.push(
            db.prepare(
              "INSERT INTO media_reactions (slug, user_key, reaction, updated_at) VALUES (?, ?, ?, ?) " +
              "ON CONFLICT(slug, user_key) DO UPDATE SET reaction = excluded.reaction, updated_at = excluded.updated_at"
            ).bind(slug, user.userKey, next, Date.now())
          );
        } else {
          stmts.push(db.prepare("DELETE FROM media_reactions WHERE slug = ? AND user_key = ?").bind(slug, user.userKey));
        }
        await db.batch(stmts);
        const row = await db.prepare("SELECT likes, dislikes FROM media_stats WHERE slug = ?").bind(slug).first();
        return json({ ok: true, likes: row ? row.likes : 0, dislikes: row ? row.dislikes : 0, myReaction: next });
      }

      if (path === "/liked" && method === "GET") {
        const targetKey = (url.searchParams.get("userKey") || "").trim().toLowerCase();
        if (!targetKey) return json({ error: "userKey wajib diisi" }, 400);
        const { results } = await db
          .prepare(
            "SELECT r.slug, s.title, s.cover, r.updated_at AS updatedAt " +
            "FROM media_reactions r LEFT JOIN media_stats s ON s.slug = r.slug " +
            "WHERE r.user_key = ? AND r.reaction = 'like' ORDER BY r.updated_at DESC"
          )
          .bind(targetKey)
          .all();
        return json({ items: results || [] });
      }

      // ===== COMMENTS =====
      if (path === "/comments" && method === "GET") {
        const slug = (url.searchParams.get("slug") || "").trim();
        if (!slug) return json({ error: "slug wajib diisi" }, 400);
        const limit = Math.min(100, Math.max(1, Number(url.searchParams.get("limit") || 50)));
        const { results } = await db
          .prepare(
            "SELECT id, slug, user_key AS userKey, uid, email, author, username, photo_url AS photoURL, " +
            "text, sticker_url AS stickerUrl, parent_id AS parentId, is_admin AS isAdmin, is_pinned AS isPinned, timestamp " +
            "FROM comments WHERE slug = ? ORDER BY is_pinned DESC, timestamp ASC LIMIT ?"
          )
          .bind(slug, limit)
          .all();
        return json({ items: results || [] }, 200, { "Cache-Control": "public, max-age=30" });
      }

      if (path === "/user-comments" && method === "GET") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const { results } = await db
          .prepare(
            "SELECT id, slug, text, sticker_url AS stickerUrl, timestamp FROM comments WHERE user_key = ? ORDER BY timestamp DESC LIMIT 100"
          )
          .bind(user.userKey)
          .all();
        return json({ items: results || [] });
      }

      if (path === "/comments" && method === "POST") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const body = await request.json();
        const slug = String(body.slug || "").trim();
        const text = String(body.text || "").trim();
        const stickerUrl = String(body.stickerUrl || "").trim();
        if (!slug || (!text && !stickerUrl)) return json({ error: "slug dan isi komentar wajib" }, 400);
        const now = Date.now();
        const id = String(body.id || now);
        await db.prepare(
          "INSERT INTO comments (id, slug, user_key, uid, email, author, username, photo_url, text, sticker_url, parent_id, is_admin, is_pinned, timestamp) " +
          "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?)"
        ).bind(
          id,
          slug,
          user.userKey,
          user.uid,
          user.email,
          String(body.author || ""),
          String(body.username || ""),
          String(body.photoURL || ""),
          text,
          stickerUrl,
          body.parentId ? String(body.parentId) : null,
          isAdmin(user, env) ? 1 : 0,
          now
        ).run();
        return json({ ok: true, id, timestamp: now }, 201);
      }

      const commentDelMatch = path.match(/^\/comments\/([^/]+)\/([^/]+)$/);
      if (commentDelMatch && method === "PUT") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const slug = decodeURIComponent(commentDelMatch[1]);
        const id = decodeURIComponent(commentDelMatch[2]);
        const body = await request.json().catch(() => ({}));
        const text = String(body.text || "").trim();
        if (!text) return json({ error: "text wajib diisi" }, 400);
        const row = await db.prepare("SELECT user_key FROM comments WHERE slug = ? AND id = ?").bind(slug, id).first();
        if (!row) return json({ error: "Not found" }, 404);
        if (row.user_key !== user.userKey && !isAdmin(user, env)) {
          return json({ error: "Forbidden" }, 403);
        }
        await db.prepare("UPDATE comments SET text = ? WHERE slug = ? AND id = ?").bind(text, slug, id).run();
        return json({ ok: true });
      }

      if (commentDelMatch && method === "DELETE") {
        const user = await requireAuth(request, env);
        if (!user) return json({ error: "Unauthorized" }, 401);
        const slug = decodeURIComponent(commentDelMatch[1]);
        const id = decodeURIComponent(commentDelMatch[2]);
        const row = await db.prepare("SELECT user_key FROM comments WHERE slug = ? AND id = ?").bind(slug, id).first();
        if (!row) return json({ error: "Not found" }, 404);
        if (row.user_key !== user.userKey && !isAdmin(user, env)) {
          return json({ error: "Forbidden" }, 403);
        }
        await db.prepare("DELETE FROM comments WHERE slug = ? AND id = ?").bind(slug, id).run();
        return json({ ok: true });
      }

      return json({ error: "Endpoint tidak ditemukan" }, 404);
    } catch (err) {
      return json({ error: String(err && err.message ? err.message : err) }, 500);
    }
  },
};
