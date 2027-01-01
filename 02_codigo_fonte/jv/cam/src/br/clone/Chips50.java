package br.clone;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;

/** 50M: o PhotoZoomController (sd/l) so monta 0,6x, 1x e 5x; aqui entram 2x e 3x. debug.clone.chips50=0 desliga. */
public final class Chips50 {
  private Chips50() {}

  private static final String[] ORDEM = {"BACK_CAMERA_ZOOM_WIDE", "BACK_CAMERA_ZOOM_NORMAL", "BACK_CAMERA_ZOOM_NORMAL_X2",
      "BACK_CAMERA_ZOOM_TELE", "BACK_CAMERA_ZOOM_SECOND_TELE"};

  /** botoes: a lista da Samsung (com nulos); todos: todos os valores do enum. Devolve um vetor do mesmo tipo. */
  public static Object completar(Enum<?>[] botoes, Enum<?>[] todos) {
    List<Enum<?>> r = new ArrayList<Enum<?>>();
    for (String nome : ORDEM) {
      Enum<?> e = achar(botoes, nome);
      if (e == null && (nome.endsWith("NORMAL_X2") || nome.endsWith("ZOOM_TELE"))) e = achar(todos, nome);
      if (e != null) r.add(e);
    }
    return r.toArray((Object[]) Array.newInstance(botoes.getClass().getComponentType(), r.size()));
  }

  private static Enum<?> achar(Enum<?>[] v, String nome) {
    for (Enum<?> e : v) if (e != null && e.name().equals(nome)) return e;
    return null;
  }
}
