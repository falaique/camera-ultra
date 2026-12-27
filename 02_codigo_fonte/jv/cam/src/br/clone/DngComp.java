package br.clone;

import android.os.ParcelFileDescriptor;
import android.util.Log;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;

/**
 * DNG comprimido sem perdas: o br.clone.Dng grava num temporário do cache e daqui sai comprimido para o
 * item do MediaStore (ainda pendente). debug.clone.dngcomp=1 liga; desligado, grava direto como antes.
 * Se a compressão falhar, o original é copiado; se a cópia falhar, a exceção sobe e o item não é publicado.
 */
public final class DngComp {
    private DngComp() {
    }

    private static final class Temporario extends FileOutputStream {
        final File arquivo;

        Temporario(File f) throws FileNotFoundException {
            super(f);
            arquivo = f;
        }
    }

    /** No lugar de new FileOutputStream(fd). */
    public static FileOutputStream abre(FileDescriptor fd) {
        if (Fx.prop("debug.clone.dngcomp", 1f) != 0f) {
            try {
                File pasta = Raw.app().getCacheDir();
                File[] velhos = pasta.listFiles();
                if (velhos != null) {
                    long limite = System.currentTimeMillis() - 600000L;
                    for (File v : velhos) {
                        if (v.getName().startsWith("dng") && v.getName().endsWith(".tmp") && v.lastModified() < limite) v.delete();
                    }
                }
                return new Temporario(File.createTempFile("dng", ".tmp", pasta));
            } catch (Throwable e) {
                Log.e("br.clone.DngComp", "sem temporario; grava sem compressao", e);
            }
        }
        return new FileOutputStream(fd);
    }

    /** Depois de fechar o fluxo: passa o temporário (se houver) para o destino. */
    public static void fecha(FileOutputStream fluxo, ParcelFileDescriptor destino) throws IOException {
        if (!(fluxo instanceof Temporario)) return;
        File f = ((Temporario) fluxo).arquivo;
        long t = System.currentTimeMillis();
        try (FileInputStream e = new FileInputStream(f)) {
            FileChannel in = e.getChannel();
            FileChannel out = new FileOutputStream(destino.getFileDescriptor()).getChannel();
            boolean comprimiu = false;
            try {
                comprimiu = Ljpeg.compacta(in, out);
            } catch (Throwable x) {
                Log.e("br.clone.DngComp", "compressao falhou; vai o original", x);
            }
            if (!comprimiu) {
                out.truncate(0);
                out.position(0);
                long n = in.size(), feito = 0;
                while (feito < n) {
                    long k = in.transferTo(feito, n - feito, out);
                    if (k <= 0) throw new IOException("copia parou em " + feito + " de " + n);
                    feito += k;
                }
            }
            Log.i("br.clone.DngComp", in.size() + " -> " + out.size() + " bytes em " + (System.currentTimeMillis() - t) + " ms");
        } finally {
            f.delete();
        }
    }
}
