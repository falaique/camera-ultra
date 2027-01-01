package br.clone;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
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
        if (host.getTranslationY() != 0f) host.setTranslationY(0f);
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
        } else if (host instanceof FrameLayout) {
          FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
          lp = flp;
        } else {
          lp = new ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        host.addView(pilula, lp);
        Anim.painel(pilula);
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
      posicionar(host);
      host.post(new Runnable() {
        public void run() { posicionar(host); }
      });
      return true;
    } catch (Throwable t) {
      Log.i("CloneFix", "noitesel: erro " + t);
      return false;
    }
  }

  /** Desloca o seletor Auto/Max para logo acima da fileira de lentes (dentro da borda inferior da previa),
   *  evitando a sobreposicao com zoom_button_list_layout em retrato. */
  private static void posicionar(ViewGroup host) {
    try {
      if (host == null || !host.isAttachedToWindow()) return;
      View root = host.getRootView();
      if (root == null || root.getWidth() >= root.getHeight()) {
        if (host.getTranslationY() != 0f) host.setTranslationY(0f);
        return;
      }
      int h = host.getHeight();
      if (h <= 0) return;
      float d = host.getResources().getDisplayMetrics().density;
      int[] hLoc = new int[2];
      host.getLocationOnScreen(hLoc);
      int rawBottom = Math.round(hLoc[1] - host.getTranslationY()) + h;

      int limite = Integer.MAX_VALUE;
      int idZoom = host.getResources().getIdentifier("zoom_button_list_layout", "id", host.getContext().getPackageName());
      if (idZoom != 0) {
        View zv = root.findViewById(idZoom);
        if (zv != null && zv.getHeight() > 0) {
          int[] zLoc = new int[2];
          zv.getLocationOnScreen(zLoc);
          int zTop = Math.round(zLoc[1] - zv.getTranslationY());
          if (zTop > 0) limite = Math.min(limite, zTop);
        }
      }
      int idPrev = host.getResources().getIdentifier("camera_preview", "id", host.getContext().getPackageName());
      if (idPrev != 0) {
        View pv = root.findViewById(idPrev);
        if (pv != null && pv.getHeight() > 0) {
          int[] pLoc = new int[2];
          pv.getLocationOnScreen(pLoc);
          int pBot = pLoc[1] + pv.getHeight();
          if (pBot > 0) limite = Math.min(limite, pBot);
        }
      }
      if (limite == Integer.MAX_VALUE) return;
      int targetBottom = limite - Math.round(10f * d);
      int shift = rawBottom - targetBottom;
      if (shift > 0 && shift <= Math.round(200f * d)) {
        float ty = -shift;
        if (Math.abs(host.getTranslationY() - ty) > 1f) {
          host.setTranslationY(ty);
          Log.i("CloneFix", "noitesel: pos ty=" + ty + " limite=" + limite + " rawBot=" + rawBottom);
        }
      } else if (host.getTranslationY() != 0f) {
        host.setTranslationY(0f);
      }
    } catch (Throwable t) {
      Log.i("CloneFix", "noitesel: pos erro " + t);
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
