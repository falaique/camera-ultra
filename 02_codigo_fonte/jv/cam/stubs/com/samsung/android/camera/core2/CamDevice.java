package com.samsung.android.camera.core2;
import android.hardware.camera2.CaptureRequest;
import android.view.Surface;
import com.samsung.android.camera.core2.container.SessionConfig;
import com.samsung.android.camera.core2.processor.request.ProcessRequestImpl;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public abstract class CamDevice {
  public CamDevice() {}
  public enum CaptureState { IDLE, CAPTURING }
  public interface BurstPictureCallback {}
  public interface MultiPictureCallback {}
  public interface PictureCallback {}
  public interface PictureDepthCallback {}
  public interface PreviewCallback {}
  public interface ThumbnailCallback {}
  public interface PreviewStateCallback {
    void onPreviewCaptureResult(android.hardware.camera2.TotalCaptureResult r, CamCapability c);
    void onPreviewPartialCaptureResult(android.hardware.camera2.CaptureResult r, CamCapability c);
    void onPreviewRequestApplied(int seqId);
    void onPreviewRequestError(android.hardware.camera2.CaptureFailure f);
    void onPreviewRequestRemoved(int seqId);
  }
  public interface RecordStateCallback {
    void onRecordCaptureResult(android.hardware.camera2.TotalCaptureResult r, CamCapability c);
    void onRecordPartialCaptureResult(android.hardware.camera2.CaptureResult r, CamCapability c);
    void onRecordRequestApplied(int seqId);
    void onRecordRequestError(android.hardware.camera2.CaptureFailure f);
    void onRecordRequestRemoved(int seqId);
  }
  public interface SessionStateCallback {
    void onConfigureFailed();
    void onConfigured();
    void onDeviceClosed();
    void onDisconnected();
    void onReady();
    void onSurfacePrepared(Surface s);
  }
  public abstract void A(MultiPictureCallback cb);
  public abstract void B(PictureCallback cb);
  public abstract void C(PictureDepthCallback cb);
  public abstract void D(PreviewCallback cb);
  public abstract void E(ThumbnailCallback cb);
  public abstract void F(CaptureRequest.Key k, Object v);
  public abstract int G(ArrayList list, RecordStateCallback cb);
  public abstract int H(CamDeviceRequestOptions opt);
  public abstract int I(CamDeviceRepeatingRequestCnt cnt, PreviewStateCallback cb);
  public abstract int J(CamDeviceRepeatingRequestCnt cnt, RecordStateCallback cb);
  public abstract int K(CamDeviceRepeatingRequestCnt cnt, PreviewStateCallback cb);
  public abstract int L(CamDeviceRepeatingRequestCnt cnt, RecordStateCallback cb);
  public abstract int M();
  public abstract int N();
  public abstract void O();
  public abstract int P(ProcessRequestImpl.Sequence seq, List list);
  public abstract int Q(CamDeviceRequestOptions opt);
  public abstract void b(Surface s);
  public abstract int c();
  public abstract void d();
  public abstract void e();
  public abstract void f(SessionConfig cfg);
  public abstract void h(SessionConfig cfg);
  public abstract CaptureRequest.Builder i(Set set, int template);
  public abstract CamCapability j();
  public abstract CaptureState k();
  public abstract String m();
  public abstract CamDeviceRepeatingState n();
  public abstract int p(int v);
  public abstract void s(Surface s);
  public abstract int t();
  public abstract void u(int v);
  public abstract void v(int a, int b);
  public abstract void w(int v);
  public abstract void x(BurstPictureCallback cb);
  public abstract void y(int v);
  public abstract void z(PreviewCallback cb);
}
