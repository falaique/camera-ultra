package br.clone;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Sem tela propria: abre o seletor de arquivos do sistema, entrega o que foi escolhido a FaixaLut e fecha, para a
 * conversao aparecer sobre a camera ja aberta.
 */
public class ImportaLut extends Activity {
  private static final int PEDE = 43;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (b != null) return;   // recriada: o resultado ainda chega em onActivityResult
    try {
      startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
          .setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), PEDE);
    } catch (Throwable t) {
      Fx.log("lut: seletor " + t);
      Toast.makeText(this, "Não deu para abrir os arquivos", Toast.LENGTH_LONG).show();
      finish();
    }
  }

  @Override
  protected void onActivityResult(int pedido, int resposta, Intent dados) {
    super.onActivityResult(pedido, resposta, dados);
    List<Uri> arquivos = new ArrayList<Uri>();
    if (pedido == PEDE && resposta == RESULT_OK && dados != null) {
      ClipData varios = dados.getClipData();
      for (int i = 0; varios != null && i < varios.getItemCount(); i++) arquivos.add(varios.getItemAt(i).getUri());
      if (arquivos.isEmpty() && dados.getData() != null) arquivos.add(dados.getData());
    }
    for (Uri u : arquivos) {   // a permissao de leitura do seletor morre com esta tela: a conversao segue depois
      try { getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
      catch (Throwable t) { Fx.log("lut: permissao " + t); }
    }
    if (!arquivos.isEmpty()) FaixaLut.carrega(getApplicationContext(), arquivos);
    finish();
    overridePendingTransition(0, 0);
  }
}
