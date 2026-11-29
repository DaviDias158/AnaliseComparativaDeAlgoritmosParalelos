import java.io.IOException;
import java.nio.file.Path;

public class ContagemSerial { // Recebe o arquivo e a palavra procurada.
    public static ResultadoContagem SerialCPU(
            Path caminhoArquivo,
            String palavraProcurada
    ) throws IOException {
        String[] palavras =
                LeitorDeTexto.carregarPalavras(caminhoArquivo);
        return SerialCPU(palavras, palavraProcurada);
    }

    public static ResultadoContagem SerialCPU( // Executa a contagem sequencial.
            String[] palavras,
            String palavraProcurada
    ) {
        if (palavras == null) {
            throw new IllegalArgumentException(
                    "O conjunto de palavras nao pode ser nulo."
            );
        }

        String palavraAlvo =
                LeitorDeTexto.normalizarPalavraBusca(palavraProcurada);

        long inicio = System.nanoTime();
        long contador = 0;

        for (String palavra : palavras) {
            if (palavra.equals(palavraAlvo)) {
                contador++;
            }
        }

        long fim = System.nanoTime();
        long tempoExecucao = fim - inicio;

        return new ResultadoContagem(
                contador,
                tempoExecucao
        );
    }
}