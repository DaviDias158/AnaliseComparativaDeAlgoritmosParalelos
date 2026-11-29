__kernel void contar_palavras(
    __global const uchar* dados,
    __global const int* deslocamentos,
    __global const int* tamanhos,
    __global const uchar* palavraAlvo,
    const int tamanhoAlvo,
    __global int* resultados
) {
    // Identifica qual palavra esta sendo analisada.
    size_t indice = get_global_id(0);

    // Recupera o tamanho da palavra atual.
    int tamanhoAtual = tamanhos[indice];

    // Se os tamanhos forem diferentes, nao ha correspondencia.
    if (tamanhoAtual != tamanhoAlvo) {
        resultados[indice] = 0;
        return;
    }

    // Recupera a posicao inicial da palavra.
    int inicio = deslocamentos[indice];

    // Compara cada caractere da palavra.
    for (int i = 0; i < tamanhoAtual; i++) {
        if (dados[inicio + i] != palavraAlvo[i]) {
            resultados[indice] = 0;
            return;
        }
    }
    // Todas as posicoes corresponderam.
    resultados[indice] = 1;
}
