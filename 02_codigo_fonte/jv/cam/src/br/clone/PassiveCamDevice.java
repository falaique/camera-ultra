package br.clone;

import android.hardware.camera2.CaptureRequest;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Surface;
import com.samsung.android.camera.core2.CamCapability;
import com.samsung.android.camera.core2.CamDevice;
import com.samsung.android.camera.core2.CamDeviceRepeatingRequestCnt;
import com.samsung.android.camera.core2.CamDeviceRepeatingState;
import com.samsung.android.camera.core2.CamDeviceRequestOptions;
import com.samsung.android.camera.core2.container.SessionConfig;
import com.samsung.android.camera.core2.processor.request.ProcessRequestImpl;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * CamDevice passivo para o Maker B no modo 2 lentes traseiras (1 CameraDevice "0" + 2 fluxos fisicos).
 * Delega CamCapability e criacao de CaptureRequest.Builder ao CamDevice-0 real, captura as superficies
 * de B em f/h(SessionConfig) para anexar na sessao unica do Maker A, e evita qualquer chamada de hardware
 * conflitante (createCaptureSession, setRepeating, close) no device real.
 */
public final class PassiveCamDevice extends CamDevice {
  private final CamDevice real0;
  private final Handler mainH = new Handler(Looper.getMainLooper());
  private volatile SessionStateCallback sessCb;
  private volatile PreviewStateCallback prevCb;
  private volatile RecordStateCallback recCb;
  private volatile int repMode = 0; // 0=stopped, 1=preview, 2=record

  public PassiveCamDevice(CamDevice real0) {
    this.real0 = real0;
  }

  public CamDevice getReal0() { return real0; }

  public SessionStateCallback getSessionCb() { return sessCb; }

  public void notifyConfigured() {
    final SessionStateCallback cb = sessCb;
    if (cb != null) mainH.post(new Runnable() { public void run() { try { cb.onConfigured(); } catch (Throwable ignored) {} } });
  }

  public void notifyReady() {
    final SessionStateCallback cb = sessCb;
    if (cb != null) mainH.post(new Runnable() { public void run() { try { cb.onReady(); } catch (Throwable ignored) {} } });
  }

  public void notifyConfigureFailed() {
    final SessionStateCallback cb = sessCb;
    if (cb != null) mainH.post(new Runnable() { public void run() { try { cb.onConfigureFailed(); } catch (Throwable ignored) {} } });
  }

  private volatile boolean closedSent = false;
  public boolean isClosedSent() { return closedSent; }

  /** Sincrono (como o device real faz antes da reabertura): se for postado na thread principal, a reabertura
   *  roda antes e o Maker B fica preso em CONNECTED -> "invalid state transition CONNECTED -> CONNECTING" -> SHUTDOWN. */
  public void notifyClosed() {
    final SessionStateCallback cb = sessCb;
    if (cb == null || closedSent) return;
    closedSent = true;
    try { cb.onDeviceClosed(); Log.i("CloneFix", "dualrear: PassiveCamDevice onDeviceClosed entregue"); }
    catch (Throwable t) { Log.e("CloneFix", "dualrear: PassiveCamDevice onDeviceClosed erro " + t); }
  }

  @Override public void f(SessionConfig cfg) { captureSession(cfg); }
  @Override public void h(SessionConfig cfg) { captureSession(cfg); }

  private void captureSession(SessionConfig cfg) {
    try {
      if (cfg != null) {
        this.closedSent = false;
        this.sessCb = cfg.m;
        Surface prev = (cfg.a != null && cfg.a.a != null) ? cfg.a.a.b : null;
        Surface rec = (cfg.a != null && cfg.a.b != null) ? cfg.a.b.b : null;
        Log.i("CloneFix", "dualrear: PassiveCamDevice capturou sessao B prev=" + prev + " rec=" + rec);
        Fx.dualRearRegisterSub(this, prev, rec);
      }
    } catch (Throwable t) {
      Log.e("CloneFix", "dualrear: PassiveCamDevice captureSession erro " + t);
    }
  }

  @Override public CaptureRequest.Builder i(Set set, int template) {
    return real0.i(null, template);
  }

  @Override public CamCapability j() { return real0.j(); }
  @Override public CaptureState k() { return real0.k(); }
  @Override public String m() { return "1"; }
  @Override public CamDeviceRepeatingState n() { return real0.n(); }

  @Override public int I(CamDeviceRepeatingRequestCnt cnt, final PreviewStateCallback cb) {
    this.prevCb = cb;
    this.repMode = 1;
    if (cb != null) mainH.post(new Runnable() { public void run() { try { cb.onPreviewRequestApplied(0); } catch (Throwable ignored) {} } });
    return 0;
  }

  @Override public int K(CamDeviceRepeatingRequestCnt cnt, final PreviewStateCallback cb) {
    return I(cnt, cb);
  }

  @Override public int J(CamDeviceRepeatingRequestCnt cnt, final RecordStateCallback cb) {
    this.recCb = cb;
    this.repMode = 2;
    if (cb != null) mainH.post(new Runnable() { public void run() { try { cb.onRecordRequestApplied(0); } catch (Throwable ignored) {} } });
    return 0;
  }

  @Override public int L(CamDeviceRepeatingRequestCnt cnt, final RecordStateCallback cb) {
    return J(cnt, cb);
  }

  @Override public int G(ArrayList list, final RecordStateCallback cb) {
    return J(null, cb);
  }

  @Override public void O() {
    if (repMode == 2 && recCb != null) {
      final RecordStateCallback cb = recCb;
      mainH.post(new Runnable() { public void run() { try { cb.onRecordRequestRemoved(0); } catch (Throwable ignored) {} } });
    }
    if (repMode == 1 && prevCb != null) {
      final PreviewStateCallback cb = prevCb;
      mainH.post(new Runnable() { public void run() { try { cb.onPreviewRequestRemoved(0); } catch (Throwable ignored) {} } });
    }
    repMode = 0;
  }

  @Override public void d() { notifyClosed(); }
  @Override public void e() { notifyClosed(); }

  @Override public void s(final Surface s) {
    final SessionStateCallback cb = sessCb;
    if (cb != null && s != null) {
      mainH.post(new Runnable() { public void run() { try { cb.onSurfacePrepared(s); } catch (Throwable ignored) {} } });
    }
  }

  @Override public void b(Surface s) {}
  @Override public int c() { return 0; }
  @Override public int M() { return 0; }
  @Override public int N() { return 0; }
  @Override public int P(ProcessRequestImpl.Sequence seq, List list) { return 0; }
  @Override public int Q(CamDeviceRequestOptions opt) { return 0; }
  @Override public int H(CamDeviceRequestOptions opt) { return 0; }
  @Override public int p(int v) { return 0; }
  @Override public int t() { return 0; }
  @Override public void u(int v) {}
  @Override public void v(int a, int b) {}
  @Override public void w(int v) {}
  @Override public void y(int v) {}
  @Override public void F(CaptureRequest.Key k, Object v) {}
  @Override public void x(BurstPictureCallback cb) {}
  @Override public void z(PreviewCallback cb) {}
  @Override public void A(MultiPictureCallback cb) {}
  @Override public void B(PictureCallback cb) {}
  @Override public void C(PictureDepthCallback cb) {}
  @Override public void D(PreviewCallback cb) {}
  @Override public void E(ThumbnailCallback cb) {}
}
