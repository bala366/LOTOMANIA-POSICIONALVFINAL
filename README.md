# Lotomania Posicional V3

Projeto Android independente, reconstruído com foco em estabilidade.

## Motor
- 00 é convertido internamente em 100 e volta a aparecer como 00 no app/PDF.
- Estudo do histórico inteiro: P01 a P20.
- Frequência específica por posição.
- Pareto por posição.
- Melhor encaixe com o centro posicional.
- Memória e arrasto sem reset.
- Engrossamento do talo.
- Dois últimos ciclos completos.
- Tendência 1: 20 dezenas.
- Tendência 2: 20 dezenas, sem repetir nenhuma da Tendência 1.
- 10 melhores dentre as 20 dezenas do último resultado.
- A união pode conter todas as 20 dezenas do último resultado; isso não é penalizado.
- Jogo final: 50 dezenas únicas.

## Estabilidade
- A tela abre antes de qualquer acesso a arquivo.
- Importação pelo seletor nativo do Android.
- Análise em segundo plano.
- Progresso real P01 até P20.
- PDF só é liberado após análise concluída.

## PDF
- 01 a 99 e 00.
- Laranja = jogo final.
- Vermelho = falha.
- Resumo com T1, T2, 10 do último, P01-P20 e ciclos.

## Visual
- Ícone/capa amarelo.
- Trevo branco e traço branco.
