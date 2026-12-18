package com.dongflix;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Helper for Fliix post editor: photo cropping, overlay compositing, and fast MediaMuxer video trimming.
 */
public final class MediaEditHelper {

	private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
	private static final Handler MAIN = new Handler(Looper.getMainLooper());

	public interface TrimCallback {
		void onSuccess(Uri trimmedUri);
		void onError(String message);
	}

	public interface ThumbnailsCallback {
		void onThumbnailsReady(java.util.ArrayList<Bitmap> frames);
	}

	public static void extractVideoThumbnails(final Context ctx, final Uri uri, final int count, final ThumbnailsCallback cb) {
		EXEC.execute(new Runnable() {
			@Override public void run() {
				final java.util.ArrayList<Bitmap> frames = new java.util.ArrayList<>();
				MediaMetadataRetriever mmr = new MediaMetadataRetriever();
				try {
					mmr.setDataSource(ctx, uri);
					String durStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
					long durMs = durStr != null ? Long.parseLong(durStr) : 0L;
					if (durMs > 0 && count > 0) {
						for (int i = 0; i < count; i++) {
							long timeUs = (durMs * 1000L * i) / Math.max(1, count - 1);
							Bitmap bmp = mmr.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
							if (bmp != null) {
								Bitmap scaled = Bitmap.createScaledBitmap(bmp, 108, 144, true);
								if (scaled != bmp) bmp.recycle();
								frames.add(scaled);
							}
						}
					}
				} catch (Exception ignored) {
				} finally {
					try { mmr.release(); } catch (Exception ignored) {}
				}
				MAIN.post(new Runnable() {
					@Override public void run() {
						if (cb != null) cb.onThumbnailsReady(frames);
					}
				});
			}
		});
	}

	private MediaEditHelper() {
	}

	public static long getVideoDurationMs(Context ctx, Uri uri) {
		MediaMetadataRetriever mmr = new MediaMetadataRetriever();
		try {
			mmr.setDataSource(ctx, uri);
			String dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
			return dur != null ? Long.parseLong(dur) : 0L;
		} catch (Exception e) {
			return 0L;
		} finally {
			try { mmr.release(); } catch (Exception ignored) {}
		}
	}

	public static Uri cropImageToAspect(Context ctx, Uri inputUri, float targetRatio) {
		try {
			Bitmap src = decodeOrientedBitmap(ctx, inputUri, 1920);
			if (src == null) return inputUri;

			Bitmap out = src;
			if (targetRatio > 0f) {
				int w = src.getWidth();
				int h = src.getHeight();
				float curRatio = (float) w / (float) h;
				int cropW = w;
				int cropH = h;
				if (curRatio > targetRatio) {
					cropW = Math.max(1, Math.round(h * targetRatio));
				} else if (curRatio < targetRatio) {
					cropH = Math.max(1, Math.round(w / targetRatio));
				}
				int x = Math.max(0, (w - cropW) / 2);
				int y = Math.max(0, (h - cropH) / 2);
				out = Bitmap.createBitmap(src, x, y, cropW, cropH);
				if (out != src) src.recycle();
			}

			File outFile = new File(ctx.getCacheDir(), "fliix_crop_" + System.currentTimeMillis() + ".jpg");
			FileOutputStream fos = new FileOutputStream(outFile);
			out.compress(Bitmap.CompressFormat.JPEG, 92, fos);
			fos.flush();
			fos.close();
			out.recycle();
			return Uri.fromFile(outFile);
		} catch (Exception e) {
			return inputUri;
		}
	}

	public static Uri compositeOverlaysOnImage(Context ctx, Uri inputUri, View overlayStage) {
		if (overlayStage == null || overlayStage.getWidth() <= 0 || overlayStage.getHeight() <= 0) {
			return inputUri;
		}
		try {
			Bitmap base = decodeOrientedBitmap(ctx, inputUri, 1920);
			if (base == null) return inputUri;

			Bitmap result = base.copy(Bitmap.Config.ARGB_8888, true);
			base.recycle();
			Canvas canvas = new Canvas(result);

			Bitmap overlayBmp = Bitmap.createBitmap(overlayStage.getWidth(), overlayStage.getHeight(), Bitmap.Config.ARGB_8888);
			Canvas ovCanvas = new Canvas(overlayBmp);
			overlayStage.draw(ovCanvas);

			float scale = Math.min(
				(float) result.getWidth() / (float) overlayBmp.getWidth(),
				(float) result.getHeight() / (float) overlayBmp.getHeight()
			);
			float dx = (result.getWidth() - overlayBmp.getWidth() * scale) / 2f;
			float dy = (result.getHeight() - overlayBmp.getHeight() * scale) / 2f;
			Matrix m = new Matrix();
			m.postScale(scale, scale);
			m.postTranslate(dx, dy);
			canvas.drawBitmap(overlayBmp, m, null);
			overlayBmp.recycle();

			File outFile = new File(ctx.getCacheDir(), "fliix_edit_" + System.currentTimeMillis() + ".jpg");
			FileOutputStream fos = new FileOutputStream(outFile);
			result.compress(Bitmap.CompressFormat.JPEG, 92, fos);
			fos.flush();
			fos.close();
			result.recycle();
			return Uri.fromFile(outFile);
		} catch (Exception e) {
			return inputUri;
		}
	}

	private static Bitmap decodeOrientedBitmap(Context ctx, Uri uri, int maxDim) {
		try {
			BitmapFactory.Options bounds = new BitmapFactory.Options();
			bounds.inJustDecodeBounds = true;
			InputStream is1 = ctx.getContentResolver().openInputStream(uri);
			if (is1 != null) {
				BitmapFactory.decodeStream(is1, null, bounds);
				is1.close();
			}
			int sample = 1;
			while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
				sample *= 2;
			}
			BitmapFactory.Options opts = new BitmapFactory.Options();
			opts.inSampleSize = sample;
			InputStream is2 = ctx.getContentResolver().openInputStream(uri);
			if (is2 == null) return null;
			Bitmap bmp = BitmapFactory.decodeStream(is2, null, opts);
			is2.close();
			if (bmp == null) return null;

			int rotation = 0;
			try {
				InputStream isExif = ctx.getContentResolver().openInputStream(uri);
				if (isExif != null) {
					ExifInterface exif = new ExifInterface(isExif);
					int orient = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
					if (orient == ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
					else if (orient == ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
					else if (orient == ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
					isExif.close();
				}
			} catch (Exception ignored) {}

			if (rotation != 0) {
				Matrix mat = new Matrix();
				mat.postRotate(rotation);
				Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), mat, true);
				if (rotated != bmp) bmp.recycle();
				return rotated;
			}
			return bmp;
		} catch (Exception e) {
			return null;
		}
	}

	public static void trimVideo(
		final Context ctx,
		final Uri inputUri,
		final long startMs,
		final long endMs,
		final TrimCallback callback
	) {
		EXEC.execute(new Runnable() {
			@Override
			public void run() {
				MediaExtractor extractor = new MediaExtractor();
				MediaMuxer muxer = null;
				try {
					extractor.setDataSource(ctx, inputUri, null);
					int trackCount = extractor.getTrackCount();
					File outFile = new File(ctx.getCacheDir(), "fliix_trim_" + System.currentTimeMillis() + ".mp4");
					muxer = new MediaMuxer(outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

					HashMap<Integer, Integer> indexMap = new HashMap<>();
					int maxBufferSize = 1024 * 1024;
					for (int i = 0; i < trackCount; i++) {
						MediaFormat format = extractor.getTrackFormat(i);
						String mime = format.getString(MediaFormat.KEY_MIME);
						if (mime != null && (mime.startsWith("video/") || mime.startsWith("audio/"))) {
							extractor.selectTrack(i);
							int dstIndex = muxer.addTrack(format);
							indexMap.put(i, dstIndex);
							if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
								maxBufferSize = Math.max(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
							}
						}
					}

					if (indexMap.isEmpty()) {
						throw new IllegalStateException("Track video tidak ditemukan");
					}

					try {
						MediaMetadataRetriever mmr = new MediaMetadataRetriever();
						mmr.setDataSource(ctx, inputUri);
						String rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
						mmr.release();
						if (rot != null) muxer.setOrientationHint(Integer.parseInt(rot));
					} catch (Exception ignored) {}

					muxer.start();
					long startUs = Math.max(0L, startMs) * 1000L;
					long endUs = Math.max(startUs + 500_000L, endMs * 1000L);
					extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);

					ByteBuffer dstBuf = ByteBuffer.allocate(maxBufferSize);
					MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
					while (true) {
						bufferInfo.offset = 0;
						bufferInfo.size = extractor.readSampleData(dstBuf, 0);
						if (bufferInfo.size < 0) {
							break;
						}
						long sampleTimeUs = extractor.getSampleTime();
						if (sampleTimeUs > endUs) {
							break;
						}
						int trackIndex = extractor.getSampleTrackIndex();
						Integer dstTrack = indexMap.get(trackIndex);
						if (dstTrack != null && sampleTimeUs >= startUs) {
							bufferInfo.presentationTimeUs = sampleTimeUs - startUs;
							bufferInfo.flags = extractor.getSampleFlags();
							muxer.writeSampleData(dstTrack, dstBuf, bufferInfo);
						}
						extractor.advance();
					}

					muxer.stop();
					muxer.release();
					muxer = null;
					extractor.release();

					final Uri outUri = Uri.fromFile(outFile);
					MAIN.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(outUri);
						}
					});
				} catch (final Exception e) {
					if (muxer != null) {
						try { muxer.release(); } catch (Exception ignored) {}
					}
					try { extractor.release(); } catch (Exception ignored) {}
					MAIN.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(e.getMessage() != null ? e.getMessage() : "Gagal memotong video");
						}
					});
				}
			}
		});
	}
}
