# GTICore • Inicialização

Esta pasta contém o projeto completo para Minecraft 1.20.1, Forge 47.4.28, Java 17 e KotlinForForge 4.13.0. A base é a revisão `0eda8b5` do GTICore. O ZIP contém os fontes, sem compilação ou testes.

## Como aplicar

Abra a pasta `GTICore` como projeto. Se você já trabalha com a mesma revisão, pode mesclar apenas `src/main/` com a sua cópia. O Gradle, o Spotless, as dependências e o workflow continuam iguais. Use o JAR que você compilar na pasta `mods/`. Substitua o GTICore antigo para evitar duas cópias.

Pode manter os arquivos `.bin` de `.gtilib/cache/resources/`. A primeira abertura reaproveita os índices válidos e completa os namespaces disponíveis. Para medir com o cache preenchido, espere o fim da gravação e abra o mesmo perfil de novo.

## O que mudou

- **Consultas diretas**. Cada pacote de mod elegível guarda até 128 resultados, incluindo caminhos ausentes. Cada abertura recebe um stream novo. O cache temporário é liberado ao chegar ao menu ou entrar direto no mundo.
- **Namespaces**. Os índices de `assets` e `data` passam a guardar também os namespaces válidos dos arquivos de mods. Respostas vazias e a substituição de `data` ausente por `assets` ficam fora do disco. Pastas editáveis seguem o caminho normal do Forge.
- **Listagens**. A GTILib descarta pacotes que não possuem o namespace antes de criar os callbacks. Reutiliza o caminho base e resolve cada arquivo quando o consumidor abre o recurso.
- **Modelos e blockstates**. Na inicialização, o leitor dos JSONs identificados em `models/` e `blockstates/` usa um buffer de 1.024 caracteres. Arquivos maiores continuam sendo lidos até o fim. O Minecraft e os mods continuam responsáveis por interpretar os JSONs e preparar os modelos.
- **Medições**. O tempo acima do copyright continua sendo o da JVM, com o tempo desde o GTICore como alternativa se o runtime não oferecer esse dado. Se o Quick Play pular o menu, o log registra a entrada no mundo e o cronômetro do título fica oculto nessa sessão.

## Como ler o latest.log

Procure por `[GTI cache]` e `[GTI startup]` em `logs/latest.log`.

| Campo | Leitura |
| --- | --- |
| `disk` e `cold` | Índices lidos do disco e aberturas sem índice válido. Um mod pode ter vários índices. |
| `Batch finished` | Fim de um lote. Com `pending=0` e `skipped/failed=0` todos os itens do lote foram salvos e a fila estava vazia. |
| `No writes queued` | Nenhuma gravação aguardando no momento do aviso. |
| `GTICore -> title` | Tempo desde a inicialização da classe GTICore até o primeiro menu sem a tela de carregamento. |
| `RELOAD` | Tempo do recarregamento do ModelManager, incluindo esperas por outras tarefas. |
| `MODELS` e `BLOCKSTATES` | Tempo das tarefas assíncronas e quantidade de identificadores no resultado. |
| `BAKING` | Tempo gasto em ModelBakery.bakeModels. |
| `DIRECT_HIT`, `DIRECT_NEGATIVE_HIT` e `DIRECT_MISS` | Consultas reaproveitadas com recurso, ausências reaproveitadas e consultas que precisaram ir ao pacote. |
| `NS_MEMORY`, `NS_DISK`, `NS_FORGE` e `NS_SKIPPED` | Respostas de namespaces vindas da memória, do disco, do Forge e listagens descartadas. |
| `DIRECTORY_HIT` e `DIRECTORY_SCAN` | Listagens reutilizadas e buscas no sistema de arquivos. |
| `JSON_READER` | Quantidade de leitores com buffer reduzido que foram abertos. |

As etapas se sobrepõem. Evite somar as durações. `n/a` indica ausência de medição, `pending` indica uma etapa ainda sem fim registrado e `failed` indica falha da tarefa observada. Para comparar versões, use a mesma referência de tempo, os mesmos mods e a mediana de três aberturas com cache pronto. O ganho no aparelho ainda precisa ser medido.

## Como isolar uma incompatibilidade

Acrescente um argumento JVM por vez no launcher e reinicie o jogo.

| Argumento | Efeito |
| --- | --- |
| `-Dgtilib.direct=false` | Deixa as consultas diretas com o Forge. |
| `-Dgtilib.namespaces=false` | Pede os namespaces ao Forge e desativa sua persistência. As listagens ainda usam as informações que o Forge devolveu durante a sessão. |
| `-Dgtilib.compactJson=false` | Usa o leitor padrão de modelos e blockstates. |
| `-Dgtilib.profile=false` | Desliga o relatório detalhado. Mantém o cronômetro e os avisos de gravação. |

O índice usa caminho, tamanho e data de modificação do arquivo. Se uma troca de JAR preservar esses três dados e algum recurso ficar desatualizado, feche o jogo e renomeie somente `.gtilib/cache/resources/` para forçar a reconstrução. O índice guarda nomes e caminhos. Os conteúdos continuam vindo dos pacotes ativos.
