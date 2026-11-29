import org.jocl.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.jocl.CL.*;

public class ContagemParalelaGPU implements AutoCloseable {

    private cl_context contexto;
    private cl_command_queue fila;
    private cl_program programa;
    private cl_kernel kernel;

    private final String nomeDispositivo;

    public ContagemParalelaGPU() throws IOException {
        CL.setExceptionsEnabled(false);
        cl_platform_id[] plataformas;
        int[] quantidadePlataformas = new int[1];

        verificarErro(
                clGetPlatformIDs(0, null, quantidadePlataformas),
                "Consultar plataformas OpenCL"
        );

        plataformas = new cl_platform_id[quantidadePlataformas[0]];
        verificarErro(
                clGetPlatformIDs(
                        plataformas.length,
                        plataformas,
                        null
                ),
                "Obter plataformas OpenCL"
        );

        cl_platform_id plataformaEscolhida = null;
        cl_device_id dispositivoEscolhido = null;

        String nomeEscolhido = null;

        for (cl_platform_id plataforma : plataformas) {
            int[] quantidadeGPUs = new int[1];
            int resultado = clGetDeviceIDs(
                    plataforma,
                    CL_DEVICE_TYPE_GPU,
                    0,
                    null,
                    quantidadeGPUs
            );

            if (resultado == CL_DEVICE_NOT_FOUND ||
                    quantidadeGPUs[0] == 0) {
                continue;
            }

            if (resultado != CL_SUCCESS) {
                continue;
            }

            cl_device_id[] dispositivos =
                    new cl_device_id[quantidadeGPUs[0]];

            verificarErro(
                    clGetDeviceIDs(
                            plataforma,
                            CL_DEVICE_TYPE_GPU,
                            dispositivos.length,
                            dispositivos,
                            null
                    ),
                    "Consultar dispositivos GPU"
            );

            for (cl_device_id dispositivo : dispositivos) {
                String fabricante =
                        obterInformacaoDispositivo(
                                dispositivo,
                                CL_DEVICE_VENDOR
                        );
                String nome =
                        obterInformacaoDispositivo(
                                dispositivo,
                                CL_DEVICE_NAME
                        );
                if (fabricante.toLowerCase(Locale.ROOT)
                        .contains("nvidia")) {

                    plataformaEscolhida = plataforma;
                    dispositivoEscolhido = dispositivo;
                    nomeEscolhido = nome;
                    break;
                }
            }
            if (dispositivoEscolhido != null) {
                break;
            }
        }
        if (dispositivoEscolhido == null) {
            throw new IllegalStateException(
                    "Nenhuma GPU NVIDIA compativel foi encontrada."
            );
        }

        nomeDispositivo = nomeEscolhido;

        System.out.println(
                "\nGPU selecionada: " + nomeDispositivo
        );
        cl_context_properties propriedades =
                new cl_context_properties();
        propriedades.addProperty(
                CL_CONTEXT_PLATFORM,
                plataformaEscolhida
        );

        int[] erro = new int[1];

        contexto = clCreateContext(
                propriedades,
                1,
                new cl_device_id[]{dispositivoEscolhido},
                null,
                null,
                erro
        );

        verificarErro(erro[0], "Criar contexto OpenCL");

        fila = clCreateCommandQueue(
                contexto,
                dispositivoEscolhido,
                0,
                erro
        );

        verificarErro(erro[0], "Criar fila de comandos");

        String codigoKernel = Files.readString(
                Path.of("kernels", "contar_palavras.cl"),
                StandardCharsets.UTF_8
        );

        programa = clCreateProgramWithSource(
                contexto,
                1,
                new String[]{codigoKernel},
                null,
                erro
        );

        verificarErro(erro[0], "Criar programa OpenCL");

        int resultadoCompilacao = clBuildProgram(
                programa,
                0,
                null,
                null,
                null,
                null
        );

        if (resultadoCompilacao != CL_SUCCESS) {
            String log = obterLogCompilacao(
                    programa,
                    dispositivoEscolhido
            );
            fecharRecursos();
            throw new IllegalStateException(
                    "Erro ao compilar o kernel OpenCL:\n" + log
            );

        }

        kernel = clCreateKernel(
                programa,
                "contar_palavras",
                erro
        );
        verificarErro(erro[0], "Criar kernel");
    }

    public String getNomeDispositivo() {
        return nomeDispositivo;
    }

    public ResultadoContagem ParallelGPU(
            String[] palavras,
            String palavraProcurada
    ) {
        if (palavras == null) {
            throw new IllegalArgumentException(
                    "O conjunto de palavras nao pode ser nulo."
            );

        }
        String palavraAlvo =
                LeitorDeTexto.normalizarPalavraBusca(
                        palavraProcurada
                );

        long inicio = System.nanoTime();
        if (palavras.length == 0) {
            return new ResultadoContagem(
                    0,
                    System.nanoTime() - inicio
            );
        }

        byte[][] palavrasBytes = new byte[palavras.length][];
        long totalBytes = 0;

        for (int i = 0; i < palavras.length; i++) {
            palavrasBytes[i] = palavras[i].getBytes(
                    StandardCharsets.UTF_8
            );
            totalBytes += palavrasBytes[i].length;
        }

        if (totalBytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "O texto e grande demais para esta implementacao."
            );
        }

        byte[] dados = new byte[(int) totalBytes];
        int[] deslocamentos = new int[palavras.length];
        int[] tamanhos = new int[palavras.length];
        int posicao = 0;

        for (int i = 0; i < palavras.length; i++) {
            byte[] palavra = palavrasBytes[i];
            deslocamentos[i] = posicao;
            tamanhos[i] = palavra.length;
            System.arraycopy(
                    palavra,
                    0,
                    dados,
                    posicao,
                    palavra.length
            );
            posicao += palavra.length;
        }

        byte[] palavraAlvoBytes = palavraAlvo.getBytes(
                StandardCharsets.UTF_8
        );

        int[] tamanhoAlvo = {
                palavraAlvoBytes.length
        };

        cl_mem memoriaDados = null;
        cl_mem memoriaDeslocamentos = null;
        cl_mem memoriaTamanhos = null;
        cl_mem memoriaPalavraAlvo = null;
        cl_mem memoriaResultados = null;

        try {

            int[] erro = new int[1];

            memoriaDados = clCreateBuffer(
                    contexto,
                    CL_MEM_READ_ONLY,
                    Sizeof.cl_uchar * (long) dados.length,
                    null,
                    erro
            );

            verificarErro(erro[0], "Criar buffer de dados");

            memoriaDeslocamentos = clCreateBuffer(
                    contexto,
                    CL_MEM_READ_ONLY,
                    Sizeof.cl_int * (long) deslocamentos.length,
                    null,
                    erro
            );

            verificarErro(erro[0], "Criar buffer de deslocamentos");

            memoriaTamanhos = clCreateBuffer(
                    contexto,
                    CL_MEM_READ_ONLY,
                    Sizeof.cl_int * (long) tamanhos.length,
                    null,
                    erro
            );

            verificarErro(erro[0], "Criar buffer de tamanhos");

            memoriaPalavraAlvo = clCreateBuffer(
                    contexto,
                    CL_MEM_READ_ONLY,
                    Sizeof.cl_uchar * (long) palavraAlvoBytes.length,
                    null,
                    erro
            );

            verificarErro(erro[0], "Criar buffer da palavra procurada");

            memoriaResultados = clCreateBuffer(
                    contexto,
                    CL_MEM_WRITE_ONLY,
                    Sizeof.cl_int * (long) palavras.length,
                    null,
                    erro
            );

            verificarErro(erro[0], "Criar buffer de resultados");

            verificarErro(
                    clEnqueueWriteBuffer(
                            fila,
                            memoriaDados,
                            CL_TRUE,
                            0,
                            Sizeof.cl_uchar * (long) dados.length,
                            Pointer.to(dados),
                            0,
                            null,
                            null
                    ),
                    "Transferir dados"
            );

            verificarErro(
                    clEnqueueWriteBuffer(
                            fila,
                            memoriaDeslocamentos,
                            CL_TRUE,
                            0,
                            Sizeof.cl_int * (long) deslocamentos.length,
                            Pointer.to(deslocamentos),
                            0,
                            null,
                            null
                    ),
                    "Transferir deslocamentos"
            );

            verificarErro(
                    clEnqueueWriteBuffer(
                            fila,
                            memoriaTamanhos,
                            CL_TRUE,
                            0,
                            Sizeof.cl_int * (long) tamanhos.length,
                            Pointer.to(tamanhos),
                            0,
                            null,
                            null
                    ),
                    "Transferir tamanhos"
            );

            verificarErro(
                    clEnqueueWriteBuffer(
                            fila,
                            memoriaPalavraAlvo,
                            CL_TRUE,
                            0,
                            Sizeof.cl_uchar * (long) palavraAlvoBytes.length,
                            Pointer.to(palavraAlvoBytes),
                            0,
                            null,
                            null
                    ),
                    "Transferir palavra procurada"
            );

            verificarErro(
                    clSetKernelArg(
                            kernel,
                            0,
                            Sizeof.cl_mem,
                            Pointer.to(memoriaDados)
                    ),
                    "Configurar argumento 0"
            );

            verificarErro(
                    clSetKernelArg(
                            kernel,
                            1,
                            Sizeof.cl_mem,
                            Pointer.to(memoriaDeslocamentos)
                    ),
                    "Configurar argumento 1"
            );

            verificarErro(
                    clSetKernelArg(
                            kernel,
                            2,
                            Sizeof.cl_mem,
                            Pointer.to(memoriaTamanhos)
                    ),
                    "Configurar argumento 2"
            );

            verificarErro(
                    clSetKernelArg(
                            kernel,
                            3,
                            Sizeof.cl_mem,
                            Pointer.to(memoriaPalavraAlvo)
                    ),
                    "Configurar argumento 3"
            );

            verificarErro(
                    clSetKernelArg(
                            kernel,
                            4,
                            Sizeof.cl_int,
                            Pointer.to(tamanhoAlvo)
                    ),
                    "Configurar argumento 4"
            );

            verificarErro(
                    clSetKernelArg(
                            kernel,
                            5,
                            Sizeof.cl_mem,
                            Pointer.to(memoriaResultados)
                    ),
                    "Configurar argumento 5"
            );

            long[] tamanhoGlobal = {
                    palavras.length
            };

            verificarErro(
                    clEnqueueNDRangeKernel(
                            fila,
                            kernel,
                            1,
                            null,
                            tamanhoGlobal,
                            null,
                            0,
                            null,
                            null
                    ),
                    "Executar kernel na GPU"
            );

            int[] resultados = new int[palavras.length];

            verificarErro(
                    clEnqueueReadBuffer(
                            fila,
                            memoriaResultados,
                            CL_TRUE,
                            0,
                            Sizeof.cl_int * (long) resultados.length,
                            Pointer.to(resultados),
                            0,
                            null,
                            null
                    ),
                    "Recuperar resultados da GPU"
            );

            long contador = 0;

            for (int resultado : resultados) {
                contador += resultado;
            }
            long fim = System.nanoTime();

            return new ResultadoContagem(
                    contador,
                    fim - inicio
            );
        } finally {
            liberarMemoria(memoriaDados);
            liberarMemoria(memoriaDeslocamentos);
            liberarMemoria(memoriaTamanhos);
            liberarMemoria(memoriaPalavraAlvo);
            liberarMemoria(memoriaResultados);

        }
    }

    private static void verificarErro(
            int codigo,
            String operacao
    ) {
        if (codigo != CL_SUCCESS) {
            throw new IllegalStateException(
                    "Erro em: " + operacao
                            + ". Codigo OpenCL: " + codigo
            );

        }
    }

    private static String obterInformacaoDispositivo(
            cl_device_id dispositivo,
            int parametro
    ) {
        byte[] dados = new byte[1024];
        clGetDeviceInfo(
                dispositivo,
                parametro,
                dados.length,
                Pointer.to(dados),
                null
        );
        return converterTexto(dados);
    }

    private static String obterTextoBuild(
            cl_program programa,
            cl_device_id dispositivo
    ) {
        long[] tamanho = new long[1];
        clGetProgramBuildInfo(
                programa,
                dispositivo,
                CL_PROGRAM_BUILD_LOG,
                0,
                null,
                tamanho
        );
        if (tamanho[0] == 0) {
            return "Log de compilacao indisponivel.";
        }
        byte[] log = new byte[(int) tamanho[0]];
        clGetProgramBuildInfo(
                programa,
                dispositivo,
                CL_PROGRAM_BUILD_LOG,
                log.length,
                Pointer.to(log),
                null
        );
        return converterTexto(log);
    }

    private String obterLogCompilacao(
            cl_program programa,
            cl_device_id dispositivo
    ) {
        return obterTextoBuild(programa, dispositivo);
    }

    private static String converterTexto(byte[] dados) {
        int tamanho = 0;
        while (tamanho < dados.length && dados[tamanho] != 0) {
            tamanho++;
        }
        return new String(
                dados,
                0,
                tamanho,
                StandardCharsets.UTF_8
        ).trim();
    }

    private static void liberarMemoria(cl_mem memoria) {
        if (memoria != null) {
            clReleaseMemObject(memoria);
        }
    }

    private void fecharRecursos() {
        if (kernel != null) {
            clReleaseKernel(kernel);
            kernel = null;
        }
        if (programa != null) {
            clReleaseProgram(programa);
            programa = null;
        }
        if (fila != null) {
            clReleaseCommandQueue(fila);
            fila = null;
        }
        if (contexto != null) {
            clReleaseContext(contexto);
            contexto = null;
        }
    }

    @Override
    public void close() {
        fecharRecursos();

    }
}