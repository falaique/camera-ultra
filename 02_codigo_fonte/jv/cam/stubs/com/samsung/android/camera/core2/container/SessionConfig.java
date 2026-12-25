package com.samsung.android.camera.core2.container;
import android.view.Surface;
import com.samsung.android.camera.core2.CamDevice;
public class SessionConfig {
  public SurfaceConfigCollector a;
  public CamDevice.SessionStateCallback m;
  public static class SurfaceConfig { public Surface b; }
  public static class PreviewSurfaceConfig extends SurfaceConfig {}
  public static class SurfaceConfigCollector {
    public PreviewSurfaceConfig a;
    public SurfaceConfig b;
  }
}
