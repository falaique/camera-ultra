package br.clone;

import java.util.WeakHashMap;

/** Quais makers precisam refazer os builders guardados depois de uma troca de lente. Cada maker refaz uma vez, no
 *  proximo builder que criar (ao ser religado). Apagar na hora da troca deixava sem builder os ajustes ainda na fila do
 *  motor (toque na tela + troca de lente com RAW derrubava a camera, 24/12/2026). */
public final class BuildersVelhos {
  private final WeakHashMap<Object, Integer> feito = new WeakHashMap<Object, Integer>();
  private int troca;

  public synchronized void trocou() { troca++; }

  public synchronized boolean refazer(Object maker) {
    if (troca == 0) return false;
    Integer v = feito.get(maker);
    if (v != null && v.intValue() == troca) return false;
    feito.put(maker, troca);
    return true;
  }
}
