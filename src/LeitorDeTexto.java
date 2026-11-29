import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LeitorDeTexto {
    private static final Pattern PADRAO_PALAVRA =
            Pattern.compile("[\\p{L}\\p{N}]+");

    public static String[] carregarPalavras(Path caminhoArquivo)
            throws IOException {
        String texto = Files.readString(
                caminhoArquivo,
                StandardCharsets.UTF_8
        );

        texto = texto.toLowerCase(Locale.ROOT);
        Matcher identificador = PADRAO_PALAVRA.matcher(texto);
        List<String> palavras = new ArrayList<>();

        while (identificador.find()) {
            palavras.add(identificador.group());
        }
        return palavras.toArray(new String[0]);
    }

    public static String normalizarPalavraBusca(String palavra) {
        if (palavra == null) {
            throw new IllegalArgumentException(
                    "A palavra procurada nao pode ser nula."
            );
        }
        String normalizada = palavra.trim().toLowerCase(Locale.ROOT);

        if (!PADRAO_PALAVRA.matcher(normalizada).matches()) {
            throw new IllegalArgumentException(
                    "Informe apenas uma palavra, sem espacos ou pontuacao."
            );
        }
        return normalizada;
    }
}