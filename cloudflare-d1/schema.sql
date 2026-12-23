-- Dongflix Cloudflare D1 Schema
-- Migrasi: comments, stickers, views_total, views_daily, media_stats (+ media_reactions)
-- Database name: dongflix-db

CREATE TABLE IF NOT EXISTS comments (
  id TEXT NOT NULL,
  slug TEXT NOT NULL,
  user_key TEXT NOT NULL DEFAULT '',
  uid TEXT NOT NULL DEFAULT '',
  email TEXT NOT NULL DEFAULT '',
  author TEXT NOT NULL DEFAULT '',
  username TEXT NOT NULL DEFAULT '',
  photo_url TEXT NOT NULL DEFAULT '',
  text TEXT NOT NULL DEFAULT '',
  sticker_url TEXT NOT NULL DEFAULT '',
  parent_id TEXT,
  is_admin INTEGER NOT NULL DEFAULT 0,
  is_pinned INTEGER NOT NULL DEFAULT 0,
  timestamp INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (slug, id)
);
CREATE INDEX IF NOT EXISTS idx_comments_slug_ts ON comments (slug, timestamp DESC);
CREATE INDEX IF NOT EXISTS idx_comments_user_ts ON comments (user_key, timestamp DESC);

CREATE TABLE IF NOT EXISTS stickers (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL DEFAULT '',
  name_lower TEXT NOT NULL DEFAULT '',
  tag TEXT NOT NULL DEFAULT 'Semua',
  tag_lower TEXT NOT NULL DEFAULT 'semua',
  url TEXT NOT NULL,
  created_by TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_stickers_created ON stickers (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_stickers_tag ON stickers (tag_lower, created_at DESC);

CREATE TABLE IF NOT EXISTS media_stats (
  slug TEXT PRIMARY KEY,
  title TEXT NOT NULL DEFAULT '',
  cover TEXT NOT NULL DEFAULT '',
  likes INTEGER NOT NULL DEFAULT 0,
  dislikes INTEGER NOT NULL DEFAULT 0,
  views_total INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_stats_likes ON media_stats (likes DESC);
CREATE INDEX IF NOT EXISTS idx_stats_views ON media_stats (views_total DESC);

CREATE TABLE IF NOT EXISTS media_reactions (
  slug TEXT NOT NULL,
  user_key TEXT NOT NULL,
  reaction TEXT NOT NULL, -- 'like' | 'dislike'
  updated_at INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (slug, user_key)
);
CREATE INDEX IF NOT EXISTS idx_reactions_user ON media_reactions (user_key, updated_at DESC);

CREATE TABLE IF NOT EXISTS views_daily (
  day TEXT NOT NULL, -- YYYY-MM-DD
  slug TEXT NOT NULL,
  count INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (day, slug)
);
CREATE INDEX IF NOT EXISTS idx_views_daily_day ON views_daily (day, count DESC);
