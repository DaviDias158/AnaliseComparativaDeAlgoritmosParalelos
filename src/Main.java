import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner entrada = new Scanner(System.in);
        System.out.println("CONTAGEM DE PALAVRAS");
        System.out.print("Caminho do arquivo TXT: ");
        String caminhoArquivo = entrada.nextLine().trim();
        System.out.print("Palavra que deseja procurar: ");
        String palavraProcurada = entrada.nextLine().trim();
        System.out.print("Quantidade de threads: ");
        try {
            int numeroThreads = Integer.parseInt(
                    entrada.nextLine().trim()
            );
            String[] palavras =
                    LeitorDeTexto.carregarPalavras(
                            Path.of(caminhoArquivo)
                    );
            System.out.println(
                    "\nQuantidade de palavras no texto: "
                            + palavras.length
            );
            ResultadoContagem serial =
                    ContagemSerial.SerialCPU(
                            palavras,
                            palavraProcurada
                    );
            ResultadoContagem paraleloCPU =
                    ContagemParalelaCPU.ParallelCPU(
                            palavras,
                            palavraProcurada,
                            numeroThreads
                    );
            System.out.println();

            System.out.printf(
                    "SerialCPU: %d ocorrencias em %.3f ms%n",
                    serial.getOcorrencias(),
                    serial.getTempoMilissegundos()
            );

            System.out.printf(
                    "ParallelCPU (%d threads): %d ocorrencias em %.3f ms%n",
                    numeroThreads,
                    paraleloCPU.getOcorrencias(),
                    paraleloCPU.getTempoMilissegundos()
            );

            try (ContagemParalelaGPU gpu =
                         new ContagemParalelaGPU()) {
                ResultadoContagem paraleloGPU =
                        gpu.ParallelGPU(
                                palavras,
                                palavraProcurada
                        );
                System.out.println();

                System.out.printf(
                        "ParallelGPU (%s): %d ocorrencias em %.3f ms%n",
                        gpu.getNomeDispositivo(),
                        paraleloGPU.getOcorrencias(),
                        paraleloGPU.getTempoMilissegundos()
                );

                boolean resultadosIguais =
                        serial.getOcorrencias()
                                == paraleloCPU.getOcorrencias()
                                &&
                                serial.getOcorrencias()
                                        == paraleloGPU.getOcorrencias();

                if (resultadosIguais) {
                    System.out.println(
                            "\nOs tres algoritmos encontraram "
                                    + "a mesma quantidade de ocorrencias!"
                    );
                } else {
                    System.out.println(
                            "\nERRO: Os resultados dos algoritmos "
                                    + "sao diferentes!"
                    );
                }

                double speedupCPU =
                        serial.getTempoNanos()
                                / (double) paraleloCPU.getTempoNanos();

                double speedupGPU =
                        serial.getTempoNanos()
                                / (double) paraleloGPU.getTempoNanos();

                System.out.printf(
                        "Speedup CPU: %.2fx%n",
                        speedupCPU
                );

                System.out.printf(
                        "Speedup GPU: %.2fx%n",
                        speedupGPU
                );
            }
        } catch (IOException erro) {
            System.out.println("\nErro ao ler arquivo ou kernel.");
            System.out.println(erro.getMessage());
        } catch (IllegalArgumentException erro) {
            System.out.println("\nEntrada invalida.");
            System.out.println(erro.getMessage());
        } catch (IllegalStateException erro) {
            System.out.println("\nErro durante o processamento.");
            System.out.println(erro.getMessage());
        }
        entrada.close();
    }
}
