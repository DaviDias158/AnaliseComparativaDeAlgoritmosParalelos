# Análise Comparativa de Algoritmos Paralelos para Contagem de Ocorrências em Arquivos de Texto

***Implementações SerialCPU, ParallelCPU e ParallelGPU***

**Integrante 1:** Davi Dias Vale - 2410485

**Integrantes 2:** João Victor Martins Cid - 2410447

**Professor(a):** Me Izequiel Norões

**Repositório GitHub:** [Link](https://github.com/DaviDias158/AnaliseComparativaDeAlgoritmosParalelos)


## Resumo

Este trabalho apresenta uma análise comparativa de três abordagens para contar ocorrências de palavras em arquivos de texto: uma implementação sequencial executada pela CPU (SerialCPU), uma implementação paralela na CPU (ParallelCPU) e uma implementação paralela na GPU (ParallelGPU). O objetivo foi observar como a estratégia de execução e a quantidade de threads influenciam o tempo necessário para realizar a mesma tarefa.

Os experimentos utilizaram três arquivos TXT: *Moby Dick*, *Dracula* e *Don Quixote*. Para cada arquivo, foram avaliadas sete configurações: SerialCPU, ParallelCPU com 1, 2, 4, 8 e 16 threads e ParallelGPU. Cada configuração foi medida em dez repetições, totalizando 210 registros no CSV refinado. A versão GPU foi executada na NVIDIA GeForce RTX 3050 6GB Laptop GPU, por meio de OpenCL e da biblioteca JOCL.

Nos três arquivos, a implementação SerialCPU apresentou o menor tempo médio. Nenhuma configuração paralela superou a execução sequencial nas condições testadas. A melhor configuração de ParallelCPU variou conforme o arquivo, mas ainda apresentou tempo de execução entre aproximadamente 17% e 148% maior que o SerialCPU. A ParallelGPU também foi mais lenta, com tempos médios entre aproximadamente 11,75 e 27,96 vezes o tempo da versão serial. Os resultados indicam que, para os volumes e a granularidade avaliados, os custos adicionais de gerenciamento das threads e da execução na GPU não foram compensados pelo paralelismo.

## Introdução

O processamento paralelo busca dividir uma tarefa em partes que possam ser executadas simultaneamente, aproveitando múltiplos núcleos de CPU ou unidades de processamento de uma GPU. Essa estratégia pode reduzir o tempo de execução de problemas suficientemente grandes e com trabalho passível de divisão. Entretanto, a presença de paralelismo não garante, isoladamente, melhor desempenho: a criação e coordenação de tarefas, a sincronização e a movimentação de dados também consomem tempo.

Neste projeto, o problema escolhido foi contar quantas vezes uma palavra-alvo aparece em um arquivo de texto. A mesma tarefa foi implementada de três maneiras: execução sequencial na CPU, execução paralela na CPU com diferentes quantidades de threads e execução paralela na GPU usando OpenCL.

A comparação é relevante porque permite observar o comportamento das diferentes arquiteturas em uma tarefa simples e relativamente curta. Além de verificar se a divisão do trabalho reduz o tempo, o experimento permite identificar situações em que os custos de paralelização superam o benefício esperado. Para manter a comparação justa, as implementações foram executadas sobre os mesmos arquivos e termos-alvo, e os resultados de contagem foram confrontados entre as configurações.

## Metodologia

### Implementações avaliadas

Foram desenvolvidas três abordagens:

- **SerialCPU:** realiza a contagem utilizando a CPU em uma única linha de execução, servindo como referência sequencial.
- **ParallelCPU:** distribui o processamento entre tarefas executadas por um conjunto configurável de threads. Foram testadas configurações com 1, 2, 4, 8 e 16 threads.
- **ParallelGPU:** executa o processamento em uma GPU compatível com OpenCL. A aplicação Java utiliza a biblioteca JOCL para acessar a API OpenCL, enquanto o código do kernel fica no arquivo `kernels/contar_palavras.cl`.

A implementação da CPU paralela utiliza um pool de threads para organizar a execução das tarefas. A implementação da GPU utiliza a divisão de responsabilidades entre o programa hospedeiro, executado pela CPU, e o kernel enviado ao dispositivo OpenCL. A especificação OpenCL define esse modelo de execução entre o host e os dispositivos, incluindo a submissão e a execução de kernels [3].

### Conjuntos de dados

Foram utilizados três arquivos de texto no formato TXT. A tabela apresenta as informações registradas no CSV refinado.

| Arquivo | Tamanho | Quantidade de palavras | Termo pesquisado | Ocorrências |
|---|---:|---:|---|---:|
| `MobyDick-217452.txt` | 1.276.285 bytes | 222.559 | `moby` | 89 |
| `Dracula-165307.txt` | 890.389 bytes | 166.773 | `dracula` | 40 |
| `DonQuixote-388208.txt` | 2.225.840 bytes | 386.784 | `quijote` | 2.245 |

Os arquivos representam volumes diferentes de texto, permitindo observar o comportamento dos algoritmos em entradas de tamanhos distintos. 

### Ambiente de execução

As informações de ambiente identificadas durante a execução foram:

| Item | Configuração |
|---|---|
| Sistema operacional | Windows 11 Home |
| Ambiente Java | Microsoft OpenJDK 17.0.14 |
| Biblioteca de acesso à GPU | JOCL 2.0.4 |
| API de processamento na GPU | OpenCL |
| GPU utilizada | NVIDIA GeForce RTX 3050 6GB Laptop GPU |
| Processador (CPU) | 13th Gen Intel(R) Core(TM) i5-13420H |
| Memória | RAM 16 GB DDR5 |

### Procedimento experimental

Para cada arquivo, foram executadas as seguintes configurações:

1. SerialCPU, com uma thread;
2. ParallelCPU, com 1 thread;
3. ParallelCPU, com 2 threads;
4. ParallelCPU, com 4 threads;
5. ParallelCPU, com 8 threads;
6. ParallelCPU, com 16 threads;
7. ParallelGPU, utilizando a NVIDIA GeForce RTX 3050.

Cada configuração foi medida em dez repetições. Assim, foram registradas 70 medições por arquivo e 210 medições no total (3 arquivos × 7 configurações × 10 repetições). O CSV `resultados_refinados.csv` contém, entre outros campos, o arquivo analisado, tamanho em bytes, quantidade de palavras, algoritmo, dispositivo, quantidade de threads, repetição, termo pesquisado, quantidade de ocorrências e tempo em milissegundos.

O tempo foi medido com `System.nanoTime()` e registrado no CSV em milissegundos. A documentação do Java descreve esse método como uma fonte de tempo de alta resolução destinada à medição de intervalos [1]. O arquivo de resultados contém um tempo por execução; no caso da GPU, não há colunas separadas para medir exclusivamente a execução do kernel, a transferência de dados e as demais etapas da chamada.

### Métricas utilizadas

Para cada configuração foram calculadas a média e o desvio padrão amostral dos dez tempos medidos. A média representa o tempo típico observado, enquanto o desvio padrão indica a dispersão das medições.

Também foi utilizado o **speedup**, calculado pela razão entre o tempo médio sequencial e o tempo médio da configuração paralela:

$$
S = \frac{T_{serial}}{T_{paralelo}}
$$

Quando o speedup é maior que 1, a execução paralela é mais rápida que a sequencial. Quando é igual a 1, os tempos são iguais. Quando é menor que 1, a configuração paralela é mais lenta.

Para as configurações ParallelCPU, também foi considerada a eficiência paralela:

$$
E = \frac{S}{p} \times 100\%
$$

em que \(p\) representa a quantidade de threads utilizada. Essa eficiência indica o aproveitamento relativo das threads em comparação com o speedup ideal. Ela não foi calculada para a GPU, pois o experimento não define uma quantidade de threads equivalente para comparar diretamente com as configurações da CPU.

### Visualização dos resultados

Foi desenvolvida uma interface gráfica utilizando Java Swing, organizada no package `visualizacao`, por meio da classe `GraficoResultados`. A interface lê o CSV refinado e permite selecionar o arquivo e o tipo de visualização. Foram disponibilizados gráficos de comparação de tempos, impacto da quantidade de threads, speedup, eficiência da ParallelCPU e distribuição das repetições por boxplot. A interface também apresenta indicadores estatísticos para auxiliar a interpretação dos resultados.

## Resultados e Discussão

### Validação das contagens

Para cada arquivo, as 70 medições registradas apresentaram o mesmo número de ocorrências do termo-alvo, independentemente da implementação ou da quantidade de threads. Os valores registrados foram 89 ocorrências de `moby`, 40 de `dracula` e 2.245 de `quijote`. Portanto, os resultados do CSV indicam consistência entre as configurações quanto à contagem realizada.

### Tempos de execução

As tabelas a seguir apresentam a média e o desvio padrão amostral dos tempos, em milissegundos. Cada valor corresponde a dez repetições.

**Moby Dick — 222.559 palavras**

| Configuração | Tempo médio ± desvio padrão (ms) |
|---|---:|
| SerialCPU (1 thread) | 1,284 ± 0,066 |
| ParallelCPU (1 thread) | 1,847 ± 0,124 |
| ParallelCPU (2 threads) | 1,704 ± 0,271 |
| ParallelCPU (4 threads) | 1,509 ± 0,185 |
| ParallelCPU (8 threads) | 1,849 ± 0,083 |
| ParallelCPU (16 threads) | 3,198 ± 0,385 |
| ParallelGPU (NVIDIA RTX 3050) | 15,094 ± 2,482 |

**Dracula — 166.773 palavras**

| Configuração | Tempo médio ± desvio padrão (ms) |
|---|---:|
| SerialCPU (1 thread) | 0,801 ± 0,260 |
| ParallelCPU (1 thread) | 1,990 ± 0,340 |
| ParallelCPU (2 threads) | 4,297 ± 5,145 |
| ParallelCPU (4 threads) | 3,934 ± 2,921 |
| ParallelCPU (8 threads) | 3,847 ± 0,626 |
| ParallelCPU (16 threads) | 6,966 ± 1,114 |
| ParallelGPU (NVIDIA RTX 3050) | 22,415 ± 3,153 |

**Don Quixote — 386.784 palavras**

| Configuração | Tempo médio ± desvio padrão (ms) |
|---|---:|
| SerialCPU (1 thread) | 3,593 ± 0,142 |
| ParallelCPU (1 thread) | 5,286 ± 0,509 |
| ParallelCPU (2 threads) | 6,855 ± 1,937 |
| ParallelCPU (4 threads) | 4,538 ± 1,468 |
| ParallelCPU (8 threads) | 4,243 ± 0,478 |
| ParallelCPU (16 threads) | 7,316 ± 0,994 |
| ParallelGPU (NVIDIA RTX 3050) | 62,397 ± 24,425 |

### Comparação da melhor configuração paralela de CPU

A tabela compara o SerialCPU com a configuração ParallelCPU que apresentou a menor média para cada arquivo. O speedup foi calculado utilizando os tempos médios.

| Arquivo | SerialCPU (ms) | Melhor ParallelCPU | Tempo paralelo (ms) | Speedup |
|---|---:|---|---:|---:|
| Moby Dick | 1,284 | 4 threads | 1,509 | 0,85× |
| Dracula | 0,801 | 1 thread | 1,990 | 0,40× |
| Don Quixote | 3,593 | 8 threads | 4,243 | 0,85× |

Mesmo considerando a melhor configuração paralela de CPU em cada arquivo, a execução paralela foi aproximadamente 17,5% mais lenta em *Moby Dick*, 148,3% mais lenta em *Dracula* e 18,1% mais lenta em *Don Quixote*. Portanto, nenhuma configuração ParallelCPU obteve speedup superior a 1.

### Análise do impacto da quantidade de threads

O aumento da quantidade de threads não produziu uma redução consistente do tempo. Em *Moby Dick*, a configuração de quatro threads apresentou a menor média entre as versões ParallelCPU. Em *Don Quixote*, o melhor resultado da ParallelCPU ocorreu com oito threads. Já em *Dracula*, a configuração com uma thread foi a mais rápida entre as versões paralelas.

A configuração com 16 threads foi a mais lenta entre as opções ParallelCPU nos três arquivos. Esse comportamento é compatível com a situação em que o custo de gerenciamento, divisão do trabalho e coordenação das threads supera o benefício de executar partes da tarefa simultaneamente. O fato de ParallelCPU com uma thread também ser mais lenta que SerialCPU reforça a existência de custos adicionais na abordagem paralela, mesmo sem concorrência efetiva entre múltiplas threads.

Em *Dracula*, as medições de ParallelCPU com duas e quatro threads apresentaram dispersão elevada. Isso é observado nos desvios padrão de 5,145 ms e 2,921 ms, respectivamente. A configuração de duas threads inclui uma medição de 18,496 ms, muito acima das demais medições desse grupo, o que elevou sua média. Por isso, a interpretação dessas médias deve considerar a variabilidade, e não apenas o valor central.

### Comparação entre CPU e GPU

A ParallelGPU apresentou tempos médios de 15,094 ms em *Moby Dick*, 22,415 ms em *Dracula* e 62,397 ms em *Don Quixote*. Em comparação com o SerialCPU, esses valores correspondem a aproximadamente 11,75, 27,96 e 17,36 vezes o tempo sequencial, respectivamente.

Apesar da maior capacidade de processamento paralelo da GPU, o tempo total medido não foi competitivo para os arquivos utilizados. Uma explicação possível é que, em uma tarefa de curta duração e com volumes relativamente pequenos, os custos associados à comunicação entre CPU e GPU, à preparação da execução e ao lançamento do kernel podem representar uma parcela significativa do tempo total. Como o CSV não separa essas etapas, não é possível afirmar qual delas foi responsável pela maior parte do tempo observado. O resultado demonstra que a capacidade de paralelismo do dispositivo, por si só, não garante menor tempo para qualquer tamanho de entrada.

### Síntese e limitações

Os resultados mostram que o SerialCPU foi a opção mais rápida nas três entradas. A ParallelCPU teve variação de desempenho conforme o número de threads e o tamanho do texto, mas não superou a implementação sequencial. A ParallelGPU apresentou tempos substancialmente superiores, indicando que a tarefa avaliada não foi grande o suficiente, nas condições deste experimento, para compensar os custos de execução na GPU.

A análise possui algumas limitações:

- Foram avaliados três arquivos de texto, todos com menos de 400 mil palavras; entradas maiores poderiam apresentar outro comportamento.
- O experimento foi executado em um único computador e com uma única GPU dedicada, o que limita a generalização dos resultados para outros equipamentos.
- O modelo exato da CPU e a quantidade de memória RAM não foram registrados.
- O CSV contém o tempo total de cada execução, mas não divide o processamento da GPU em preparação, transferência, execução do kernel e retorno dos dados.
- A origem e a edição exatas dos arquivos TXT ainda precisam ser documentadas.

Essas limitações não invalidam os resultados, mas delimitam as conclusões: elas se aplicam aos arquivos, às implementações e ao ambiente utilizados no experimento.

## Conclusão

O projeto implementou e comparou três estratégias para contagem de ocorrências em arquivos de texto: execução sequencial na CPU, execução paralela na CPU com diferentes quantidades de threads e execução paralela na GPU por meio de OpenCL. Foram realizadas 210 medições, distribuídas entre três arquivos e sete configurações, com dez repetições por configuração.

Nos três arquivos analisados, a implementação SerialCPU apresentou o menor tempo médio. A melhor configuração ParallelCPU variou entre quatro threads para *Moby Dick*, uma thread para *Dracula* e oito threads para *Don Quixote*, mas nenhuma delas superou a execução sequencial. A ParallelGPU também apresentou tempos consideravelmente maiores que os da CPU serial.

Conclui-se que, para a tarefa e os tamanhos de entrada avaliados, a paralelização não trouxe benefício de desempenho. O resultado evidencia a importância de considerar os custos de gerenciamento de threads e de comunicação com a GPU ao decidir por uma implementação paralela. Uma possível continuidade do trabalho é ampliar significativamente os arquivos de entrada, executar lotes de consultas ou reutilizar recursos OpenCL entre execuções, para investigar se cargas maiores conseguem amortizar esses custos.

Obs.: O arquivo `resultados/resultados_refinados.csv` contém as 210 medições utilizadas nas tabelas deste relatório. Cada linha corresponde a uma repetição de uma configuração específica.

## Referências

[1] ORACLE. **Java Platform, Standard Edition 17 API Specification: Class `System`**. Documentação do método `System.nanoTime()`. Disponível em: <https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/System.html>. Acesso em: 28 nov. 2026.

[2] ORACLE. **Java Platform, Standard Edition 17 API Specification: Package `java.util.concurrent`**. Documentação dos serviços de execução e gerenciamento de threads. Disponível em: <https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/package-summary.html>. Acesso em: 28 nov. 2026.

[3] THE KHRONOS GROUP. **The OpenCL Specification**. Especificação da API e do modelo de execução OpenCL. Disponível em: <https://registry.khronos.org/OpenCL/specs/unified/html/OpenCL_API.html>. Acesso em: 28 nov. 2026.

[4] JOCL. **Java Bindings for OpenCL**. Repositório oficial do projeto JOCL. Disponível em: <https://github.com/gpu/JOCL>. Acesso em: 28 nov. 2026.

[5] ORACLE. **Java Platform, Standard Edition 17 API Specification: Package `javax.swing`**. Documentação da biblioteca Swing utilizada na interface gráfica. Disponível em: <https://docs.oracle.com/en/java/javase/17/docs/api/java.desktop/javax/swing/package-summary.html>. Acesso em: 28 nov. 2026.

## Anexos

### Anexo A — Organização dos principais arquivos

A organização abaixo identifica os arquivos centrais da implementação. Os diretórios podem variar conforme a estrutura final do projeto.

```text
projeto/
├── src/
│   ├── Main.java
│   ├── Benchmark.java
│   ├── LeitorDeTexto.java
│   ├── ResultadoContagem.java
│   ├── ContagemSerial.java
│   ├── ContagemParalelaCPU.java
│   ├── ContagemParalelaGPU.java
│   ├── VerificarOpenCL.java
│   └── visualizacao/
│       └── GraficoResultados.java
├── dados/
│   ├── MobyDick-217452.txt
│   ├── Dracula-165307.txt
│   └── DonQuixote-388208.txt
├── kernels/
│   └── contar_palavras.cl
├── lib/
│   └── jocl-2.0.4.jar
└── resultados/
    └── resultados_refinados.csv
```

### Anexo B — Dados experimentais

O arquivo `resultados/resultados_refinados.csv` contém as 210 medições utilizadas nas tabelas deste relatório. Cada linha corresponde a uma repetição de uma configuração específica.

### Anexo C — Código-fonte e repositório

O código-fonte completo deve ser disponibilizado no repositório GitHub do grupo, incluindo as implementações SerialCPU, ParallelCPU e ParallelGPU, o kernel OpenCL, a classe de benchmark, a interface gráfica e as instruções para execução.

**Link do repositório:** link
