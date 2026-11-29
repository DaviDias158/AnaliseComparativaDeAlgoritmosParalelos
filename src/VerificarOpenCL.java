import org.jocl.*;
import java.nio.charset.StandardCharsets;
import static org.jocl.CL.*;

public class VerificarOpenCL {
    public static void main(String[] args) {
        CL.setExceptionsEnabled(false);

        int[] quantidadePlataformas = new int[1];
        int erro = clGetPlatformIDs(
                0,
                null,
                quantidadePlataformas
        );

        if (erro != CL_SUCCESS) {
            System.out.println("Erro ao consultar plataformas OpenCL.");
            System.out.println("Codigo: " + erro);
            System.out.println("Verifique o driver OpenCL.");
            return;
        }

        if (quantidadePlataformas[0] == 0) {
            System.out.println("Nenhuma plataforma OpenCL encontrada.");
            return;
        }
        System.out.println(
                "Plataformas encontradas: "
                        + quantidadePlataformas[0]
        );

        cl_platform_id[] plataformas =
                new cl_platform_id[quantidadePlataformas[0]];
        clGetPlatformIDs(
                plataformas.length,
                plataformas,
                null
        );

        boolean gpuEncontrada = false;

        for (int i = 0; i < plataformas.length; i++) {
            System.out.println("\n--------------------------------");

            String nomePlataforma = obterInformacaoPlataforma(
                    plataformas[i],
                    CL_PLATFORM_NAME
            );
            String versaoPlataforma = obterInformacaoPlataforma(
                    plataformas[i],
                    CL_PLATFORM_VERSION
            );

            System.out.println("Plataforma: " + nomePlataforma);
            System.out.println("Versao OpenCL: " + versaoPlataforma);

            int[] quantidadeGPUs = new int[1];

            erro = clGetDeviceIDs(
                    plataformas[i],
                    CL_DEVICE_TYPE_GPU,
                    0,
                    null,
                    quantidadeGPUs
            );

            if (erro == CL_DEVICE_NOT_FOUND ||
                    quantidadeGPUs[0] == 0) {
                System.out.println("Nenhuma GPU encontrada nesta plataforma.");
                continue;
            }

            if (erro != CL_SUCCESS) {
                System.out.println(
                        "Erro ao consultar GPUs: " + erro
                );
                continue;
            }

            cl_device_id[] dispositivos =
                    new cl_device_id[quantidadeGPUs[0]];
            clGetDeviceIDs(
                    plataformas[i],
                    CL_DEVICE_TYPE_GPU,
                    dispositivos.length,
                    dispositivos,
                    null
            );

            for (cl_device_id dispositivo : dispositivos) {
                String nomeGPU = obterInformacaoDispositivo(
                        dispositivo,
                        CL_DEVICE_NAME
                );
                String fabricante = obterInformacaoDispositivo(
                        dispositivo,
                        CL_DEVICE_VENDOR
                );
                String versaoGPU = obterInformacaoDispositivo(
                        dispositivo,
                        CL_DEVICE_VERSION
                );

                int[] unidadesComputacionais = new int[1];

                clGetDeviceInfo(
                        dispositivo,
                        CL_DEVICE_MAX_COMPUTE_UNITS,
                        Sizeof.cl_uint,
                        Pointer.to(unidadesComputacionais),
                        null
                );

                System.out.println("\nGPU encontrada!");
                System.out.println("Nome: " + nomeGPU);
                System.out.println("Fabricante: " + fabricante);
                System.out.println("Versao: " + versaoGPU);
                System.out.println(
                        "Unidades computacionais: "
                                + unidadesComputacionais[0]
                );
                gpuEncontrada = true;
            }
        }

        System.out.println("\n--------------------------------");

        if (gpuEncontrada) {
            System.out.println("TESTE CONCLUIDO!");
            System.out.println("O OpenCL reconheceu uma GPU.");
        } else {
            System.out.println("NENHUMA GPU COMPATIVEL ENCONTRADA.");
        }
    }

    private static String obterInformacaoPlataforma(
            cl_platform_id plataforma,
            int parametro) {

        byte[] dados = new byte[1024];

        clGetPlatformInfo(
                plataforma,
                parametro,
                dados.length,
                Pointer.to(dados),
                null
        );
        return converterTexto(dados);
    }

    private static String obterInformacaoDispositivo(
            cl_device_id dispositivo,
            int parametro) {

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
}
