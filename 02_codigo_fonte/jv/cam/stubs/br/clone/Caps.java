package br.clone;
public final class Caps {
  static volatile int appMode;
  static volatile int lastMode;
  static volatile String cam;
  public static volatile boolean last8k;
  static Object pref(String k, Object d) { return d; }
}
