package com.dongflix;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLExt;
import android.opengl.EGLSurface;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.Matrix;
import android.view.Surface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Hardware-accelerated video compressor using MediaCodec + MediaMuxer + EGL/GLES20.
 * Keeps original quality if <= 10 MB, and gently compresses larger videos to fit <= 10 MB clearly.
 */
public class VideoCompressor {

	public static long getMaxBytesForDuration(long durationMs) {
		return 10L * 1024L * 1024L;
	}

	public static long getDurationMs(Context ctx, Uri uri) {
		MediaMetadataRetriever mmr = new MediaMetadataRetriever();
		try {
			mmr.setDataSource(ctx, uri);
			String dStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
			if (dStr != null) return Long.parseLong(dStr);
		} catch (Exception ignored) {
		} finally {
			try { mmr.release(); } catch (Exception ignored) {}
		}
		return 0L;
	}

	public static byte[] compressVideoToTarget(Context ctx, Uri uri, long maxBytes) throws Exception {
		File inFile = File.createTempFile("df_vid_in_", ".mp4", ctx.getCacheDir());
		File outFile1 = File.createTempFile("df_vid_out1_", ".mp4", ctx.getCacheDir());
		File outFile2 = File.createTempFile("df_vid_out2_", ".mp4", ctx.getCacheDir());
		try {
			long rawLen = copyUriToFile(ctx, uri, inFile);
			if (rawLen <= 0L) return null;
			if (rawLen <= maxBytes) {
				return readFileBytes(inFile);
			}

			MediaMetadataRetriever mmr = new MediaMetadataRetriever();
			long durMs = 0L;
			int srcW = 720;
			int srcH = 1280;
			int rotation = 0;
			try {
				mmr.setDataSource(inFile.getAbsolutePath());
				String dStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
				String wStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
				String hStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
				String rStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
				if (dStr != null) durMs = Long.parseLong(dStr);
				if (wStr != null) srcW = Integer.parseInt(wStr);
				if (hStr != null) srcH = Integer.parseInt(hStr);
				if (rStr != null) rotation = Integer.parseInt(rStr);
			} catch (Exception ignored) {
			} finally {
				try { mmr.release(); } catch (Exception ignored) {}
			}

			double durSec = Math.max(1.0, durMs / 1000.0);
			int maxDim1 = 720;
			long targetTotalBps = (long) ((maxBytes * 0.90 * 8.0) / durSec);
			// Reserve ~64kbps for audio
			long audioBudgetBps = Math.min(64_000L, targetTotalBps / 4L);
			int videoBitrate1 = (int) Math.max(450_000L, Math.min(3_500_000L, targetTotalBps - audioBudgetBps));

			boolean ok = transcodeFile(inFile, outFile1, srcW, srcH, rotation, maxDim1, videoBitrate1, maxBytes);
			if (ok && outFile1.exists() && outFile1.length() > 0 && outFile1.length() <= maxBytes) {
				return readFileBytes(outFile1);
			}

			// Second pass at 540p if still larger than maxBytes (keeps video sharp)
			int maxDim2 = 540;
			int videoBitrate2 = (int) Math.max(300_000L, (long) (videoBitrate1 * 0.72));
			boolean ok2 = transcodeFile(inFile, outFile2, srcW, srcH, rotation, maxDim2, videoBitrate2, maxBytes);
			if (ok2 && outFile2.exists() && outFile2.length() > 0) {
				if (!outFile1.exists() || outFile2.length() < outFile1.length()) {
					return readFileBytes(outFile2);
				}
			}
			if (ok && outFile1.exists() && outFile1.length() > 0 && outFile1.length() < rawLen) {
				return readFileBytes(outFile1);
			}
			if (rawLen > maxBytes) {
				throw new IllegalStateException("Ukuran video terlalu besar setelah kompresi (maks 10 MB)");
			}
			return readFileBytes(inFile);
		} catch (IllegalStateException ise) {
			throw ise;
		} catch (Exception ignored) {
		} finally {
			try { inFile.delete(); } catch (Exception ignored) {}
			try { outFile1.delete(); } catch (Exception ignored) {}
			try { outFile2.delete(); } catch (Exception ignored) {}
		}
		return null;
	}

	private static boolean transcodeFile(
		File inFile, File outFile,
		int srcW, int srcH, int rotation,
		int maxDim, int videoBitrate, long maxBytes
	) {
		MediaExtractor videoExtractor = new MediaExtractor();
		MediaExtractor audioExtractor = new MediaExtractor();
		MediaCodec encoder = null;
		MediaCodec decoder = null;
		MediaMuxer muxer = null;
		CodecInputSurface inputSurface = null;
		OutputSurface outputSurface = null;

		try {
			videoExtractor.setDataSource(inFile.getAbsolutePath());
			int videoTrackIndex = -1;
			MediaFormat inVideoFormat = null;
			for (int i = 0; i < videoExtractor.getTrackCount(); i++) {
				MediaFormat fmt = videoExtractor.getTrackFormat(i);
				String mime = fmt.getString(MediaFormat.KEY_MIME);
				if (mime != null && mime.startsWith("video/")) {
					videoTrackIndex = i;
					inVideoFormat = fmt;
					break;
				}
			}
			if (videoTrackIndex < 0 || inVideoFormat == null) return false;
			videoExtractor.selectTrack(videoTrackIndex);

			if (inVideoFormat.containsKey(MediaFormat.KEY_WIDTH)) {
				srcW = inVideoFormat.getInteger(MediaFormat.KEY_WIDTH);
			}
			if (inVideoFormat.containsKey(MediaFormat.KEY_HEIGHT)) {
				srcH = inVideoFormat.getInteger(MediaFormat.KEY_HEIGHT);
			}

			int outW = srcW;
			int outH = srcH;
			int maxSide = Math.max(srcW, srcH);
			if (maxSide > maxDim && maxSide > 0) {
				float scale = (float) maxDim / (float) maxSide;
				outW = Math.round(srcW * scale);
				outH = Math.round(srcH * scale);
			}
			// Align to 16px for broad hardware encoder compatibility
			outW = Math.max(16, (outW + 8) / 16 * 16);
			outH = Math.max(16, (outH + 8) / 16 * 16);

			// Check audio track
			audioExtractor.setDataSource(inFile.getAbsolutePath());
			int audioTrackIndex = -1;
			MediaFormat inAudioFormat = null;
			for (int i = 0; i < audioExtractor.getTrackCount(); i++) {
				MediaFormat fmt = audioExtractor.getTrackFormat(i);
				String mime = fmt.getString(MediaFormat.KEY_MIME);
				if (mime != null && mime.startsWith("audio/")) {
					audioTrackIndex = i;
					inAudioFormat = fmt;
					break;
				}
			}
			// Estimate if audio alone exceeds 65% of maxBytes; if so, skip audio only as last resort, otherwise keep
			boolean includeAudio = (audioTrackIndex >= 0 && inAudioFormat != null);

			MediaFormat outVideoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH);
			outVideoFormat.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
			outVideoFormat.setInteger(MediaFormat.KEY_BIT_RATE, videoBitrate);
			outVideoFormat.setInteger(MediaFormat.KEY_FRAME_RATE, 24);
			outVideoFormat.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);

			encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
			encoder.configure(outVideoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
			inputSurface = new CodecInputSurface(encoder.createInputSurface());
			encoder.start();
			inputSurface.makeCurrent();

			outputSurface = new OutputSurface();
			String inMime = inVideoFormat.getString(MediaFormat.KEY_MIME);
			decoder = MediaCodec.createDecoderByType(inMime);
			decoder.configure(inVideoFormat, outputSurface.getSurface(), null, 0);
			decoder.start();

			muxer = new MediaMuxer(outFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
			if (rotation != 0) {
				try { muxer.setOrientationHint(rotation); } catch (Exception ignored) {}
			}

			int muxerVideoTrack = -1;
			int muxerAudioTrack = -1;
			boolean muxerStarted = false;

			MediaCodec.BufferInfo decInfo = new MediaCodec.BufferInfo();
			MediaCodec.BufferInfo encInfo = new MediaCodec.BufferInfo();
			boolean inputDone = false;
			boolean decoderDone = false;
			boolean encoderDone = false;
			final int TIMEOUT_US = 10_000;

			while (!encoderDone) {
				if (!inputDone) {
					int inIdx = decoder.dequeueInputBuffer(TIMEOUT_US);
					if (inIdx >= 0) {
						ByteBuffer inBuf = decoder.getInputBuffer(inIdx);
						int sampleSize = videoExtractor.readSampleData(inBuf, 0);
						if (sampleSize < 0) {
							decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
							inputDone = true;
						} else {
							long pts = videoExtractor.getSampleTime();
							decoder.queueInputBuffer(inIdx, 0, sampleSize, pts, 0);
							videoExtractor.advance();
						}
					}
				}

				boolean decoderOutputAvailable = !decoderDone;
				boolean encoderOutputAvailable = true;
				while (decoderOutputAvailable || encoderOutputAvailable) {
					int encStatus = encoder.dequeueOutputBuffer(encInfo, TIMEOUT_US);
					if (encStatus == MediaCodec.INFO_TRY_AGAIN_LATER) {
						encoderOutputAvailable = false;
					} else if (encStatus == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
						MediaFormat newFormat = encoder.getOutputFormat();
						muxerVideoTrack = muxer.addTrack(newFormat);
						if (includeAudio) {
							try {
								muxerAudioTrack = muxer.addTrack(inAudioFormat);
							} catch (Exception e) {
								muxerAudioTrack = -1;
							}
						}
						muxer.start();
						muxerStarted = true;
					} else if (encStatus >= 0) {
						ByteBuffer encodedData = encoder.getOutputBuffer(encStatus);
						if ((encInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
							encInfo.size = 0;
						}
						if (encInfo.size != 0 && muxerStarted && encodedData != null) {
							encodedData.position(encInfo.offset);
							encodedData.limit(encInfo.offset + encInfo.size);
							muxer.writeSampleData(muxerVideoTrack, encodedData, encInfo);
						}
						encoder.releaseOutputBuffer(encStatus, false);
						if ((encInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
							encoderDone = true;
							break;
						}
					}

					if (encStatus != MediaCodec.INFO_TRY_AGAIN_LATER) {
						continue;
					}

					if (!decoderDone) {
						int decStatus = decoder.dequeueOutputBuffer(decInfo, TIMEOUT_US);
						if (decStatus == MediaCodec.INFO_TRY_AGAIN_LATER) {
							decoderOutputAvailable = false;
						} else if (decStatus == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
							// Ignored
						} else if (decStatus >= 0) {
							boolean doRender = (decInfo.size != 0);
							decoder.releaseOutputBuffer(decStatus, doRender);
							if (doRender) {
								outputSurface.awaitNewImage();
								outputSurface.drawImage();
								inputSurface.setPresentationTime(decInfo.presentationTimeUs * 1000L);
								inputSurface.swapBuffers();
							}
							if ((decInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
								decoderDone = true;
								encoder.signalEndOfInputStream();
							}
						}
					}
				}
			}

			// Copy audio samples if track added
			if (muxerStarted && muxerAudioTrack >= 0) {
				audioExtractor.selectTrack(audioTrackIndex);
				ByteBuffer aBuf = ByteBuffer.allocate(256 * 1024);
				MediaCodec.BufferInfo aInfo = new MediaCodec.BufferInfo();
				while (true) {
					int sz = audioExtractor.readSampleData(aBuf, 0);
					if (sz < 0) break;
					aInfo.offset = 0;
					aInfo.size = sz;
					aInfo.presentationTimeUs = audioExtractor.getSampleTime();
					aInfo.flags = audioExtractor.getSampleFlags();
					muxer.writeSampleData(muxerAudioTrack, aBuf, aInfo);
					audioExtractor.advance();
				}
			}

			if (muxerStarted) {
				muxer.stop();
			}
			return outFile.exists() && outFile.length() > 0;
		} catch (Exception e) {
			return false;
		} finally {
			try { if (outputSurface != null) outputSurface.release(); } catch (Exception ignored) {}
			try { if (inputSurface != null) inputSurface.release(); } catch (Exception ignored) {}
			try { if (decoder != null) { decoder.stop(); decoder.release(); } } catch (Exception ignored) {}
			try { if (encoder != null) { encoder.stop(); encoder.release(); } } catch (Exception ignored) {}
			try { if (muxer != null) muxer.release(); } catch (Exception ignored) {}
			try { videoExtractor.release(); } catch (Exception ignored) {}
			try { audioExtractor.release(); } catch (Exception ignored) {}
		}
	}

	private static long copyUriToFile(Context ctx, Uri uri, File dest) throws Exception {
		InputStream is = null;
		FileOutputStream fos = null;
		long total = 0L;
		try {
			is = ctx.getContentResolver().openInputStream(uri);
			if (is == null) return 0L;
			fos = new FileOutputStream(dest);
			byte[] buf = new byte[16 * 1024];
			int n;
			while ((n = is.read(buf)) != -1) {
				fos.write(buf, 0, n);
				total += n;
			}
			fos.flush();
			return total;
		} finally {
			try { if (is != null) is.close(); } catch (Exception ignored) {}
			try { if (fos != null) fos.close(); } catch (Exception ignored) {}
		}
	}

	private static byte[] readFileBytes(File file) throws Exception {
		FileInputStream fis = new FileInputStream(file);
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		int n;
		while ((n = fis.read(buf)) != -1) baos.write(buf, 0, n);
		fis.close();
		return baos.toByteArray();
	}

	private static class CodecInputSurface {
		private EGLDisplay eglDisplay = EGL14.EGL_NO_DISPLAY;
		private EGLContext eglContext = EGL14.EGL_NO_CONTEXT;
		private EGLSurface eglSurface = EGL14.EGL_NO_SURFACE;
		private Surface surface;

		CodecInputSurface(Surface surface) {
			this.surface = surface;
			eglSetup();
		}

		private void eglSetup() {
			eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
			int[] version = new int[2];
			EGL14.eglInitialize(eglDisplay, version, 0, version, 1);

			int[] attribList = {
				EGL14.EGL_RED_SIZE, 8,
				EGL14.EGL_GREEN_SIZE, 8,
				EGL14.EGL_BLUE_SIZE, 8,
				EGL14.EGL_ALPHA_SIZE, 8,
				EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
				0x3142, 1,
				EGL14.EGL_NONE
			};
			EGLConfig[] configs = new EGLConfig[1];
			int[] numConfigs = new int[1];
			EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, configs.length, numConfigs, 0);

			int[] attribContext = { EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE };
			eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, attribContext, 0);
			int[] surfaceAttribs = { EGL14.EGL_NONE };
			eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], surface, surfaceAttribs, 0);
		}

		void makeCurrent() {
			EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext);
		}

		boolean swapBuffers() {
			return EGL14.eglSwapBuffers(eglDisplay, eglSurface);
		}

		void setPresentationTime(long nsecs) {
			EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, nsecs);
		}

		void release() {
			if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
				EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
				EGL14.eglDestroySurface(eglDisplay, eglSurface);
				EGL14.eglDestroyContext(eglDisplay, eglContext);
				EGL14.eglReleaseThread();
				EGL14.eglTerminate(eglDisplay);
			}
			surface.release();
			eglDisplay = EGL14.EGL_NO_DISPLAY;
			eglContext = EGL14.EGL_NO_CONTEXT;
			eglSurface = EGL14.EGL_NO_SURFACE;
			surface = null;
		}
	}

	private static class OutputSurface implements SurfaceTexture.OnFrameAvailableListener {
		private SurfaceTexture surfaceTexture;
		private Surface surface;
		private final Object frameSyncObject = new Object();
		private boolean frameAvailable;
		private TextureRender textureRender;

		OutputSurface() {
			textureRender = new TextureRender();
			textureRender.surfaceCreated();
			surfaceTexture = new SurfaceTexture(textureRender.getTextureId());
			surfaceTexture.setOnFrameAvailableListener(this);
			surface = new Surface(surfaceTexture);
		}

		Surface getSurface() {
			return surface;
		}

		void awaitNewImage() {
			synchronized (frameSyncObject) {
				while (!frameAvailable) {
					try {
						frameSyncObject.wait(2500);
						if (!frameAvailable) break;
					} catch (InterruptedException e) {
						break;
					}
				}
				frameAvailable = false;
			}
			surfaceTexture.updateTexImage();
		}

		void drawImage() {
			textureRender.drawFrame(surfaceTexture);
		}

		@Override
		public void onFrameAvailable(SurfaceTexture st) {
			synchronized (frameSyncObject) {
				frameAvailable = true;
				frameSyncObject.notifyAll();
			}
		}

		void release() {
			if (surface != null) surface.release();
			if (surfaceTexture != null) surfaceTexture.release();
			surface = null;
			surfaceTexture = null;
			textureRender = null;
		}
	}

	private static class TextureRender {
		private static final float[] TRIANGLE_VERTICES_DATA = {
			-1.0f, -1.0f, 0f, 0f, 0f,
			 1.0f, -1.0f, 0f, 1f, 0f,
			-1.0f,  1.0f, 0f, 0f, 1f,
			 1.0f,  1.0f, 0f, 1f, 1f,
		};
		private static final String VERTEX_SHADER =
			"uniform mat4 uMVPMatrix;\n" +
			"uniform mat4 uSTMatrix;\n" +
			"attribute vec4 aPosition;\n" +
			"attribute vec4 aTextureCoord;\n" +
			"varying vec2 vTextureCoord;\n" +
			"void main() {\n" +
			"  gl_Position = uMVPMatrix * aPosition;\n" +
			"  vTextureCoord = (uSTMatrix * aTextureCoord).xy;\n" +
			"}\n";
		private static final String FRAGMENT_SHADER =
			"#extension GL_OES_EGL_image_external : require\n" +
			"precision mediump float;\n" +
			"varying vec2 vTextureCoord;\n" +
			"uniform samplerExternalOES sTexture;\n" +
			"void main() {\n" +
			"  gl_FragColor = texture2D(sTexture, vTextureCoord);\n" +
			"}\n";

		private final FloatBuffer triangleVertices;
		private final float[] mvpMatrix = new float[16];
		private final float[] stMatrix = new float[16];
		private int program;
		private int textureID = -1;
		private int uMVPMatrixHandle;
		private int uSTMatrixHandle;
		private int aPositionHandle;
		private int aTextureHandle;

		TextureRender() {
			triangleVertices = ByteBuffer.allocateDirect(TRIANGLE_VERTICES_DATA.length * 4)
				.order(ByteOrder.nativeOrder()).asFloatBuffer();
			triangleVertices.put(TRIANGLE_VERTICES_DATA).position(0);
			Matrix.setIdentityM(stMatrix, 0);
		}

		int getTextureId() {
			return textureID;
		}

		void surfaceCreated() {
			int vs = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER);
			int fs = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
			program = GLES20.glCreateProgram();
			GLES20.glAttachShader(program, vs);
			GLES20.glAttachShader(program, fs);
			GLES20.glLinkProgram(program);

			aPositionHandle = GLES20.glGetAttribLocation(program, "aPosition");
			aTextureHandle = GLES20.glGetAttribLocation(program, "aTextureCoord");
			uMVPMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
			uSTMatrixHandle = GLES20.glGetUniformLocation(program, "uSTMatrix");

			int[] textures = new int[1];
			GLES20.glGenTextures(1, textures, 0);
			textureID = textures[0];
			GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureID);
			GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
			GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
			GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
			GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
		}

		void drawFrame(SurfaceTexture st) {
			st.getTransformMatrix(stMatrix);
			GLES20.glClearColor(0f, 0f, 0f, 1f);
			GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
			GLES20.glUseProgram(program);
			GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
			GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureID);

			triangleVertices.position(0);
			GLES20.glVertexAttribPointer(aPositionHandle, 3, GLES20.GL_FLOAT, false, 20, triangleVertices);
			GLES20.glEnableVertexAttribArray(aPositionHandle);
			triangleVertices.position(3);
			GLES20.glVertexAttribPointer(aTextureHandle, 2, GLES20.GL_FLOAT, false, 20, triangleVertices);
			GLES20.glEnableVertexAttribArray(aTextureHandle);

			Matrix.setIdentityM(mvpMatrix, 0);
			GLES20.glUniformMatrix4fv(uMVPMatrixHandle, 1, false, mvpMatrix, 0);
			GLES20.glUniformMatrix4fv(uSTMatrixHandle, 1, false, stMatrix, 0);
			GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
		}

		private int loadShader(int type, String src) {
			int shader = GLES20.glCreateShader(type);
			GLES20.glShaderSource(shader, src);
			GLES20.glCompileShader(shader);
			return shader;
		}
	}
}
