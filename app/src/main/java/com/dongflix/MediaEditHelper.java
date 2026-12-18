package com.dongflix;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;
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

	public static void burnOverlaysIntoVideo(
		final Context ctx,
		final Uri inputUri,
		final View overlayStage,
		final TrimCallback callback
	) {
		if (ctx == null || inputUri == null || overlayStage == null || overlayStage.getWidth() <= 0 || overlayStage.getHeight() <= 0) {
			if (callback != null) callback.onError("Overlay tidak valid");
			return;
		}
		final Bitmap overlayBmp;
		try {
			overlayBmp = Bitmap.createBitmap(overlayStage.getWidth(), overlayStage.getHeight(), Bitmap.Config.ARGB_8888);
			Canvas ovC = new Canvas(overlayBmp);
			overlayStage.draw(ovC);
		} catch (Exception e) {
			if (callback != null) callback.onError("Gagal merender overlay");
			return;
		}

		EXEC.execute(new Runnable() {
			@Override public void run() {
				MediaExtractor videoExtractor = new MediaExtractor();
				MediaExtractor audioExtractor = new MediaExtractor();
				MediaCodec decoder = null;
				MediaCodec encoder = null;
				MediaMuxer muxer = null;
				android.opengl.EGLDisplay eglDisplay = android.opengl.EGL14.EGL_NO_DISPLAY;
				android.opengl.EGLContext eglContext = android.opengl.EGL14.EGL_NO_CONTEXT;
				android.opengl.EGLSurface eglSurface = android.opengl.EGL14.EGL_NO_SURFACE;
				Surface encoderSurface = null;
				Surface decoderSurface = null;
				android.graphics.SurfaceTexture surfaceTexture = null;
				try {
					videoExtractor.setDataSource(ctx, inputUri, null);
					int videoTrack = -1;
					MediaFormat inVideoFormat = null;
					for (int i = 0; i < videoExtractor.getTrackCount(); i++) {
						MediaFormat fmt = videoExtractor.getTrackFormat(i);
						String mime = fmt.getString(MediaFormat.KEY_MIME);
						if (mime != null && mime.startsWith("video/")) {
							videoTrack = i;
							inVideoFormat = fmt;
							break;
						}
					}
					if (videoTrack < 0 || inVideoFormat == null) {
						throw new IllegalStateException("Track video tidak ditemukan");
					}
					videoExtractor.selectTrack(videoTrack);

					int rawW = inVideoFormat.getInteger(MediaFormat.KEY_WIDTH);
					int rawH = inVideoFormat.getInteger(MediaFormat.KEY_HEIGHT);
					int rot = inVideoFormat.containsKey(MediaFormat.KEY_ROTATION) ? inVideoFormat.getInteger(MediaFormat.KEY_ROTATION) : 0;
					int outW = (rot == 90 || rot == 270) ? rawH : rawW;
					int outH = (rot == 90 || rot == 270) ? rawW : rawH;
					// Ensure even dimensions up to 1080p for hardware encoder compatibility
					int maxSide = Math.max(outW, outH);
					if (maxSide > 1080) {
						float sc = 1080f / maxSide;
						outW = Math.round(outW * sc);
						outH = Math.round(outH * sc);
					}
					outW = Math.max(2, (outW / 2) * 2);
					outH = Math.max(2, (outH / 2) * 2);

					MediaFormat encFormat = MediaFormat.createVideoFormat("video/avc", outW, outH);
					encFormat.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
					encFormat.setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000);
					encFormat.setInteger(MediaFormat.KEY_FRAME_RATE, 30);
					encFormat.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);

					encoder = MediaCodec.createEncoderByType("video/avc");
					encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
					encoderSurface = encoder.createInputSurface();
					encoder.start();

					// Setup EGL14 on encoderSurface
					eglDisplay = android.opengl.EGL14.eglGetDisplay(android.opengl.EGL14.EGL_DEFAULT_DISPLAY);
					int[] vers = new int[2];
					android.opengl.EGL14.eglInitialize(eglDisplay, vers, 0, vers, 1);
					int[] cfgAttr = {
						android.opengl.EGL14.EGL_RED_SIZE, 8,
						android.opengl.EGL14.EGL_GREEN_SIZE, 8,
						android.opengl.EGL14.EGL_BLUE_SIZE, 8,
						android.opengl.EGL14.EGL_ALPHA_SIZE, 8,
						android.opengl.EGL14.EGL_RENDERABLE_TYPE, android.opengl.EGL14.EGL_OPENGL_ES2_BIT,
						0x3142, 1, // EGL_RECORDABLE_ANDROID
						android.opengl.EGL14.EGL_NONE
					};
					android.opengl.EGLConfig[] configs = new android.opengl.EGLConfig[1];
					int[] numCfg = new int[1];
					android.opengl.EGL14.eglChooseConfig(eglDisplay, cfgAttr, 0, configs, 0, 1, numCfg, 0);
					int[] ctxAttr = {android.opengl.EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, android.opengl.EGL14.EGL_NONE};
					eglContext = android.opengl.EGL14.eglCreateContext(eglDisplay, configs[0], android.opengl.EGL14.EGL_NO_CONTEXT, ctxAttr, 0);
					eglSurface = android.opengl.EGL14.eglCreateWindowSurface(eglDisplay, configs[0], encoderSurface, new int[]{android.opengl.EGL14.EGL_NONE}, 0);
					android.opengl.EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext);

					// Setup GLES20 shaders + textures
					int[] textures = new int[2];
					android.opengl.GLES20.glGenTextures(2, textures, 0);
					final int oesTexId = textures[0];
					final int ovTexId = textures[1];

					android.opengl.GLES20.glBindTexture(android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId);
					android.opengl.GLES20.glTexParameteri(android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES, android.opengl.GLES20.GL_TEXTURE_MIN_FILTER, android.opengl.GLES20.GL_LINEAR);
					android.opengl.GLES20.glTexParameteri(android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES, android.opengl.GLES20.GL_TEXTURE_MAG_FILTER, android.opengl.GLES20.GL_LINEAR);

					android.opengl.GLES20.glBindTexture(android.opengl.GLES20.GL_TEXTURE_2D, ovTexId);
					android.opengl.GLES20.glTexParameteri(android.opengl.GLES20.GL_TEXTURE_2D, android.opengl.GLES20.GL_TEXTURE_MIN_FILTER, android.opengl.GLES20.GL_LINEAR);
					android.opengl.GLES20.glTexParameteri(android.opengl.GLES20.GL_TEXTURE_2D, android.opengl.GLES20.GL_TEXTURE_MAG_FILTER, android.opengl.GLES20.GL_LINEAR);
					android.opengl.GLUtils.texImage2D(android.opengl.GLES20.GL_TEXTURE_2D, 0, overlayBmp, 0);
					overlayBmp.recycle();

					int oesProg = createGlProgram(
						"uniform mat4 uSTMatrix;\nattribute vec4 aPos;\nattribute vec4 aTex;\nvarying vec2 vTex;\nvoid main(){ gl_Position = aPos; vTex = (uSTMatrix * aTex).xy; }\n",
						"#extension GL_OES_EGL_image_external : require\nprecision mediump float;\nvarying vec2 vTex;\nuniform samplerExternalOES sTex;\nvoid main(){ gl_FragColor = texture2D(sTex, vTex); }\n"
					);
					int ovProg = createGlProgram(
						"attribute vec4 aPos;\nattribute vec4 aTex;\nvarying vec2 vTex;\nvoid main(){ gl_Position = aPos; vTex = aTex.xy; }\n",
						"precision mediump float;\nvarying vec2 vTex;\nuniform sampler2D sTex;\nvoid main(){ gl_FragColor = texture2D(sTex, vTex); }\n"
					);

					final Object frameSync = new Object();
					final boolean[] frameAvailable = new boolean[]{false};
					surfaceTexture = new android.graphics.SurfaceTexture(oesTexId);
					surfaceTexture.setOnFrameAvailableListener(new android.graphics.SurfaceTexture.OnFrameAvailableListener() {
						@Override public void onFrameAvailable(android.graphics.SurfaceTexture st) {
							synchronized (frameSync) {
								frameAvailable[0] = true;
								frameSync.notifyAll();
							}
						}
					});
					decoderSurface = new Surface(surfaceTexture);

					decoder = MediaCodec.createDecoderByType(inVideoFormat.getString(MediaFormat.KEY_MIME));
					decoder.configure(inVideoFormat, decoderSurface, null, 0);
					decoder.start();

					File outFile = new File(ctx.getCacheDir(), "fliix_vid_edit_" + System.currentTimeMillis() + ".mp4");
					muxer = new MediaMuxer(outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

					// Check audio track
					audioExtractor.setDataSource(ctx, inputUri, null);
					int audioTrack = -1;
					MediaFormat audioFmt = null;
					for (int i = 0; i < audioExtractor.getTrackCount(); i++) {
						MediaFormat fmt = audioExtractor.getTrackFormat(i);
						String mime = fmt.getString(MediaFormat.KEY_MIME);
						if (mime != null && mime.startsWith("audio/")) {
							audioTrack = i;
							audioFmt = fmt;
							break;
						}
					}

					int muxerVideoTrack = -1;
					int muxerAudioTrack = -1;
					boolean muxerStarted = false;

					java.nio.FloatBuffer quadBuf = java.nio.ByteBuffer.allocateDirect(4 * 4 * 4).order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer();
					quadBuf.put(new float[]{
						-1f, -1f, 0f, 0f,
						 1f, -1f, 1f, 0f,
						-1f,  1f, 0f, 1f,
						 1f,  1f, 1f, 1f
					});
					java.nio.FloatBuffer ovQuadBuf = java.nio.ByteBuffer.allocateDirect(4 * 4 * 4).order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer();
					ovQuadBuf.put(new float[]{
						-1f, -1f, 0f, 1f,
						 1f, -1f, 1f, 1f,
						-1f,  1f, 0f, 0f,
						 1f,  1f, 1f, 0f
					});
					float[] stMatrix = new float[16];
					float[] identityMat = new float[16];
					android.opengl.Matrix.setIdentityM(identityMat, 0);

					MediaCodec.BufferInfo decInfo = new MediaCodec.BufferInfo();
					MediaCodec.BufferInfo encInfo = new MediaCodec.BufferInfo();
					boolean inputDone = false;
					boolean decoderDone = false;
					boolean encoderDone = false;

					while (!encoderDone) {
						if (!inputDone) {
							int inIdx = decoder.dequeueInputBuffer(10000);
							if (inIdx >= 0) {
								java.nio.ByteBuffer buf = decoder.getInputBuffer(inIdx);
								int sz = videoExtractor.readSampleData(buf, 0);
								if (sz < 0) {
									decoder.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
									inputDone = true;
								} else {
									long pts = videoExtractor.getSampleTime();
									decoder.queueInputBuffer(inIdx, 0, sz, pts, 0);
									videoExtractor.advance();
								}
							}
						}

						if (!decoderDone) {
							int decIdx = decoder.dequeueOutputBuffer(decInfo, 10000);
							if (decIdx >= 0) {
								boolean doRender = decInfo.size != 0;
								decoder.releaseOutputBuffer(decIdx, doRender);
								if (doRender) {
									synchronized (frameSync) {
										while (!frameAvailable[0]) {
											frameSync.wait(2500);
											break;
										}
										frameAvailable[0] = false;
									}
									surfaceTexture.updateTexImage();
									surfaceTexture.getTransformMatrix(stMatrix);

									android.opengl.GLES20.glViewport(0, 0, outW, outH);
									android.opengl.GLES20.glClearColor(0f, 0f, 0f, 1f);
									android.opengl.GLES20.glClear(android.opengl.GLES20.GL_COLOR_BUFFER_BIT);
									android.opengl.GLES20.glDisable(android.opengl.GLES20.GL_BLEND);

									drawGlQuad(oesProg, android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId, quadBuf, stMatrix);

									android.opengl.GLES20.glEnable(android.opengl.GLES20.GL_BLEND);
									android.opengl.GLES20.glBlendFunc(android.opengl.GLES20.GL_SRC_ALPHA, android.opengl.GLES20.GL_ONE_MINUS_SRC_ALPHA);
									drawGlQuad(ovProg, android.opengl.GLES20.GL_TEXTURE_2D, ovTexId, ovQuadBuf, null);

									android.opengl.EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, decInfo.presentationTimeUs * 1000L);
									android.opengl.EGL14.eglSwapBuffers(eglDisplay, eglSurface);
								}
								if ((decInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
									encoder.signalEndOfInputStream();
									decoderDone = true;
								}
							}
						}

						while (true) {
							int encIdx = encoder.dequeueOutputBuffer(encInfo, 5000);
							if (encIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
								break;
							} else if (encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
								if (!muxerStarted) {
									muxerVideoTrack = muxer.addTrack(encoder.getOutputFormat());
									if (audioTrack >= 0 && audioFmt != null) {
										muxerAudioTrack = muxer.addTrack(audioFmt);
									}
									muxer.start();
									muxerStarted = true;
								}
							} else if (encIdx >= 0) {
								java.nio.ByteBuffer encoded = encoder.getOutputBuffer(encIdx);
								if ((encInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
									encInfo.size = 0;
								}
								if (encInfo.size != 0 && muxerStarted) {
									encoded.position(encInfo.offset);
									encoded.limit(encInfo.offset + encInfo.size);
									muxer.writeSampleData(muxerVideoTrack, encoded, encInfo);
								}
								encoder.releaseOutputBuffer(encIdx, false);
								if ((encInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
									encoderDone = true;
									break;
								}
							}
						}
					}

					// Copy audio track
					if (muxerStarted && muxerAudioTrack >= 0 && audioTrack >= 0) {
						audioExtractor.selectTrack(audioTrack);
						java.nio.ByteBuffer audioBuf = java.nio.ByteBuffer.allocate(512 * 1024);
						MediaCodec.BufferInfo aInfo = new MediaCodec.BufferInfo();
						while (true) {
							aInfo.offset = 0;
							aInfo.size = audioExtractor.readSampleData(audioBuf, 0);
							if (aInfo.size < 0) break;
							aInfo.presentationTimeUs = audioExtractor.getSampleTime();
							aInfo.flags = audioExtractor.getSampleFlags();
							muxer.writeSampleData(muxerAudioTrack, audioBuf, aInfo);
							audioExtractor.advance();
						}
					}

					if (muxerStarted) {
						muxer.stop();
					}
					final Uri outUri = Uri.fromFile(outFile);
					MAIN.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onSuccess(outUri);
						}
					});
				} catch (final Exception e) {
					MAIN.post(new Runnable() {
						@Override public void run() {
							if (callback != null) callback.onError(e.getMessage() != null ? e.getMessage() : "Gagal merender overlay video");
						}
					});
				} finally {
					try { if (decoder != null) { decoder.stop(); decoder.release(); } } catch (Exception ignored) {}
					try { if (encoder != null) { encoder.stop(); encoder.release(); } } catch (Exception ignored) {}
					try { if (muxer != null) muxer.release(); } catch (Exception ignored) {}
					try { videoExtractor.release(); } catch (Exception ignored) {}
					try { audioExtractor.release(); } catch (Exception ignored) {}
					try { if (decoderSurface != null) decoderSurface.release(); } catch (Exception ignored) {}
					try { if (surfaceTexture != null) surfaceTexture.release(); } catch (Exception ignored) {}
					try {
						if (eglDisplay != android.opengl.EGL14.EGL_NO_DISPLAY) {
							android.opengl.EGL14.eglMakeCurrent(eglDisplay, android.opengl.EGL14.EGL_NO_SURFACE, android.opengl.EGL14.EGL_NO_SURFACE, android.opengl.EGL14.EGL_NO_CONTEXT);
							if (eglSurface != android.opengl.EGL14.EGL_NO_SURFACE) android.opengl.EGL14.eglDestroySurface(eglDisplay, eglSurface);
							if (eglContext != android.opengl.EGL14.EGL_NO_CONTEXT) android.opengl.EGL14.eglDestroyContext(eglDisplay, eglContext);
							android.opengl.EGL14.eglTerminate(eglDisplay);
						}
					} catch (Exception ignored) {}
					try { if (encoderSurface != null) encoderSurface.release(); } catch (Exception ignored) {}
				}
			}
		});
	}

	private static int createGlProgram(String vsSrc, String fsSrc) {
		int vs = android.opengl.GLES20.glCreateShader(android.opengl.GLES20.GL_VERTEX_SHADER);
		android.opengl.GLES20.glShaderSource(vs, vsSrc);
		android.opengl.GLES20.glCompileShader(vs);
		int fs = android.opengl.GLES20.glCreateShader(android.opengl.GLES20.GL_FRAGMENT_SHADER);
		android.opengl.GLES20.glShaderSource(fs, fsSrc);
		android.opengl.GLES20.glCompileShader(fs);
		int prog = android.opengl.GLES20.glCreateProgram();
		android.opengl.GLES20.glAttachShader(prog, vs);
		android.opengl.GLES20.glAttachShader(prog, fs);
		android.opengl.GLES20.glLinkProgram(prog);
		return prog;
	}

	private static void drawGlQuad(int prog, int target, int texId, java.nio.FloatBuffer buf, float[] stMatrix) {
		android.opengl.GLES20.glUseProgram(prog);
		android.opengl.GLES20.glActiveTexture(android.opengl.GLES20.GL_TEXTURE0);
		android.opengl.GLES20.glBindTexture(target, texId);
		int aPos = android.opengl.GLES20.glGetAttribLocation(prog, "aPos");
		int aTex = android.opengl.GLES20.glGetAttribLocation(prog, "aTex");
		buf.position(0);
		android.opengl.GLES20.glVertexAttribPointer(aPos, 2, android.opengl.GLES20.GL_FLOAT, false, 16, buf);
		android.opengl.GLES20.glEnableVertexAttribArray(aPos);
		buf.position(2);
		android.opengl.GLES20.glVertexAttribPointer(aTex, 2, android.opengl.GLES20.GL_FLOAT, false, 16, buf);
		android.opengl.GLES20.glEnableVertexAttribArray(aTex);
		if (stMatrix != null) {
			int uMat = android.opengl.GLES20.glGetUniformLocation(prog, "uSTMatrix");
			if (uMat >= 0) android.opengl.GLES20.glUniformMatrix4fv(uMat, 1, false, stMatrix, 0);
		}
		android.opengl.GLES20.glDrawArrays(android.opengl.GLES20.GL_TRIANGLE_STRIP, 0, 4);
		android.opengl.GLES20.glDisableVertexAttribArray(aPos);
		android.opengl.GLES20.glDisableVertexAttribArray(aTex);
	}
}
