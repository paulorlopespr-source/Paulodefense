# Sertão de Ferro — arsenal da primeira temporada

Registro do protótipo em 22/12/2026. Valores são unidades fictícias do jogo (moedas, células, segundos de simulação). Todas as torres têm quatro níveis; apenas uma evolução por torre por onda. Compras e evoluções podem ser desfeitas entre ondas; novo povoado devolve o valor investido nas torres e preserva o saldo. O visual segue as pranchas 2D coloridas aprovadas.

| Torre | Função | Compra | Evoluções N2/N3/N4 | Valores N1/N2/N3/N4 |
|---|---|---:|---|---|
| Parabelo | Ataque econômico | 50 | 25/45/70 | dano 12/15/18/22; intervalo 0,60/0,55/0,50/0,45s; alcance 2,65; precisão 85% |
| Papo Amarelo Solar | Ataque solar dourado especialmente efetivo contra escudo | 70 | 35/60/90 | dano 20/26/33/40; intervalo 0,90/0,83/0,76/0,70s; alcance 2,65; precisão 95% |
| Costureira | Ataques rápidos | 120 | 45/75/110 | dano 14/17/20/24; intervalo 0,30/0,27/0,24/0,21s; alcance 3,50; precisão 78% |
| Boitatá | Suporte de lentidão, sem dano | 150 | 50/75/105 | raio 1,8/2,3/2,8/3,3; pulso a cada 3s; -30% velocidade por 2s |
| Caipora | Suporte de enfraquecimento de blindagem, sem dano | 180 | 65/95/135 | raio 1,8/2,2/2,6/3,0; reduz 25/35/45/55% da resistência por 2,5s; pulso a cada 3s |
| Carcará | Marca inimigos para chance crítica, sem dano | 110 | 90/150/220 | raio 1,8/2,3/2,8/3,3; 1/2/3/4 inimigos distintos; chance 10/15/20/25%; +50% no acerto crítico |
| Impiedoso | Premium, pulso solar em área e zona de queima | 350 | 150/240/350 | dano 60/78/98/125; intervalo 2,40/2,25/2,10/2,00s; alcance 3; raio de impacto 1,2/1,4/1,6/1,8; dano residual 5/7/9/12 por segundo até 4s; precisão 90%; desbloqueio na onda global 30 |

A lentidão, a redução de blindagem, a queima e as marcas de mesmo tipo não acumulam intensidade; prevalece o efeito mais forte ativo. As marcas só favorecem acertos sobre os alvos marcados. Boitatá e Caipora têm pulsos de 0,8s de expansão; Carcará renova seleção a cada 2s.

**Progressão.** Blindagem física começa na onda global 20; escudo energético começa na fase 5 (onda global 36) e absorve antes da vida. Solar e Impiedoso drenam escudos mais rapidamente que ataques comuns; Impiedoso conserva mais impacto contra a blindagem pesada tardia. Caipora atua apenas na resistência física. Os blocos resetam por fase (2 iniciais, +1 após ondas pares que não sejam a final). A primeira temporada tem 95 ondas. Ainda faltam duas tecnologias de ataque avançadas a definir; a dificuldade posterior permanece em homologação.

**Referências visuais aprovadas:** Parabelo-Niveis-1-a-4-V2.png; Papo-Amarelo-Solar-Niveis-1-a-4.png; Costureira-Niveis-1-a-4-V2.png; Boitata-Niveis-1-a-4.png; Caipora-Niveis-1-a-4.png; Carcara-Niveis-1-a-4.png; Impiedoso-Niveis-1-a-4.png.

## Arte do tabuleiro

As sete defesas usam as ilustrações aprovadas em uma textura transparente WebP sem perda, com 28 células de 160×160 pixels (quatro níveis por torre). A mesma arte aparece nos cartões do arsenal e no tabuleiro; torres sobre casas são desenhadas sobre o telhado. Os efeitos de ataque, alcance, moedas e regras permanecem separados do desenho. O atlas foi recortado sem alterar as proporções e conferido sobre a cor da arena.

A interface usa toda a área disponível na horizontal, com faixa de ferramentas abaixo da arena em qualquer tamanho. Nos telefones compactos os cartões são distribuídos em duas linhas; em tablet e telas maiores ficam juntos e ganham ícones maiores. Mouse e teclado são opcionais. Não há escala de densidade forçada nem painel lateral ocupando espaço do campo.
