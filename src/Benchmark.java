import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

public class Benchmark {
    private static final int AQUECIMENTOS = 10;
    private static final int REPETICOES = 10;
    private static final int[] CONFIGURACOES_THREADS = {
            1, 2, 4, 8, 16
    };
    private static class Amostra {
        String arquivo;
        String palavra;

        Amostra(String arquivo, String palavra) {

            this.arquivo = arquivo;
            this.palavra = palavra;
        }
    }

    public static void main(String[] args) {
        Amostra[] amostras = {
                new Amostra(
                        "dados/MobyDick-217452.txt",
                        "moby"
                ),
                new Amostra(
                        "dados/Dracula-165307.txt",
                        "dracula"
                ),
                new Amostra(
                        "dados/DonQuixote-388208.txt",
                        "quijote"
                )

        };

        Path pastaResultados = Path.of("resultados");
        Path arquivoCSV = pastaResultados.resolve(
                "resultados_refinados.csv"
        );

        try {
            Files.createDirectories(pastaResultados);
            System.out.println("INICIANDO NOVA COLETA EXPERIMENTAL");
            System.out.println(
                    "Processadores logicos disponiveis: "
                            + Runtime.getRuntime().availableProcessors()
            );
            System.out.println(
                    "Aquecimentos por configuracao: " + AQUECIMENTOS
            );
            System.out.println(
                    "Repeticoes medidas: " + REPETICOES
            );
            try (
                    BufferedWriter csv = Files.newBufferedWriter(
                            arquivoCSV,
                            StandardCharsets.UTF_8,
                            StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING
                    );

                    ContagemParalelaGPU gpu =
                            new ContagemParalelaGPU()
            ) {
                System.out.println(
                        "\nGPU selecionada: " + gpu.getNomeDispositivo()
                );
                csv.write(
                        "Arquivo,TamanhoBytes,QuantidadePalavras,"
                                + "Algoritmo,Dispositivo,Threads,Repeticao,"
                                + "Palavra,Ocorrencias,TempoMs"
                );
                csv.newLine();
                for (Amostra amostra : amostras) {
                    executarAmostra(
                            amostra,
                            csv,
                            gpu
                    );
                }
            }

            System.out.println("\nCOLETA FINALIZADA!");
            System.out.println(
                    "Resultados salvos em: " + arquivoCSV
            );
            System.out.println(
                    "Quantidade esperada de medicoes: 210"
            );
        } catch (Exception erro) {
            System.out.println("\nERRO DURANTE A COLETA:");
            erro.printStackTrace();
        }
    }

    private static void executarAmostra(
            Amostra amostra,
            BufferedWriter csv,
            ContagemParalelaGPU gpu
    ) throws IOException {
        Path caminho = Path.of(amostra.arquivo);
        System.out.println(
                "\nArquivo: " + caminho.getFileName()
        );
        System.out.println(
                "Palavra procurada: " + amostra.palavra
        );

        long tamanhoBytes = Files.size(caminho);
        String[] palavras =
                LeitorDeTexto.carregarPalavras(caminho);
        System.out.println(
                "Quantidade de palavras: " + palavras.length
        );

        long ocorrenciasEsperadas = -1;

        System.out.println("\nAquecendo SerialCPU...");
        for (int i = 1; i <= AQUECIMENTOS; i++) {
            ResultadoContagem resultado =
                    ContagemSerial.SerialCPU(
                            palavras,
                            amostra.palavra
                    );
            if (ocorrenciasEsperadas == -1) {
                ocorrenciasEsperadas =
                        resultado.getOcorrencias();

            }
            verificarResultado(
                    resultado,
                    ocorrenciasEsperadas,
                    "SerialCPU"
            );
        }

        System.out.println("Coletando SerialCPU...");
        for (int repeticao = 1;
             repeticao <= REPETICOES;
             repeticao++) {
            ResultadoContagem resultado =
                    ContagemSerial.SerialCPU(
                            palavras,
                            amostra.palavra
                    );

            verificarResultado(
                    resultado,
                    ocorrenciasEsperadas,
                    "SerialCPU"
            );

            registrarResultado(
                    csv,
                    caminho,
                    tamanhoBytes,
                    palavras.length,
                    "SerialCPU",
                    "CPU",
                    "1",
                    repeticao,
                    amostra.palavra,
                    resultado
            );
        }

        for (int numeroThreads : CONFIGURACOES_THREADS) {
            System.out.println(
                    "\nAquecendo ParallelCPU com "
                            + numeroThreads + " threads..."
            );
            for (int i = 1; i <= AQUECIMENTOS; i++) {
                ResultadoContagem resultado =
                        ContagemParalelaCPU.ParallelCPU(
                                palavras,
                                amostra.palavra,
                                numeroThreads
                        );
                verificarResultado(
                        resultado,
                        ocorrenciasEsperadas,
                        "ParallelCPU"
                );
            }

            System.out.println(
                    "Coletando ParallelCPU com "
                            + numeroThreads + " threads..."
            );

            for (int repeticao = 1;
                 repeticao <= REPETICOES;
                 repeticao++) {
                ResultadoContagem resultado =
                        ContagemParalelaCPU.ParallelCPU(
                                palavras,
                                amostra.palavra,
                                numeroThreads
                        );
                verificarResultado(
                        resultado,
                        ocorrenciasEsperadas,
                        "ParallelCPU"
                );
                registrarResultado(
                        csv,
                        caminho,
                        tamanhoBytes,
                        palavras.length,
                        "ParallelCPU",
                        "CPU",
                        String.valueOf(numeroThreads),
                        repeticao,
                        amostra.palavra,
                        resultado
                );
            }
        }

        System.out.println("\nAquecendo ParallelGPU...");
        for (int i = 1; i <= AQUECIMENTOS; i++) {
            ResultadoContagem resultado =
                    gpu.ParallelGPU(
                            palavras,
                            amostra.palavra
                    );
            verificarResultado(
                    resultado,
                    ocorrenciasEsperadas,
                    "ParallelGPU"
            );
        }

        System.out.println("Coletando ParallelGPU...");

        for (int repeticao = 1;
             repeticao <= REPETICOES;
             repeticao++) {
            ResultadoContagem resultado =
                    gpu.ParallelGPU(
                            palavras,
                            amostra.palavra
                    );
            verificarResultado(
                    resultado,
                    ocorrenciasEsperadas,
                    "ParallelGPU"
            );
            registrarResultado(
                    csv,
                    caminho,
                    tamanhoBytes,
                    palavras.length,
                    "ParallelGPU",
                    gpu.getNomeDispositivo(),
                    "N/A",
                    repeticao,
                    amostra.palavra,
                    resultado
            );
        }

        csv.flush();
        System.out.println(
                "\nExperimentos deste arquivo finalizados."
        );
        System.out.println(
                "Ocorrencias confirmadas: " + ocorrenciasEsperadas
        );
    }

    private static void verificarResultado(
            ResultadoContagem resultado,
            long esperado,
            String algoritmo
    ) {
        if (resultado.getOcorrencias() != esperado) {
            throw new IllegalStateException(
                    "Resultado incorreto em " + algoritmo
                            + ". Esperado: " + esperado
                            + ". Encontrado: "
                            + resultado.getOcorrencias()
            );
        }
    }

    private static void registrarResultado(
            BufferedWriter csv,
            Path arquivo,
            long tamanhoBytes,
            int quantidadePalavras,
            String algoritmo,
            String dispositivo,
            String threads,
            int repeticao,
            String palavra,
            ResultadoContagem resultado
    ) throws IOException {
        String tempo = String.format(
                Locale.US,
                "%.6f",
                resultado.getTempoMilissegundos()
        );
        csv.write(
                arquivo.getFileName() + ","
                        + tamanhoBytes + ","
                        + quantidadePalavras + ","
                        + algoritmo + ","
                        + dispositivo + ","
                        + threads + ","
                        + repeticao + ","
                        + palavra + ","
                        + resultado.getOcorrencias() + ","
                        + tempo
        );

        csv.newLine();
    }
}
