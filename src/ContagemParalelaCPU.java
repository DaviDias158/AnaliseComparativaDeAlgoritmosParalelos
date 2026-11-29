import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ContagemParalelaCPU {
    public static ResultadoContagem ParallelCPU(
            Path caminhoArquivo,
            String palavraProcurada,
            int numeroThreads
    ) throws IOException {
        String[] palavras =
                LeitorDeTexto.carregarPalavras(caminhoArquivo);
        return ParallelCPU(
                palavras,
                palavraProcurada,
                numeroThreads
        );
    }

    public static ResultadoContagem ParallelCPU(
            String[] palavras,
            String palavraProcurada,
            int numeroThreads
    ) {
        if (palavras == null) {
            throw new IllegalArgumentException(
                    "O conjunto de palavras nao pode ser nulo."
            );
        }
        if (numeroThreads <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade de threads deve ser maior que zero."
            );
        }

        String palavraAlvo =
                LeitorDeTexto.normalizarPalavraBusca(palavraProcurada);

        int quantidadeTarefas =
                Math.min(numeroThreads, Math.max(1, palavras.length));
        long inicio = System.nanoTime();
        ExecutorService executor =
                Executors.newFixedThreadPool(quantidadeTarefas);
        List<Future<Long>> resultadosParciais = new ArrayList<>();
        long contadorTotal = 0;

        try {
            for (int i = 0; i < quantidadeTarefas; i++) {
                final int inicioIndice =
                        (int) ((long) i * palavras.length / quantidadeTarefas);
                final int fimIndice =
                        (int) ((long) (i + 1) * palavras.length / quantidadeTarefas);
                Future<Long> tarefa = executor.submit(() -> {
                    long contadorLocal = 0;

                    for (int j = inicioIndice; j < fimIndice; j++) {
                        if (palavras[j].equals(palavraAlvo)) {
                            contadorLocal++;
                        }
                    }
                    return contadorLocal;
                });
                resultadosParciais.add(tarefa);
            }

            for (Future<Long> resultado : resultadosParciais) {
                contadorTotal += resultado.get();

            }
        } catch (InterruptedException erro) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "A execucao paralela foi interrompida.",
                    erro
            );
        } catch (ExecutionException erro) {
            executor.shutdownNow();
            throw new IllegalStateException(
                    "Erro durante a contagem paralela.",
                    erro.getCause()
            );
        } finally {
            executor.shutdown();
        }

        long fim = System.nanoTime();
        long tempoExecucao = fim - inicio;
        return new ResultadoContagem(
                contadorTotal,
                tempoExecucao
        );
    }
}
