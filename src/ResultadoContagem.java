public class ResultadoContagem {
    private final long ocorrencias;
    private final long tempoNanos;

    public ResultadoContagem(long ocorrencias, long tempoNanos) {
        this.ocorrencias = ocorrencias;
        this.tempoNanos = tempoNanos;
    }

    public long getOcorrencias() {
        return ocorrencias;
    }

    public long getTempoNanos() {
        return tempoNanos;
    }

    public double getTempoMilissegundos() {
        return tempoNanos / 1_000_000.0;
    }
}