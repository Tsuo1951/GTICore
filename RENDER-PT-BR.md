# GTILib • Renderização experimental

## Agrupamento de terreno por quadro

O GTILib combina comandos consecutivos do Embeddium 0.3.31 em JVM de 64 bits quando os vértices são contíguos e os índices começam em zero. Conserva a ordem e os espaços entre faces descartadas. Cada grupo combinado aceita até 16.384 quads. A passagem ordenada dos translúcidos usa outro caminho. O benefício depende do custo dos comandos no driver.

Em Controles, procure “Comparar agrupamento de chunks do GTI”. A tecla padrão é F8, que pode ser vinculada a um botão do launcher. O ciclo é painel ligado com agrupamento ON, painel com agrupamento OFF e painel oculto com o padrão restaurado. O atalho só altera esta otimização e não salva a escolha.

Com a câmera parada e o terreno carregado, compare três janelas de cinco segundos por modo e repita na ordem inversa. O painel mostra FPS médio, tempo médio por quadro e comandos por quadro antes e depois. A contagem representa comandos dentro dos lotes, não chamadas OpenGL. Zero comandos indica que o caminho não foi observado. Abrir uma tela interrompe a amostra.

## Modelos e propriedades

Estas quatro opções vêm ativadas no cliente. O efeito esperado está principalmente na reconstrução de seções de chunks. Os contadores antigos não medem estes caminhos.

- **SurfaceSlots** guarda o último resultado por direção e um para faces gerais de cada modelo simples da LDLib 1.0.40.b. Confere a identidade do estado, da camada e da lista de origem. Para texturas conectadas, recalcula as conexões e compara o padrão inteiro. A troca de modelos no recarregamento de recursos descarta os dados associados.
- **TileNeighborhood** evita procurar vizinhos em faces sem textura conectada. Nas máquinas no mundo, mantém a conversão de luz e o deslocamento da LDLib. A lista resultante continua editável pelo GTCEu. A inspeção de metadados tem custo e pode compensar menos em faces com muitos quads.
- **ParentPayload** evita copiar dados vazios e repetir a leitura de vizinhos na delegação ao modelo base. Mantém a consulta de dados ao modelo pai e preserva as propriedades extras.
- **PropertySlots** memoriza até oito índices por mapa do FerriteCore com cinco ou mais propriedades. Compara as chaves por identidade. Colisões seguem a consulta normal. Esse mixin é opcional, depende do método getKeyFor e pode não ter efeito em outras versões. Em um cliente com servidor integrado, pode atingir também as consultas do servidor na mesma JVM.

## Otimizações anteriores

- **Prévia no mundo.** Ao preparar os buffers, o GTILib calcula o volume ocupado e acrescenta dois blocos de margem. O cliente pode pular a prévia inteira quando ela fica fora da visão. Prévia com renderizadores de entidades de bloco continua no caminho original. Os blocos da prévia têm escala de 80%, por isso o GTILib mantém as faces visíveis entre eles.
- **Itens de máquinas.** Cada modelo estático elegível mantém até sete listas de quads, uma por direção e uma para as faces gerais. O cache acompanha a vida do modelo. As máquinas colocadas no mundo, os modelos dinâmicos, as variantes aleatórias e as transformações de raiz seguem o caminho do GTCEu.
- **Barras de ferramentas.** O fundo entra no mesmo buffer GUI do gradiente. O próprio GTCEu faz o envio final conforme o modo da interface. Em uma interface que já agrupa desenhos, o ganho pode ser nulo.
- **Fusão.** Os três eixos do anel padrão têm geometria própria, calculada no primeiro uso. Cor, transparência, centro e matriz continuam dinâmicos. A emissão usa o VertexConsumer recebido do GTCEu.
- **Fluidos.** O GTCEu já exclui faces internas de volumes. O GTILib guarda a máscara dessas faces para evitar repetir as consultas aos vizinhos. O cache LRU mantém até 16 volumes de até 4.096 posições cada. Confere as posições e a ordem antes de reutilizar a máscara. Planos reaproveitam vértices e evitam amostras consecutivas de luz no mesmo ponto. O código mantém a convenção de iluminação do GTCEu 7.5.3.
- **Recursos.** O StructureMeshCache usa dados de geometria na CPU nos caminhos novos. A API de VBOs próprios continua disponível. Os buffers da prévia pertencem ao GTCEu e permanecem sob controle dele. O GTILib limpa seu cache de estruturas ao sair do mundo e ao atualizar o atlas. Nenhuma extensão OpenGL adicional é exigida.

## Opções da JVM

As opções são lidas uma vez por sessão. Use valores em minúsculas. Para observar o uso com a configuração padrão, basta acrescentar `-Dgticore.render.stats=true`.

| Argumento | Efeito |
| --- | --- |
| `-Dgticore.render.enabled=false` | Mantém o fluxo original nos métodos interceptados. O mixin de terreno é omitido. |
| `-Dgtilib.faceCulling=false` | Desativa o descarte de prévias e o cache das máscaras de volumes. Preserva o comportamento nativo do GTCEu. |
| `-Dgticore.render.preview=false` | Desativa só o descarte de prévias. Útil em caso de modelos que ultrapassam a margem. |
| `-Dgticore.render.chunkBatch=false` | Desativa a integração de terreno desde a inicialização, inclusive a alternância por tecla. |
| `-Dgticore.render.faces=false` | Desativa o cache de faces simples. |
| `-Dgticore.render.connections=false` | Desativa o atalho para texturas sem conexão na reconstrução dos quads. |
| `-Dgticore.render.modelData=false` | Desativa os atalhos de dados vazios e de delegação ao modelo base. |
| `-Dgticore.render.properties=false` | Desativa o cache de índices do FerriteCore. |
| `-Dgticore.render.items=false` | Desativa o cache de itens de máquinas. |
| `-Dgticore.render.bars=false` | Restaura o desenho original das barras. |
| `-Dgticore.render.rings=false` | Restaura o cálculo original dos anéis. |
| `-Dgticore.render.fluids=false` | Desativa os caminhos de planos, volumes e sprites. |
| `-Dgticore.render.sprites=true` | Opção experimental. Reutiliza a última consulta de sprite para o mesmo tipo de textura e extensão de fluido durante um quadro. Deixe desligada para texturas que mudam na mesma sequência de desenho. |
| `-Dgticore.render.stats=true` | Registra contadores a cada 600 quadros no log do cliente. |

## Como ler o log

Procure `[GTI render]` em `logs/latest.log`. Cada linha cobre uma janela de 600 quadros. Os contadores recomeçam ao trocar de mundo ou atualizar o atlas.

| Campo | Significado |
| --- | --- |
| item hits / misses | Listas de faces reutilizadas ou montadas pela primeira vez para itens elegíveis |
| bars / rings | Barras agrupadas e anéis desenhados pelo GTILib |
| volume hits / misses | Máscaras reutilizadas ou reconstruídas |
| planes / sprite hits | Planos processados e consultas de sprite evitadas |
| skipped previews | Chamadas de desenho da prévia descartadas por estarem fora da visão |

Um zero pode indicar que a cena não usou o caminho, que o modelo foi excluído, que a opção está desligada ou que o mixin não encontrou o alvo. Os contadores medem atividade. Para comparar o FPS, mantenha a mesma cena, câmera, resolução e distância de renderização entre sessões. A compatibilidade com Embeddium e MobileGlues ainda precisa de confirmação em jogo.
