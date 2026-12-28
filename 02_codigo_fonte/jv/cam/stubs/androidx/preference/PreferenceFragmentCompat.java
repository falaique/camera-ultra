package androidx.preference;

import androidx.fragment.app.Fragment;

public abstract class PreferenceFragmentCompat extends Fragment {
  public Preference findPreference(CharSequence key) { return null; }
  public PreferenceScreen getPreferenceScreen() { return null; }
}
