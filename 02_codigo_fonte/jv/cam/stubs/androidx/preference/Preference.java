package androidx.preference;

import android.content.Context;
import android.content.res.ColorStateList;

public class Preference {
  public interface OnPreferenceClickListener {
    boolean onPreferenceClick(Preference preference);
  }
  public interface OnPreferenceChangeListener {
    boolean onPreferenceChange(Preference preference, Object newValue);
  }
  public Preference(Context context) {}
  public Context getContext() { return null; }
  public String getKey() { return null; }
  public int getOrder() { return 0; }
  public final boolean isVisible() { return true; }
  public void notifyChanged() {}
  public void seslSetSummaryColor(int color) {}
  public void seslSetSummaryColor(ColorStateList color) {}
  public void setEnabled(boolean enabled) {}
  public void setIconSpaceReserved(boolean iconSpaceReserved) {}
  public void setKey(String key) {}
  public void setOnPreferenceChangeListener(OnPreferenceChangeListener listener) {}
  public void setOnPreferenceClickListener(OnPreferenceClickListener listener) {}
  public void setOrder(int order) {}
  public void setPersistent(boolean persistent) {}
  public void setSingleLineTitle(boolean singleLineTitle) {}
  public void setSummary(CharSequence summary) {}
  public void setTitle(CharSequence title) {}
  public final void setVisible(boolean visible) {}
}
