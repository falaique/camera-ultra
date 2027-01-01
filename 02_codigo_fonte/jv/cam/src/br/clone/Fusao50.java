package br.clone;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/**
 * 50 MP com varios quadros (debug.clone.raw50q). Quad.pass chama junta() para cada imagem: os primeiros RAW10 de um
 * disparo sao guardados em arquivo; no ultimo, o FusaoCalc funde todos e o resultado volta para dentro dele, ainda em
 * RAW10, para a revelacao e o DNG seguirem pelo caminho de um quadro so.
 */
public final class Fusao50 {
    private Fusao50() {}

    /** Pasta dos quadros em espera (o cache do app). */
    private static volatile File pasta;
    private static volatile int pedido = 1;   // quadros da proxima rajada; vale para um grupo so
    // o grupo em montagem (so a fila das imagens mexe nisto)
    private static int grupo = -1, quantos = 1;   // grupo = numero de sequencia da rajada
    private static boolean desistiu;
    private static volatile boolean disparoNovo;   // a numeracao de sequencia pode se repetir (camera reaberta)
    private static final ArrayList<File> arquivos = new ArrayList<>();
    private static final ArrayList<double[]> exposicoes = new ArrayList<>();   // {tempo em s, ISO}

      /** Quadros da foto: com o aparelho quente (PowerManager >= 2, moderado) nao junta. */
  static int quadros(int pedido, int termico) { return termico >= 2 ? 1 : Math.max(1, Math.min(pedido, 6)); }

  /** So junta na principal (abaixo de 3x): na tele o quadro vem de outro jeito dentro do buffer de 50 MP. */
  static int quadrosNaLente(int n, float zoom) { return zoom >= 2.9f ? 1 : n; }

  /** Prazos de 7 s ou mais da Samsung no 50M: quente, o aviso de "pronto" so chega depois da foto processada. */
  static int prazo(int ms, boolean alta, boolean rajada) { return !alta || ms < 7000 ? ms : Math.max(ms, rajada ? 90000 : 30000); }

/** O proximo disparo de 50 MP pede n quadros (1 = nao segurar nada). */
    static void espera(int n, File cache) {
        pasta = cache;
        pedido = n;
        disparoNovo = true;
    }

    private static void esvazia() {
        for (File f : arquivos) f.delete();
        arquivos.clear();
        exposicoes.clear();
    }

    private static void novoGrupo(int seq) {
        esvazia();
        File[] restos = pasta == null ? null : pasta.listFiles((d, nome) -> nome.startsWith("q50_"));
        if (restos != null) for (File f : restos) f.delete();   // de um processo que morreu no meio
        grupo = seq;
        quantos = pedido;
        pedido = 1;
        desistiu = false;
        disparoNovo = false;
    }

    /**
     * true = a revelacao deve parar aqui (quadro guardado, ou sobra de um disparo que ja virou um quadro so).
     * false = segue (imagem comum, ou o ultimo ja com a fusao).
     */
    public static synchronized boolean junta(Object imagem) {
        hdr(imagem);
        if (imagem == null || (pedido < 2 && quantos < 2)) return false;
        ByteBuffer dados = null;
        File novo = null;
        boolean ultimo = false;
        try {
            Object info = chama(imagem, "getImageInfo");
            Object tamanho = chama(info, "getSize");
            int w = (Integer) chama(tamanho, "getWidth"), h = (Integer) chama(tamanho, "getHeight");
            if ((Integer) chama(chama(info, "getFormat"), "getValue") != 37 || w <= 4080) return false;
            int stride = (Integer) chama(chama(info, "getStrideInfo"), "getRowStride");
            Object resultado = chama(info, "getCaptureResult");
            int seq = (Integer) chama(resultado, "getSequenceId");
            if (seq != grupo || disparoNovo) novoGrupo(seq);
            if (quantos < 2) return false;
            if (desistiu) return true;
            ultimo = arquivos.size() + 1 >= quantos;
            dados = (ByteBuffer) chama(imagem, "rentByteBuffer");
            Number tempo = (Number) valor(resultado, "SENSOR_EXPOSURE_TIME"), iso = (Number) valor(resultado, "SENSOR_SENSITIVITY");
            novo = new File(pasta, "q50_" + arquivos.size() + ".raw");
            ByteBuffer copia = dados.duplicate();
            copia.clear();
            try (FileOutputStream s = new FileOutputStream(novo)) {
                while (copia.hasRemaining()) s.getChannel().write(copia);
            }
            arquivos.add(novo);
            exposicoes.add(new double[] {tempo == null ? 0.01 : tempo.longValue() / 1e9, iso == null ? 100 : iso.intValue()});
            if (!ultimo) {
                log("guardado " + arquivos.size() + "/" + quantos);
                return true;
            }
            int n = arquivos.size();
            double[] tempos = new double[n], isos = new double[n];
            for (int i = 0; i < n; i++) {
                tempos[i] = exposicoes.get(i)[0];
                isos[i] = exposicoes.get(i)[1];
            }
            float[] preto = {64, 64, 64, 64};
            float[] dinamico = (float[]) valor(resultado, "SENSOR_DYNAMIC_BLACK_LEVEL");
            if (dinamico != null && dinamico.length == 4) preto = dinamico.clone();
            double[] ruido = null;
            Object[] perfil = (Object[]) valor(resultado, "SENSOR_NOISE_PROFILE");
            if (perfil != null && perfil.length == 4) {   // um dos verdes (posicao 1); Pair tem campos, nao getters
                ruido = new double[] {(Double) campo(perfil[1], "first"), (Double) campo(perfil[1], "second")};
            }
            long inicio = System.currentTimeMillis();
            ByteBuffer destino = dados.duplicate();
            destino.clear();
            if (destino.isReadOnly()) throw new IOException("buffer do RAW e so de leitura");
            String relato = funde(arquivos.toArray(new File[0]), w, h, stride, preto, 1023, tempos, isos, ruido, destino);
            log(n + " quadros fundidos em " + (System.currentTimeMillis() - inicio) + " ms; " + relato);
        } catch (Throwable t) {
            log("sem fusao: " + t);
            if (novo != null) novo.delete();
            desistiu = true;   // este quadro e revelado sozinho; o resto da rajada, nao
        } finally {
            if (dados != null) try {
                imagem.getClass().getMethod("returnByteBuffer", ByteBuffer.class).invoke(imagem, dados);
            } catch (Throwable t) { log("devolver: " + t); }
        }
        esvazia();
        if (ultimo) quantos = 1;   // rajada completa
        return false;
    }

    /**
     * Funde arquivos RAW10 (stride bytes por linha) e escreve o resultado em destino, no mesmo formato. destino so e
     * tocado nos bytes dos pixels, e so depois de lido: os quadros vem todos dos arquivos.
     */
    static String funde(File[] quadros, int w, int h, int stride, float[] preto, int branco, double[] tempos, double[] isos,
                        double[] ruido, ByteBuffer destino) throws IOException {
        int n = quadros.length;
        RandomAccessFile[] abertos = new RandomAccessFile[n];
        boolean antes = FusaoCalc.fantasma;
        int fios = FusaoCalc.threads;
        int prioridade = prioridade(-4);   // a fila das imagens roda em prioridade de fundo (nucleos lentos)
        long t0 = System.currentTimeMillis();
        try {
            FusaoCalc.Quadro[] q = new FusaoCalc.Quadro[n];
            for (int i = 0; i < n; i++) {
                abertos[i] = new RandomAccessFile(quadros[i], "r");
                q[i] = new FusaoCalc.Quadro(fonte(abertos[i], w, stride), preto, branco, tempos[i], isos[i]);
                if (ruido != null) {
                    q[i].ruidoS = ruido[0];
                    q[i].ruidoO = ruido[1];
                    q[i].leituraMinima = (float) (Math.sqrt(Math.max(0, ruido[1])) * (branco - preto[0]));
                }
            }
            FusaoCalc.fantasma = true;
            FusaoCalc.threads = 4;
            FusaoAlinha.Resultado a = FusaoAlinha.alinha(q, w, h);
            long t1 = System.currentTimeMillis();
            FusaoCalc.Resultado r = FusaoCalc.funde(a.quadros, w, h, (y, linhas, valores) ->
                    grava(destino, valores, y, linhas, w, stride, preto, branco, FusaoCalc.picoAtual));
            StringBuilder s = new StringBuilder("pico " + Math.round(r.pico * 1000) / 1000.0 + ", mudou");
            for (double m : r.mudou) s.append(' ').append(Math.round(m * 1000) / 10.0).append('%');
            s.append("; alinhar ").append(t1 - t0).append(" ms, juntar ").append(System.currentTimeMillis() - t1).append(" ms");
            return s.toString();
        } finally {
            FusaoCalc.fantasma = antes;
            FusaoCalc.threads = fios;
            prioridade(prioridade);
            for (RandomAccessFile f : abertos) if (f != null) f.close();
        }
    }

    /** Troca a prioridade da thread atual e devolve a anterior (fora do Android nao faz nada). */
    private static int prioridade(int nova) {
        try {
            Class<?> p = Class.forName("android.os.Process");
            int eu = (Integer) p.getMethod("myTid").invoke(null);
            int antes = (Integer) p.getMethod("getThreadPriority", int.class).invoke(null, eu);
            p.getMethod("setThreadPriority", int.class).invoke(null, nova);
            return antes;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static FusaoCalc.Fonte fonte(RandomAccessFile f, int w, int stride) {
        return (y, linhas, saida) -> {
            byte[] b = new byte[stride * linhas];
            synchronized (f) {
                f.seek((long) y * stride);
                // a ultima linha pode vir sem a sobra do stride
                int tem = (int) Math.min(b.length, f.length() - (long) y * stride);
                f.readFully(b, 0, tem);
            }
            for (int l = 0, i = 0; l < linhas; l++) {
                for (int x = 0, o = l * stride; x < w; x += 4, o += 5) {
                    int baixo = b[o + 4];
                    saida[i++] = (short) (((b[o] & 255) << 2) | (baixo & 3));
                    saida[i++] = (short) (((b[o + 1] & 255) << 2) | ((baixo >> 2) & 3));
                    saida[i++] = (short) (((b[o + 2] & 255) << 2) | ((baixo >> 4) & 3));
                    saida[i++] = (short) (((b[o + 3] & 255) << 2) | ((baixo >> 6) & 3));
                }
            }
        };
    }

    private static void grava(ByteBuffer destino, float[] v, int y0, int linhas, int w, int stride, float[] preto, int branco,
                              double pico) {
        byte[] linha = new byte[w / 4 * 5];
        for (int l = 0; l < linhas; l++) {
            int y = y0 + l;
            for (int x = 0, o = 0; x < w; x += 4, o += 5) {
                int baixo = 0;
                for (int k = 0; k < 4; k++) {
                    float p = preto[(y & 1) * 2 + ((x + k) & 1)];
                    int dn = (int) (p + v[l * w + x + k] * pico * (branco - p) + 0.5);
                    dn = dn < 0 ? 0 : dn > branco ? branco : dn;
                    linha[o + k] = (byte) (dn >> 2);
                    baixo |= (dn & 3) << (2 * k);
                }
                linha[o + 4] = (byte) baixo;
            }
            destino.position(y * stride);
            destino.put(linha);
        }
    }

    /** HDR: quanto este quadro foi subexposto, para a revelacao e o DNG devolverem. */
    private static void hdr(Object imagem) {
        Hdr50Calc.atual(1f);
        try {
            Object resultado = chama(chama(imagem, "getImageInfo"), "getCaptureResult");
            Number tempo = (Number) valor(resultado, "SENSOR_EXPOSURE_TIME"), iso = (Number) valor(resultado, "SENSOR_SENSITIVITY");
            Object ae = valor(resultado, "CONTROL_AE_MODE");
            if (tempo == null || iso == null || ae instanceof Number && ((Number) ae).intValue() != 0) return;   // com AE ligado (flash, auto) nao foi o HDR
            float k = Hdr50Calc.fator(tempo.longValue(), iso.intValue());
            Hdr50Calc.atual(k);
            Number instante = (Number) valor(resultado, "SENSOR_TIMESTAMP");
            if (instante != null) Hdr50Calc.guarda(instante.longValue(), k);
            if (k > 1f) log("hdr50: quadro com k=" + k);
        } catch (Throwable ignored) {}   // imagem de outro caminho: k = 1
    }

    private static Object chama(Object o, String metodo) throws Exception {
        return o.getClass().getMethod(metodo).invoke(o);
    }

    private static Object campo(Object o, String nome) throws Exception {
        return o.getClass().getField(nome).get(o);
    }

    private static Object valor(Object resultado, String chave) throws Exception {
        Object k = resultado.getClass().getField(chave).get(null);
        for (java.lang.reflect.Method m : resultado.getClass().getMethods()) {
            if (m.getName().equals("get") && m.getParameterTypes().length == 1) return m.invoke(resultado, k);
        }
        return null;
    }

    private static void log(String s) {
        try {
            Class.forName("android.util.Log").getMethod("i", String.class, String.class).invoke(null, "CloneFix", "raw50q: " + s);
        } catch (Throwable t) {
            System.out.println("raw50q: " + s);
        }
    }
}
