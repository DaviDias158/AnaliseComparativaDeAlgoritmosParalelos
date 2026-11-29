package visualizacao;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class GraficoResultados extends JFrame {
    private final List<Registro> registros;

    private final JComboBox<String> comboArquivo = new JComboBox<>();
    private final JComboBox<String> comboTipoGrafico = new JComboBox<>();
    private final JTextArea resumo = new JTextArea();
    private final PainelGrafico painelGrafico = new PainelGrafico();
    private boolean atualizandoFiltros = false;
    private static final String GRAFICO_TEMPOS = "Comparação dos tempos médios";
    private static final String GRAFICO_THREADS = "Impacto do número de threads";
    private static final String GRAFICO_SPEEDUP = "Speedup em relação ao serial";
    private static final String GRAFICO_EFICIENCIA = "Eficiência paralela";
    private static final String GRAFICO_DISTRIBUICAO = "Distribuição das amostras (boxplot)";

    public GraficoResultados(Path caminhoArquivo) throws IOException {
        super("Análise de Desempenho - Contagem de Palavras");
        registros = carregarResultados(caminhoArquivo);
        if (registros.isEmpty()) {
            throw new IOException("O arquivo CSV não possui resultados.");
        }
        inicializarInterface();
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1180, 790);
        setMinimumSize(new Dimension(900, 650));
        setLocationRelativeTo(null);
    }

    private void inicializarInterface() {
        setLayout(new BorderLayout(10, 10));

        JPanel painelPrincipal = new JPanel(new BorderLayout(10, 12));
        painelPrincipal.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel titulo = new JLabel("ANÁLISE DE DESEMPENHO - CONTAGEM DE PALAVRAS");
        titulo.setFont(new Font("Arial", Font.BOLD, 21));

        JPanel painelFiltros = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 10));
        painelFiltros.setBorder(BorderFactory.createTitledBorder("Configurações de visualização"));

        preencherArquivos();

        comboTipoGrafico.setModel(new DefaultComboBoxModel<>(new String[]{
                GRAFICO_TEMPOS,
                GRAFICO_THREADS,
                GRAFICO_SPEEDUP,
                GRAFICO_EFICIENCIA,
                GRAFICO_DISTRIBUICAO
        }));

        painelFiltros.add(criarFiltro("Arquivo analisado:", comboArquivo, 260));
        painelFiltros.add(criarFiltro("Tipo de gráfico:", comboTipoGrafico, 300));

        comboArquivo.addActionListener(e -> {
            if (!atualizandoFiltros) {
                atualizarGrafico();
            }
        });

        comboTipoGrafico.addActionListener(e -> {
            if (!atualizandoFiltros) {
                atualizarGrafico();
            }
        });

        JPanel painelSuperior = new JPanel(new BorderLayout(5, 10));
        painelSuperior.add(titulo, BorderLayout.NORTH);
        painelSuperior.add(painelFiltros, BorderLayout.CENTER);

        resumo.setEditable(false);
        resumo.setLineWrap(true);
        resumo.setWrapStyleWord(true);
        resumo.setFont(new Font("Monospaced", Font.PLAIN, 12));
        resumo.setBackground(new Color(250, 250, 250));
        resumo.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane painelResumo = new JScrollPane(resumo);
        painelResumo.setBorder(BorderFactory.createTitledBorder("Indicadores de desempenho"));
        painelResumo.setPreferredSize(new Dimension(1050, 175));
        painelResumo.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        painelPrincipal.add(painelSuperior, BorderLayout.NORTH);
        painelPrincipal.add(painelGrafico, BorderLayout.CENTER);
        painelPrincipal.add(painelResumo, BorderLayout.SOUTH);

        add(painelPrincipal, BorderLayout.CENTER);
        atualizarGrafico();
    }

    private JPanel criarFiltro(String titulo, JComboBox<?> combo, int largura) {
        JPanel painel = new JPanel(new BorderLayout(3, 5));

        JLabel rotulo = new JLabel(titulo);
        rotulo.setFont(new Font("Arial", Font.BOLD, 12));

        combo.setPreferredSize(new Dimension(largura, 30));

        painel.add(rotulo, BorderLayout.NORTH);
        painel.add(combo, BorderLayout.CENTER);

        return painel;
    }

    private void preencherArquivos() {
        Set<String> arquivos = new TreeSet<>();

        for (Registro registro : registros) {
            arquivos.add(nomeAmigavelArquivo(registro.arquivo));
        }

        atualizandoFiltros = true;
        comboArquivo.setModel(new DefaultComboBoxModel<>(arquivos.toArray(new String[0])));
        atualizandoFiltros = false;
    }

    private String arquivoRealSelecionado() {
        String nomeSelecionado = (String) comboArquivo.getSelectedItem();

        if (nomeSelecionado == null) {
            return null;
        }

        for (Registro registro : registros) {
            if (nomeAmigavelArquivo(registro.arquivo).equals(nomeSelecionado)) {
                return registro.arquivo;
            }
        }

        return null;
    }

    private String nomeAmigavelArquivo(String arquivo) {
        String nome = arquivo;

        if (nome.equalsIgnoreCase("MobyDick-217452.txt")) {
            return "Moby Dick";
        }
        if (nome.equalsIgnoreCase("Dracula-165307.txt")) {
            return "Drácula";
        }
        if (nome.equalsIgnoreCase("DonQuixote-388208.txt")) {
            return "Dom Quixote";
        }

        int ponto = nome.lastIndexOf('.');
        if (ponto > 0) {
            nome = nome.substring(0, ponto);
        }
        return nome;
    }

    private void atualizarGrafico() {
        String arquivo = arquivoRealSelecionado();
        String tipoGrafico = (String) comboTipoGrafico.getSelectedItem();

        if (arquivo == null || tipoGrafico == null) {
            return;
        }

        List<Configuracao> configuracoes = agruparConfiguracoes(arquivo);
        if (configuracoes.isEmpty()) {
            resumo.setText("Nenhuma medição encontrada para este arquivo.");
            painelGrafico.setModelo(new ModeloGrafico());
            painelGrafico.repaint();
            return;
        }

        Registro referencia = primeiroRegistroDoArquivo(arquivo);
        if (referencia == null) {
            return;
        }

        ModeloGrafico modelo = new ModeloGrafico();
        StringBuilder textoResumo = new StringBuilder();

        textoResumo.append("Documento: ").append(nomeAmigavelArquivo(arquivo));
        textoResumo.append(" | Tamanho: ").append(formatarBytes(referencia.tamanhoBytes));
        textoResumo.append(" | Palavras no texto: ").append(referencia.quantidadePalavras);
        textoResumo.append(" | Termo pesquisado: \"").append(referencia.palavra).append("\"");
        textoResumo.append(" | Ocorrências: ").append(referencia.ocorrencias).append("\n\n");

        if (GRAFICO_TEMPOS.equals(tipoGrafico)) {
            prepararGraficoTempos(modelo, configuracoes);
            textoResumo.append("Tempo médio ± desvio padrão (10 repetições por configuração):\n");

            for (Configuracao configuracao : configuracoes) {
                Estatisticas estatisticas = calcularEstatisticas(configuracao.tempos);
                textoResumo.append(String.format(Locale.forLanguageTag("pt-BR"),
                        "%-23s %8.4f ms ± %7.4f | mediana: %8.4f ms%n",
                        configuracao.nomeResumo(), estatisticas.media,
                        estatisticas.desvioPadrao, estatisticas.mediana));
            }

        } else if (GRAFICO_THREADS.equals(tipoGrafico)) {
            prepararGraficoThreads(modelo, configuracoes);
            textoResumo.append("Comparação das médias da execução paralela na CPU.\n");
            textoResumo.append("A linha de referência representa o tempo médio do SerialCPU.\n\n");

            double tempoSerial = obterMediaSerial(configuracoes);
            textoResumo.append("SerialCPU: ").append(formatarTempo(tempoSerial)).append("\n");

            for (Configuracao configuracao : configuracoes) {
                if ("ParallelCPU".equals(configuracao.algoritmo)) {
                    Estatisticas estatisticas = calcularEstatisticas(configuracao.tempos);
                    textoResumo.append(String.format(Locale.forLanguageTag("pt-BR"),
                            "%2d threads: %8.4f ms ± %7.4f%n",
                            configuracao.threads, estatisticas.media, estatisticas.desvioPadrao));
                }
            }

        } else if (GRAFICO_SPEEDUP.equals(tipoGrafico)) {
            prepararGraficoSpeedup(modelo, configuracoes);
            double tempoSerial = obterMediaSerial(configuracoes);
            textoResumo.append("Speedup = tempo médio do SerialCPU ÷ tempo médio da configuração.\n");
            textoResumo.append("Valores acima de 1,00x indicariam execução mais rápida que a serial.\n\n");

            for (Configuracao configuracao : configuracoes) {
                if (!"SerialCPU".equals(configuracao.algoritmo)) {
                    double media = calcularEstatisticas(configuracao.tempos).media;
                    double speedup = tempoSerial / media;
                    textoResumo.append(String.format(Locale.forLanguageTag("pt-BR"),
                            "%-23s %7.3fx%n", configuracao.nomeResumo(), speedup));
                }
            }

        } else if (GRAFICO_EFICIENCIA.equals(tipoGrafico)) {
            prepararGraficoEficiencia(modelo, configuracoes);
            textoResumo.append("Eficiência = (speedup ÷ quantidade de threads) × 100.\n");
            textoResumo.append("A eficiência considera apenas as configurações ParallelCPU.\n\n");

            double tempoSerial = obterMediaSerial(configuracoes);
            for (Configuracao configuracao : configuracoes) {
                if ("ParallelCPU".equals(configuracao.algoritmo) && configuracao.threads > 0) {
                    double media = calcularEstatisticas(configuracao.tempos).media;
                    double speedup = tempoSerial / media;
                    double eficiencia = speedup / configuracao.threads * 100.0;
                    textoResumo.append(String.format(Locale.forLanguageTag("pt-BR"),
                            "%2d threads: %8.3f%%%n", configuracao.threads, eficiencia));
                }
            }

        } else if (GRAFICO_DISTRIBUICAO.equals(tipoGrafico)) {
            prepararGraficoDistribuicao(modelo, configuracoes);
            textoResumo.append("Resumo da distribuição das 10 medições por configuração:\n");
            textoResumo.append("O boxplot mostra mínimo, primeiro quartil, mediana, terceiro quartil e máximo.\n\n");

            for (Configuracao configuracao : configuracoes) {
                Estatisticas estatisticas = calcularEstatisticas(configuracao.tempos);
                textoResumo.append(String.format(Locale.forLanguageTag("pt-BR"),
                        "%-23s mediana: %8.4f | Q1: %8.4f | Q3: %8.4f ms%n",
                        configuracao.nomeResumo(), estatisticas.mediana,
                        estatisticas.primeiroQuartil, estatisticas.terceiroQuartil));
            }
        }

        resumo.setText(textoResumo.toString());
        resumo.setCaretPosition(0);
        painelGrafico.setModelo(modelo);
        painelGrafico.repaint();
    }

    private void prepararGraficoTempos(ModeloGrafico modelo, List<Configuracao> configuracoes) {
        modelo.tipoDesenho = PainelGrafico.BARRAS;
        modelo.titulo = "Tempo médio de execução por configuração";
        modelo.rotuloEixoY = "Tempo de execução (ms)";

        for (Configuracao configuracao : configuracoes) {
            Estatisticas estatisticas = calcularEstatisticas(configuracao.tempos);
            modelo.pontos.add(new PontoGrafico(
                    configuracao.rotuloGrafico(), estatisticas.media,
                    estatisticas.desvioPadrao, estatisticas));
        }
    }

    private void prepararGraficoThreads(ModeloGrafico modelo, List<Configuracao> configuracoes) {
        modelo.tipoDesenho = PainelGrafico.LINHA;
        modelo.titulo = "Tempo médio da CPU paralela conforme o número de threads";
        modelo.rotuloEixoY = "Tempo de execução (ms)";
        modelo.rotuloEixoX = "Quantidade de threads";
        modelo.referencia = obterMediaSerial(configuracoes);
        modelo.rotuloReferencia = "SerialCPU";

        for (Configuracao configuracao : configuracoes) {
            if ("ParallelCPU".equals(configuracao.algoritmo)) {
                Estatisticas estatisticas = calcularEstatisticas(configuracao.tempos);
                modelo.pontos.add(new PontoGrafico(
                        String.valueOf(configuracao.threads), estatisticas.media,
                        estatisticas.desvioPadrao, estatisticas));
            }
        }
    }

    private void prepararGraficoSpeedup(ModeloGrafico modelo, List<Configuracao> configuracoes) {
        modelo.tipoDesenho = PainelGrafico.BARRAS;
        modelo.titulo = "Speedup em relação à execução serial";
        modelo.rotuloEixoY = "Speedup";
        modelo.referencia = 1.0;
        modelo.rotuloReferencia = "Referência serial (1,00x)";

        double tempoSerial = obterMediaSerial(configuracoes);
        for (Configuracao configuracao : configuracoes) {
            if (!"SerialCPU".equals(configuracao.algoritmo)) {
                double media = calcularEstatisticas(configuracao.tempos).media;
                modelo.pontos.add(new PontoGrafico(
                        configuracao.rotuloGrafico(), tempoSerial / media, 0,
                        calcularEstatisticas(configuracao.tempos)));
            }
        }
    }

    private void prepararGraficoEficiencia(ModeloGrafico modelo, List<Configuracao> configuracoes) {
        modelo.tipoDesenho = PainelGrafico.BARRAS;
        modelo.titulo = "Eficiência das configurações paralelas de CPU";
        modelo.rotuloEixoY = "Eficiência (%)";
        modelo.referencia = 100.0;
        modelo.rotuloReferencia = "Referência ideal (100%)";

        double tempoSerial = obterMediaSerial(configuracoes);
        for (Configuracao configuracao : configuracoes) {
            if ("ParallelCPU".equals(configuracao.algoritmo) && configuracao.threads > 0) {
                double media = calcularEstatisticas(configuracao.tempos).media;
                double speedup = tempoSerial / media;
                double eficiencia = speedup / configuracao.threads * 100.0;
                modelo.pontos.add(new PontoGrafico(
                        configuracao.rotuloGrafico(), eficiencia, 0,
                        calcularEstatisticas(configuracao.tempos)));
            }
        }
    }

    private void prepararGraficoDistribuicao(ModeloGrafico modelo, List<Configuracao> configuracoes) {
        modelo.tipoDesenho = PainelGrafico.BOXPLOT;
        modelo.titulo = "Distribuição dos tempos medidos em cada configuração";
        modelo.rotuloEixoY = "Tempo de execução (ms)";

        for (Configuracao configuracao : configuracoes) {
            Estatisticas estatisticas = calcularEstatisticas(configuracao.tempos);
            modelo.pontos.add(new PontoGrafico(
                    configuracao.rotuloGrafico(), estatisticas.media,
                    estatisticas.desvioPadrao, estatisticas));
        }
    }

    private Registro primeiroRegistroDoArquivo(String arquivo) {
        for (Registro registro : registros) {
            if (registro.arquivo.equals(arquivo)) {
                return registro;
            }
        }
        return null;
    }

    private double obterMediaSerial(List<Configuracao> configuracoes) {
        for (Configuracao configuracao : configuracoes) {
            if ("SerialCPU".equals(configuracao.algoritmo)) {
                return calcularEstatisticas(configuracao.tempos).media;
            }
        }
        return 0.0;
    }

    private List<Configuracao> agruparConfiguracoes(String arquivo) {
        Map<String, Configuracao> mapa = new LinkedHashMap<>();

        for (Registro registro : registros) {
            if (!registro.arquivo.equals(arquivo)) {
                continue;
            }

            String chave = registro.algoritmo + "|" + registro.threads + "|" + registro.dispositivo;
            Configuracao configuracao = mapa.get(chave);

            if (configuracao == null) {
                configuracao = new Configuracao(registro.algoritmo, registro.dispositivo, registro.threads);
                mapa.put(chave, configuracao);
            }

            configuracao.tempos.add(registro.tempoMs);
        }

        List<Configuracao> lista = new ArrayList<>(mapa.values());
        Collections.sort(lista, new Comparator<Configuracao>() {
            @Override
            public int compare(Configuracao a, Configuracao b) {
                return Integer.compare(a.ordem(), b.ordem());
            }
        });

        return lista;
    }

    private Estatisticas calcularEstatisticas(List<Double> valoresOriginais) {
        List<Double> valores = new ArrayList<>(valoresOriginais);
        Collections.sort(valores);

        Estatisticas resultado = new Estatisticas();
        if (valores.isEmpty()) {
            return resultado;
        }

        double soma = 0.0;
        for (double valor : valores) {
            soma += valor;
        }
        resultado.media = soma / valores.size();

        double somaQuadrados = 0.0;
        for (double valor : valores) {
            double diferenca = valor - resultado.media;
            somaQuadrados += diferenca * diferenca;
        }
        if (valores.size() > 1) {
            resultado.desvioPadrao = Math.sqrt(somaQuadrados / (valores.size() - 1));
        } else {
            resultado.desvioPadrao = 0.0;
        }

        resultado.minimo = valores.get(0);
        resultado.maximo = valores.get(valores.size() - 1);
        resultado.mediana = percentil(valores, 0.50);
        resultado.primeiroQuartil = percentil(valores, 0.25);
        resultado.terceiroQuartil = percentil(valores, 0.75);

        return resultado;
    }

    private double percentil(List<Double> valoresOrdenados, double percentual) {
        if (valoresOrdenados.size() == 1) {
            return valoresOrdenados.get(0);
        }

        double posicao = percentual * (valoresOrdenados.size() - 1);
        int inferior = (int) Math.floor(posicao);
        int superior = (int) Math.ceil(posicao);

        if (inferior == superior) {
            return valoresOrdenados.get(inferior);
        }

        double fracao = posicao - inferior;
        return valoresOrdenados.get(inferior)
                + fracao * (valoresOrdenados.get(superior) - valoresOrdenados.get(inferior));
    }

    private String formatarTempo(double tempo) {
        return String.format(Locale.forLanguageTag("pt-BR"), "%.4f ms", tempo);
    }

    private String formatarBytes(long bytes) {
        double megabytes = bytes / (1024.0 * 1024.0);
        return String.format(Locale.forLanguageTag("pt-BR"), "%.2f MB", megabytes);
    }

    private List<Registro> carregarResultados(Path caminhoArquivo) throws IOException {
        List<Registro> lista = new ArrayList<>();

        if (caminhoArquivo == null || !Files.exists(caminhoArquivo)) {
            throw new IOException("Não foi possível encontrar o CSV: " + caminhoArquivo);
        }

        try (BufferedReader leitor = Files.newBufferedReader(caminhoArquivo, StandardCharsets.UTF_8)) {
            String cabecalho = leitor.readLine();
            if (cabecalho == null) {
                throw new IOException("O CSV está vazio.");
            }

            cabecalho = removerBOM(cabecalho);
            String[] colunas = separarCsv(cabecalho);
            if (colunas.length < 10) {
                throw new IOException("O CSV não possui as 10 colunas esperadas do benchmark de contagem de palavras.");
            }

            String linha;
            int numeroLinha = 1;

            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;

                if (linha.trim().isEmpty()) {
                    continue;
                }

                String[] campos = separarCsv(linha);
                if (campos.length < 10) {
                    throw new IOException("CSV inválido na linha " + numeroLinha
                            + ": eram esperadas 10 colunas, mas foram encontradas " + campos.length + ".");
                }

                try {
                    Registro registro = new Registro();
                    registro.arquivo = limparCampo(campos[0]);
                    registro.tamanhoBytes = Long.parseLong(limparCampo(campos[1]));
                    registro.quantidadePalavras = Integer.parseInt(limparCampo(campos[2]));
                    registro.algoritmo = limparCampo(campos[3]);
                    registro.dispositivo = limparCampo(campos[4]);

                    String threads = limparCampo(campos[5]);
                    registro.threads = "N/A".equalsIgnoreCase(threads) || threads.isEmpty()
                            ? 0 : Integer.parseInt(threads);

                    registro.repeticao = Integer.parseInt(limparCampo(campos[6]));
                    registro.palavra = limparCampo(campos[7]);
                    registro.ocorrencias = Long.parseLong(limparCampo(campos[8]));
                    registro.tempoMs = Double.parseDouble(limparCampo(campos[9]));

                    if (registro.tempoMs < 0) {
                        throw new NumberFormatException("tempo negativo");
                    }

                    lista.add(registro);

                } catch (NumberFormatException erro) {
                    throw new IOException("Valor numérico inválido na linha " + numeroLinha + ".", erro);
                }
            }
        }

        return lista;
    }

    private String removerBOM(String texto) {
        if (texto != null && !texto.isEmpty() && texto.charAt(0) == '\uFEFF') {
            return texto.substring(1);
        }
        return texto;
    }

    /** Divide CSV respeitando campos entre aspas, inclusive se houver vírgula dentro deles. */
    private String[] separarCsv(String linha) {
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean dentroDeAspas = false;

        for (int i = 0; i < linha.length(); i++) {
            char caractere = linha.charAt(i);

            if (caractere == '"') {
                if (dentroDeAspas && i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                    campo.append('"');
                    i++;
                } else {
                    dentroDeAspas = !dentroDeAspas;
                }
            } else if (caractere == ',' && !dentroDeAspas) {
                campos.add(campo.toString());
                campo.setLength(0);
            } else {
                campo.append(caractere);
            }
        }

        campos.add(campo.toString());
        return campos.toArray(new String[0]);
    }

    private String limparCampo(String campo) {
        if (campo == null) {
            return "";
        }
        String resultado = campo.trim();
        if (resultado.length() >= 2 && resultado.startsWith("\"") && resultado.endsWith("\"")) {
            resultado = resultado.substring(1, resultado.length() - 1);
        }
        return resultado;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path caminhoCsv = null;

            if (args.length > 0) {
                caminhoCsv = Paths.get(args[0]);
            } else {
                Path caminhoPadrao = Paths.get("resultados", "resultados_refinados.csv");
                Path caminhoAlternativo = Paths.get("resultados_refinados.csv");

                if (Files.exists(caminhoPadrao)) {
                    caminhoCsv = caminhoPadrao;
                } else if (Files.exists(caminhoAlternativo)) {
                    caminhoCsv = caminhoAlternativo;
                }
            }

            if (caminhoCsv == null || !Files.exists(caminhoCsv)) {
                JFileChooser seletor = new JFileChooser();
                seletor.setDialogTitle("Selecione o CSV dos resultados refinados");
                seletor.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Arquivos CSV", "csv"));

                int opcao = seletor.showOpenDialog(null);
                if (opcao != JFileChooser.APPROVE_OPTION) {
                    return;
                }
                caminhoCsv = seletor.getSelectedFile().toPath();
            }

            try {
                GraficoResultados janela = new GraficoResultados(caminhoCsv);
                janela.setVisible(true);
            } catch (IOException erro) {
                JOptionPane.showMessageDialog(null,
                        "Não foi possível abrir os resultados.\n\n" + erro.getMessage(),
                        "Erro ao carregar CSV", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static class Registro {
        private String arquivo;
        private long tamanhoBytes;
        private int quantidadePalavras;
        private String algoritmo;
        private String dispositivo;
        private int threads;
        private int repeticao;
        private String palavra;
        private long ocorrencias;
        private double tempoMs;
    }

    private static class Configuracao {
        private final String algoritmo;
        private final String dispositivo;
        private final int threads;
        private final List<Double> tempos = new ArrayList<>();

        private Configuracao(String algoritmo, String dispositivo, int threads) {
            this.algoritmo = algoritmo;
            this.dispositivo = dispositivo;
            this.threads = threads;
        }

        private int ordem() {
            if ("SerialCPU".equals(algoritmo)) {
                return 0;
            }
            if ("ParallelCPU".equals(algoritmo)) {
                return threads;
            }
            if ("ParallelGPU".equals(algoritmo)) {
                return 100;
            }
            return 200;
        }

        private String nomeResumo() {
            if ("SerialCPU".equals(algoritmo)) {
                return "SerialCPU";
            }
            if ("ParallelCPU".equals(algoritmo)) {
                return "CPU - " + threads + " thread(s)";
            }
            if ("ParallelGPU".equals(algoritmo)) {
                return "GPU - " + nomeDispositivoCurto(dispositivo);
            }
            return algoritmo;
        }

        private String rotuloGrafico() {
            if ("SerialCPU".equals(algoritmo)) {
                return "Serial\nCPU";
            }
            if ("ParallelCPU".equals(algoritmo)) {
                return "CPU\n" + threads + (threads == 1 ? " thread" : " threads");
            }
            if ("ParallelGPU".equals(algoritmo)) {
                return "GPU\n" + nomeDispositivoCurto(dispositivo);
            }
            return algoritmo;
        }

        private static String nomeDispositivoCurto(String dispositivo) {
            if (dispositivo == null || dispositivo.trim().isEmpty()) {
                return "GPU";
            }
            if (dispositivo.contains("RTX 3050")) {
                return "RTX 3050";
            }
            return dispositivo;
        }
    }

    private static class Estatisticas {
        private double media;
        private double desvioPadrao;
        private double mediana;
        private double minimo;
        private double maximo;
        private double primeiroQuartil;
        private double terceiroQuartil;
    }

    private static class ModeloGrafico {
        private String tipoDesenho = "";
        private String titulo = "";
        private String rotuloEixoY = "";
        private String rotuloEixoX = "";
        private String rotuloReferencia = "";
        private double referencia = Double.NaN;
        private final List<PontoGrafico> pontos = new ArrayList<>();
    }

    private static class PontoGrafico {
        private final String rotulo;
        private final double valor;
        private final double desvio;
        private final Estatisticas estatisticas;

        private PontoGrafico(String rotulo, double valor, double desvio, Estatisticas estatisticas) {
            this.rotulo = rotulo;
            this.valor = valor;
            this.desvio = desvio;
            this.estatisticas = estatisticas;
        }
    }

    private static class PainelGrafico extends JPanel {
        private static final String BARRAS = "BARRAS";
        private static final String LINHA = "LINHA";
        private static final String BOXPLOT = "BOXPLOT";

        private ModeloGrafico modelo = new ModeloGrafico();

        private final Color[] cores = {
                new Color(52, 120, 190),
                new Color(65, 160, 110),
                new Color(92, 176, 130),
                new Color(130, 190, 100),
                new Color(160, 100, 190),
                new Color(180, 125, 195),
                new Color(220, 155, 55)
        };

        private PainelGrafico() {
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createTitledBorder("Visualização dos resultados"));
            setPreferredSize(new Dimension(1000, 470));
        }

        private void setModelo(ModeloGrafico modelo) {
            this.modelo = modelo;
        }

        @Override
        protected void paintComponent(Graphics grafico) {
            super.paintComponent(grafico);

            Graphics2D g = (Graphics2D) grafico.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (modelo == null || modelo.pontos.isEmpty()) {
                g.setColor(Color.DARK_GRAY);
                g.drawString("Nenhum resultado disponível para esta visualização.", 30, 50);
                g.dispose();
                return;
            }

            int margemEsquerda = 88;
            int margemDireita = 45;
            int margemSuperior = 65;
            int margemInferior = 105;

            int largura = Math.max(100, getWidth() - margemEsquerda - margemDireita);
            int altura = Math.max(100, getHeight() - margemSuperior - margemInferior);

            g.setFont(new Font("Arial", Font.BOLD, 14));
            FontMetrics metricasTitulo = g.getFontMetrics();
            g.setColor(Color.DARK_GRAY);
            g.drawString(modelo.titulo,
                    Math.max(10, (getWidth() - metricasTitulo.stringWidth(modelo.titulo)) / 2), 32);

            double maiorValor = calcularMaiorValor();
            if (maiorValor <= 0.0) {
                maiorValor = 1.0;
            }
            maiorValor *= 1.18;

            if (!Double.isNaN(modelo.referencia) && modelo.referencia > maiorValor) {
                maiorValor = modelo.referencia * 1.18;
            }

            desenharEixos(g, margemEsquerda, margemSuperior, largura, altura, maiorValor);

            if (!Double.isNaN(modelo.referencia) && modelo.referencia >= 0) {
                desenharLinhaReferencia(g, margemEsquerda, margemSuperior, largura,
                        altura, maiorValor);
            }

            if (BARRAS.equals(modelo.tipoDesenho)) {
                desenharBarras(g, margemEsquerda, margemSuperior, largura, altura, maiorValor);
            } else if (LINHA.equals(modelo.tipoDesenho)) {
                desenharLinha(g, margemEsquerda, margemSuperior, largura, altura, maiorValor);
            } else if (BOXPLOT.equals(modelo.tipoDesenho)) {
                desenharBoxplot(g, margemEsquerda, margemSuperior, largura, altura, maiorValor);
            }

            desenharRotuloEixoY(g, margemSuperior, altura);
            if (modelo.rotuloEixoX != null && !modelo.rotuloEixoX.isEmpty()) {
                g.setFont(new Font("Arial", Font.PLAIN, 11));
                FontMetrics metricas = g.getFontMetrics();
                g.drawString(modelo.rotuloEixoX,
                        margemEsquerda + (largura - metricas.stringWidth(modelo.rotuloEixoX)) / 2,
                        getHeight() - 8);
            }

            g.dispose();
        }

        private double calcularMaiorValor() {
            double maior = 0.0;
            for (PontoGrafico ponto : modelo.pontos) {
                if (BOXPLOT.equals(modelo.tipoDesenho) && ponto.estatisticas != null) {
                    maior = Math.max(maior, ponto.estatisticas.maximo);
                } else {
                    maior = Math.max(maior, ponto.valor + ponto.desvio);
                }
            }
            return maior;
        }

        private void desenharEixos(Graphics2D g, int margemEsquerda, int margemSuperior,
                                   int largura, int altura, double maiorValor) {
            g.setFont(new Font("Arial", Font.PLAIN, 11));

            for (int i = 0; i <= 5; i++) {
                int y = margemSuperior + altura - (altura * i / 5);
                double valor = maiorValor * i / 5.0;

                g.setColor(new Color(225, 225, 225));
                g.drawLine(margemEsquerda, y, margemEsquerda + largura, y);

                g.setColor(Color.DARK_GRAY);
                String texto = String.format(Locale.forLanguageTag("pt-BR"), "%.2f", valor);
                int larguraTexto = g.getFontMetrics().stringWidth(texto);
                g.drawString(texto, margemEsquerda - larguraTexto - 10, y + 4);
            }

            g.setColor(Color.DARK_GRAY);
            g.drawLine(margemEsquerda, margemSuperior,
                    margemEsquerda, margemSuperior + altura);
            g.drawLine(margemEsquerda, margemSuperior + altura,
                    margemEsquerda + largura, margemSuperior + altura);
        }

        private void desenharLinhaReferencia(Graphics2D g, int margemEsquerda, int margemSuperior,
                                             int largura, int altura, double maiorValor) {
            int y = margemSuperior + altura - (int) (modelo.referencia / maiorValor * altura);
            Stroke original = g.getStroke();
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                    0, new float[]{7, 5}, 0));
            g.setColor(new Color(90, 90, 90));
            g.drawLine(margemEsquerda, y, margemEsquerda + largura, y);
            g.setStroke(original);

            g.setFont(new Font("Arial", Font.ITALIC, 10));
            String texto = modelo.rotuloReferencia;
            int larguraTexto = g.getFontMetrics().stringWidth(texto);
            g.drawString(texto, Math.max(margemEsquerda + 5,
                    margemEsquerda + largura - larguraTexto - 5), Math.max(margemSuperior + 12, y - 5));
        }

        private void desenharRotuloEixoY(Graphics2D g, int margemSuperior, int altura) {
            AffineTransform transformacaoOriginal = g.getTransform();
            g.rotate(-Math.PI / 2);
            g.setFont(new Font("Arial", Font.PLAIN, 11));
            g.setColor(Color.DARK_GRAY);
            g.drawString(modelo.rotuloEixoY, -(margemSuperior + altura / 2 + 35), 19);
            g.setTransform(transformacaoOriginal);
        }

        private void desenharBarras(Graphics2D g, int margemEsquerda, int margemSuperior,
                                    int largura, int altura, double maiorValor) {
            int quantidade = modelo.pontos.size();
            int espacoPorBarra = largura / quantidade;
            int larguraBarra = Math.min(90, Math.max(22, espacoPorBarra / 2));

            for (int i = 0; i < quantidade; i++) {
                PontoGrafico ponto = modelo.pontos.get(i);

                int x = margemEsquerda + i * espacoPorBarra
                        + (espacoPorBarra - larguraBarra) / 2;
                int alturaBarra = (int) (ponto.valor / maiorValor * altura);
                int y = margemSuperior + altura - alturaBarra;

                g.setColor(cores[i % cores.length]);
                g.fillRoundRect(x, y, larguraBarra, Math.max(1, alturaBarra), 8, 8);

                if (ponto.desvio > 0) {
                    desenharBarraErro(g, x + larguraBarra / 2, ponto.valor,
                            ponto.desvio, margemSuperior, altura, maiorValor);
                }

                desenharValor(g, ponto.valor, x, larguraBarra, y, margemSuperior);
                desenharRotuloCategoria(g, ponto.rotulo, x, larguraBarra,
                        margemSuperior + altura + 22);
            }
        }

        private void desenharBarraErro(Graphics2D g, int centroX, double media, double desvio,
                                       int margemSuperior, int altura, double maiorValor) {
            int ySuperior = margemSuperior + altura - (int) (Math.min(maiorValor, media + desvio) / maiorValor * altura);
            int yInferior = margemSuperior + altura - (int) (Math.max(0, media - desvio) / maiorValor * altura);

            g.setColor(Color.DARK_GRAY);
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(centroX, ySuperior, centroX, yInferior);
            g.drawLine(centroX - 6, ySuperior, centroX + 6, ySuperior);
            g.drawLine(centroX - 6, yInferior, centroX + 6, yInferior);
        }

        private void desenharValor(Graphics2D g, double valor, int x, int larguraBarra,
                                   int y, int margemSuperior) {
            g.setFont(new Font("Arial", Font.PLAIN, 10));
            g.setColor(Color.DARK_GRAY);
            String texto = String.format(Locale.forLanguageTag("pt-BR"), "%.3f", valor);
            int larguraTexto = g.getFontMetrics().stringWidth(texto);
            g.drawString(texto, x + (larguraBarra - larguraTexto) / 2,
                    Math.max(margemSuperior - 5, y - 8));
        }

        private void desenharRotuloCategoria(Graphics2D g, String rotulo, int x,
                                             int larguraBarra, int yInicial) {
            g.setFont(new Font("Arial", Font.PLAIN, 10));
            g.setColor(Color.DARK_GRAY);
            String[] linhas = rotulo.split("\\n");

            int y = yInicial;
            for (String linha : linhas) {
                int larguraTexto = g.getFontMetrics().stringWidth(linha);
                g.drawString(linha, x + (larguraBarra - larguraTexto) / 2, y);
                y += 13;
            }
        }

        private void desenharLinha(Graphics2D g, int margemEsquerda, int margemSuperior,
                                   int largura, int altura, double maiorValor) {
            int quantidade = modelo.pontos.size();
            if (quantidade == 0) {
                return;
            }

            int distancia = quantidade == 1 ? 0 : largura / (quantidade - 1);
            int[] xs = new int[quantidade];
            int[] ys = new int[quantidade];

            for (int i = 0; i < quantidade; i++) {
                PontoGrafico ponto = modelo.pontos.get(i);
                xs[i] = margemEsquerda + (quantidade == 1 ? largura / 2 : i * distancia);
                ys[i] = margemSuperior + altura - (int) (ponto.valor / maiorValor * altura);
            }

            g.setColor(new Color(65, 145, 105));
            g.setStroke(new BasicStroke(2.3f));
            for (int i = 0; i < quantidade - 1; i++) {
                g.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
            }

            for (int i = 0; i < quantidade; i++) {
                PontoGrafico ponto = modelo.pontos.get(i);

                if (ponto.desvio > 0) {
                    desenharErroVertical(g, xs[i], ponto.valor, ponto.desvio,
                            margemSuperior, altura, maiorValor);
                }

                g.setColor(new Color(52, 120, 190));
                g.fillOval(xs[i] - 6, ys[i] - 6, 12, 12);
                g.setColor(Color.DARK_GRAY);
                g.drawOval(xs[i] - 6, ys[i] - 6, 12, 12);

                String valor = String.format(Locale.forLanguageTag("pt-BR"), "%.3f", ponto.valor);
                int larguraTexto = g.getFontMetrics().stringWidth(valor);
                g.setFont(new Font("Arial", Font.PLAIN, 10));
                g.drawString(valor, xs[i] - larguraTexto / 2, Math.max(margemSuperior - 5, ys[i] - 13));

                g.setFont(new Font("Arial", Font.PLAIN, 11));
                String rotulo = ponto.rotulo;
                int larguraRotulo = g.getFontMetrics().stringWidth(rotulo);
                g.drawString(rotulo, xs[i] - larguraRotulo / 2, margemSuperior + altura + 23);
            }
        }

        private void desenharErroVertical(Graphics2D g, int x, double media, double desvio,
                                          int margemSuperior, int altura, double maiorValor) {
            int ySuperior = margemSuperior + altura
                    - (int) (Math.min(maiorValor, media + desvio) / maiorValor * altura);
            int yInferior = margemSuperior + altura
                    - (int) (Math.max(0, media - desvio) / maiorValor * altura);

            g.setColor(Color.DARK_GRAY);
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(x, ySuperior, x, yInferior);
            g.drawLine(x - 5, ySuperior, x + 5, ySuperior);
            g.drawLine(x - 5, yInferior, x + 5, yInferior);
        }

        private void desenharBoxplot(Graphics2D g, int margemEsquerda, int margemSuperior,
                                     int largura, int altura, double maiorValor) {
            int quantidade = modelo.pontos.size();
            int espacoPorBox = largura / quantidade;
            int larguraBox = Math.min(58, Math.max(22, espacoPorBox / 2));

            for (int i = 0; i < quantidade; i++) {
                PontoGrafico ponto = modelo.pontos.get(i);
                Estatisticas estatisticas = ponto.estatisticas;
                int centroX = margemEsquerda + i * espacoPorBox + espacoPorBox / 2;

                int yMin = converterY(estatisticas.minimo, margemSuperior, altura, maiorValor);
                int yQ1 = converterY(estatisticas.primeiroQuartil, margemSuperior, altura, maiorValor);
                int yMediana = converterY(estatisticas.mediana, margemSuperior, altura, maiorValor);
                int yQ3 = converterY(estatisticas.terceiroQuartil, margemSuperior, altura, maiorValor);
                int yMax = converterY(estatisticas.maximo, margemSuperior, altura, maiorValor);

                g.setColor(Color.DARK_GRAY);
                g.setStroke(new BasicStroke(1.4f));
                g.drawLine(centroX, yMax, centroX, yQ3);
                g.drawLine(centroX, yQ1, centroX, yMin);
                g.drawLine(centroX - 10, yMax, centroX + 10, yMax);
                g.drawLine(centroX - 10, yMin, centroX + 10, yMin);

                int yTopo = Math.min(yQ3, yQ1);
                int alturaBox = Math.max(2, Math.abs(yQ1 - yQ3));
                g.setColor(cores[i % cores.length]);
                g.fillRect(centroX - larguraBox / 2, yTopo, larguraBox, alturaBox);
                g.setColor(Color.DARK_GRAY);
                g.drawRect(centroX - larguraBox / 2, yTopo, larguraBox, alturaBox);
                g.setStroke(new BasicStroke(2.3f));
                g.drawLine(centroX - larguraBox / 2, yMediana,
                        centroX + larguraBox / 2, yMediana);

                g.setFont(new Font("Arial", Font.PLAIN, 10));
                String valorMediana = String.format(Locale.forLanguageTag("pt-BR"), "%.3f", estatisticas.mediana);
                int larguraTexto = g.getFontMetrics().stringWidth(valorMediana);
                g.drawString(valorMediana, centroX - larguraTexto / 2,
                        Math.max(margemSuperior - 5, yQ3 - 8));

                desenharRotuloCategoria(g, ponto.rotulo, centroX - larguraBox / 2,
                        larguraBox, margemSuperior + altura + 22);
            }
        }

        private int converterY(double valor, int margemSuperior, int altura, double maiorValor) {
            return margemSuperior + altura - (int) (valor / maiorValor * altura);
        }
    }
}
