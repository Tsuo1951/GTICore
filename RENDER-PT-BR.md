# GTILib • Renderização experimental

Esta cópia do GTICore parte da main `1a7b3e04b2c225afcb262b2d27fc91b28c4a3a04`. O alvo é Minecraft 1.20.1, Forge 47.4.28, GTCEu 7.5.3 e Java 17. O ZIP contém o projeto completo para desenvolvimento. A implementação passou por revisão de código, sem compilação, testes ou medição de FPS.

## O que mudou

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
| `-Dgticore.render.enabled=false` | Mantém o fluxo original nos métodos interceptados. Os mixins continuam carregados. |
| `-Dgtilib.faceCulling=false` | Desativa o descarte de prévias e o cache das máscaras de volumes. Preserva o comportamento nativo do GTCEu. |
| `-Dgticore.render.preview=false` | Desativa só o descarte de prévias. Útil em caso de modelos que ultrapassam a margem. |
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
