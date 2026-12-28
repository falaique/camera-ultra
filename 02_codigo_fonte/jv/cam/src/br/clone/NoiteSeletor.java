package br.clone;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Seletor proprio Auto / Max do modo Noturno (traseira e frontal): pilula segmentada de 1 toque
 * em vidro escuro com destaque amarelo no ativo e tempo em segundos.
 * Rollback: debug.clone.noitesel=0 volta ao seletor nativo da Samsung.
 */
public final class NoiteSeletor {
  private static final int TAG_PILULA = 0x434C4E54; // "CLNT"
  private static final int AMARELO = 0xFFFFD500;
  private static final int FUNDO_VIDRO = 0xCC141416;
  private static final int BORDA_VIDRO = 0x33FFFFFF;
  private static final int TEXTO_INATIVO = 0xFFD8D8DC;
  private static int ultimoTempo = 0;
  private static boolean ultimoAuto = false;

  private NoiteSeletor() {}

  /** Chamado em NightSelectTimeIndicator.g(): garante que a pilula propria ja substitua o seletor nativo desde a abertura. */
  public static boolean garantir(final ViewGroup host) {
    return atualizar(host, ultimoTempo, !Fx.noiteMaxSalvo());
  }

  public static boolean atualizar(final ViewGroup host, int tempoSeg, boolean isAuto) {
    try {
      if (host == null) return false;
      if (tempoSeg > 0) ultimoTempo = tempoSeg;
      ultimoAuto = isAuto;
      boolean ativo = Fx.prop("debug.clone.noitesel", 1f) != 0f;
      View existente = host.findViewWithTag(Integer.valueOf(TAG_PILULA));
      if (!ativo) {
        if (existente != null) {
          host.removeView(existente);
          for (int i = 0; i < host.getChildCount(); i++) host.getChildAt(i).setVisibility(View.VISIBLE);
        }
        return false;
      }

      // Esconde os filhos originais do indicador nativo da Samsung
      for (int i = 0; i < host.getChildCount(); i++) {
        View c = host.getChildAt(i);
        if (!Integer.valueOf(TAG_PILULA).equals(c.getTag())) c.setVisibility(View.GONE);
      }

      LinearLayout pilula;
      TextView btnAuto, btnMax;
      if (existente instanceof LinearLayout && ((LinearLayout) existente).getChildCount() >= 2) {
        pilula = (LinearLayout) existente;
        btnAuto = (TextView) pilula.getChildAt(0);
        btnMax = (TextView) pilula.getChildAt(1);
      } else {
        Context ctx = host.getContext();
        float d = ctx.getResources().getDisplayMetrics().density;
        pilula = new LinearLayout(ctx);
        pilula.setTag(Integer.valueOf(TAG_PILULA));
        pilula.setOrientation(LinearLayout.HORIZONTAL);
        pilula.setGravity(Gravity.CENTER_VERTICAL);
        int padH = Math.round(3 * d), padV = Math.round(3 * d);
        pilula.setPadding(padH, padV, padH, padV);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(FUNDO_VIDRO);
        bg.setCornerRadius(100 * d);
        bg.setStroke(Math.max(1, Math.round(1 * d)), BORDA_VIDRO);
        pilula.setBackground(bg);

        btnAuto = criarSegmento(ctx, d, "Auto");
        btnMax = criarSegmento(ctx, d, "Máx");
        pilula.addView(btnAuto);
        pilula.addView(btnMax);

        btnAuto.setOnClickListener(new View.OnClickListener() {
          public void onClick(View v) { escolher(host, true); }
        });
        btnMax.setOnClickListener(new View.OnClickListener() {
          public void onClick(View v) { escolher(host, false); }
        });

        ViewGroup.LayoutParams lp;
        if (host instanceof RelativeLayout) {
          RelativeLayout.LayoutParams rlp = new RelativeLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
          rlp.addRule(RelativeLayout.CENTER_IN_PARENT);
          lp = rlp;
        } else {
          lp = new ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        host.addView(pilula, lp);
        // Garante que o host abrace a pilula inteira
        ViewGroup.LayoutParams hlp = host.getLayoutParams();
        if (hlp != null && hlp.width > 0) {
          hlp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
          host.setLayoutParams(hlp);
        }
      }

      String suf = tempoSeg > 0 ? " " + tempoSeg + "s" : "";
      btnAuto.setText(isAuto ? "Auto" + suf : "Auto");
      btnMax.setText(!isAuto ? "Máx" + suf : "Máx");
      btnAuto.setContentDescription("Noturno Automático" + (isAuto ? ", selecionado" + suf : ""));
      btnMax.setContentDescription("Noturno Máximo" + (!isAuto ? ", selecionado" + suf : ""));

      float d = host.getContext().getResources().getDisplayMetrics().density;
      estilizar(btnAuto, d, isAuto);
      estilizar(btnMax, d, !isAuto);
      pilula.setVisibility(View.VISIBLE);
      return true;
    } catch (Throwable t) {
      Log.i("CloneFix", "noitesel: erro " + t);
      return false;
    }
  }

  private static TextView criarSegmento(Context ctx, float d, String texto) {
    TextView tv = new TextView(ctx);
    tv.setText(texto);
    tv.setTextSize(12.5f);
    tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
    tv.setGravity(Gravity.CENTER);
    int ph = Math.round(12 * d), pv = Math.round(5 * d);
    tv.setPadding(ph, pv, ph, pv);
    tv.setMinWidth(Math.round(54 * d));
    tv.setSingleLine(true);
    return tv;
  }

  private static void estilizar(TextView tv, float d, boolean sel) {
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(100 * d);
    bg.setColor(sel ? AMARELO : 0x00000000);
    tv.setBackground(bg);
    tv.setTextColor(sel ? 0xFF101012 : TEXTO_INATIVO);
    tv.setSelected(sel);
  }

  private static void escolher(ViewGroup host, boolean auto) {
    try {
      Field fb = host.getClass().getDeclaredField("b");
      fb.setAccessible(true);
      Object listener = fb.get(host);
      if (listener != null) {
        Method mb = listener.getClass().getMethod("b", boolean.class);
        mb.invoke(listener, Boolean.valueOf(auto));
        Log.i("CloneFix", "noitesel: modo -> " + (auto ? "AUTO" : "MAX") + " (cam=" + Caps.cam + ")");
      }
    } catch (Throwable t) {
      Log.i("CloneFix", "noitesel: clique erro " + t);
    }
  }
}
