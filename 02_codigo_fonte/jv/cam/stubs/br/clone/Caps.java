package br.clone;
public final class Caps {
  static volatile int appMode;
  static volatile float zoomReq;
  static volatile int lastMode;
  static volatile String cam;
  static volatile boolean plain;
  static boolean rawOn() { return false; }
  static boolean videoMode(int m) { return false; }
  public static volatile boolean last8k;
  static Object pref(String k, Object d) { return d; }
}
